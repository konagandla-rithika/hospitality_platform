#!/usr/bin/env bash
# Starts every service in dependency order and tails logs into ./logs.
# Usage: ./scripts/run-all.sh   (stop with ./scripts/stop-all.sh)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
mkdir -p logs

# Secrets are generated per run unless you supply your own, so nothing committed
# in application.yml is ever used when started through this script.
rand() { openssl rand -hex 32 2>/dev/null || head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n'; }
export JWT_SECRET="${JWT_SECRET:-$(rand)}"
export INTERNAL_TOKEN="${INTERNAL_TOKEN:-$(rand)}"

start() {
  local module="$1" port="$2"
  echo "Starting $module on port $port ..."
  (cd "$module" && mvn -q spring-boot:run > "$ROOT/logs/$module.log" 2>&1 &)
}

wait_for() {
  local port="$1" name="$2" tries=0
  until curl -fsS "http://localhost:$port/actuator/health" > /dev/null 2>&1; do
    tries=$((tries + 1))
    if [ "$tries" -gt 60 ]; then
      echo "ERROR: $name did not come up on port $port. See logs/$name.log"
      exit 1
    fi
    sleep 2
  done
  echo "  $name is up."
}

# The registry must be up before anything tries to register.
start discovery-server 8761
wait_for 8761 discovery-server

start auth-service 8081
start room-service 8082
start pricing-service 8084
wait_for 8081 auth-service
wait_for 8082 room-service
wait_for 8084 pricing-service

start reservation-service 8083
wait_for 8083 reservation-service

start api-gateway 8080
wait_for 8080 api-gateway

echo
echo "All services up."
echo "  Eureka dashboard : http://localhost:8761"
echo "  API gateway      : http://localhost:8080"
echo "  Demo script      : ./scripts/demo.sh"
