"""5 关键点相似变换对齐到 112x112（ArcFace 标准模板）。"""

import cv2
import numpy as np

from .. import config

# ArcFace 官方 112x112 五点模板：左眼、右眼、鼻尖、左嘴角、右嘴角
TEMPLATE = np.array(
    [
        [38.2946, 51.6963],
        [73.5318, 51.5014],
        [56.0252, 71.7366],
        [41.5493, 92.3655],
        [70.7299, 92.2041],
    ],
    dtype=np.float32,
)


def align(img: np.ndarray, landmarks: np.ndarray) -> np.ndarray:
    """按 5 关键点做相似变换裁剪；失败时退化为居中裁剪，保证流程不中断。"""
    matrix, _ = cv2.estimateAffinePartial2D(landmarks.astype(np.float32), TEMPLATE, method=cv2.LMEDS)
    if matrix is None:
        h, w = img.shape[:2]
        side = min(h, w)
        y0 = max(0, (h - side) // 2)
        x0 = max(0, (w - side) // 2)
        crop = img[y0:y0 + side, x0:x0 + side]
        return cv2.resize(crop, config.INPUT_SIZE, interpolation=cv2.INTER_LINEAR)
    return cv2.warpAffine(img, matrix, config.INPUT_SIZE, borderValue=0.0, flags=cv2.INTER_LINEAR)