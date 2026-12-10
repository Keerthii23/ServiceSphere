#!/usr/bin/env bash
set -euo pipefail

BACKEND_URL="${BACKEND_URL:-http://localhost:8080}"
FRONTEND_URL="${FRONTEND_URL:-http://localhost:5173}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-10}"

check_url() {
  local label="$1"
  local url="$2"
  local status
  status="$(curl --silent --show-error --output /dev/null --write-out '%{http_code}' --max-time "$TIMEOUT_SECONDS" "$url")"
  if [[ "$status" -lt 200 || "$status" -ge 400 ]]; then
    printf 'FAIL %-12s %s returned HTTP %s\n' "$label" "$url" "$status" >&2
    return 1
  fi
  printf 'PASS %-12s %s (HTTP %s)\n' "$label" "$url" "$status"
}

check_url "backend" "${BACKEND_URL%/}/api/health"
check_url "frontend" "$FRONTEND_URL"
printf 'Smoke test completed successfully.\n'
