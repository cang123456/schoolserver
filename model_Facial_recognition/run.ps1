# 启动人脸识别服务（Windows PowerShell）
# 用法：
#   .\run.ps1                 # 默认 127.0.0.1:8000
#   .\run.ps1 -Port 8001      # 指定端口
#   .\run.ps1 -Token abc123   # 启用 X-Face-Token 校验（需与 Java 侧一致）

param(
    [string]$HostAddr = "127.0.0.1",
    [int]$Port = 8000,
    [string]$Token = "",
    [int]$Workers = 1
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Definition
$python = Join-Path $root ".venv\Scripts\python.exe"

if (-not (Test-Path $python)) {
    Write-Host "未找到虚拟环境，正在创建..."
    & "C:\Program Files\Python312\python.exe" -m venv --system-site-packages (Join-Path $root ".venv")
    & $python -m pip install --disable-pip-version-check -r (Join-Path $root "requirements.txt")
}

if (-not (Test-Path (Join-Path $root "models\w600k_mbf.onnx"))) {
    Write-Host "未找到模型，正在下载..."
    & $python (Join-Path $root "scripts\download_models.py")
}

$env:FACE_TOKEN = $Token
Push-Location $root
try {
    & $python -m uvicorn app.main:app --host $HostAddr --port $Port --workers $Workers
} finally {
    Pop-Location
}