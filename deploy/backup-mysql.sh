#!/usr/bin/env bash
# MySQL 定时备份脚本（建议 crontab 每天 03:00 执行）
# 0 3 * * * /opt/blog/deploy/backup-mysql.sh >> /data/blog/backups/backup.log 2>&1
#
# 账号解析（与 .env.example 变量名对齐）：
#   - 优先 MYSQL_USER / MYSQL_PASSWORD（与 application-prod.yml 一致）
#   - 回退 BLOG_DB_USER / BLOG_DB_PASSWORD（.env.example 的应用业务账号，对 blog_system.* 有全权限）
#   - 二者都未设且未导出 .env 时，需手动 MYSQL_USER=xxx MYSQL_PASSWORD=xxx 调用
set -euo pipefail

BACKUP_DIR=${BACKUP_DIR:-/data/blog/backups}
DB=${MYSQL_DB:-blog_system}
HOST=${MYSQL_HOST:-127.0.0.1}
PORT=${MYSQL_PORT:-3306}
USER=${MYSQL_USER:-${BLOG_DB_USER:-}}
PASS=${MYSQL_PASSWORD:-${BLOG_DB_PASSWORD:-}}
RETENTION_DAYS=${RETENTION_DAYS:-14}

if [ -z "$USER" ] || [ -z "$PASS" ]; then
  echo "[$(date)] 错误：未设置 MYSQL_USER/MYSQL_PASSWORD 或 BLOG_DB_USER/BLOG_DB_PASSWORD" >&2
  echo "           请先 source .env 或 export 上述变量后再执行本脚本" >&2
  exit 1
fi

DATE=$(date +%Y%m%d_%H%M%S)
mkdir -p "$BACKUP_DIR"

echo "[$(date)] 开始备份 $DB"
mysqldump -h"$HOST" -P"$PORT" -u"$USER" -p"$PASS" \
  --single-transaction --routines --triggers --default-character-set=utf8mb4 \
  "$DB" | gzip > "$BACKUP_DIR/${DB}_${DATE}.sql.gz"

# 清理旧备份
find "$BACKUP_DIR" -name "${DB}_*.sql.gz" -mtime +"$RETENTION_DAYS" -delete
echo "[$(date)] 备份完成：$BACKUP_DIR/${DB}_${DATE}.sql.gz"
