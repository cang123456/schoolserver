"""L1 帧间活体：三帧均有人脸 + 存在微小位移 + 帧间相似度达标。

定位：能挡静态照片，挡不住精心准备的视频回放（方案第 3.6 节）。
"""

from typing import List

import numpy as np

from .. import config
from .matcher import cosine


def _mean_shift(a: np.ndarray, b: np.ndarray) -> float:
    return float(np.mean(np.linalg.norm(a - b, axis=1)))


def check(frames: List[dict]) -> dict:
    """frames 每项含 landmarks(5x2) 与 feature；返回 {passed, reason, maxShift, minScore}。"""
    if len(frames) < 3:
        return {"passed": False, "reason": "liveness_failed", "maxShift": 0.0, "minScore": 0.0}

    max_shift = 0.0
    min_score = 1.0
    for i in range(len(frames)):
        for j in range(i + 1, len(frames)):
            max_shift = max(max_shift, _mean_shift(frames[i]["landmarks"], frames[j]["landmarks"]))
            min_score = min(min_score, cosine(frames[i]["feature"], frames[j]["feature"]))

    # 静态照片：三帧像素几乎一致，关键点位移接近 0
    if max_shift < config.LIVENESS_MIN_SHIFT:
        return {"passed": False, "reason": "liveness_failed", "maxShift": round(max_shift, 3), "minScore": round(min_score, 4)}
    # 三帧必须是同一个人，否则视为翻拍/切换
    if min_score < config.LIVENESS_PAIR_MIN:
        return {"passed": False, "reason": "liveness_failed", "maxShift": round(max_shift, 3), "minScore": round(min_score, 4)}

    return {"passed": True, "reason": None, "maxShift": round(max_shift, 3), "minScore": round(min_score, 4)}