#!/usr/bin/env bash
set -euo pipefail

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

require_docker
cd "${ROOT_DIR}"
"${COMPOSE[@]}" --profile eureka --profile loadbalance --profile gateway \
  --profile config --profile resilience --profile observability ps

echo
echo "Health:"
curl -fsS http://localhost:8080/actuator/health || echo "api-gateway is down"
echo
curl -fsS http://localhost:8888/actuator/health || echo "config-server is down"
echo
curl -fsS http://localhost:8761/actuator/health || echo "eureka-server is down"
echo
curl -fsS http://localhost:8081/actuator/health || echo "catalog-service is down"
echo
curl -fsS http://localhost:8091/actuator/health || echo "catalog-service-2 is down"
echo
curl -fsS http://localhost:8082/actuator/health || echo "order-service is down"
echo
curl -fsS http://localhost:9411/health || echo "zipkin is down"
echo
curl -fsS http://localhost:9090/-/ready || echo "prometheus is down"
echo
curl -fsS http://localhost:3000/api/health || echo "grafana is down"
echo
