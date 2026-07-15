#!/usr/bin/env bash
# 构建前端并生成 Nginx 配置（用真实域名替换占位符）
# 用法：DOMAIN=blog.example.com ADMIN_DOMAIN=admin.example.com bash deploy/build-frontends.sh
set -euo pipefail

DOMAIN=${DOMAIN:-blog.example.com}
ADMIN_DOMAIN=${ADMIN_DOMAIN:-admin.example.com}
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "==> 构建 blog-web"
cd "$ROOT/blog-web"
cp -f .env.production .env.production.bak 2>/dev/null || true
# 用真实域名覆盖 .env.production 中的占位符
sed -i "s#https://blog.example.com#https://$DOMAIN#g; s#https://admin.example.com#https://$ADMIN_DOMAIN#g" .env.production
npm install
npm run build
mv -f .env.production.bak .env.production 2>/dev/null || true

echo "==> 构建 blog-admin"
cd "$ROOT/blog-admin"
cp -f .env.production .env.production.bak 2>/dev/null || true
sed -i "s#https://blog.example.com#https://$DOMAIN#g; s#https://admin.example.com#https://$ADMIN_DOMAIN#g" .env.production
npm install
npm run build
mv -f .env.production.bak .env.production 2>/dev/null || true

echo "==> 生成 Nginx 站点配置"
mkdir -p "$ROOT/deploy/nginx/conf.d"
sed -e "s#blog.example.com#$DOMAIN#g" \
    -e "s#admin.example.com#$ADMIN_DOMAIN#g" \
    "$ROOT/deploy/nginx/conf.d/blog.conf.template" > "$ROOT/deploy/nginx/conf.d/blog.conf"

echo "完成。dist 产物在 blog-web/dist、blog-admin/dist；Nginx 配置在 deploy/nginx/conf.d/blog.conf"
