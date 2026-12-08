/*
 * Курсовой проект по ОС, вариант 12, Windows.
 * Общий протокол обмена между server.exe и client.exe через отображаемую в память область
 * (memory map: CreateFileMappingA / OpenFileMappingA / MapViewOfFile) и объекты синхронизации WinAPI.
 *
 * Как устроено взаимодействие:
 *   Сервер создает:
 *     1) область разделяемой памяти (shared_ipc) с буфером запроса и буфером ответа;
 *     2) мьютекс client_lock — чтобы в один момент запрос отправлял только один клиент;
 *     3) событие req_ready   — клиент будит сервер: "запрос записан";
 *     4) событие resp_ready  — сервер будит клиента: "ответ готов";
 *     5) событие server_stop — сервер сигнализирует всем клиентам о завершении работы.
 *
 * Цикл одного запроса клиента:
 *   захватить client_lock -> записать request -> SetEvent(req_ready) ->
 *   ждать resp_ready (или server_stop) -> прочитать response -> ReleaseMutex(client_lock).
 *
 * Цикл сервера:
 *   ждать req_ready (или server_stop) -> обработать request -> записать response ->
 *   SetEvent(resp_ready).
 *
 * Все имена объектов ОС начинаются с "Local\os_cp_<prefix>_...".
 * Префикс по умолчанию — "bulls_cows", его можно задать ключом --prefix (удобно для тестов).
 */
#ifndef PROTOCOL_H
#define PROTOCOL_H

#include <windows.h>
#include <stdio.h>
#include <string.h>

/* Префикс имен объектов ОС по умолчанию */
#define DEFAULT_PREFIX "bulls_cows"

/* Длина загаданного числа в игре "Быки и коровы" (4 разные цифры) */
#define SECRET_LEN 4

/* Ограничения на размеры строк и таблиц */
#define OBJ_NAME_SIZE 128
#define NAME_MAX_LEN 32
#define TEXT_MAX_LEN 512
#define MAX_GAMES 16
#define MAX_CLIENTS 32
#define MAX_PLAYERS_PER_GAME 8

/* Таймаут ожидания ответа от сервера (в миллисекундах) */
#define IPC_TIMEOUT_MS 5000

/* Коды команд от клиента к серверу */
typedef enum {
    CMD_NONE = 0,
    CMD_CONNECT,        /* регистрация клиента на сервере (получение client_id) */
    CMD_DISCONNECT,     /* корректный выход клиента (освобождение слота и выход из игры) */
    CMD_CREATE_GAME,    /* создать игру: name = имя игры, value = число игроков */
    CMD_JOIN_GAME,      /* войти в игру по имени: name = имя игры */
    CMD_FIND_GAME,      /* автопоиск свободной игры (требование варианта 12) */
    CMD_LIST_GAMES,     /* список существующих игр */
    CMD_GUESS,          /* попытка угадать число: name = 4 цифры */
    CMD_STATUS,         /* узнать текущее состояние своей игры */
    CMD_LEAVE_GAME,     /* выйти из текущей игры, оставаясь подключенным к серверу */
    CMD_SHUTDOWN        /* служебная команда остановки сервера (для автоматических тестов) */
} command_type;

/* Коды результата обработки запроса */
typedef enum {
    RESP_OK = 0,        /* команда выполнена успешно */
    RESP_ERROR = 1      /* ошибка (неверные аргументы, игра занята/не найдена и т.п.) */
} response_code;

/* Запрос от клиента к серверу (лежит в разделяемой памяти) */
typedef struct {
    int command;                /* значение из command_type */
    int client_id;              /* идентификатор клиента (0 при CMD_CONNECT) */
    DWORD client_pid;           /* PID процесса клиента (для отслеживания аварийного выхода) */
    int value;                  /* числовой параметр (например, max_players при создании игры) */
    char name[NAME_MAX_LEN];    /* строковый параметр (имя игрока, имя игры или догадка) */
} ipc_request;

/* Ответ от сервера клиенту (лежит в разделяемой памяти) */
typedef struct {
    int code;                   /* RESP_OK или RESP_ERROR */
    int client_id;              /* назначенный client_id (при CMD_CONNECT) */
    int in_game;                /* 1 - клиент сейчас в активной/ожидающей игре, 0 - в лобби */
    int game_finished;          /* 1 - игра завершилась (победа одного из игроков) */
    int bulls;                  /* число "быков" (только для CMD_GUESS) */
    int cows;                   /* число "коров" (только для CMD_GUESS) */
    char message[TEXT_MAX_LEN]; /* текстовое сообщение для вывода пользователю */
} ipc_response;

/* Вся структура, отображаемая в разделяемую память */
typedef struct {
    DWORD server_pid;           /* PID сервера */
    ipc_request request;        /* текущий запрос клиента */
    ipc_response response;      /* ответ сервера на этот запрос */
} shared_ipc;

/* Описатели IPC-объектов в одном процессе (сервере или клиенте) */
typedef struct {
    HANDLE mapping;             /* объект разделяемой памяти (CreateFileMappingA / OpenFileMappingA) */
    shared_ipc *view;           /* указатель на отображенную память (MapViewOfFile) */
    HANDLE client_lock;         /* мьютекс очереди клиентов */
    HANDLE req_ready;           /* событие: запрос от клиента готов */
    HANDLE resp_ready;          /* событие: ответ от сервера готов */
    HANDLE server_stop;         /* событие: сервер завершает работу */
} ipc_context;

/* Печать ошибки системного вызова WinAPI */
static inline void ipc_print_error(const char *who, const char *what) {
    fprintf(stderr, "Error: %s: %s failed (Windows error %lu)\n",
            who, what, (unsigned long)GetLastError());
}

/* Сформировать имя объекта ОС: "Local\os_cp_<prefix>_<suffix>" */
static inline int ipc_make_name(char *out, const char *prefix, const char *suffix) {
    int written = snprintf(out, OBJ_NAME_SIZE, "Local\\os_cp_%s_%s", prefix, suffix);
    return (written < 0 || written >= OBJ_NAME_SIZE) ? 1 : 0;
}

/* Обнулить все поля контекста (такой контекст безопасно закрывать в любой момент) */
static inline void ipc_init(ipc_context *ctx) {
    ctx->mapping = NULL;
    ctx->view = NULL;
    ctx->client_lock = NULL;
    ctx->req_ready = NULL;
    ctx->resp_ready = NULL;
    ctx->server_stop = NULL;
}

/* Закрыть отображение памяти и все описатели объектов ОС */
static inline void ipc_close(ipc_context *ctx) {
    if (ctx->view != NULL) {
        UnmapViewOfFile(ctx->view);
        ctx->view = NULL;
    }
    if (ctx->mapping != NULL) {
        CloseHandle(ctx->mapping);
        ctx->mapping = NULL;
    }
    if (ctx->client_lock != NULL) {
        CloseHandle(ctx->client_lock);
        ctx->client_lock = NULL;
    }
    if (ctx->req_ready != NULL) {
        CloseHandle(ctx->req_ready);
        ctx->req_ready = NULL;
    }
    if (ctx->resp_ready != NULL) {
        CloseHandle(ctx->resp_ready);
        ctx->resp_ready = NULL;
    }
    if (ctx->server_stop != NULL) {
        CloseHandle(ctx->server_stop);
        ctx->server_stop = NULL;
    }
}

/*
 * Создать все IPC-объекты (вызывает сервер).
 * Возвращает 0 при успехе, 1 при ошибке.
 */
static inline int ipc_create_server(ipc_context *ctx, const char *prefix) {
    char obj_name[OBJ_NAME_SIZE];
    ipc_init(ctx);

    if (ipc_make_name(obj_name, prefix, "shm") != 0) {
        fprintf(stderr, "Error: server: prefix is too long\n");
        return 1;
    }
    /* INVALID_HANDLE_VALUE - разделяемая память в ОЗУ / файле подкачки без файла на диске */
    ctx->mapping = CreateFileMappingA(INVALID_HANDLE_VALUE, NULL, PAGE_READWRITE,
                                      0, (DWORD)sizeof(shared_ipc), obj_name);
    if (ctx->mapping == NULL) {
        ipc_print_error("server", "CreateFileMapping");
        return 1;
    }
    if (GetLastError() == ERROR_ALREADY_EXISTS) {
        fprintf(stderr, "Error: server: another server with prefix '%s' is already running\n", prefix);
        ipc_close(ctx);
        return 1;
    }

    ctx->view = (shared_ipc *)MapViewOfFile(ctx->mapping, FILE_MAP_ALL_ACCESS, 0, 0, 0);
    if (ctx->view == NULL) {
        ipc_print_error("server", "MapViewOfFile");
        ipc_close(ctx);
        return 1;
    }
    memset(ctx->view, 0, sizeof(shared_ipc));
    ctx->view->server_pid = GetCurrentProcessId();

    /* Мьютекс для последовательного доступа клиентов к буферу запроса */
    if (ipc_make_name(obj_name, prefix, "lock") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->client_lock = CreateMutexA(NULL, FALSE, obj_name);
    if (ctx->client_lock == NULL) {
        ipc_print_error("server", "CreateMutex");
        ipc_close(ctx);
        return 1;
    }

    /* Автосбрасываемое событие: клиент записал запрос */
    if (ipc_make_name(obj_name, prefix, "req") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->req_ready = CreateEventA(NULL, FALSE, FALSE, obj_name);
    if (ctx->req_ready == NULL) {
        ipc_print_error("server", "CreateEvent(req)");
        ipc_close(ctx);
        return 1;
    }

    /* Автосбрасываемое событие: сервер записал ответ */
    if (ipc_make_name(obj_name, prefix, "resp") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->resp_ready = CreateEventA(NULL, FALSE, FALSE, obj_name);
    if (ctx->resp_ready == NULL) {
        ipc_print_error("server", "CreateEvent(resp)");
        ipc_close(ctx);
        return 1;
    }

    /* Событие с ручным сбросом: сервер завершает работу (будит всех клиентов сразу) */
    if (ipc_make_name(obj_name, prefix, "stop") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->server_stop = CreateEventA(NULL, TRUE, FALSE, obj_name);
    if (ctx->server_stop == NULL) {
        ipc_print_error("server", "CreateEvent(stop)");
        ipc_close(ctx);
        return 1;
    }

    return 0;
}

/*
 * Открыть IPC-объекты, созданные сервером (вызывает клиент).
 * Возвращает 0 при успехе, 1 при ошибке.
 */
static inline int ipc_open_client(ipc_context *ctx, const char *prefix) {
    char obj_name[OBJ_NAME_SIZE];
    ipc_init(ctx);

    if (ipc_make_name(obj_name, prefix, "shm") != 0) {
        fprintf(stderr, "Error: client: prefix is too long\n");
        return 1;
    }
    ctx->mapping = OpenFileMappingA(FILE_MAP_ALL_ACCESS, FALSE, obj_name);
    if (ctx->mapping == NULL) {
        fprintf(stderr, "Error: client: cannot connect to server (prefix '%s', Windows error %lu)\n",
                prefix, (unsigned long)GetLastError());
        return 1;
    }

    ctx->view = (shared_ipc *)MapViewOfFile(ctx->mapping, FILE_MAP_ALL_ACCESS, 0, 0, 0);
    if (ctx->view == NULL) {
        ipc_print_error("client", "MapViewOfFile");
        ipc_close(ctx);
        return 1;
    }

    if (ipc_make_name(obj_name, prefix, "lock") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->client_lock = OpenMutexA(SYNCHRONIZE | MUTEX_MODIFY_STATE, FALSE, obj_name);
    if (ctx->client_lock == NULL) {
        ipc_print_error("client", "OpenMutex");
        ipc_close(ctx);
        return 1;
    }

    if (ipc_make_name(obj_name, prefix, "req") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->req_ready = OpenEventA(EVENT_MODIFY_STATE | SYNCHRONIZE, FALSE, obj_name);
    if (ctx->req_ready == NULL) {
        ipc_print_error("client", "OpenEvent(req)");
        ipc_close(ctx);
        return 1;
    }

    if (ipc_make_name(obj_name, prefix, "resp") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->resp_ready = OpenEventA(SYNCHRONIZE, FALSE, obj_name);
    if (ctx->resp_ready == NULL) {
        ipc_print_error("client", "OpenEvent(resp)");
        ipc_close(ctx);
        return 1;
    }

    if (ipc_make_name(obj_name, prefix, "stop") != 0) {
        ipc_close(ctx);
        return 1;
    }
    ctx->server_stop = OpenEventA(SYNCHRONIZE, FALSE, obj_name);
    if (ctx->server_stop == NULL) {
        ipc_print_error("client", "OpenEvent(stop)");
        ipc_close(ctx);
        return 1;
    }

    return 0;
}

/*
 * Отправить запрос на сервер и дождаться ответа (вызывает клиент).
 * Возвращает 0 при успехе, 1 если сервер остановлен или не отвечает.
 */
static inline int ipc_call(ipc_context *ctx, const ipc_request *req, ipc_response *resp) {
    HANDLE lock_wait[2];
    HANDLE resp_wait[2];
    DWORD wait_res;

    lock_wait[0] = ctx->client_lock;
    lock_wait[1] = ctx->server_stop;

    /* Ждем либо освобождения мьютекса, либо остановки сервера */
    wait_res = WaitForMultipleObjects(2, lock_wait, FALSE, IPC_TIMEOUT_MS);
    if (wait_res != WAIT_OBJECT_0 && wait_res != WAIT_ABANDONED_0) {
        if (wait_res == WAIT_OBJECT_0 + 1) {
            fprintf(stderr, "Error: client: server has stopped\n");
        } else {
            fprintf(stderr, "Error: client: timeout waiting for server lock\n");
        }
        return 1;
    }

    /* Записываем запрос в разделяемую память и будим сервер */
    ctx->view->request = *req;
    if (!SetEvent(ctx->req_ready)) {
        ipc_print_error("client", "SetEvent(req)");
        ReleaseMutex(ctx->client_lock);
        return 1;
    }

    /* Ждем ответ сервера или его остановку */
    resp_wait[0] = ctx->resp_ready;
    resp_wait[1] = ctx->server_stop;
    wait_res = WaitForMultipleObjects(2, resp_wait, FALSE, IPC_TIMEOUT_MS);
    if (wait_res != WAIT_OBJECT_0) {
        if (wait_res == WAIT_OBJECT_0 + 1) {
            fprintf(stderr, "Error: client: server stopped while processing request\n");
        } else {
            fprintf(stderr, "Error: client: timeout waiting for server response\n");
        }
        ReleaseMutex(ctx->client_lock);
        return 1;
    }

    /* Забираем ответ из разделяемой памяти и освобождаем мьютекс для других клиентов */
    *resp = ctx->view->response;
    ReleaseMutex(ctx->client_lock);
    return 0;
}

/* Проверка корректности 4-значного числа с различными цифрами (например, "0429") */
static inline int is_valid_number(const char *str) {
    int used[10] = {0};
    if (str == NULL || strlen(str) != SECRET_LEN) {
        return 0;
    }
    for (int i = 0; i < SECRET_LEN; i++) {
        if (str[i] < '0' || str[i] > '9') {
            return 0;
        }
        int digit = str[i] - '0';
        if (used[digit]) {
            return 0;
        }
        used[digit] = 1;
    }
    return 1;
}

/* Подсчет числа "быков" (совпала цифра и позиция) и "коров" (цифра есть, но на другом месте) */
static inline void count_bulls_and_cows(const char *secret, const char *guess, int *bulls, int *cows) {
    int b = 0;
    int c = 0;
    for (int i = 0; i < SECRET_LEN; i++) {
        if (guess[i] == secret[i]) {
            b++;
        } else {
            for (int j = 0; j < SECRET_LEN; j++) {
                if (guess[i] == secret[j]) {
                    c++;
                    break;
                }
            }
        }
    }
    *bulls = b;
    *cows = c;
}

#endif
