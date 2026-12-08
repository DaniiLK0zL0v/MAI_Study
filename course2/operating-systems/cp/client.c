/*
 * Курсовой проект по ОС, вариант 12, Windows.
 * Консольный клиент игры "Быки и коровы" (угадывание 4-значного числа с различными цифрами).
 *
 * Подключается к запущенному server.exe через отображаемую в память область (memory map:
 * OpenFileMappingA / MapViewOfFile) и объекты синхронизации WinAPI.
 *
 * Запуск:
 *   client.exe [--prefix <имя>] [--name <логин>]
 *
 * Команды в интерактивном режиме (и при подаче сценария на stdin):
 *   create <game_name> <players>  - создать игру на указанное число игроков (1..8)
 *   join <game_name>              - присоединиться к существующей игре по имени
 *   find                          - автопоиск свободной игры на сервере
 *   list                          - показать список открытых игр
 *   guess <4digits>               - сделать попытку угадать число (в игре можно просто ввести <4digits>)
 *   status                        - проверить состояние текущей игры
 *   leave                         - выйти из текущей игры в лобби
 *   help                          - справка по командам
 *   quit                          - отключиться от сервера и выйти
 *   shutdown                      - остановить сервер (служебная команда для автотестов)
 */
#include "protocol.h"

#include <stdlib.h>
#include <ctype.h>

#define LINE_BUF_SIZE 256

/* Печать краткой справки по командам */
static void print_help(void) {
    printf("Commands:\n");
    printf("  create <name> <players>  create a new game (1..%d players)\n", MAX_PLAYERS_PER_GAME);
    printf("  join <name>              join an existing game by name\n");
    printf("  find                     find and join any available game\n");
    printf("  list                     list active and waiting games\n");
    printf("  guess <4digits>          make a guess (or just type 4 digits in game)\n");
    printf("  status                   show current game status\n");
    printf("  leave                    leave current game\n");
    printf("  help                     show this help\n");
    printf("  quit                     disconnect and exit\n");
    fflush(stdout);
}

/* Разбор аргументов командной строки клиента */
static int parse_args(int argc, char **argv, const char **prefix, const char **player_name) {
    *prefix = DEFAULT_PREFIX;
    *player_name = "";

    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--prefix") == 0) {
            if (i + 1 >= argc || argv[i + 1][0] == '\0') {
                fprintf(stderr, "Error: client: missing --prefix value\n");
                return 1;
            }
            *prefix = argv[++i];
        } else if (strcmp(argv[i], "--name") == 0) {
            if (i + 1 >= argc || argv[i + 1][0] == '\0') {
                fprintf(stderr, "Error: client: missing --name value\n");
                return 1;
            }
            *player_name = argv[++i];
        } else {
            fprintf(stderr, "Usage: client [--prefix <name>] [--name <player>]\n");
            return 1;
        }
    }
    return 0;
}

/* Безопасный разбор целого числа (без мусора на конце) */
static int parse_int(const char *str, int *out) {
    if (str == NULL || *str == '\0') {
        return 0;
    }
    char *end = NULL;
    long val = strtol(str, &end, 10);
    if (end == str || *end != '\0' || val < -1000000L || val > 1000000L) {
        return 0;
    }
    *out = (int)val;
    return 1;
}

/* Разбить строку на максимум 3 слова (токена), разделенных пробелами/табуляцией */
static int split_tokens(char *line, char *tokens[3]) {
    int count = 0;
    char *p = line;
    while (*p != '\0' && count < 3) {
        while (*p != '\0' && isspace((unsigned char)*p)) {
            p++;
        }
        if (*p == '\0') {
            break;
        }
        tokens[count++] = p;
        while (*p != '\0' && !isspace((unsigned char)*p)) {
            p++;
        }
        if (*p != '\0') {
            *p = '\0';
            p++;
        }
    }
    return count;
}

int main(int argc, char **argv) {
    const char *prefix = NULL;
    const char *player_name = NULL;

    if (parse_args(argc, argv, &prefix, &player_name) != 0) {
        return 1;
    }

    ipc_context ipc;
    if (ipc_open_client(&ipc, prefix) != 0) {
        return 1;
    }

    /* Регистрируемся на сервере и получаем свой client_id */
    ipc_request req;
    ipc_response resp;
    memset(&req, 0, sizeof(req));
    req.command = CMD_CONNECT;
    req.client_pid = GetCurrentProcessId();
    strncpy(req.name, player_name, NAME_MAX_LEN - 1);
    req.name[NAME_MAX_LEN - 1] = '\0';

    if (ipc_call(&ipc, &req, &resp) != 0) {
        ipc_close(&ipc);
        return 1;
    }
    if (resp.code != RESP_OK) {
        fprintf(stderr, "%s\n", resp.message);
        ipc_close(&ipc);
        return 1;
    }

    int client_id = resp.client_id;
    int in_game = resp.in_game;
    int server_stopped = 0;

    printf("%s\n", resp.message);
    fflush(stdout);

    /* Основной цикл чтения команд пользователя со стандартного ввода */
    char line[LINE_BUF_SIZE];
    while (fgets(line, sizeof(line), stdin) != NULL) {
        /* Пропускаем возможный UTF-8 BOM в начале первой строки */
        char *start = line;
        if ((unsigned char)start[0] == 0xEF &&
            (unsigned char)start[1] == 0xBB &&
            (unsigned char)start[2] == 0xBF) {
            start += 3;
        }

        char *tokens[3] = {NULL, NULL, NULL};
        int ntok = split_tokens(start, tokens);
        if (ntok == 0) {
            continue;
        }

        const char *cmd = tokens[0];
        if (strcmp(cmd, "help") == 0) {
            print_help();
            continue;
        }

        memset(&req, 0, sizeof(req));
        req.client_id = client_id;
        req.client_pid = GetCurrentProcessId();

        if (strcmp(cmd, "quit") == 0 || strcmp(cmd, "exit") == 0) {
            break;
        } else if (strcmp(cmd, "create") == 0) {
            int max_players = 0;
            if (ntok < 3 || !parse_int(tokens[2], &max_players)) {
                printf("Error: usage: create <game_name> <players>\n");
                fflush(stdout);
                continue;
            }
            req.command = CMD_CREATE_GAME;
            strncpy(req.name, tokens[1], NAME_MAX_LEN - 1);
            req.name[NAME_MAX_LEN - 1] = '\0';
            req.value = max_players;
        } else if (strcmp(cmd, "join") == 0) {
            if (ntok < 2) {
                printf("Error: usage: join <game_name>\n");
                fflush(stdout);
                continue;
            }
            req.command = CMD_JOIN_GAME;
            strncpy(req.name, tokens[1], NAME_MAX_LEN - 1);
            req.name[NAME_MAX_LEN - 1] = '\0';
        } else if (strcmp(cmd, "find") == 0) {
            req.command = CMD_FIND_GAME;
        } else if (strcmp(cmd, "list") == 0) {
            req.command = CMD_LIST_GAMES;
        } else if (strcmp(cmd, "status") == 0) {
            req.command = CMD_STATUS;
        } else if (strcmp(cmd, "leave") == 0) {
            req.command = CMD_LEAVE_GAME;
        } else if (strcmp(cmd, "guess") == 0) {
            if (ntok < 2) {
                printf("Error: usage: guess <4digits>\n");
                fflush(stdout);
                continue;
            }
            req.command = CMD_GUESS;
            strncpy(req.name, tokens[1], NAME_MAX_LEN - 1);
            req.name[NAME_MAX_LEN - 1] = '\0';
        } else if (strcmp(cmd, "shutdown") == 0) {
            req.command = CMD_SHUTDOWN;
        } else if (in_game && ntok == 1 && is_valid_number(cmd)) {
            /* Удобный ввод в процессе игры: достаточно набрать 4 цифры без слова guess */
            req.command = CMD_GUESS;
            strncpy(req.name, cmd, NAME_MAX_LEN - 1);
            req.name[NAME_MAX_LEN - 1] = '\0';
        } else {
            printf("Error: unknown command '%s' (type 'help')\n", cmd);
            fflush(stdout);
            continue;
        }

        if (ipc_call(&ipc, &req, &resp) != 0) {
            server_stopped = 1;
            break;
        }
        in_game = resp.in_game;
        printf("%s\n", resp.message);
        fflush(stdout);

        if (req.command == CMD_SHUTDOWN) {
            server_stopped = 1;
            break;
        }
    }

    /* Корректно отключаемся от сервера, если он еще работает */
    if (!server_stopped) {
        memset(&req, 0, sizeof(req));
        req.command = CMD_DISCONNECT;
        req.client_id = client_id;
        req.client_pid = GetCurrentProcessId();
        if (ipc_call(&ipc, &req, &resp) == 0) {
            printf("%s\n", resp.message);
            fflush(stdout);
        }
    }

    ipc_close(&ipc);
    return server_stopped && (req.command != CMD_SHUTDOWN) ? 1 : 0;
}
