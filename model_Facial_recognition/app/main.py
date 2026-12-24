"""人脸识别服务入口：加载模型、健康检查、统一异常响应。"""

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from . import config
from .api import detect, embed, enroll, verify
from .errors import FaceError
from .services.pipeline import FacePipeline

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s - %(message)s")
logger = logging.getLogger("face")


@asynccontextmanager
async def lifespan(app: FastAPI):
    app.state.pipeline = None
    try:
        app.state.pipeline = FacePipeline(str(config.DETECTOR_MODEL), str(config.EMBEDDER_MODEL))
        logger.info("模型加载完成：detector=%s embedder=%s", config.DETECTOR_MODEL.name, config.EMBEDDER_MODEL.name)
    except Exception as error:  # 模型缺失时不阻断启动，/healthz 报 degraded，便于先装依赖再放模型
        logger.error("模型加载失败：%s（请先执行 scripts/download_models.py）", error)
    if not config.FACE_TOKEN:
        logger.warning("FACE_TOKEN 为空，接口未启用 Token 校验（仅限本地调试）")
    yield
    pipeline = app.state.pipeline
    if pipeline is not None:
        pipeline.detector.release()


app = FastAPI(title="campus-face-service", version=config.VERSION, lifespan=lifespan)
app.include_router(detect.router)
app.include_router(embed.router)
app.include_router(enroll.router)
app.include_router(verify.router)


@app.exception_handler(FaceError)
async def handle_face_error(_: Request, error: FaceError):
    # 业务错误统一 HTTP 200 + code!=0，Java 侧按 code 翻译成中文提示
    return JSONResponse(status_code=200, content={"code": error.code, "message": error.message, "data": None})


@app.get("/healthz")
def healthz(request: Request):
    pipeline = getattr(request.app.state, "pipeline", None)
    loaded = pipeline is not None and pipeline.ready
    return {
        "status": "ok" if loaded else "degraded",
        "version": config.VERSION,
        "models": {"detector": loaded, "embedder": loaded},
        "device": "cpu",
        "provider": "w600k_mbf",
        "threshold": config.RECOGNITION_THRESHOLD,
        "liveness": "L1",
    }