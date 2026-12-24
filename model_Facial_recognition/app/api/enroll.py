"""POST /v1/enroll：连拍 3 张 → 双模板特征。"""

from fastapi import APIRouter, Depends, Request

from ..deps import get_pipeline, ok, require_token
from ..schemas import EnrollRequest

router = APIRouter(dependencies=[Depends(require_token)])


@router.post("/v1/enroll")
def enroll(body: EnrollRequest, request: Request):
    return ok(get_pipeline(request).enroll(body.images, body.min_quality))