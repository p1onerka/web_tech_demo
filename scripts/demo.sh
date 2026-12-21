#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
STEP="${1:-}"

case "${STEP}" in
  0|00|plain)
    exec "${SCRIPT_DIR}/demo-00-plain.sh"
    ;;
  1|01|eureka)
    exec "${SCRIPT_DIR}/demo-01-eureka.sh"
    ;;
  2|02|loadbalance)
    exec "${SCRIPT_DIR}/demo-02-loadbalance.sh"
    ;;
  3|03|gateway)
    exec "${SCRIPT_DIR}/demo-03-gateway.sh"
    ;;
  4|04|config)
    exec "${SCRIPT_DIR}/demo-04-config.sh"
    ;;
  5|05|resilience)
    exec "${SCRIPT_DIR}/demo-05-resilience.sh"
    ;;
  6|06|observability)
    exec "${SCRIPT_DIR}/demo-06-observability.sh"
    ;;
  *)
    cat <<'EOF'
Usage: ./scripts/demo.sh <step>

Available now:
  0   plain Spring Boot services
  1   Eureka discovery
  2   client-side load balancing
  3   API gateway
  4   centralized config
  5   resilience / circuit breaker
  6   logs, metrics, tracing
EOF
    exit 1
    ;;
esac
