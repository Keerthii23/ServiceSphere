#!/usr/bin/env bash
set -euo pipefail

backup_dir="${BACKUP_DIR:-./backups}"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$backup_dir"
backup_file="$backup_dir/servicesphere-$timestamp.sql.gz"

if ! docker compose ps --status running --services | grep -qx db; then
  echo "The ServiceSphere database container is not running." >&2
  exit 1
fi

docker compose exec -T db sh -c \
  'exec mysqldump --single-transaction --routines --triggers -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' \
  | gzip > "$backup_file"

if [[ ! -s "$backup_file" ]]; then
  rm -f "$backup_file"
  echo "Database backup is empty; no backup was retained." >&2
  exit 1
fi

echo "Database backup created: $backup_file"
