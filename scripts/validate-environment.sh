#!/usr/bin/env bash
set -euo pipefail

required=(DB_URL DB_USERNAME DB_PASSWORD SERVICESPHERE_JWT_SECRET)
missing=()
for name in "${required[@]}"; do
  if [[ -z "${!name:-}" ]]; then
    missing+=("$name")
  fi
done

if [[ -n "${SERVICESPHERE_JWT_SECRET:-}" && ${#SERVICESPHERE_JWT_SECRET} -lt 32 ]]; then
  printf 'FAIL SERVICESPHERE_JWT_SECRET must contain at least 32 characters.\n' >&2
  exit 1
fi

if [[ -n "${SERVICESPHERE_ADMIN_EMAIL:-}" && -z "${SERVICESPHERE_ADMIN_PASSWORD:-}" ]] ||
   [[ -z "${SERVICESPHERE_ADMIN_EMAIL:-}" && -n "${SERVICESPHERE_ADMIN_PASSWORD:-}" ]]; then
  printf 'FAIL Set both admin email and password, or leave both unset.\n' >&2
  exit 1
fi

if (("${#missing[@]}" > 0)); then
  printf 'Missing required environment variables: %s\n' "${missing[*]}" >&2
  exit 1
fi

printf 'Environment preflight passed. Secret values were not displayed.\n'
