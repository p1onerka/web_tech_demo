#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE=(docker compose -f "${ROOT_DIR}/docker-compose.yml")

require_docker() {
  if ! command -v docker >/dev/null 2>&1; then
    echo "Docker is required to run the demo scripts." >&2
    exit 1
  fi
  if ! docker compose version >/dev/null 2>&1; then
    echo "Docker Compose is required to run the demo scripts." >&2
    exit 1
  fi
  if ! docker info >/dev/null 2>&1; then
    echo "Docker daemon is not running. Start Docker Desktop and retry." >&2
    exit 1
  fi
}

require_maven() {
  if ! command -v mvn >/dev/null 2>&1; then
    echo "Maven is required to build the demo jars." >&2
    exit 1
  fi
}

build_jars() {
  require_maven
  echo "Building jars with Maven"
  (cd "${ROOT_DIR}" && mvn -q -DskipTests package)
}

wait_for_discovery() {
  local expected="${1:-1}"
  local attempts="${2:-40}"
  local url="http://localhost:8082/discovery/catalog"

  echo "Waiting for order-service to discover ${expected} catalog instance(s)"
  for ((i = 1; i <= attempts; i++)); do
    local body
    local count
    body="$(curl -fsS "${url}" 2>/dev/null || true)"
    count="$(grep -o '"instanceId"' <<< "${body}" | wc -l | tr -d ' ' || true)"
    count="${count:-0}"
    if [[ "${count}" -ge "${expected}" ]]; then
      echo "catalog-service is visible through DiscoveryClient (${count} instance(s))"
      return 0
    fi
    sleep 2
  done

  echo "order-service did not discover catalog-service" >&2
  "${COMPOSE[@]}" ps >&2 || true
  "${COMPOSE[@]}" logs --tail=80 >&2 || true
  exit 1
}

wait_for_eureka_app() {
  local app="$1"
  local attempts="${2:-40}"
  local url="http://localhost:8761/eureka/apps/${app}"

  echo "Waiting for ${app} to register in Eureka"
  for ((i = 1; i <= attempts; i++)); do
    if curl -fsS -H 'Accept: application/json' "${url}" >/dev/null 2>&1; then
      echo "${app} is registered"
      return 0
    fi
    sleep 2
  done

  echo "${app} did not register in Eureka" >&2
  "${COMPOSE[@]}" --profile eureka ps >&2 || true
  "${COMPOSE[@]}" --profile eureka logs --tail=80 >&2 || true
  exit 1
}

wait_for_config_value() {
  local name="$1"
  local url="$2"
  local expected="$3"
  local attempts="${4:-40}"

  echo "Waiting for ${name} to load ${expected} from Config Server"
  for ((i = 1; i <= attempts; i++)); do
    local body
    body="$(curl -fsS "${url}" 2>/dev/null || true)"
    if grep -q "${expected}" <<< "${body}"; then
      echo "${name} is using ${expected}"
      return 0
    fi
    sleep 2
  done

  echo "${name} did not load config from Config Server: ${url}" >&2
  "${COMPOSE[@]}" ps >&2 || true
  "${COMPOSE[@]}" logs --tail=80 >&2 || true
  exit 1
}

wait_for_http() {
  local name="$1"
  local url="$2"
  local attempts="${3:-40}"

  echo "Waiting for ${name} at ${url}"
  for ((i = 1; i <= attempts; i++)); do
    if curl -fsS "${url}" >/dev/null 2>&1; then
      echo "${name} is ready"
      return 0
    fi
    sleep 2
  done

  echo "${name} did not become ready: ${url}" >&2
  "${COMPOSE[@]}" ps >&2 || true
  "${COMPOSE[@]}" logs --tail=80 >&2 || true
  exit 1
}

stop_stack() {
  require_docker
  cd "${ROOT_DIR}"
  "${COMPOSE[@]}" --profile eureka --profile loadbalance --profile gateway \
    --profile config --profile resilience --profile observability \
    down --remove-orphans --volumes >/dev/null 2>&1 || true
  "${COMPOSE[@]}" down --remove-orphans --volumes
}

print_step0_help() {
  cat <<'EOF'

Step 0 is up: two plain Spring Boot services.

  catalog-service  http://localhost:8081
  order-service    http://localhost:8082

Useful requests:

  curl -s http://localhost:8081/actuator/health
  curl -s http://localhost:8081/products
  curl -s http://localhost:8082/actuator/health

  curl -s -X POST http://localhost:8082/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":1,"quantity":2}'

  curl -s http://localhost:8082/orders

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step1_help() {
  cat <<'EOF'

Step 1 is up: Eureka discovery server plus the two business services.

  eureka-server    http://localhost:8761
  catalog-service  http://localhost:8081
  order-service    http://localhost:8082

Useful requests:

  open http://localhost:8761
  curl -s -H 'Accept: application/json' http://localhost:8761/eureka/apps
  curl -s http://localhost:8082/discovery/catalog
  curl -s http://localhost:8082/actuator/info

  curl -s -X POST http://localhost:8082/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":1,"quantity":2}'

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step2_help() {
  cat <<'EOF'

Step 2 is up: Eureka plus two catalog instances and client-side load balancing.

  eureka-server      http://localhost:8761
  catalog-service    http://localhost:8081   instance catalog-1
  catalog-service-2  http://localhost:8091   instance catalog-2
  order-service      http://localhost:8082

Useful requests:

  open http://localhost:8761
  curl -s http://localhost:8082/discovery/catalog

  for i in 1 2 3 4 5 6; do
    curl -s -X POST http://localhost:8082/orders \
      -H 'Content-Type: application/json' \
      -d '{"productId":2,"quantity":1}'
    echo
  done

In the order responses, catalogInstanceId should alternate between catalog-1 and catalog-2.

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step3_help() {
  cat <<'EOF'

Step 3 is up: API Gateway is the single entry point.

  api-gateway        http://localhost:8080
  eureka-server      http://localhost:8761
  catalog-service    http://localhost:8081   instance catalog-1
  catalog-service-2  http://localhost:8091   instance catalog-2
  order-service      http://localhost:8082

Useful requests:

  curl -s http://localhost:8080/actuator/gateway/routes
  curl -s -D - http://localhost:8080/api/products
  curl -s http://localhost:8080/api/discovery/catalog

  for i in 1 2 3 4 5 6; do
    curl -s -X POST http://localhost:8080/api/orders \
      -H 'Content-Type: application/json' \
      -d '{"productId":2,"quantity":1}'
    echo
  done

The client now talks only to port 8080. Response header X-Gateway: api-gateway
shows that the request went through the gateway.

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step4_help() {
  cat <<'EOF'

Step 4 is up: Config Server is the single place for shared properties.

  config-server      http://localhost:8888
  api-gateway        http://localhost:8080
  eureka-server      http://localhost:8761
  catalog-service    http://localhost:8081   instance catalog-1
  catalog-service-2  http://localhost:8091   instance catalog-2
  order-service      http://localhost:8082

Useful requests:

  curl -s http://localhost:8888/catalog-service/config
  curl -s http://localhost:8888/order-service/config
  curl -s http://localhost:8081/actuator/info
  curl -s http://localhost:8082/actuator/info
  curl -s http://localhost:8080/actuator/info
  curl -s http://localhost:8080/api/products

  curl -s -X POST http://localhost:8080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":2,"quantity":1}'

In /actuator/info, config-source should be config-server and message should
come from config-repo, not from the service's local application.yml.

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step5_help() {
  cat <<'EOF'

Step 5 is up: order-service protects catalog calls with a circuit breaker.

  config-server      http://localhost:8888
  api-gateway        http://localhost:8080
  eureka-server      http://localhost:8761
  catalog-service    http://localhost:8081   instance catalog-1
  catalog-service-2  http://localhost:8091   instance catalog-2
  order-service      http://localhost:8082

Useful requests:

  curl -s -X POST http://localhost:8080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":2,"quantity":1}'

  curl -s http://localhost:8082/actuator/health
  curl -s http://localhost:8082/actuator/circuitbreakers

  # make both catalog instances slower than the 1s timeout
  curl -s -X POST 'http://localhost:8081/demo/chaos/delay?ms=4000'
  curl -s -X POST 'http://localhost:8091/demo/chaos/delay?ms=4000'

  for i in 1 2 3 4 5 6; do
    curl -s -o /tmp/order-fail.json -w "attempt ${i}: %{http_code} in %{time_total}s\n" \
      -X POST http://localhost:8080/api/orders \
      -H 'Content-Type: application/json' \
      -d '{"productId":2,"quantity":1}'
    cat /tmp/order-fail.json
    echo
  done

  curl -s http://localhost:8082/actuator/health
  curl -s http://localhost:8082/actuator/circuitbreakers

  # restore catalog and wait for the circuit to close
  curl -s -X POST http://localhost:8081/demo/chaos/reset
  curl -s -X POST http://localhost:8091/demo/chaos/reset
  sleep 16
  curl -s -X POST http://localhost:8080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":2,"quantity":1}'

The first slow calls hit the 1s timeout. After a few failures the circuit opens:
later orders fail immediately instead of waiting on the slow dependency.

Stop everything:

  ./scripts/stop-all.sh

EOF
}

print_step6_help() {
  cat <<'EOF'

Step 6 is up: logs, metrics and tracing for the same order flow.

  zipkin             http://localhost:9411
  prometheus         http://localhost:9090
  grafana            http://localhost:3000
  config-server      http://localhost:8888
  api-gateway        http://localhost:8080
  eureka-server      http://localhost:8761
  catalog-service    http://localhost:8081   instance catalog-1
  catalog-service-2  http://localhost:8091   instance catalog-2
  order-service      http://localhost:8082

Useful requests:

  curl -s -D - -X POST http://localhost:8080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId":2,"quantity":1}'

Take X-Trace-Id from the response headers, then:

  docker compose --profile observability logs api-gateway order-service catalog-service catalog-service-2 \
    | grep TRACE_ID

  open http://localhost:9411
  curl -s http://localhost:9411/api/v2/trace/TRACE_ID

  curl -s http://localhost:8080/actuator/prometheus | head
  curl -s 'http://localhost:8082/actuator/metrics/http.server.requests'
  open 'http://localhost:9090/graph'
  open http://localhost:3000

One client request now has the same traceId in gateway, order-service and
catalog-service logs. Zipkin shows the spans of that request, Prometheus and
Grafana show the counters and latency.

Stop everything:

  ./scripts/stop-all.sh

EOF
}
