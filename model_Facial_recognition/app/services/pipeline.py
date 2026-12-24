"""把检测、对齐、特征串成一条流水线，供各 API 复用。"""

import time
from typing import List, Optional

import numpy as np

from .. import config
from ..errors import BAD_REQUEST, LIVENESS_FAILED, LOW_QUALITY, MULTI_FACE, NO_FACE, FaceError
from . import liveness
from .aligner import align
from .detector import FaceDetector
from .embedder import FaceEmbedder
from .matcher import cosine, fuse_two, pair_scores
from .preprocess import decode_image, enhance


class FacePipeline:
    def __init__(self, detector_path: str, embedder_path: str):
        self.detector = FaceDetector(detector_path)
        self.embedder = FaceEmbedder(embedder_path)
        self.ready = True

    # ---------- 基础能力 ----------

    def detect(self, image: str, threshold: Optional[float] = None) -> dict:
        started = time.perf_counter()
        img = enhance(decode_image(image))
        faces = self.detector.detect(img, threshold)
        public = [{k: v for k, v in face.items() if not k.startswith("_")} for face in faces]
        return {
            "faces": public,
            "count": len(public),
            "width": int(img.shape[1]),
            "height": int(img.shape[0]),
            "latencyMs": int((time.perf_counter() - started) * 1000),
        }

    def analyze(self, image: str, threshold: Optional[float] = None) -> dict:
        """检测 + 对齐 + 提取特征；要求画面中有且仅有一张人脸。"""
        started = time.perf_counter()
        img = enhance(decode_image(image))
        faces = self.detector.detect(img, threshold)
        if not faces:
            raise FaceError(NO_FACE, "no_face")
        if len(faces) > 1:
            raise FaceError(MULTI_FACE, "multi_face")
        face = faces[0]
        aligned = align(img, face["_landmarks"])
        feature = self.embedder.embed(aligned)
        return {
            "feature": feature,
            "quality": round(face["score"], 4),
            "bbox": face["bbox"],
            "landmarks": face["_landmarks"],
            "latencyMs": int((time.perf_counter() - started) * 1000),
        }

    def embed(self, image: str, threshold: Optional[float] = None) -> dict:
        item = self.analyze(image, threshold)
        return {
            "feature": [round(float(v), 6) for v in item["feature"]],
            "quality": item["quality"],
            "bbox": item["bbox"],
            "dim": int(item["feature"].size),
            "provider": "w600k_mbf",
            "latencyMs": item["latencyMs"],
        }

    # ---------- 注册 ----------

    def enroll(self, images: List[str], min_quality: Optional[float] = None) -> dict:
        started = time.perf_counter()
        gate = config.ENROLL_MIN_QUALITY if min_quality is None else float(min_quality)
        items = []
        rejected = []
        for index, raw in enumerate(images):
            try:
                items.append(self.analyze(raw))
            except FaceError as error:
                rejected.append({"index": index, "reason": error.message})

        if not items:
            raise FaceError(NO_FACE, "no_face")
        if len(items) == 1 and items[0]["quality"] < gate:
            raise FaceError(LOW_QUALITY, "low_quality")

        usable = [item for item in items if item["quality"] >= gate]
        if not usable:
            raise FaceError(LOW_QUALITY, "low_quality")
        if len(usable) > config.ENROLL_FRAMES:
            usable = usable[: config.ENROLL_FRAMES]

        features = [item["feature"] for item in usable]
        scores = pair_scores(features)
        merged, templ_count, best_score = fuse_two(features, scores)
        return {
            "feature": [round(float(v), 6) for v in merged],
            "quality": round(float(max(item["quality"] for item in usable)) * 100, 2),
            "templCount": templ_count,
            "pairScores": [round(float(v), 4) for v in scores],
            "bestPairScore": round(best_score, 4),
            "used": len(usable),
            "rejected": rejected,
            "provider": "w600k_mbf",
            "latencyMs": int((time.perf_counter() - started) * 1000),
        }

    # ---------- 比对 ----------

    def verify(self, request) -> dict:
        started = time.perf_counter()
        threshold = request.threshold if request.threshold is not None else config.RECOGNITION_THRESHOLD
        if request.reference_feature:
            reference = np.asarray(request.reference_feature, dtype=np.float32).reshape(-1)
            if reference.size != config.FEATURE_DIM:
                raise FaceError(BAD_REQUEST, "bad_request")
        elif request.reference_image:
            reference = self.analyze(request.reference_image)["feature"]
        else:
            raise FaceError(BAD_REQUEST, "bad_request")

        probe = self.analyze(request.probe_image)

        live = None
        if request.need_liveness and request.frames:
            checks = []
            for raw in request.frames:
                try:
                    checks.append(self.analyze(raw))
                except FaceError as error:
                    raise FaceError(LIVENESS_FAILED, "liveness_failed") from error
            live = liveness.check(checks)

        score = cosine(probe["feature"], reference)
        passed = score >= float(threshold)
        reason: Optional[str] = None
        if live is not None and not live["passed"]:
            passed = False
            reason = "liveness_failed"
        elif not passed:
            reason = "mismatch"

        return {
            "passed": bool(passed),
            "score": round(score, 4),
            "threshold": round(float(threshold), 3),
            "liveness": "passed" if (live is None or live["passed"]) else "failed",
            "livenessDetail": live,
            "quality": probe["quality"],
            "reason": reason,
            "latencyMs": int((time.perf_counter() - started) * 1000),
        }