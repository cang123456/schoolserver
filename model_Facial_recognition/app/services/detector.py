"""YuNet 人脸检测封装（OpenCV 4.5.4+ 内置 cv2.FaceDetectorYN）。"""

import shutil
import tempfile
from pathlib import Path
from typing import List

import cv2
import numpy as np

from .. import config


def ascii_safe_path(path: str) -> str:
    """OpenCV 的 ONNX 加载走窄字符 ifstream，中文路径会「Can't read ONNX file」。

    路径含非 ASCII 字符时复制到系统临时目录再加载（Windows 已知限制）。
    """
    try:
        path.encode("ascii")
        return path
    except UnicodeEncodeError:
        source = Path(path)
        target_dir = Path(tempfile.gettempdir()) / "campus_face_models"
        target_dir.mkdir(parents=True, exist_ok=True)
        target = target_dir / source.name
        if not target.exists() or target.stat().st_size != source.stat().st_size:
            shutil.copy2(source, target)
        return str(target)


class FaceDetector:
    def __init__(self, model_path: str):
        self._det = cv2.FaceDetectorYN.create(
            ascii_safe_path(str(model_path)),
            "",
            config.DET_SIZE,
            config.DET_THRESHOLD,
            config.NMS_THRESHOLD,
            config.TOP_K,
        )

    def detect(self, img: np.ndarray, threshold: float | None = None) -> List[dict]:
        """返回按人脸面积从大到小排序的检测结果。"""
        if threshold is not None:
            self._det.setScoreThreshold(float(threshold))
        h, w = img.shape[:2]
        self._det.setInputSize((w, h))
        _, faces = self._det.detect(img)
        if faces is None:
            return []

        result = []
        for face in faces:
            x, y, bw, bh = (float(v) for v in face[:4])
            score = float(face[14])
            landmarks = face[4:14].reshape(5, 2).astype(np.float32)
            result.append(
                {
                    "bbox": [round(x, 2), round(y, 2), round(bw, 2), round(bh, 2)],
                    "score": round(score, 4),
                    "landmarks": [[round(float(px), 2), round(float(py), 2)] for px, py in landmarks],
                    "_area": bw * bh,
                    "_landmarks": landmarks,
                }
            )
        result.sort(key=lambda item: item["_area"], reverse=True)
        return result

    def release(self) -> None:
        self._det = None