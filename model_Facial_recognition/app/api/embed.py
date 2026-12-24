"""POST /v1/embed：单图 → 512 维特征。"""

from fastapi import APIRouter, Depends, Request

from ..deps import get_pipeline, ok, require_token
from ..schemas import ImageRequest

router = APIRouter(dependencies=[Depends(require_token)])


@router.post("/v1/embed")
def embed(body: ImageRequest, request: Request):
    return ok(get_pipeline(request).embed(body.image, body.det_threshold))