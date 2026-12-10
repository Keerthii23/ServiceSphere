#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! -f "$1" ]]; then
  echo "Usage: bash scripts/restore-database.sh <backup.sql|backup.sql.gz>" >&2
  exit 2
fi

if ! docker compose ps --status running --services | grep -qx db; then
  echo "The ServiceSphere database container is not running." >&2
  exit 1
fi

echo "WARNING: this imports data into the configured ServiceSphere database."
echo "Create a fresh backup before proceeding."
read -r -p "Type RESTORE to continue: " confirmation
if [[ "$confirmation" != "RESTORE" ]]; then
  echo "Restore cancelled."
  exit 1
fi

case "$1" in
  *.gz) gzip -dc -- "$1" ;;
  *) cat -- "$1" ;;
esac | docker compose exec -T db sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'

echo "Database restore completed from: $1"
