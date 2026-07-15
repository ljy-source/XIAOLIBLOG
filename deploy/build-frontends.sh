#!/usr/bin/env bash
# 构建前端并生成 Nginx 配置（用真实域名替换占位符）
# 用法：DOMAIN=blog.example.com ADMIN_DOMAIN=admin.example.com bash deploy/build-frontends.sh
#
# 说明：
#   - .env.production 被 .gitignore 忽略，fresh clone 时不存在；
#     本脚本会用 DOMAIN/ADMIN_DOMAIN 直接生成 .env.production，无需手动准备。
#   - 若已存在 .env.production（本地已手写），先备份再用脚本生成的覆盖，构建完恢复。
set -euo pipefail

DOMAIN=${DOMAIN:-blog.example.com}
ADMIN_DOMAIN=${ADMIN_DOMAIN:-admin.example.com}
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

# 生成 blog-web 的 .env.production
gen_web_env() {
  cat > "$ROOT/blog-web/.env.production" <<EOF
# 自动生成（build-frontends.sh），勿手动编辑，修改会被覆盖
# 后台管理端地址（未登录跳转用）
VITE_ADMIN_URL=https://${ADMIN_DOMAIN}
# 后端 API 基址：同域用 /api（Nginx 已反代）；独立域名改为 https://api.example.com/api
VITE_API_BASE=/api
EOF
}

# 生成 blog-admin 的 .env.production
gen_admin_env() {
  cat > "$ROOT/blog-admin/.env.production" <<EOF
# 自动生成（build-frontends.sh），勿手动编辑，修改会被覆盖
# 博客前台地址（未登录时跳回前台登录页）
VITE_WEB_URL=https://${DOMAIN}/login
# 后端 API 基址：同域用 /api（Nginx 已反代）；独立域名改为 https://api.example.com/api
VITE_API_BASE=/api
EOF
}

echo "==> 构建 blog-web（${DOMAIN}）"
cd "$ROOT/blog-web"
[ -f .env.production ] && cp -f .env.production .env.production.bak || true
gen_web_env
npm install
npm run build
[ -f .env.production.bak ] && mv -f .env.production.bak .env.production || rm -f .env.production

echo "==> 构建 blog-admin（${ADMIN_DOMAIN}）"
cd "$ROOT/blog-admin"
[ -f .env.production ] && cp -f .env.production .env.production.bak || true
gen_admin_env
npm install
npm run build
[ -f .env.production.bak ] && mv -f .env.production.bak .env.production || rm -f .env.production

echo "==> 生成 Nginx 站点配置"
mkdir -p "$ROOT/deploy/nginx/conf.d"
sed -e "s#blog.example.com#$DOMAIN#g" \
    -e "s#admin.example.com#$ADMIN_DOMAIN#g" \
    "$ROOT/deploy/nginx/conf.d/blog.conf.template" > "$ROOT/deploy/nginx/conf.d/blog.conf"

echo "完成。dist 产物在 blog-web/dist、blog-admin/dist；Nginx 配置在 deploy/nginx/conf.d/blog.conf"
