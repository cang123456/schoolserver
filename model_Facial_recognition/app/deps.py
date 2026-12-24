"""API 依赖：Token 校验、流水线获取、统一响应包装。"""

from fastapi import Header, HTTPException, Request

from . import config
from .errors import NOT_READY, FaceError
from .services.pipeline import FacePipeline


def require_token(x_face_token: str | None = Header(default=None, alias="X-Face-Token")) -> None:
    """与 Java 侧共享 Token；FACE_TOKEN 为空时不校验（仅本地调试）。"""
    if config.FACE_TOKEN and x_face_token != config.FACE_TOKEN:
        raise HTTPException(status_code=401, detail="unauthorized")


def get_pipeline(request: Request) -> FacePipeline:
    pipeline = getattr(request.app.state, "pipeline", None)
    if pipeline is None or not pipeline.ready:
        raise FaceError(NOT_READY, "model_not_loaded")
    return pipeline


def ok(data) -> dict:
    return {"code": 0, "message": "ok", "data": data}