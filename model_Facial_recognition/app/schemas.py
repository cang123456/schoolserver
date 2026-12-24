"""请求体模型。"""

from typing import List, Optional

from pydantic import BaseModel, Field


class ImageRequest(BaseModel):
    """单图请求（detect / embed 共用）。"""

    image: str = Field(..., description="base64 或 data:image/jpeg;base64,...")
    det_threshold: Optional[float] = Field(None, ge=0.1, le=0.99)


class EnrollRequest(BaseModel):
    """注册：连拍 3 张。"""

    images: List[str] = Field(..., min_length=1, max_length=3)
    min_quality: Optional[float] = Field(None, ge=0.1, le=1.0)


class VerifyRequest(BaseModel):
    """1:1 比对：现场图 + 库内特征（或参考图）。"""

    probe_image: str
    reference_feature: Optional[List[float]] = None
    reference_image: Optional[str] = None
    threshold: Optional[float] = Field(None, ge=0.2, le=0.99)
    frames: Optional[List[str]] = Field(default=None, max_length=5)
    need_liveness: bool = True