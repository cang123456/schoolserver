"""下载模型：YuNet（检测，约 337KB）与 w600k_mbf（特征，约 13MB）。

用法：
    python scripts/download_models.py

网络说明：GitHub 直连在部分环境不可达，脚本按「直连 → 镜像」顺序尝试；
全部失败时手动下载放到 models/ 下：
    face_detection_yunet_2023mar.onnx
    w600k_mbf.onnx
"""

import io
import sys
import urllib.request
import zipfile
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_DIR = BASE_DIR / "models"

YUNET_NAME = "face_detection_yunet_2023mar.onnx"
EMBEDDER_NAME = "w600k_mbf.onnx"

# 依次尝试，任一成功即停止
YUNET_URLS = [
    "https://github.com/opencv/opencv_zoo/raw/main/models/face_detection_yunet/face_detection_yunet_2023mar.onnx",
    "https://ghfast.top/https://github.com/opencv/opencv_zoo/raw/main/models/face_detection_yunet/face_detection_yunet_2023mar.onnx",
    "https://media.githubusercontent.com/media/opencv/opencv_zoo/main/models/face_detection_yunet/face_detection_yunet_2023mar.onnx",
]

# buffalo_s 的 recognition/model.onnx 即 w600k_mbf（512 维），体积约 13MB
EMBEDDER_URLS = [
    "https://hf-mirror.com/immich-app/buffalo_s/resolve/main/recognition/model.onnx",
    "https://huggingface.co/immich-app/buffalo_s/resolve/main/recognition/model.onnx",
    "https://ghfast.top/https://github.com/deepinsight/insightface/releases/download/v0.7/buffalo_s.zip",
]


def _download(url: str, timeout: int = 180) -> bytes:
    print(f"  尝试 {url}")
    request = urllib.request.Request(url, headers={"User-Agent": "campus-face/1.0"})
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return response.read()


def _fetch(urls: list, min_size: int) -> bytes:
    last_error = None
    for url in urls:
        try:
            payload = _download(url)
            if len(payload) < min_size:
                last_error = f"体积异常：{len(payload)} 字节"
                continue
            return payload
        except Exception as error:  # noqa: BLE001 逐个镜像容错
            last_error = error
    raise RuntimeError(last_error)


def fetch_yunet() -> Path:
    target = MODEL_DIR / YUNET_NAME
    if target.exists() and target.stat().st_size > 100_000:
        print(f"已存在，跳过：{target.name}")
        return target
    print("下载 YuNet 检测模型")
    target.write_bytes(_fetch(YUNET_URLS, 100_000))
    print(f"完成：{target.name}（{target.stat().st_size // 1024} KB）")
    return target


def fetch_embedder() -> Path:
    target = MODEL_DIR / EMBEDDER_NAME
    if target.exists() and target.stat().st_size > 1_000_000:
        print(f"已存在，跳过：{target.name}")
        return target
    print("下载 w600k_mbf 特征模型")
    payload = _fetch(EMBEDDER_URLS, 1_000_000)
    if payload[:2] == b"PK":  # zip 包需要解出 onnx
        with zipfile.ZipFile(io.BytesIO(payload)) as archive:
            member = next((name for name in archive.namelist() if name.endswith(EMBEDDER_NAME)), None)
            if member is None:
                raise RuntimeError("压缩包中未找到 w600k_mbf.onnx")
            payload = archive.read(member)
    target.write_bytes(payload)
    print(f"完成：{target.name}（{target.stat().st_size / 1024 / 1024:.1f} MB）")
    return target


def main() -> int:
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    try:
        fetch_yunet()
        fetch_embedder()
    except Exception as error:  # noqa: BLE001 统一给出人工兜底提示
        print(f"下载失败：{error}")
        print("请手动下载模型到 models/ 目录（文件名见 README）。")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())