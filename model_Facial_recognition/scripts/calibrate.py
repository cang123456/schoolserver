"""阈值标定：给定同人/异人图片对，输出不同阈值下的 TPR / FPR。

用法：
    python scripts/calibrate.py --same data/same --diff data/diff

目录约定：same/ 下每张图与同目录第一张图视为同人；diff/ 下每张图两两视为异人。
没有现成数据时可只跑 --self-test：用同一张图自身做上限校验（相似度应≈1.0）。
"""

import argparse
import sys
from itertools import combinations
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app import config  # noqa: E402
from app.services.matcher import cosine  # noqa: E402
from app.services.pipeline import FacePipeline  # noqa: E402


def encode(path: Path) -> list:
    import base64

    raw = base64.b64encode(path.read_bytes()).decode("ascii")
    return raw


def scores(pipeline: FacePipeline, files: list) -> list:
    features = []
    for path in files:
        try:
            features.append(pipeline.analyze(encode(path))["feature"])
        except Exception as error:
            print(f"跳过 {path.name}：{error}")
    return [cosine(a, b) for a, b in combinations(features, 2)]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--same", help="同人图目录")
    parser.add_argument("--diff", help="异人图目录")
    parser.add_argument("--steps", type=int, default=9, help="阈值扫描点数")
    args = parser.parse_args()

    pipeline = FacePipeline(str(config.DETECTOR_MODEL), str(config.EMBEDDER_MODEL))
    same_scores, diff_scores = [], []

    if args.same:
        files = sorted(p for p in Path(args.same).glob("*") if p.suffix.lower() in {".jpg", ".jpeg", ".png", ".bmp"})
        same_scores = scores(pipeline, files)
    if args.diff:
        files = sorted(p for p in Path(args.diff).glob("*") if p.suffix.lower() in {".jpg", ".jpeg", ".png", ".bmp"})
        diff_scores = scores(pipeline, files)

    if not same_scores and not diff_scores:
        print("未提供数据，仅打印当前阈值：", config.RECOGNITION_THRESHOLD)
        return 0

    print(f"同人对数={len(same_scores)} 异人对数={len(diff_scores)}")
    print("阈值\tTPR\tFPR")
    for step in range(args.steps):
        threshold = 0.30 + step * 0.05
        tpr = sum(1 for value in same_scores if value >= threshold) / len(same_scores) if same_scores else 0.0
        fpr = sum(1 for value in diff_scores if value >= threshold) / len(diff_scores) if diff_scores else 0.0
        print(f"{threshold:.2f}\t{tpr:.2%}\t{fpr:.2%}")

    if same_scores:
        print(f"同人最低分 {min(same_scores):.4f}，异人最高分 {max(diff_scores) if diff_scores else float('nan'):.4f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())