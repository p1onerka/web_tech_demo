#!/usr/bin/env bash
set -euo pipefail

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

require_docker
cd "${ROOT_DIR}"

echo "Starting step 3: API Gateway"
stop_stack
build_jars

export SPRING_PROFILES_ACTIVE=eureka
export EUREKA_URI=http://eureka-server:8761/eureka/
export CATALOG_BASE_URL=http://catalog-service

"${COMPOSE[@]}" --profile eureka --profile loadbalance --profile gateway up --build -d eureka-server
wait_for_http "eureka-server" "http://localhost:8761/actuator/health"

"${COMPOSE[@]}" --profile eureka --profile loadbalance --profile gateway up --build -d
wait_for_http "catalog-service" "http://localhost:8081/actuator/health"
wait_for_http "catalog-service-2" "http://localhost:8091/actuator/health"
wait_for_http "order-service" "http://localhost:8082/actuator/health"
wait_for_http "api-gateway" "http://localhost:8080/actuator/health"
wait_for_eureka_app "CATALOG-SERVICE"
wait_for_eureka_app "ORDER-SERVICE"
wait_for_eureka_app "API-GATEWAY"
wait_for_discovery 2
wait_for_http "gateway catalog route" "http://localhost:8080/api/products"
wait_for_http "gateway orders route" "http://localhost:8080/api/orders"

print_step3_help
