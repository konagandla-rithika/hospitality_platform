#!/usr/bin/env bash
# Stops anything started by run-all.sh (matches on the module artifact ids).
set -uo pipefail
for module in api-gateway reservation-service pricing-service room-service auth-service discovery-server; do
  pkill -f "$module" && echo "Stopped $module" || echo "$module was not running"
done
