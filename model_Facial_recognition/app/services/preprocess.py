"""图像预处理：解码、限长、缩放、逆光增强。

对应方案第 3.4 节：640 上限 + 灰度直方图均衡（仅偏暗时启用）。
"""

import base64
import binascii

import cv2
import numpy as np

from .. import config
from ..errors import BAD_IMAGE, FaceError

# 解码后的字节上限（约 1MB）
MAX_BYTES = 1_500_000


def decode_image(raw: str) -> np.ndarray:
    """base64 / data-url → BGR ndarray，并按 max_side 等比缩放。"""
    if not raw or not isinstance(raw, str):
        raise FaceError(BAD_IMAGE, "bad_image")
    if len(raw) > config.MAX_BASE64_CHARS:
        raise FaceError(BAD_IMAGE, "bad_image")

    text = raw.strip()
    if text.startswith("data:"):
        parts = text.split(",", 1)
        if len(parts) != 2:
            raise FaceError(BAD_IMAGE, "bad_image")
        text = parts[1]

    try:
        data = base64.b64decode(text, validate=False)
    except (ValueError, binascii.Error):
        raise FaceError(BAD_IMAGE, "bad_image")
    if not data or len(data) > MAX_BYTES:
        raise FaceError(BAD_IMAGE, "bad_image")

    img = cv2.imdecode(np.frombuffer(data, np.uint8), cv2.IMREAD_COLOR)
    if img is None or img.size == 0:
        raise FaceError(BAD_IMAGE, "bad_image")

    h, w = img.shape[:2]
    long_side = max(h, w)
    if long_side > config.MAX_SIDE:
        scale = config.MAX_SIDE / float(long_side)
        img = cv2.resize(img, (int(round(w * scale)), int(round(h * scale))), interpolation=cv2.INTER_AREA)
    return img


def enhance(img: np.ndarray) -> np.ndarray:
    """亮度偏低（逆光/背光）时对 Y 通道做 CLAHE，其余情况原样返回。"""
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    if float(gray.mean()) >= 80.0:
        return img
    ycrcb = cv2.cvtColor(img, cv2.COLOR_BGR2YCrCb)
    y, cr, cb = cv2.split(ycrcb)
    clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
    y = clahe.apply(y)
    return cv2.cvtColor(cv2.merge([y, cr, cb]), cv2.COLOR_YCrCb2BGR)