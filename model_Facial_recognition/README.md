# model_Facial_recognition

校园考勤系统的**人脸识别微服务**：只做「检测 / 特征提取 / 1:1 比对」，不连数据库、不存原图。

- 技术栈：Python 3.12 + FastAPI + OpenCV（YuNet）+ ONNX Runtime（w600k_mbf，512 维）
- 调用方：`server/`（Spring Boot）通过 HTTP 调用，带 `X-Face-Token` 共享密钥
- 设计文档：[`../设计文档/技术选型和具体实现/人脸识别打卡方案.md`](../设计文档/技术选型和具体实现/人脸识别打卡方案.md)

## 1. 快速开始

```powershell
# 1) 建虚拟环境并装依赖（只需一次联网）
C:\Program Files\Python312\python.exe -m venv --system-site-packages .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt

# 2) 下载模型（约 13MB，失败时可手动放到 models/）
.\.venv\Scripts\python.exe scripts\download_models.py

# 3) 启动（默认 127.0.0.1:8000）
.\run.ps1

# 带 Token 启动（需与 Java 侧 campus.face.token 一致）
.\run.ps1 -Token your-token
```

启动后可访问 `http://127.0.0.1:8000/docs` 查看交互式接口文档。

## 2. 模型

| 文件名 | 用途 | 体积 | 来源 |
|--------|------|------|------|
| `models/face_detection_yunet_2023mar.onnx` | 人脸检测（320×320） | ~337KB | OpenCV Zoo |
| `models/w600k_mbf.onnx` | 特征提取（112×112 → 512 维） | ~13MB | InsightFace buffalo_s |

> **许可**：InsightFace 预训练权重仅限学术/课程演示，商用需自行取得授权或替换可商用权重（接口不变）。

## 3. 接口

统一响应 `{"code":0,"message":"ok","data":{...}}`，业务失败 `code != 0`（HTTP 仍为 200），`message` 为英文短码，由 Java 翻译成中文。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/healthz` | 模型是否加载、阈值、版本 |
| POST | `/v1/detect` | 只检测，返回人脸框/置信度/5 关键点 |
| POST | `/v1/embed` | 单图 → 512 维特征（L2 归一化） |
| POST | `/v1/enroll` | 连拍 3 张 → 双模板特征（取相似度最高两张求均值） |
| POST | `/v1/verify` | 1:1 比对 + L1 帧间活体 |

错误短码：`bad_image` / `no_face` / `multi_face` / `low_quality` / `liveness_failed` / `bad_request` / `model_not_loaded`。

请求体示例（`/v1/verify`）：

```json
{
  "probe_image": "data:image/jpeg;base64,/9j/4AAQ...",
  "reference_feature": [0.013, -0.024, "... 共 512 维"],
  "threshold": 0.5,
  "frames": ["base64-1", "base64-2", "base64-3"],
  "need_liveness": true
}
```

## 4. 关键参数（环境变量）

| 变量 | 默认 | 说明 |
|------|------|------|
| `FACE_TOKEN` | 空 | 共享密钥；为空时不校验（仅本地调试） |
| `FACE_MODEL_DIR` | `models/` | 模型目录 |
| `FACE_DET_THRESHOLD` | 0.6 | 检测置信度，低于 0.5 会把海报当人脸 |
| `FACE_RECOGNITION_THRESHOLD` | 0.5 | 同人通常 0.6–0.75，异人 0.2–0.4 |
| `FACE_ENROLL_MIN_QUALITY` | 0.8 | 注册底照检测置信度门槛 |
| `FACE_LIVENESS_MIN_SHIFT` | 0.5 | 三帧关键点平均位移下限（像素） |
| `FACE_LIVENESS_PAIR_MIN` | 0.6 | 三帧两两相似度下限 |
| `FACE_MAX_SIDE` | 640 | 长边缩放上限，打卡不需要 1080P |
| `FACE_ORT_THREADS` | 2 | ONNX 推理线程数 |

## 5. 工具脚本

```powershell
# 自检：模型加载、无脸/坏图错误路径、特征维度、自身比对、双模板
.\.venv\Scripts\python.exe tests\test_api.py [图片路径...]

# 阈值标定：同人/异人目录 → TPR/FPR 报表
.\.venv\Scripts\python.exe scripts\calibrate.py --same data\same --diff data\diff

# 单帧延迟
.\.venv\Scripts\python.exe scripts\bench.py data\lena.jpg 20
```

## 6. 活体说明

默认 L1：前端连传 3 帧（间隔 200–300ms），服务端校验三帧均检出人脸、关键点存在微小位移（静态照片位移≈0 → 判 `liveness_failed`）、三帧特征两两相似度 ≥0.6。

**能挡静态照片，挡不住精心准备的视频回放**；门禁级场景需 L2（眨眼挑战）或硬件活体。

## 7. 目录结构

```text
app/
├─ main.py            # FastAPI 入口、lifespan 加载模型、/healthz
├─ config.py          # 环境变量与默认参数
├─ schemas.py         # 请求体模型
├─ errors.py          # 业务异常与短码
├─ deps.py            # Token 校验、流水线获取、统一响应
├─ api/               # detect / embed / enroll / verify 四个路由
└─ services/
   ├─ preprocess.py   # 解码、缩放、逆光增强（CLAHE）
   ├─ detector.py     # YuNet 检测
   ├─ aligner.py      # 5 点相似变换对齐 112×112
   ├─ embedder.py     # ONNX 前向 + L2 归一化
   ├─ matcher.py      # 余弦相似度、双模板融合
   ├─ liveness.py     # L1 帧间活体
   └─ pipeline.py     # 串联以上步骤
scripts/              # download_models / calibrate / bench
tests/test_api.py     # 零额外依赖自检脚本
```

## 8. Docker（可选）

```bash
docker build -t campus-face .
docker run -p 8000:8000 -e FACE_TOKEN=your-token campus-face
```

镜像需带上 `models/` 目录（构建前先下载模型）。