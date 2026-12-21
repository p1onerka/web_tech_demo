#!/usr/bin/env bash
set -euo pipefail

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

require_docker
cd "${ROOT_DIR}"

echo "Starting step 0: plain Spring Boot services"
stop_stack
build_jars

export SPRING_PROFILES_ACTIVE=plain
export CATALOG_BASE_URL=http://catalog-service:8081

"${COMPOSE[@]}" up --build -d

wait_for_http "catalog-service" "http://localhost:8081/actuator/health"
wait_for_http "order-service" "http://localhost:8082/actuator/health"

print_step0_help
