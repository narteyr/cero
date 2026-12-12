#!/usr/bin/env bash
set -euo pipefail

if [ $# -lt 3 ] || [ $# -gt 4 ]; then
  echo "usage: $0 <email> <password> <username> [avatar]"
  exit 1
fi

cd "$(dirname "$0")/.."

url=$(grep '^SUPABASE_URL=' local.properties | cut -d= -f2-)
key=$(grep '^SUPABASE_PUBLISHABLE_KEY=' local.properties | cut -d= -f2-)
app_user_id=$(uuidgen | tr '[:upper:]' '[:lower:]')

avatar="${4:-}"

body=$(python3 -c 'import json, sys; data = {"app_user_id": sys.argv[3], "user_name": sys.argv[4]}; data.update({"avatar": sys.argv[5]} if sys.argv[5] else {}); print(json.dumps({"email": sys.argv[1], "password": sys.argv[2], "data": data}))' "$1" "$2" "$app_user_id" "$3" "$avatar")

response=$(curl -sS -X POST "$url/auth/v1/signup" \
  -H "apikey: $key" \
  -H "Content-Type: application/json" \
  -d "$body" \
  -w '\n%{http_code}')

status=$(printf '%s' "$response" | tail -n1)
json=$(printf '%s' "$response" | sed '$d')

if [ "$status" = "200" ]; then
  echo "Created $3 ($1), app user id $app_user_id"
else
  echo "Failed with HTTP $status:"
  printf '%s' "$json" | python3 -c 'import json, sys; d = json.load(sys.stdin); print(d.get("msg") or d.get("error_description") or d.get("message") or d)'
  exit 1
fi
