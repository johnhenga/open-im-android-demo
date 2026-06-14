#!/usr/bin/env bash
# Mock CSP token endpoint for chatsdk local testing.
# Provisions an OpenIM user and mints a user token by calling the server admin API directly.
# Outputs: {"userID":"...","token":"..."}  (the shape the real CSP endpoint will return)
#
# NOT FOR PRODUCTION: this holds the admin secret. In production the secret lives only on CSP,
# never on a device.
#
# Usage:   ./mock-csp.sh <userID> [nickname] [faceURL]
# Env:     CHAT_HOST (default 127.0.0.1)  CHAT_API_PORT (10002)  CHAT_SECRET (openIM123)
#          CHAT_ADMIN_ID (imAdmin)        CHAT_PLATFORM_ID (2 = Android)
set -euo pipefail

HOST="${CHAT_HOST:-127.0.0.1}"
API_PORT="${CHAT_API_PORT:-10002}"
SECRET="${CHAT_SECRET:-openIM123}"
ADMIN_ID="${CHAT_ADMIN_ID:-imAdmin}"
PLATFORM_ID="${CHAT_PLATFORM_ID:-2}"

USER_ID="${1:-}"
NICKNAME="${2:-${1:-}}"
FACE_URL="${3:-}"
[ -z "$USER_ID" ] && { echo "usage: $0 <userID> [nickname] [faceURL]" >&2; exit 1; }

BASE="http://${HOST}:${API_PORT}"
oid() { echo "mock-csp-$(date +%s)-${RANDOM}"; }
tokenfield() { python3 -c "import sys,json;d=json.load(sys.stdin);print((d.get('data') or {}).get('token',''))" 2>/dev/null || true; }

post() {
  local url="$1" tok="$2" body="$3"
  local args=(-s -m 10 -X POST "$url" -H "operationID: $(oid)" -H "Content-Type: application/json")
  [ -n "$tok" ] && args+=(-H "token: $tok")
  args+=(-d "$body")
  curl "${args[@]}"
}

ADMIN="$(post "${BASE}/auth/get_admin_token" "" "{\"secret\":\"${SECRET}\",\"userID\":\"${ADMIN_ID}\"}" | tokenfield)"
[ -z "$ADMIN" ] && { echo "ERROR: could not get admin token from ${BASE} (server up? secret correct?)" >&2; exit 2; }

# Provision user (id + nickname + avatar). Already-registered is harmless.
REG="$(post "${BASE}/user/user_register" "$ADMIN" "{\"users\":[{\"userID\":\"${USER_ID}\",\"nickname\":\"${NICKNAME}\",\"faceURL\":\"${FACE_URL}\"}]}")"

TOKEN="$(post "${BASE}/auth/get_user_token" "$ADMIN" "{\"userID\":\"${USER_ID}\",\"platformID\":${PLATFORM_ID}}" | tokenfield)"
[ -z "$TOKEN" ] && { echo "ERROR: could not mint user token. register response: ${REG}" >&2; exit 3; }

echo "{\"userID\":\"${USER_ID}\",\"token\":\"${TOKEN}\"}"
