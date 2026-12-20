#!/usr/bin/env sh
set -eu
test ! -e .env || { echo "Existing .env retained"; exit 1; }
umask 077
for key in DB_PASSWORD JWT_SECRET DEMO_PASSWORD GRAFANA_PASSWORD BROKER_PASSWORD; do
  printf '%s=%s\n' "$key" "$(openssl rand -hex 24)" >> .env
done
