最简单的做法：**在云服务器上安装 Nginx，使用自签 IP 证书监听 HTTPS，再反向代理到你已有的 18080（frp 映射的 H5 端口）**。不用买域名，也不用改项目代码。

```text
朋友 https://117.72.112.211:18443
   └─► 云服务器 Nginx（443 类端口，自签证书终止 TLS）
         └─► 127.0.0.1:18080（frps 端口）──► 本地 5173（Vite，/api 照常代理到 8080）
```

因为页面和接口都在同一个 https 源下，`/api` 不需要改动，摄像头也能获得浏览器授权。

---

## 第 1 步：云服务器安装 Nginx（CentOS 8 先换源）

```bash
# 1. 切换阿里云 CentOS-vault 源（CentOS 8 默认源已失效）
mkdir -p /etc/yum.repos.d/backup
mv /etc/yum.repos.d/CentOS-*.repo /etc/yum.repos.d/backup/ 2>/dev/null
curl -o /etc/yum.repos.d/CentOS-Base.repo https://mirrors.aliyun.com/repo/Centos-vault-8.5.2111.repo
dnf clean all
dnf makecache

# 2. 安装 Nginx
dnf install -y nginx
nginx -v
```

## 第 2 步：生成自签证书（包含 IP SAN）

```bash
mkdir -p /etc/nginx/ssl && cd /etc/nginx/ssl
openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout campus.key -out campus.crt \
  -subj "/CN=117.72.112.211" \
  -addext "subjectAltName=IP:117.72.112.211"
ls -l /etc/nginx/ssl
```

## 第 3 步：写 Nginx 反向代理配置

```bash
cat > /etc/nginx/conf.d/campus.conf <<'EOF'
server {
    listen 18443 ssl;
    server_name 117.72.112.211;

    ssl_certificate     /etc/nginx/ssl/campus.crt;
    ssl_certificate_key /etc/nginx/ssl/campus.key;

    client_max_body_size 20m;

    location / {
        proxy_pass http://127.0.0.1:18080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}
EOF

nginx -t
systemctl enable --now nginx
systemctl restart nginx
```

## 第 4 步：放行 18443 端口

在云服务器上放行防火墙：

```bash
firewall-cmd --permanent --add-port=18443/tcp
firewall-cmd --reload
firewall-cmd --list-ports
```

同时去云厂商控制台的**安全组**添加入站 TCP `18443`（来源 0.0.0.0/0）。

## 第 5 步：验证

1. 确保 frpc 已启动（日志 `start proxy success`），本地 5173、5174、8080、8000 都在运行；
2. 用手机流量访问 `https://117.72.112.211:18443`；
3. 手机会提示「连接不是私密连接 / 证书不受信任」→ 点「高级」→「继续前往」；
4. 登录后进人脸打卡页，浏览器弹出摄像头授权 → 允许即可，这时人脸录入、人脸识别打卡都能用；
5. 管理端仍用 `http://117.72.112.211:18081`，不需要 HTTPS。

---

## 必须知道的几点

- **浏览器警告是自签证书的正常现象**：每个朋友第一次访问都要点一次「继续前往」；部分手机自带浏览器/微信内置浏览器可能直接拒绝，建议用 Chrome 或 Edge。
- **本地必须保持运行**：HTTPS 只是云服务器到浏览器这一段，后面仍然是 frp → 你本地 Vite，本机关机/休眠就断。
- **后台 API 不用改**：页面内 `/api` 请求会自动走同源 https → Nginx → frp → Vite 代理 → 本机 8080。
- **如果你以后有域名和备案**，可以把域名解析到服务器，用 Let's Encrypt 正规证书 + 443 端口，就不再有任何警告；目前只是给朋友体验，自签 + 18443 是最省事的做法。