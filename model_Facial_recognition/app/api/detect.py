"""POST /v1/detect：只检测，用于采集页实时提示。"""

from fastapi import APIRouter, Depends, Request

from ..deps import get_pipeline, ok, require_token
from ..schemas import ImageRequest

router = APIRouter(dependencies=[Depends(require_token)])


@router.post("/v1/detect")
def detect(body: ImageRequest, request: Request):
    return ok(get_pipeline(request).detect(body.image, body.det_threshold))