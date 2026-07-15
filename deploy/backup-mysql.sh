#!/usr/bin/env bash
# MySQL 定时备份脚本（建议 crontab 每天 03:00 执行）
# 0 3 * * * /opt/blog/deploy/backup-mysql.sh >> /data/blog/backups/backup.log 2>&1
set -euo pipefail

BACKUP_DIR=${BACKUP_DIR:-/data/blog/backups}
DB=${MYSQL_DB:-blog_system}
HOST=${MYSQL_HOST:-127.0.0.1}
PORT=${MYSQL_PORT:-3306}
USER=${MYSQL_USER:-root}
PASS=${MYSQL_PASSWORD:-}
RETENTION_DAYS=${RETENTION_DAYS:-14}

DATE=$(date +%Y%m%d_%H%M%S)
mkdir -p "$BACKUP_DIR"

echo "[$(date)] 开始备份 $DB"
mysqldump -h"$HOST" -P"$PORT" -u"$USER" -p"$PASS" \
  --single-transaction --routines --triggers --default-character-set=utf8mb4 \
  "$DB" | gzip > "$BACKUP_DIR/${DB}_${DATE}.sql.gz"

# 清理旧备份
find "$BACKUP_DIR" -name "${DB}_*.sql.gz" -mtime +"$RETENTION_DAYS" -delete
echo "[$(date)] 备份完成：$BACKUP_DIR/${DB}_${DATE}.sql.gz"
