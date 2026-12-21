#!/usr/bin/env bash
set -euo pipefail

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

require_docker
cd "${ROOT_DIR}"

echo "Starting step 6: logs, metrics and tracing"
stop_stack
build_jars

export SPRING_PROFILES_ACTIVE=eureka,config,resilience,observability
export GATEWAY_PROFILES_ACTIVE=config,observability
export EUREKA_URI=http://eureka-server:8761/eureka/
export CONFIG_URI=http://config-server:8888
export CATALOG_BASE_URL=http://catalog-service
export ZIPKIN_URI=http://zipkin:9411/api/v2/spans

PROFILES=(--profile eureka --profile loadbalance --profile gateway --profile config --profile resilience --profile observability)

"${COMPOSE[@]}" "${PROFILES[@]}" up --build -d zipkin prometheus grafana
wait_for_http "zipkin" "http://localhost:9411/health"
wait_for_http "prometheus" "http://localhost:9090/-/ready"
wait_for_http "grafana" "http://localhost:3000/api/health"

"${COMPOSE[@]}" "${PROFILES[@]}" up --build -d eureka-server
wait_for_http "eureka-server" "http://localhost:8761/actuator/health"

"${COMPOSE[@]}" "${PROFILES[@]}" up --build -d config-server
wait_for_http "config-server" "http://localhost:8888/actuator/health"
wait_for_http "config-server catalog config" "http://localhost:8888/catalog-service/config"

"${COMPOSE[@]}" "${PROFILES[@]}" up --build -d
wait_for_http "catalog-service" "http://localhost:8081/actuator/health"
wait_for_http "catalog-service-2" "http://localhost:8091/actuator/health"
wait_for_http "order-service" "http://localhost:8082/actuator/health"
wait_for_http "api-gateway" "http://localhost:8080/actuator/health"
wait_for_eureka_app "CATALOG-SERVICE"
wait_for_eureka_app "ORDER-SERVICE"
wait_for_eureka_app "API-GATEWAY"
wait_for_eureka_app "CONFIG-SERVER"
wait_for_discovery 2
wait_for_http "gateway catalog route" "http://localhost:8080/api/products"
wait_for_http "gateway orders route" "http://localhost:8080/api/orders"
wait_for_config_value "catalog-service" "http://localhost:8081/actuator/info" "config-server"
wait_for_config_value "order-service" "http://localhost:8082/actuator/info" "config-server"
wait_for_config_value "api-gateway" "http://localhost:8080/actuator/info" "config-server"
wait_for_http "catalog chaos endpoint" "http://localhost:8081/demo/chaos"
wait_for_http "order-service circuit breakers" "http://localhost:8082/actuator/circuitbreakers"
wait_for_http "gateway prometheus metrics" "http://localhost:8080/actuator/prometheus"
wait_for_http "order-service prometheus metrics" "http://localhost:8082/actuator/prometheus"
wait_for_http "catalog-service prometheus metrics" "http://localhost:8081/actuator/prometheus"

print_step6_help
