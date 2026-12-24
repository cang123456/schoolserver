"""ONNX 特征提取：MobileFaceNet（w600k_mbf）→ 512 维 L2 单位向量。"""

import cv2
import numpy as np
import onnxruntime as ort

from .. import config
from ..errors import NOT_READY, FaceError


class FaceEmbedder:
    def __init__(self, model_path: str):
        options = ort.SessionOptions()
        options.intra_op_num_threads = config.ORT_INTRA_THREADS
        options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
        self._session = ort.InferenceSession(str(model_path), sess_options=options, providers=["CPUExecutionProvider"])
        self._input_name = self._session.get_inputs()[0].name
        self.provider = "CPUExecutionProvider"

    def embed(self, aligned: np.ndarray) -> np.ndarray:
        """对齐后的 112x112 BGR → 归一化特征。"""
        if self._session is None:
            raise FaceError(NOT_READY, "model_not_loaded")
        blob = cv2.dnn.blobFromImage(
            aligned,
            1.0 / 128.0,
            config.INPUT_SIZE,
            (127.5, 127.5, 127.5),
            swapRB=True,
            crop=False,
        )
        output = self._session.run(None, {self._input_name: blob})[0]
        vector = np.asarray(output, dtype=np.float32).reshape(-1)
        if vector.size != config.FEATURE_DIM:
            # 换模型时尽早报错，避免把错误维度写进库
            raise FaceError(NOT_READY, "model_not_loaded")
        return normalize(vector)


def normalize(vector: np.ndarray) -> np.ndarray:
    norm = float(np.linalg.norm(vector))
    if norm < 1e-12:
        return vector
    return (vector / norm).astype(np.float32)