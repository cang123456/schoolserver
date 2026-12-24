r"""自检脚本：不依赖 pytest/httpx。

用法：
    .venv\Scripts\python.exe tests\test_api.py [图片路径...]

检查项：
1. 模型可加载、/healthz 状态；
2. 无脸图返回 no_face、非法图返回 bad_image；
3. 给定图片时：embed 维度 512、自身比对分数 ≈1.0、双模板 enroll 可返回特征。
"""

import base64
import json
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app import config  # noqa: E402
from app.errors import FaceError  # noqa: E402
from app.services.pipeline import FacePipeline  # noqa: E402


def to_base64(path: Path) -> str:
    return base64.b64encode(path.read_bytes()).decode("ascii")


def blank_image_base64() -> str:
    import cv2
    import numpy as np

    img = np.full((240, 320, 3), 255, dtype=np.uint8)
    ok, buffer = cv2.imencode(".jpg", img)
    assert ok
    return base64.b64encode(buffer.tobytes()).decode("ascii")


def check_healthz(port: int = 8000) -> None:
    try:
        with urllib.request.urlopen(f"http://127.0.0.1:{port}/healthz", timeout=2) as response:
            payload = json.loads(response.read().decode("utf-8"))
        print(f"[healthz] {payload.get('status')} models={payload.get('models')}")
    except (urllib.error.URLError, TimeoutError):
        print("[healthz] 服务未启动（跳过）")


def main() -> int:
    failures = 0
    check_healthz()

    pipeline = FacePipeline(str(config.DETECTOR_MODEL), str(config.EMBEDDER_MODEL))
    print("[load] 模型加载成功")

    try:
        pipeline.analyze(blank_image_base64())
        print("[no_face] 失败：空白图不应检出人脸")
        failures += 1
    except FaceError as error:
        print(f"[no_face] 期望错误：{error.message}")

    try:
        pipeline.analyze("not-a-base64")
        print("[bad_image] 失败：非法图未报错")
        failures += 1
    except FaceError as error:
        print(f"[bad_image] 期望错误：{error.message}")

    for arg in sys.argv[1:]:
        path = Path(arg)
        raw = to_base64(path)
        item = pipeline.embed(raw)
        print(f"[embed] {path.name} dim={item['dim']} quality={item['quality']} {item['latencyMs']}ms")
        if item["dim"] != config.FEATURE_DIM:
            failures += 1

        request = type(
            "VerifyRequest",
            (),
            {
                "probe_image": raw,
                "reference_feature": item["feature"],
                "reference_image": None,
                "threshold": 0.5,
                "frames": None,
                "need_liveness": False,
            },
        )()
        result = pipeline.verify(request)
        print(f"[verify-self] score={result['score']} passed={result['passed']}")
        if result["score"] < 0.99:
            print("  警告：自身比对分数偏低，检查对齐或归一化")

        enrolled = pipeline.enroll([raw, raw, raw])
        print(f"[enroll] templCount={enrolled['templCount']} quality={enrolled['quality']} dim={len(enrolled['feature'])}")
        if len(enrolled["feature"]) != config.FEATURE_DIM:
            failures += 1

    print("通过" if failures == 0 else f"存在 {failures} 项失败")
    return 0 if failures == 0 else 1


if __name__ == "__main__":
    sys.exit(main())