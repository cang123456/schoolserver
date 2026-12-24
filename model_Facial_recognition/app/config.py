"""服务配置：全部走环境变量，默认值保证本地可跑。"""

import os
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_DIR = Path(os.getenv("FACE_MODEL_DIR", str(BASE_DIR / "models")))
DETECTOR_MODEL = MODEL_DIR / "face_detection_yunet_2023mar.onnx"
EMBEDDER_MODEL = MODEL_DIR / "w600k_mbf.onnx"

# 服务间共享 Token，与 Java 侧 campus.face.token 一致；为空时仅记录告警，便于本地调试
FACE_TOKEN = os.getenv("FACE_TOKEN", "").strip()

# 检测参数（YuNet 固定 320x320）
DET_SIZE = (320, 320)
DET_THRESHOLD = float(os.getenv("FACE_DET_THRESHOLD", "0.6"))
NMS_THRESHOLD = 0.3
TOP_K = 5000

# 特征参数
FEATURE_DIM = 512
INPUT_SIZE = (112, 112)
RECOGNITION_THRESHOLD = float(os.getenv("FACE_RECOGNITION_THRESHOLD", "0.5"))
# 个别人分数稳定偏低时才用单人阈值，默认不覆盖
THRESHOLD_MIN = 0.3

# 图像预处理
MAX_SIDE = int(os.getenv("FACE_MAX_SIDE", "640"))
MAX_BASE64_CHARS = 2_000_000

# 注册
ENROLL_FRAMES = 3
ENROLL_MIN_QUALITY = float(os.getenv("FACE_ENROLL_MIN_QUALITY", "0.8"))

# L1 帧间活体
LIVENESS_PAIR_MIN = float(os.getenv("FACE_LIVENESS_PAIR_MIN", "0.6"))
# 三帧关键点平均位移（像素）低于该值视为「静态照片」
LIVENESS_MIN_SHIFT = float(os.getenv("FACE_LIVENESS_MIN_SHIFT", "0.5"))

# 推理线程数
ORT_INTRA_THREADS = int(os.getenv("FACE_ORT_THREADS", "2"))

VERSION = "1.0.0"