#!/bin/bash
# 本地构建并运行Docker容器

set -e

echo "=== 构建 Docker 镜像 ==="
docker build -t ofd2pdf .

echo "=== 运行容器 ==="
docker run -d \
  --name ofd2pdf \
  -p 8080:8080 \
  --memory=768m \
  --restart unless-stopped \
  ofd2pdf

echo "=== 等待服务启动 ==="
sleep 10

echo "=== 健康检查 ==="
if curl -f http://localhost:8080/api/health 2>/dev/null; then
    echo ""
    echo "服务启动成功！访问 http://localhost:8080"
else
    echo "服务可能还在启动中，请稍后访问 http://localhost:8080"
    echo "查看日志: docker logs ofd2pdf"
fi
