#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

logs=$(mktemp -d)
pids=()
cleanup() {
    local status=$?
    if (("${#pids[@]}" > 0)); then
        kill "${pids[@]}" 2>/dev/null || true
        wait "${pids[@]}" 2>/dev/null || true
    fi
    if ((status != 0)); then
        tail -n 50 "$logs"/*.log >&2
    fi
    rm -rf "$logs"
}
trap cleanup EXIT

start() {
    java -jar "$1/target/$1-1.0.0.jar" "${@:2}" > "$logs/$1.log" 2>&1 &
    pids+=("$!")
}

await_http() {
    for ((attempt = 0; attempt < 120; attempt++)); do
        if curl -fsS --max-time 2 "$1" >/dev/null 2>&1; then
            return
        fi
        sleep 1
    done
    echo "Tempo de espera excedido para $1" >&2
    return 1
}

start discovery-server
await_http http://localhost:8761/eureka/apps
start catalog-service
start order-service
start api-gateway
gateway=http://localhost:8090
await_http "$gateway/produtos/1"

post_order() {
    curl -fsS --max-time 5 -H 'Content-Type: application/json' -d '{"produtoId":1,"quantidade":2}' "$gateway/pedidos"
}
for ((attempt = 0; attempt < 120; attempt++)); do
    if response=$(post_order 2>/dev/null); then
        break
    fi
    sleep 1
done
order_id=$(jq -er 'select(.produtoId == 1 and .quantidade == 2 and .total == 39.8) | .id' <<< "${response:?Falha ao criar pedido}")
curl -fsS --max-time 5 "$gateway/pedidos/$order_id" | jq -e --arg id "$order_id" '.id == $id and .total == 39.8' >/dev/null

assert_status() {
    local expected=$1
    shift
    local actual
    actual=$(curl -sS --max-time 5 -o /dev/null -w '%{http_code}' "$@")
    if [[ "$actual" != "$expected" ]]; then
        echo "Esperado HTTP $expected, recebido HTTP $actual" >&2
        return 1
    fi
}

assert_status 201 -H 'Content-Type: application/json' -d '{"produtoId":2,"quantidade":1}' "$gateway/pedidos"
assert_status 400 -H 'Content-Type: application/json' -d '{"produtoId":1,"quantidade":0}' "$gateway/pedidos"
assert_status 404 -H 'Content-Type: application/json' -d '{"produtoId":999,"quantidade":1}' "$gateway/pedidos"
assert_status 404 "$gateway/pedidos/00000000-0000-0000-0000-000000000000"
echo 'Fluxo de catálogo e pedidos verificado.'
