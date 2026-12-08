/*
 * Курсовой проект по ОС, вариант 12, Windows.
 * Сервер игры "Быки и коровы" (угадывание 4-значного числа с различными цифрами).
 *
 * Связь с клиентами организована через отображение памяти (memory map: CreateFileMappingA,
 * MapViewOfFile) и объекты синхронизации WinAPI (CreateMutexA, CreateEventA).
 *
 * Запуск:
 *   server.exe [--prefix <имя>] [--secret <4цифры>] [--seed <число>]
 *
 * Ключи (все необязательные):
 *   --prefix <имя>    префикс имен объектов разделяемой памяти (по умолчанию bulls_cows)
 *   --secret <4цифры> фиксированное загаданное число для всех игр (удобно для автотестов)
 *   --seed <число>    зерно генератора случайных чисел
 */
#include "protocol.h"

#include <stdlib.h>
#include <ctype.h>
#include <time.h>

/* Состояние одной игровой комнаты */
typedef enum {
    GAME_WAITING = 0,   /* ждем, пока соберется указанное число игроков */
    GAME_ACTIVE = 1,    /* игра идет, игроки отправляют догадки */
    GAME_FINISHED = 2   /* кто-то угадал число; комната ждет, пока остальные узнают итог */
} game_state;

/* Запись об одном подключенном клиенте */
typedef struct {
    int active;                     /* 1 - слот занят */
    int id;                         /* уникальный идентификатор клиента (>= 1) */
    DWORD pid;                      /* PID процесса клиента */
    char name[NAME_MAX_LEN];        /* имя игрока */
    int game_index;                 /* индекс игры в массиве games, или -1 в лобби */
} client_info;

/* Запись об одной игре */
typedef struct {
    int active;                             /* 1 - слот занят */
    char name[NAME_MAX_LEN];                /* имя игры */
    char secret[SECRET_LEN + 1];            /* загаданное 4-значное число */
    int max_players;                        /* сколько игроков должно участвовать */
    int player_count;                       /* сколько игроков сейчас в комнате */
    int player_ids[MAX_PLAYERS_PER_GAME];   /* идентификаторы игроков в комнате */
    game_state state;                       /* WAITING / ACTIVE / FINISHED */
    int attempts;                           /* сколько всего попыток сделано */
    char winner_name[NAME_MAX_LEN];         /* имя победителя (когда state == GAME_FINISHED) */
} game_info;

/* Глобальный описатель события остановки (нужен обработчику Ctrl+C) */
static HANDLE g_stop_event = NULL;

/* Обработчик Ctrl+C / закрытия консоли: выставляет событие остановки вместо резкого убийства */
static BOOL WINAPI console_ctrl_handler(DWORD ctrl_type) {
    if (ctrl_type == CTRL_C_EVENT || ctrl_type == CTRL_BREAK_EVENT || ctrl_type == CTRL_CLOSE_EVENT) {
        if (g_stop_event != NULL) {
            SetEvent(g_stop_event);
        }
        return TRUE;
    }
    return FALSE;
}

/* Проверка, что имя игры или игрока состоит из допустимых символов (латиница, цифры, _ и -) */
static int is_valid_name(const char *str) {
    size_t len;
    if (str == NULL) {
        return 0;
    }
    len = strlen(str);
    if (len == 0 || len >= NAME_MAX_LEN) {
        return 0;
    }
    for (size_t i = 0; i < len; i++) {
        unsigned char ch = (unsigned char)str[i];
        if (!isalnum(ch) && ch != '_' && ch != '-') {
            return 0;
        }
    }
    return 1;
}

/* Простой линейный конгруэнтный генератор (одинаков на всех компиляторах и ОС) */
static unsigned int next_rand(unsigned int *state) {
    *state = (*state) * 1103515245u + 12345u;
    return (*state >> 16) & 0x7FFFu;
}

/* Сгенерировать 4 разные цифры перемешиванием Фишера-Йетса (или взять fixed_secret) */
static void generate_secret(char *out, const char *fixed_secret, unsigned int *rng_state) {
    if (fixed_secret != NULL) {
        memcpy(out, fixed_secret, SECRET_LEN + 1);
        return;
    }
    char digits[10] = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9'};
    for (int i = 9; i > 0; i--) {
        int j = (int)(next_rand(rng_state) % (unsigned int)(i + 1));
        char tmp = digits[i];
        digits[i] = digits[j];
        digits[j] = tmp;
    }
    for (int i = 0; i < SECRET_LEN; i++) {
        out[i] = digits[i];
    }
    out[SECRET_LEN] = '\0';
}

/* Найти индекс клиента по client_id; вернуть -1, если не найден */
static int find_client_by_id(const client_info *clients, int client_id) {
    if (client_id <= 0) {
        return -1;
    }
    for (int i = 0; i < MAX_CLIENTS; i++) {
        if (clients[i].active && clients[i].id == client_id) {
            return i;
        }
    }
    return -1;
}

/* Удалить клиента из его текущей игры; если комната опустела — закрыть комнату */
static void remove_client_from_game(client_info *client, game_info *games) {
    int gi = client->game_index;
    if (gi < 0 || gi >= MAX_GAMES || !games[gi].active) {
        client->game_index = -1;
        return;
    }
    game_info *g = &games[gi];
    for (int i = 0; i < g->player_count; i++) {
        if (g->player_ids[i] == client->id) {
            for (int j = i; j + 1 < g->player_count; j++) {
                g->player_ids[j] = g->player_ids[j + 1];
            }
            g->player_count--;
            break;
        }
    }
    client->game_index = -1;
    if (g->player_count == 0) {
        printf("[server] game '%s' closed (no players left)\n", g->name);
        fflush(stdout);
        g->active = 0;
    }
}

/* Проверить, живы ли процессы всех зарегистрированных клиентов; мертвых убрать */
static void cleanup_dead_clients(client_info *clients, game_info *games) {
    for (int i = 0; i < MAX_CLIENTS; i++) {
        if (!clients[i].active || clients[i].pid == 0) {
            continue;
        }
        HANDLE proc = OpenProcess(SYNCHRONIZE, FALSE, clients[i].pid);
        if (proc == NULL) {
            /* Процесс уже не существует (ERROR_INVALID_PARAMETER) */
            if (GetLastError() == ERROR_INVALID_PARAMETER) {
                printf("[server] client #%d (%s) disconnected unexpectedly\n",
                       clients[i].id, clients[i].name);
                fflush(stdout);
                remove_client_from_game(&clients[i], games);
                clients[i].active = 0;
            }
            continue;
        }
        /* Неблокирующая проверка (таймаут 0): завершился ли процесс */
        if (WaitForSingleObject(proc, 0) == WAIT_OBJECT_0) {
            printf("[server] client #%d (%s) exited unexpectedly\n",
                   clients[i].id, clients[i].name);
            fflush(stdout);
            remove_client_from_game(&clients[i], games);
            clients[i].active = 0;
        }
        CloseHandle(proc);
    }
}

/* Присоединить клиента к уже выбранной игре games[gi] и сформировать ответ */
static void attach_client_to_game(client_info *client, game_info *games, int gi, ipc_response *resp) {
    game_info *g = &games[gi];
    g->player_ids[g->player_count] = client->id;
    g->player_count++;
    client->game_index = gi;

    /* Как только набралось нужное число игроков, игра переходит в активную фазу */
    if (g->state == GAME_WAITING && g->player_count >= g->max_players) {
        g->state = GAME_ACTIVE;
    }

    resp->code = RESP_OK;
    resp->in_game = 1;
    if (g->state == GAME_ACTIVE) {
        snprintf(resp->message, TEXT_MAX_LEN,
                 "Joined game '%s' (%d/%d players). Game started! Enter 4 distinct digits.",
                 g->name, g->player_count, g->max_players);
    } else {
        snprintf(resp->message, TEXT_MAX_LEN,
                 "Joined game '%s' (%d/%d players). Waiting for more players.",
                 g->name, g->player_count, g->max_players);
    }
    printf("[server] client #%d (%s) joined game '%s' (%d/%d)\n",
           client->id, client->name, g->name, g->player_count, g->max_players);
    fflush(stdout);
}

/* Обработка одного запроса клиента и заполнение ответа resp */
static int handle_request(const ipc_request *req, ipc_response *resp,
                          client_info *clients, game_info *games,
                          int *next_client_id, const char *fixed_secret,
                          unsigned int *rng_state) {
    memset(resp, 0, sizeof(ipc_response));
    resp->code = RESP_ERROR;

    /* Перед обработкой убираем клиентов, которые закрыли окно без команды quit */
    cleanup_dead_clients(clients, games);

    /* Команда остановки сервера (используется в автотестах) */
    if (req->command == CMD_SHUTDOWN) {
        resp->code = RESP_OK;
        snprintf(resp->message, TEXT_MAX_LEN, "Server shutting down");
        return 1; /* вернуть 1 -> завершить главный цикл сервера */
    }

    /* Регистрация нового клиента */
    if (req->command == CMD_CONNECT) {
        int slot = -1;
        for (int i = 0; i < MAX_CLIENTS; i++) {
            if (!clients[i].active) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            snprintf(resp->message, TEXT_MAX_LEN, "Error: server is full (max %d clients)", MAX_CLIENTS);
            return 0;
        }
        clients[slot].active = 1;
        clients[slot].id = (*next_client_id)++;
        clients[slot].pid = req->client_pid;
        clients[slot].game_index = -1;
        if (is_valid_name(req->name)) {
            strncpy(clients[slot].name, req->name, NAME_MAX_LEN - 1);
            clients[slot].name[NAME_MAX_LEN - 1] = '\0';
        } else {
            snprintf(clients[slot].name, NAME_MAX_LEN, "player%d", clients[slot].id);
        }

        resp->code = RESP_OK;
        resp->client_id = clients[slot].id;
        snprintf(resp->message, TEXT_MAX_LEN, "Connected as '%s' (id %d)",
                 clients[slot].name, clients[slot].id);
        printf("[server] client #%d (%s, pid %lu) connected\n",
               clients[slot].id, clients[slot].name, (unsigned long)clients[slot].pid);
        fflush(stdout);
        return 0;
    }

    /* Для всех остальных команд клиент должен быть зарегистрирован */
    int ci = find_client_by_id(clients, req->client_id);
    if (ci < 0) {
        snprintf(resp->message, TEXT_MAX_LEN, "Error: unknown client id %d", req->client_id);
        return 0;
    }
    client_info *client = &clients[ci];
    resp->client_id = client->id;
    resp->in_game = (client->game_index >= 0) ? 1 : 0;

    switch (req->command) {
        case CMD_DISCONNECT: {
            remove_client_from_game(client, games);
            printf("[server] client #%d (%s) disconnected\n", client->id, client->name);
            fflush(stdout);
            client->active = 0;
            resp->code = RESP_OK;
            resp->in_game = 0;
            snprintf(resp->message, TEXT_MAX_LEN, "Disconnected");
            break;
        }

        case CMD_CREATE_GAME: {
            if (client->game_index >= 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: leave your current game first");
                break;
            }
            if (!is_valid_name(req->name)) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Error: invalid game name (use letters, digits, '_' or '-')");
                break;
            }
            if (req->value < 1 || req->value > MAX_PLAYERS_PER_GAME) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Error: player count must be between 1 and %d", MAX_PLAYERS_PER_GAME);
                break;
            }
            /* Проверяем, что нет незавершенной игры с таким же именем */
            int duplicate = 0;
            int free_slot = -1;
            for (int i = 0; i < MAX_GAMES; i++) {
                if (games[i].active) {
                    if (games[i].state != GAME_FINISHED && strcmp(games[i].name, req->name) == 0) {
                        duplicate = 1;
                    }
                } else if (free_slot < 0) {
                    free_slot = i;
                }
            }
            if (duplicate) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: game '%s' already exists", req->name);
                break;
            }
            if (free_slot < 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: too many active games (max %d)", MAX_GAMES);
                break;
            }

            game_info *g = &games[free_slot];
            memset(g, 0, sizeof(game_info));
            g->active = 1;
            strncpy(g->name, req->name, NAME_MAX_LEN - 1);
            g->name[NAME_MAX_LEN - 1] = '\0';
            generate_secret(g->secret, fixed_secret, rng_state);
            g->max_players = req->value;
            g->player_count = 1;
            g->player_ids[0] = client->id;
            g->state = (g->max_players == 1) ? GAME_ACTIVE : GAME_WAITING;
            client->game_index = free_slot;

            resp->code = RESP_OK;
            resp->in_game = 1;
            if (g->state == GAME_ACTIVE) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Game '%s' created (1/1 players). Game started! Enter 4 distinct digits.",
                         g->name);
            } else {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Game '%s' created (1/%d players). Waiting for players...",
                         g->name, g->max_players);
            }
            printf("[server] client #%d (%s) created game '%s' (max %d players)\n",
                   client->id, client->name, g->name, g->max_players);
            fflush(stdout);
            break;
        }

        case CMD_JOIN_GAME: {
            if (client->game_index >= 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: leave your current game first");
                break;
            }
            int found = -1;
            for (int i = 0; i < MAX_GAMES; i++) {
                if (games[i].active && games[i].state != GAME_FINISHED &&
                    strcmp(games[i].name, req->name) == 0) {
                    found = i;
                    break;
                }
            }
            if (found < 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: game '%s' not found", req->name);
                break;
            }
            if (games[found].player_count >= games[found].max_players) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: game '%s' is full (%d/%d)",
                         games[found].name, games[found].player_count, games[found].max_players);
                break;
            }
            attach_client_to_game(client, games, found, resp);
            break;
        }

        case CMD_FIND_GAME: {
            /* Автопоиск свободной игры (требование варианта 12): сначала ищем WAITING, затем ACTIVE со свободным местом */
            if (client->game_index >= 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: leave your current game first");
                break;
            }
            int found = -1;
            for (int i = 0; i < MAX_GAMES; i++) {
                if (games[i].active && games[i].state == GAME_WAITING &&
                    games[i].player_count < games[i].max_players) {
                    found = i;
                    break;
                }
            }
            if (found < 0) {
                for (int i = 0; i < MAX_GAMES; i++) {
                    if (games[i].active && games[i].state == GAME_ACTIVE &&
                        games[i].player_count < games[i].max_players) {
                        found = i;
                        break;
                    }
                }
            }
            if (found < 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "No available games found");
                break;
            }
            attach_client_to_game(client, games, found, resp);
            break;
        }

        case CMD_LIST_GAMES: {
            int count = 0;
            size_t pos = 0;
            resp->code = RESP_OK;
            for (int i = 0; i < MAX_GAMES; i++) {
                if (!games[i].active || games[i].state == GAME_FINISHED) {
                    continue;
                }
                const char *st = (games[i].state == GAME_WAITING) ? "waiting" : "active";
                int n = snprintf(resp->message + pos, TEXT_MAX_LEN - pos,
                                 "%s%s (%d/%d, %s)",
                                 (count > 0) ? "\n" : "",
                                 games[i].name, games[i].player_count, games[i].max_players, st);
                if (n > 0 && pos + (size_t)n < TEXT_MAX_LEN) {
                    pos += (size_t)n;
                }
                count++;
            }
            if (count == 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "No active games");
            }
            break;
        }

        case CMD_STATUS: {
            resp->code = RESP_OK;
            if (client->game_index < 0) {
                resp->in_game = 0;
                snprintf(resp->message, TEXT_MAX_LEN, "In lobby (not in a game)");
                break;
            }
            game_info *g = &games[client->game_index];
            if (g->state == GAME_FINISHED) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Game '%s' finished! Winner: %s, secret: %s.",
                         g->name, g->winner_name, g->secret);
                remove_client_from_game(client, games);
                resp->in_game = 0;
                resp->game_finished = 1;
            } else {
                const char *st = (g->state == GAME_WAITING) ? "waiting for players" : "active";
                resp->in_game = 1;
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Game '%s': %s (%d/%d players, %d attempts)",
                         g->name, st, g->player_count, g->max_players, g->attempts);
            }
            break;
        }

        case CMD_LEAVE_GAME: {
            if (client->game_index < 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: you are not in a game");
                break;
            }
            char left_name[NAME_MAX_LEN];
            strncpy(left_name, games[client->game_index].name, NAME_MAX_LEN - 1);
            left_name[NAME_MAX_LEN - 1] = '\0';
            remove_client_from_game(client, games);
            resp->code = RESP_OK;
            resp->in_game = 0;
            snprintf(resp->message, TEXT_MAX_LEN, "Left game '%s'", left_name);
            break;
        }

        case CMD_GUESS: {
            if (client->game_index < 0) {
                snprintf(resp->message, TEXT_MAX_LEN, "Error: join or create a game first");
                break;
            }
            game_info *g = &games[client->game_index];
            if (g->state == GAME_FINISHED) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Game '%s' already finished! Winner: %s, secret: %s.",
                         g->name, g->winner_name, g->secret);
                remove_client_from_game(client, games);
                resp->code = RESP_OK;
                resp->in_game = 0;
                resp->game_finished = 1;
                break;
            }
            if (g->state == GAME_WAITING) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Waiting for more players (%d/%d)", g->player_count, g->max_players);
                break;
            }
            if (!is_valid_number(req->name)) {
                snprintf(resp->message, TEXT_MAX_LEN,
                         "Error: enter %d distinct digits (0-9)", SECRET_LEN);
                break;
            }

            int bulls = 0;
            int cows = 0;
            count_bulls_and_cows(g->secret, req->name, &bulls, &cows);
            g->attempts++;

            resp->code = RESP_OK;
            resp->bulls = bulls;
            resp->cows = cows;

            if (bulls == SECRET_LEN) {
                g->state = GAME_FINISHED;
                strncpy(g->winner_name, client->name, NAME_MAX_LEN - 1);
                g->winner_name[NAME_MAX_LEN - 1] = '\0';
                snprintf(resp->message, TEXT_MAX_LEN,
                         "%s -> %d bull(s), %d cow(s). You won! Secret: %s",
                         req->name, bulls, cows, g->secret);
                printf("[server] client #%d (%s) won game '%s' in %d attempt(s) (secret %s)\n",
                       client->id, client->name, g->name, g->attempts, g->secret);
                fflush(stdout);
                /* Победитель сразу выходит из комнаты; комната закроется, когда узнают остальные */
                remove_client_from_game(client, games);
                resp->in_game = 0;
                resp->game_finished = 1;
            } else {
                resp->in_game = 1;
                snprintf(resp->message, TEXT_MAX_LEN, "%s -> %d bull(s), %d cow(s)",
                         req->name, bulls, cows);
            }
            break;
        }

        default: {
            snprintf(resp->message, TEXT_MAX_LEN, "Error: unknown command %d", req->command);
            break;
        }
    }

    return 0;
}

/* Разбор аргументов командной строки сервера */
static int parse_args(int argc, char **argv, const char **prefix,
                      const char **fixed_secret, unsigned int *rng_state) {
    *prefix = DEFAULT_PREFIX;
    *fixed_secret = NULL;
    *rng_state = (unsigned int)time(NULL) ^ (unsigned int)GetCurrentProcessId();

    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--prefix") == 0) {
            if (i + 1 >= argc || !is_valid_name(argv[i + 1])) {
                fprintf(stderr, "Error: server: invalid --prefix value\n");
                return 1;
            }
            *prefix = argv[++i];
        } else if (strcmp(argv[i], "--secret") == 0) {
            if (i + 1 >= argc || !is_valid_number(argv[i + 1])) {
                fprintf(stderr, "Error: server: --secret must be 4 distinct digits\n");
                return 1;
            }
            *fixed_secret = argv[++i];
        } else if (strcmp(argv[i], "--seed") == 0) {
            if (i + 1 >= argc) {
                fprintf(stderr, "Error: server: missing --seed value\n");
                return 1;
            }
            char *end = NULL;
            unsigned long val = strtoul(argv[++i], &end, 10);
            if (end == NULL || *end != '\0') {
                fprintf(stderr, "Error: server: invalid --seed value\n");
                return 1;
            }
            *rng_state = (unsigned int)val;
        } else {
            fprintf(stderr, "Usage: server [--prefix <name>] [--secret <4digits>] [--seed <num>]\n");
            return 1;
        }
    }
    return 0;
}

int main(int argc, char **argv) {
    const char *prefix = NULL;
    const char *fixed_secret = NULL;
    unsigned int rng_state = 0;

    if (parse_args(argc, argv, &prefix, &fixed_secret, &rng_state) != 0) {
        return 1;
    }

    ipc_context ipc;
    if (ipc_create_server(&ipc, prefix) != 0) {
        return 1;
    }

    /* Регистрируем обработчик Ctrl+C для корректного освобождения разделяемой памяти */
    g_stop_event = ipc.server_stop;
    SetConsoleCtrlHandler(console_ctrl_handler, TRUE);

    static client_info clients[MAX_CLIENTS];
    static game_info games[MAX_GAMES];
    memset(clients, 0, sizeof(clients));
    memset(games, 0, sizeof(games));
    int next_client_id = 1;

    printf("[server] started (prefix '%s', pid %lu). Press Ctrl+C to stop.\n",
           prefix, (unsigned long)GetCurrentProcessId());
    fflush(stdout);

    /* Главный цикл: ждем либо запрос от клиента (req_ready), либо сигнал остановки (server_stop) */
    HANDLE wait_handles[2];
    wait_handles[0] = ipc.req_ready;
    wait_handles[1] = ipc.server_stop;

    int running = 1;
    while (running) {
        /* Таймаут 500 мс позволяет периодически убирать аварийно завершившихся клиентов */
        DWORD res = WaitForMultipleObjects(2, wait_handles, FALSE, 500);
        if (res == WAIT_TIMEOUT) {
            cleanup_dead_clients(clients, games);
            continue;
        }
        if (res == WAIT_OBJECT_0 + 1) {
            break;
        }
        if (res != WAIT_OBJECT_0) {
            ipc_print_error("server", "WaitForMultipleObjects");
            break;
        }

        ipc_request req = ipc.view->request;
        ipc_response resp;
        int should_stop = handle_request(&req, &resp, clients, games,
                                         &next_client_id, fixed_secret, &rng_state);
        ipc.view->response = resp;

        /* Сначала будим клиента с ответом, затем при необходимости останавливаем сервер */
        if (!SetEvent(ipc.resp_ready)) {
            ipc_print_error("server", "SetEvent(resp)");
            break;
        }
        if (should_stop) {
            SetEvent(ipc.server_stop);
            running = 0;
        }
    }

    /* Сигнализируем всем ожидающим клиентам, что сервер завершился */
    SetEvent(ipc.server_stop);
    SetConsoleCtrlHandler(console_ctrl_handler, FALSE);
    g_stop_event = NULL;
    ipc_close(&ipc);

    printf("[server] stopped\n");
    fflush(stdout);
    return 0;
}
