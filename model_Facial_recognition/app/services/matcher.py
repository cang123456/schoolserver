"""余弦相似度与双模板融合。"""

from typing import List, Sequence, Tuple

import numpy as np

from .embedder import normalize


def cosine(a: Sequence[float], b: Sequence[float]) -> float:
    va = np.asarray(a, dtype=np.float32).reshape(-1)
    vb = np.asarray(b, dtype=np.float32).reshape(-1)
    if va.size != vb.size or va.size == 0:
        return 0.0
    # 库内特征可能未归一化（历史数据），这里统一按单位向量处理
    return float(np.dot(normalize(va), normalize(vb)))


def pair_scores(features: List[np.ndarray]) -> List[float]:
    scores = []
    for i in range(len(features)):
        for j in range(i + 1, len(features)):
            scores.append(cosine(features[i], features[j]))
    return scores


def fuse_two(features: List[np.ndarray], scores: List[float]) -> Tuple[np.ndarray, int, float]:
    """取相似度最高的一对特征求均值再归一化（双模板，吸收跨域差异）。"""
    if len(features) == 1:
        return normalize(features[0]), 1, 0.0

    best = (-1.0, 0, 1)
    index = 0
    for i in range(len(features)):
        for j in range(i + 1, len(features)):
            if scores[index] > best[0]:
                best = (scores[index], i, j)
            index += 1
    _, i, j = best
    merged = normalize((features[i] + features[j]) / 2.0)
    return merged, 2, float(best[0])