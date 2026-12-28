#!/usr/bin/env bash
# Stop the Fabric dev server started by ./gradlew runServer.
set -euo pipefail

RUN_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/run"
MODE="graceful"
WAIT_SECONDS=30
PID_OVERRIDE=""
RCON_PORT=""
RCON_PASSWORD=""
LIST_ONLY=0

usage() {
	cat <<'EOF'
Usage: scripts/kill-server.sh [options]

Kill the Minecraft dev server running out of the project's run/ directory.

Options:
  -g, --graceful        Ask the server to stop over RCON (default)
  -f, --force           Send SIGTERM, then SIGKILL after --wait seconds
  -k, --kill            Send SIGKILL immediately (no save, no cleanup)
  -w, --wait SECONDS    Seconds to wait for exit (default: 30 graceful, 10 force)
  -p, --pid PID         Target only this PID (can be repeated or comma-separated)
      --run-dir DIR     Server game directory (default: <repo>/run)
      --port PORT       RCON port override (default: rcon.port in server.properties)
      --password PASS   RCON password override (default: rcon.password in server.properties)
  -l, --list            List matching dev server processes and exit
  -h, --help            Show this help

Modes:
  graceful  RCON "stop" -> world saves and clean shutdown. Falls back with an error if RCON
            is disabled/unreachable; use --force or --kill in that case.
  force     SIGTERM (normal JVM shutdown) -> SIGKILL after --wait seconds.
  kill      SIGKILL immediately; use only when the server is wedged.
EOF
}

while [ $# -gt 0 ]; do
	case "$1" in
		-g|--graceful) MODE="graceful" ;;
		-f|--force) MODE="force" ;;
		-k|--kill) MODE="kill" ;;
		-l|--list) LIST_ONLY=1 ;;
		-w|--wait) [ $# -ge 2 ] || { echo "error: $1 needs a value" >&2; exit 2; }; WAIT_SECONDS="$2"; shift ;;
		-p|--pid) [ $# -ge 2 ] || { echo "error: $1 needs a value" >&2; exit 2; }; PID_OVERRIDE="${PID_OVERRIDE}${PID_OVERRIDE:+,}$2"; shift ;;
		--run-dir) [ $# -ge 2 ] || { echo "error: $1 needs a value" >&2; exit 2; }; RUN_DIR="$2"; shift ;;
		--port) [ $# -ge 2 ] || { echo "error: $1 needs a value" >&2; exit 2; }; RCON_PORT="$2"; shift ;;
		--password) [ $# -ge 2 ] || { echo "error: $1 needs a value" >&2; exit 2; }; RCON_PASSWORD="$2"; shift ;;
		-h|--help) usage; exit 0 ;;
		*) echo "error: unknown option $1" >&2; usage >&2; exit 2 ;;
	esac
	shift
done

case "$WAIT_SECONDS" in
	''|*[!0-9]*) echo "error: --wait must be a non-negative integer" >&2; exit 2 ;;
esac

RUN_DIR="$(cd "$RUN_DIR" && pwd -P)"

read_property() {
	local key="$1" file="$RUN_DIR/server.properties"
	[ -f "$file" ] || return 0
	sed -n "s/^${key}=//p" "$file" | tail -n 1 | tr -d '\r'
}

list_server_pids() {
	if [ -n "$PID_OVERRIDE" ]; then
		local csv="${PID_OVERRIDE//,/ }" pid
		for pid in $csv; do
			[ -d "/proc/$pid" ] && echo "$pid"
		done
		return
	fi
	local pid cwd cmd
	for pid in $(pgrep -f 'java' 2>/dev/null || true); do
		cwd="$(readlink "/proc/$pid/cwd" 2>/dev/null || true)"
		[ "$cwd" = "$RUN_DIR" ] || continue
		cmd="$(tr '\0' ' ' < "/proc/$pid/cmdline" 2>/dev/null || true)"
		case "$cmd" in
			*fabric.dli.env=server*|*devlaunchinjector.Main*|*net.minecraft.server.Main*|*KnotServer*|*fabric-server-launch.jar*)
				echo "$pid" ;;
		esac
	done | sort -n
}

pids="$(list_server_pids)"

if [ "$LIST_ONLY" -eq 1 ]; then
	if [ -z "$pids" ]; then
		echo "No dev server running in $RUN_DIR"
	else
		for pid in $pids; do
			cwd="$(readlink "/proc/$pid/cwd" 2>/dev/null || echo '?')"
			cmd="$(tr '\0' ' ' < "/proc/$pid/cmdline" 2>/dev/null | cut -c1-160 || true)"
			echo "PID $pid  cwd=$cwd"
			echo "  $cmd"
		done
	fi
	exit 0
fi

if [ -z "$pids" ]; then
	echo "No dev server running in $RUN_DIR"
	exit 0
fi

rcon_stop() {
	local port="${RCON_PORT:-$(read_property rcon.port)}"
	local pass="${RCON_PASSWORD:-$(read_property rcon.password)}"
	local enabled
	enabled="$(read_property enable-rcon)"
	[ -n "$port" ] || port=25575
	if [ "$enabled" != "true" ]; then
		echo "error: RCON is disabled in $RUN_DIR/server.properties" >&2
		return 1
	fi
	if [ -z "$pass" ]; then
		echo "error: no rcon.password in $RUN_DIR/server.properties" >&2
		return 1
	fi
	python3 - "$port" "$pass" <<'PY'
import select, socket, struct, sys
port, password = int(sys.argv[1]), sys.argv[2]
def pkt(req_id, ptype, text):
    body = text.encode() + b"\0\0"
    return struct.pack("<ii", req_id, ptype) + body
def send(sock, req_id, ptype, text):
    body = pkt(req_id, ptype, text)
    sock.sendall(struct.pack("<i", len(body)) + body)
def read_one(sock):
    hdr = sock.recv(4)
    if len(hdr) < 4:
        raise EOFError("connection closed")
    (size,) = struct.unpack("<i", hdr)
    data = b""
    while len(data) < size:
        chunk = sock.recv(size - len(data))
        if not chunk:
            raise EOFError("connection closed")
        data += chunk
    return struct.unpack("<ii", data[:8]) + (data[8:-2].decode(errors="replace"),)
try:
    with socket.create_connection(("127.0.0.1", port), timeout=5) as s:
        s.settimeout(5)
        send(s, 1, 3, password)
        _, _, auth = read_one(s)
        if auth == "Authentication failed":
            print("error: RCON authentication failed", file=sys.stderr)
            sys.exit(1)
        send(s, 2, 2, "stop")
        try:
            _, _, reply = read_one(s)
            if reply.strip():
                print(reply.strip())
        except (socket.timeout, EOFError):
            pass
except OSError as exc:
    print(f"error: RCON connection failed on port {port}: {exc}", file=sys.stderr)
    sys.exit(1)
PY
}

wait_gone() {
	local deadline=$((SECONDS + WAIT_SECONDS)) remaining
	while [ "$SECONDS" -lt "$deadline" ]; do
		remaining=""
		for pid in $pids; do
			[ -d "/proc/$pid" ] || continue
			state="$(awk '{print $3}' "/proc/$pid/stat" 2>/dev/null || echo Z)"
			[ "$state" = "Z" ] || remaining="$remaining $pid"
		done
		[ -z "$remaining" ] && return 0
		sleep 0.2
	done
	return 1
}

echo "Target PIDs: $pids"

case "$MODE" in
	graceful)
		rcon_stop
		if wait_gone; then
			echo "Server stopped gracefully."
		else
			echo "error: server still running after ${WAIT_SECONDS}s; try --force or --kill" >&2
			exit 1
		fi
		;;
	force)
		for pid in $pids; do
			kill -TERM "$pid" 2>/dev/null || true
		done
		if wait_gone; then
			echo "Server stopped (SIGTERM)."
		else
			echo "SIGTERM timed out after ${WAIT_SECONDS}s; sending SIGKILL."
			for pid in $pids; do
				kill -KILL "$pid" 2>/dev/null || true
			done
			WAIT_SECONDS=5
			if wait_gone; then
				echo "Server killed."
			else
				echo "error: could not kill PIDs: $pids" >&2
				exit 1
			fi
		fi
		;;
	kill)
		for pid in $pids; do
			kill -KILL "$pid" 2>/dev/null || true
		done
		WAIT_SECONDS=5
		if wait_gone; then
			echo "Server killed (SIGKILL)."
		else
			echo "error: could not kill PIDs: $pids" >&2
			exit 1
		fi
		;;
esac
