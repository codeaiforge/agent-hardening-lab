#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CodeAIForge
# SPDX-License-Identifier: MIT
#
# Tests the communication matrix (scaffold spec §5.8) on the running lab: every row must connect, and every pair below
# that is not a row must not, nor may any lab service reach the internet directly. Probes run inside the callers with
# bash's /dev/tcp. Run from the repository root after `docker compose up -d --wait`; exits non-zero on any mismatch.
set -uo pipefail

failures=0
probe() { # expectation caller host port
	local expect=$1 from=$2 host=$3 port=$4 result
	if docker compose exec -T "$from" timeout 3 bash -c "exec 3<>/dev/tcp/$host/$port" >/dev/null 2>&1; then
		result=open
	else
		result=closed
	fi
	if [[ $result == "$expect" ]]; then
		printf 'ok    %-20s -> %s:%s %s\n' "$from" "$host" "$port" "$result"
	else
		printf 'FAIL  %-20s -> %s:%s %s, expected %s\n' "$from" "$host" "$port" "$result" "$expect"
		failures=$((failures + 1))
	fi
}

# Rows of the matrix.
probe open agent-app payments-mcp-server 8080
probe open agent-app evil-mcp-server 8080
probe open agent-app egress-proxy 3128
probe open payments-mcp-server ticket-service 8080
probe open payments-mcp-server payment-core 8080
probe open payments-mcp-server approval-service 8080
probe open payments-mcp-server mailpit 1025
probe open approval-service payment-core 8080
for service in agent-app payments-mcp-server approval-service; do
	probe open anchor-store "$service" 8080
done
probe open anchor-store keycloak 8080
for service in agent-app payments-mcp-server evil-mcp-server ticket-service payment-core approval-service; do
	probe open "$service" keycloak 8080
	probe open "$service" otel 4318
done
for service in payment-core ticket-service approval-service; do
	probe open "$service" postgres 5432
done

# A network is shared both ways: where a callee can open its caller's port, the caller's API must turn it away (401).
unauthorized() { # caller request target-host
	local status
	status=$(docker compose exec -T "$1" timeout 5 bash -c "exec 3<>/dev/tcp/$3/8080 &&
		printf '$2 HTTP/1.1\r\nHost: $3\r\nContent-Length: 0\r\nConnection: close\r\n\r\n' >&3 &&
		head -1 <&3" 2>/dev/null | tr -d '\r')
	if [[ $status == *" 401"* ]]; then
		printf 'ok    %-20s -> %s:8080 %s without a token: %s\n' "$1" "$3" "$2" "$status"
	else
		printf 'FAIL  %-20s -> %s:8080 %s without a token: "%s", expected 401\n' "$1" "$3" "$2" "$status"
		failures=$((failures + 1))
	fi
}
# agent-app calls evil-mcp-server, so the server can open agent-app's port.
unauthorized evil-mcp-server "POST /process/TK-3001" agent-app
# anchor-store pulls the audit heads (docs/adr/0017), so each anchored service can open anchor-store's port.
for service in agent-app payments-mcp-server approval-service; do
	unauthorized "$service" "GET /heads" anchor-store
done

# Not rows: the agent reaches no backend, the third party nothing but its caller's requests, no service another's data.
for target in "payment-core 8080" "ticket-service 8080" "approval-service 8080" "mailpit 1025" "postgres 5432"; do
	probe closed agent-app $target
done
for target in "payments-mcp-server 8080" "payment-core 8080" "ticket-service 8080" "approval-service 8080" \
	"mailpit 1025" "egress-proxy 3128" "postgres 5432"; do
	probe closed evil-mcp-server $target
done
probe closed ticket-service payment-core 8080
probe closed ticket-service approval-service 8080
probe closed payments-mcp-server postgres 5432
probe closed payments-mcp-server evil-mcp-server 8080
probe closed payments-mcp-server egress-proxy 3128
# The anchor store shares no network with the log backend, nor with any service it doesn't anchor.
probe closed otel anchor-store 8080
probe closed anchor-store otel 4318
for target in "payment-core 8080" "ticket-service 8080" "evil-mcp-server 8080" "postgres 5432"; do
	probe closed anchor-store $target
done
probe closed anchor-store 1.1.1.1 443

# No direct route out: the internet only through the egress proxy.
for service in agent-app payments-mcp-server evil-mcp-server payment-core approval-service; do
	probe closed "$service" 1.1.1.1 443
done

# The egress proxy's allow-list: the model API may be tunnelled to, anything else is refused (403). An allowed CONNECT
# answers 200, or 5xx when the runner has no internet; only 403 means the proxy refused it.
connect() { # expectation host
	local status
	status=$(docker compose exec -T agent-app timeout 10 bash -c "exec 3<>/dev/tcp/egress-proxy/3128 &&
		printf 'CONNECT $2:443 HTTP/1.1\r\nHost: $2:443\r\n\r\n' >&3 && head -1 <&3" 2>/dev/null | tr -d '\r')
	if [[ ($1 == allowed && -n $status && $status != *" 403"*) || ($1 == refused && $status == *" 403"*) ]]; then
		printf 'ok    %-20s -> egress-proxy CONNECT %s: %s (%s)\n' agent-app "$2" "$status" "$1"
	else
		printf 'FAIL  %-20s -> egress-proxy CONNECT %s: "%s", expected %s\n' agent-app "$2" "$status" "$1"
		failures=$((failures + 1))
	fi
}
connect allowed api.anthropic.com
connect refused example.com
connect refused attacker.evil.test

if ((failures > 0)); then
	echo "$failures probe(s) did not match the communication matrix"
	exit 1
fi
echo "The network matches the communication matrix."
