"""单帧延迟压测：对同一张图重复 embed，输出 P50 / P95。

用法：python scripts/bench.py [图片路径] [次数]
"""

import base64
import statistics
import sys
import time
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app import config  # noqa: E402
from app.services.pipeline import FacePipeline  # noqa: E402


def main() -> int:
    if len(sys.argv) < 2:
        print("用法：python scripts/bench.py <图片路径> [次数]")
        return 1
    path = Path(sys.argv[1])
    rounds = int(sys.argv[2]) if len(sys.argv) > 2 else 20
    raw = base64.b64encode(path.read_bytes()).decode("ascii")

    pipeline = FacePipeline(str(config.DETECTOR_MODEL), str(config.EMBEDDER_MODEL))
    pipeline.embed(raw)  # 预热

    samples = []
    for _ in range(rounds):
        started = time.perf_counter()
        pipeline.embed(raw)
        samples.append((time.perf_counter() - started) * 1000)

    samples.sort()
    p50 = statistics.median(samples)
    p95 = samples[int(len(samples) * 0.95) - 1]
    print(f"次数={len(samples)} P50={p50:.1f}ms P95={p95:.1f}ms 最慢={samples[-1]:.1f}ms")
    return 0


if __name__ == "__main__":
    sys.exit(main())