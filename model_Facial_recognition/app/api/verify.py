"""POST /v1/verify：1:1 比对 + L1 帧间活体。"""

from fastapi import APIRouter, Depends, Request

from ..deps import get_pipeline, ok, require_token
from ..schemas import VerifyRequest

router = APIRouter(dependencies=[Depends(require_token)])


@router.post("/v1/verify")
def verify(body: VerifyRequest, request: Request):
    return ok(get_pipeline(request).verify(body))