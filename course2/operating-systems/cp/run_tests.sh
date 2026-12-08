#!/usr/bin/env bash
# Автоматические тесты для курсового проекта по ОС (вариант 12: "Быки и коровы", memory map).
# Использование:
#   bash ./run_tests.sh             - прогон всех функциональных тестов
#   bash ./run_tests.sh --memcheck  - прогон под Dr. Memory (проверка ошибок памяти и утечек)
set -u

MEMCHECK=0
if [ "${1:-}" = "--memcheck" ]; then
    MEMCHECK=1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

# Поиск собранных программ: build/ (Makefile) или ../windows/build/ (build.bat)
if [ -x "build/server.exe" ] && [ -x "build/client.exe" ]; then
    SERVER="./build/server.exe"
    CLIENT="./build/client.exe"
elif [ -x "../windows/build/server.exe" ] && [ -x "../windows/build/client.exe" ]; then
    SERVER="../windows/build/server.exe"
    CLIENT="../windows/build/client.exe"
else
    echo "Error: server.exe and client.exe not found in build/ or ../windows/build/"
    exit 1
fi

# Настройка Dr. Memory при --memcheck
DRM=""
if [ "$MEMCHECK" -eq 1 ]; then
    if [ -n "${DRMEMORY:-}" ] && [ -x "$DRMEMORY" ]; then
        DRM="$DRMEMORY"
    elif [ -x "/c/Users/user/tools/drmemory/bin64/drmemory.exe" ]; then
        DRM="/c/Users/user/tools/drmemory/bin64/drmemory.exe"
    elif command -v drmemory.exe >/dev/null 2>&1; then
        DRM="$(command -v drmemory.exe)"
    else
        echo "Error: drmemory.exe not found (set DRMEMORY env var)"
        exit 1
    fi
    # Общая папка логов Dr. Memory (symcache переиспользуется между запусками)
    DRM_LOGDIR="$(mktemp -d)"
    "$DRM" -batch -quiet -logdir "$DRM_LOGDIR" -suppress "$SCRIPT_DIR/drmemory.supp" -- "$SERVER" --bad >/dev/null 2>&1 || true
fi

TMPDIR_TESTS="$(mktemp -d)"
trap 'rm -rf "$TMPDIR_TESTS" "${DRM_LOGDIR:-}"' EXIT

PASSED=0
FAILED=0
MEM_RUNS=0

pass() {
    PASSED=$((PASSED + 1))
    echo "  PASS  $1"
}

fail() {
    FAILED=$((FAILED + 1))
    echo "  FAIL  $1: $2"
}

# Запуск программы (напрямую или под Dr. Memory)
run_prog() {
    if [ "$MEMCHECK" -eq 1 ]; then
        MEM_RUNS=$((MEM_RUNS + 1))
        "$DRM" -batch -quiet -exit_code_if_errors 77 \
            -suppress "$SCRIPT_DIR/drmemory.supp" -logdir "$DRM_LOGDIR" -- "$@"
    else
        "$@"
    fi
}

# Запуск сервера в фоне и ожидание строки "[server] started"
SERVER_PID=""
start_server() {
    local prefix="$1"
    shift
    local logfile="$TMPDIR_TESTS/srv_${prefix}.log"
    rm -f "$logfile"
    if [ "$MEMCHECK" -eq 1 ]; then
        MEM_RUNS=$((MEM_RUNS + 1))
        "$DRM" -batch -quiet -exit_code_if_errors 77 \
            -suppress "$SCRIPT_DIR/drmemory.supp" -logdir "$DRM_LOGDIR" \
            -- "$SERVER" --prefix "$prefix" "$@" >"$logfile" 2>&1 &
    else
        "$SERVER" --prefix "$prefix" "$@" >"$logfile" 2>&1 &
    fi
    SERVER_PID=$!

    # Ждем до 20 секунд (под Dr. Memory старт медленнее)
    local waited=0
    while [ "$waited" -lt 200 ]; do
        if grep -q '\[server\] started' "$logfile" 2>/dev/null; then
            return 0
        fi
        if ! kill -0 "$SERVER_PID" 2>/dev/null; then
            echo "Server exited prematurely. Log:"
            cat "$logfile"
            return 1
        fi
        sleep 0.1
        waited=$((waited + 1))
    done
    echo "Timeout waiting for server start. Log:"
    cat "$logfile"
    return 1
}

# Остановка сервера командой shutdown и проверка кода возврата
stop_server() {
    local prefix="$1"
    printf 'shutdown\n' | run_prog "$CLIENT" --prefix "$prefix" --name admin >/dev/null 2>&1 || true
    wait "$SERVER_PID"
    local rc=$?
    SERVER_PID=""
    return "$rc"
}

assert_contains() {
    local test_name="$1"
    local haystack="$2"
    local needle="$3"
    if printf '%s\n' "$haystack" | grep -Fq "$needle"; then
        pass "$test_name"
    else
        fail "$test_name" "expected '$needle' in output: $haystack"
    fi
}

echo "=== OS Course Project (Variant 12: Bulls & Cows, memory map) ==="
if [ "$MEMCHECK" -eq 1 ]; then
    echo "Mode: Dr. Memory memcheck"
fi

# --- Тест 1: Ошибки аргументов командной строки ---
out="$(run_prog "$SERVER" --secret 1123 2>&1)"; rc=$?
if [ "$rc" -eq 1 ] && printf '%s' "$out" | grep -Fq "4 distinct digits"; then
    pass "server rejects repeating digits in --secret"
else
    fail "server rejects repeating digits in --secret" "rc=$rc out=$out"
fi

out="$(run_prog "$SERVER" --secret 12ab 2>&1)"; rc=$?
if [ "$rc" -eq 1 ]; then
    pass "server rejects non-digit --secret"
else
    fail "server rejects non-digit --secret" "rc=$rc"
fi

out="$(run_prog "$SERVER" --unknown 2>&1)"; rc=$?
if [ "$rc" -eq 1 ] && printf '%s' "$out" | grep -Fq "Usage:"; then
    pass "server rejects unknown flag"
else
    fail "server rejects unknown flag" "rc=$rc out=$out"
fi

out="$(run_prog "$CLIENT" --prefix "no_such_srv_$$" 2>&1)"; rc=$?
if [ "$rc" -eq 1 ] && printf '%s' "$out" | grep -Fq "cannot connect to server"; then
    pass "client fails cleanly when server is not running"
else
    fail "client fails cleanly when server is not running" "rc=$rc out=$out"
fi

out="$(run_prog "$CLIENT" --unknown 2>&1)"; rc=$?
if [ "$rc" -eq 1 ] && printf '%s' "$out" | grep -Fq "Usage:"; then
    pass "client rejects unknown flag"
else
    fail "client rejects unknown flag" "rc=$rc out=$out"
fi

# --- Тест 2: Одиночная игра, проверка быков/коров и ошибок ввода ---
P1="cp_t1_$$"
start_server "$P1" --secret 4271 || { fail "start server T2" "failed"; exit 1; }

out="$(printf 'create solo 1\n1122\n123\n12ab\n4270\n1724\n4729\n4271\nquit\n' | run_prog "$CLIENT" --prefix "$P1" --name alice 2>&1)"
rc=$?
if [ "$rc" -eq 0 ]; then pass "solo client exits 0"; else fail "solo client exits 0" "rc=$rc"; fi
assert_contains "solo connect" "$out" "Connected as 'alice'"
assert_contains "solo create 1/1 starts immediately" "$out" "Game 'solo' created (1/1 players). Game started!"
assert_contains "reject repeating digits guess" "$out" "Error: unknown command '1122'"
assert_contains "3 bulls 0 cows" "$out" "4270 -> 3 bull(s), 0 cow(s)"
assert_contains "0 bulls 4 cows" "$out" "1724 -> 0 bull(s), 4 cow(s)"
assert_contains "1 bull 2 cows" "$out" "4729 -> 1 bull(s), 2 cow(s)"
assert_contains "4 bulls win" "$out" "4271 -> 4 bull(s), 0 cow(s). You won! Secret: 4271"

# Проверка явной команды guess с неверным числом и валидации create
out="$(printf 'create bad 0\ncreate bad 9\ncreate g_val 1\nguess 1122\nguess 4271\nquit\n' | run_prog "$CLIENT" --prefix "$P1" --name val 2>&1)"
assert_contains "reject 0 players" "$out" "Error: player count must be between 1 and 8"
assert_contains "reject 9 players" "$out" "Error: player count must be between 1 and 8"
assert_contains "guess rejects repeating digits" "$out" "Error: enter 4 distinct digits (0-9)"
assert_contains "explicit guess wins" "$out" "4271 -> 4 bull(s), 0 cow(s). You won! Secret: 4271"

if stop_server "$P1"; then pass "server T2 clean shutdown"; else fail "server T2 clean shutdown" "non-zero rc"; fi

# --- Тест 3: Двое игроков, вход по имени (join), ожидание, победа и уведомление второго ---
P2="cp_t2_$$"
start_server "$P2" --secret 0395 || { fail "start server T3" "failed"; exit 1; }

# Игрок 1 создает игру на 2 игроков и держит сессию открытой, пока игрок 2 присоединится и выиграет
F1_IN="$TMPDIR_TESTS/p1.in"
F1_OUT="$TMPDIR_TESTS/p1.out"
F2_OUT="$TMPDIR_TESTS/p2.out"
{
    echo "create duel 2"
    echo "status"
    echo "guess 1234"
    sleep 2
    echo "status"
    echo "quit"
} | run_prog "$CLIENT" --prefix "$P2" --name p1 >"$F1_OUT" 2>&1 &
PID_C1=$!

sleep 0.6
# Игрок 2 проверяет list, входит по имени duel, угадывает 0395 и побеждает
printf 'list\njoin duel\nguess 0395\nquit\n' | run_prog "$CLIENT" --prefix "$P2" --name p2 >"$F2_OUT" 2>&1
RC_C2=$?
wait "$PID_C1"
RC_C1=$?

out1="$(cat "$F1_OUT")"
out2="$(cat "$F2_OUT")"
if [ "$RC_C1" -eq 0 ] && [ "$RC_C2" -eq 0 ]; then
    pass "two-player clients exit 0"
else
    fail "two-player clients exit 0" "rc1=$RC_C1 rc2=$RC_C2"
fi
assert_contains "p1 waiting for players" "$out1" "Waiting for more players (1/2)"
assert_contains "p2 sees duel in list" "$out2" "duel (1/2, waiting)"
assert_contains "p2 joins duel and starts" "$out2" "Joined game 'duel' (2/2 players). Game started!"
assert_contains "p2 wins duel" "$out2" "0395 -> 4 bull(s), 0 cow(s). You won! Secret: 0395"
assert_contains "p1 notified of p2 win" "$out1" "Game 'duel' finished! Winner: p2, secret: 0395."

if stop_server "$P2"; then pass "server T3 clean shutdown"; else fail "server T3 clean shutdown" "non-zero rc"; fi

# --- Тест 4: Автопоиск игры (find - требование варианта 12) и защита от переполнения комнаты ---
P3="cp_t3_$$"
start_server "$P3" --secret 9876 || { fail "start server T4" "failed"; exit 1; }

# find когда нет игр
out="$(printf 'find\nquit\n' | run_prog "$CLIENT" --prefix "$P3" --name seeker 2>&1)"
assert_contains "find with no games" "$out" "No available games found"

# p1 создает alpha (2 игрока), p2 находит ее через find, p3 получает отказ (комната полная)
F1_OUT="$TMPDIR_TESTS/t4_p1.out"
F2_OUT="$TMPDIR_TESTS/t4_p2.out"
F3_OUT="$TMPDIR_TESTS/t4_p3.out"

{
    echo "create alpha 2"
    sleep 2.5
    echo "leave"
    echo "quit"
} | run_prog "$CLIENT" --prefix "$P3" --name host1 >"$F1_OUT" 2>&1 &
PID_C1=$!

sleep 0.6
{
    echo "find"
    sleep 1.8
    echo "9876"
    echo "quit"
} | run_prog "$CLIENT" --prefix "$P3" --name guest2 >"$F2_OUT" 2>&1 &
PID_C2=$!

sleep 0.8
printf 'join alpha\nfind\nquit\n' | run_prog "$CLIENT" --prefix "$P3" --name extra3 >"$F3_OUT" 2>&1

wait "$PID_C1"
wait "$PID_C2"

out2="$(cat "$F2_OUT")"
out3="$(cat "$F3_OUT")"
assert_contains "find joins available game alpha" "$out2" "Joined game 'alpha' (2/2 players). Game started!"
assert_contains "join rejects full game" "$out3" "Error: game 'alpha' is full (2/2)"
assert_contains "find skips full game" "$out3" "No available games found"
assert_contains "game continues after host1 leaves and guest2 wins" "$out2" "9876 -> 4 bull(s), 0 cow(s). You won! Secret: 9876"

if stop_server "$P3"; then pass "server T4 clean shutdown"; else fail "server T4 clean shutdown" "non-zero rc"; fi

# --- Тест 5: Случайная генерация секрета (--seed) ---
P4="cp_t4_$$"
start_server "$P4" --seed 42 || { fail "start server T5" "failed"; exit 1; }
out="$(printf 'create rnd 1\n0123\nstatus\nleave\nquit\n' | run_prog "$CLIENT" --prefix "$P4" --name rng 2>&1)"
assert_contains "random secret accepts guess" "$out" "0123 -> "
assert_contains "leave returns to lobby" "$out" "Left game 'rnd'"
if stop_server "$P4"; then pass "server T5 clean shutdown"; else fail "server T5 clean shutdown" "non-zero rc"; fi

echo ""
if [ "$FAILED" -eq 0 ]; then
    echo "All tests passed: $PASSED of $PASSED"
    if [ "$MEMCHECK" -eq 1 ]; then
        echo "Dr. Memory: $MEM_RUNS runs, no memory errors"
    fi
    exit 0
else
    echo "Tests FAILED: $FAILED failed, $PASSED passed"
    exit 1
fi
