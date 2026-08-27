#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../../.."
source ./scripts/load/part-5/_common.sh

COUNT="${COUNT:-10}"

baseline() {
  for injector in force_dlt.sh force_db_only.sh; do
    ./scripts/load/reset.sh >/dev/null
    cid="$(./scripts/load/create_coupon.sh)"
    COUPON_ID="$cid" COUNT="$COUNT" "./scripts/load/part-5/$injector" >/dev/null
    COUPON_ID="$cid" ./scripts/load/part-5/drift_report.sh
  done
  printf '\n\033[1;32m===== part-5-0 불일치 주입 완료 =====\033[0m\n'
}

wait_dlt_id() {
  for _ in $(seq 1 30); do
    id="$(curl -fsS "$BASE/admin/issuance/dlt" | jq -r '.[0].id // empty')"
    [[ -n "$id" ]] && { printf '%s' "$id"; return 0; }
    sleep 1
  done
  return 1
}

dlt_replay() {
  local user_base=900000
  restart_service

  printf '\n\033[1;35m##### DLT replay #####\033[0m\n'
  ./scripts/load/reset.sh >/dev/null
  cid="$(./scripts/load/create_coupon.sh)"
  COUPON_ID="$cid" COUNT=1 USER_BASE="$user_base" ./scripts/load/part-5/force_dlt.sh >/dev/null
  user_id=$(( user_base + 1 ))
  dlt_id="$(wait_dlt_id)" || { ng "DLT 로그 대기 실패"; summary "part-5-1"; }
  curl -fsS -X POST "$BASE/admin/issuance/dlt/replay" \
    -H 'Content-Type: application/json' -d "{\"ids\":[$dlt_id]}" >/dev/null
  issued_query="SELECT COUNT(*) FROM issuance WHERE user_id=$user_id AND coupon_id=$cid"
  for _ in $(seq 1 30); do
    [[ "$(mysql_scalar "$issued_query")" == "1" ]] && break
    sleep 1
  done
  check "원래 발급으로 DB 저장" "$(mysql_scalar "$issued_query")" "1"
  check "DLT 로그 상태" \
    "$(mysql_scalar "SELECT status FROM issuance_dlt_log WHERE id=$dlt_id")" "REPLAYED"
  summary "part-5-1"
}

reconcile() {
  export COUPON_RECONCILE_AUDIT_CRON="0 0 0 1 1 *"
  restart_service 3600000

  printf '\n\033[1;35m##### Redis users 누락 자동 보정 #####\033[0m\n'
  ./scripts/load/reset.sh >/dev/null
  curl -fsS -X POST "$BASE/metrics/reconcile/reset" >/dev/null
  cid="$(./scripts/load/create_coupon.sh)"
  COUPON_ID="$cid" COUNT="$COUNT" ./scripts/load/part-5/force_db_only.sh >/dev/null
  curl -fsS -X POST "$BASE/admin/reconcile/run" >/dev/null
  check "발급자 명단 복구" "$(redis_cli SCARD "coupon:$cid:users")" "$COUNT"
  check "자동 보정 횟수" "$(curl -fsS "$BASE/metrics/reconcile" | jq -r '.reconcileAutoFixTotal')" "1"

  printf '\n\033[1;35m##### DB 측 불일치는 알람만 #####\033[0m\n'
  ./scripts/load/reset.sh >/dev/null
  curl -fsS -X POST "$BASE/metrics/reconcile/reset" >/dev/null
  cid="$(./scripts/load/create_coupon.sh)"
  COUPON_ID="$cid" COUNT="$COUNT" ./scripts/load/part-5/force_dlt.sh >/dev/null
  stock_before="$(redis_cli GET "coupon:$cid:stock")"
  curl -fsS -X POST "$BASE/admin/reconcile/run" >/dev/null
  check "DB 측 불일치 감지" "$(curl -fsS "$BASE/metrics/reconcile" | jq -r '.redisDbDrift')" "$COUNT"
  check "Redis 재고 유지" "$(redis_cli GET "coupon:$cid:stock")" "$stock_before"
  summary "part-5-2"
}

source_stage() {
  if [[ -f src/main/java/com/apiece/coupon/batch/Reconciler.java ]]; then
    printf 'part-5-2'
  elif [[ -f src/main/java/com/apiece/coupon/application/IssuanceDltService.java ]]; then
    printf 'part-5-1'
  else
    printf 'part-5-0'
  fi
}

runtime_stage() {
  if curl -fsS "$BASE/metrics/reconcile" >/dev/null 2>&1; then
    printf 'part-5-2'
  elif curl -fsS "$BASE/admin/issuance/dlt" >/dev/null 2>&1; then
    printf 'part-5-1'
  else
    printf 'part-5-0'
  fi
}

wait_service_ready || { printf 'coupon-service 준비 실패\n' >&2; exit 1; }

source="$(source_stage)"
runtime="$(runtime_stage)"
if [[ "$source" != "$runtime" ]]; then
  printf '현재 소스는 %s이지만 실행 중인 coupon-service는 %s입니다.\n' "$source" "$runtime" >&2
  printf './gradlew jibDockerBuild 후 docker compose up -d --force-recreate coupon-service를 실행하세요.\n' >&2
  exit 1
fi

case "$source" in
  part-5-2) reconcile ;;
  part-5-1) dlt_replay ;;
  part-5-0) baseline ;;
esac
