/*
 * Лабораторная 4 по ОС, вариант 11, Windows.
 * Тестовая программа №2 (program2.exe): загрузка динамических библиотек во время исполнения
 * с помощью системного интерфейса ОС Windows (LoadLibraryA, GetProcAddress, FreeLibrary),
 * используя ТОЛЬКО относительные пути к библиотекам и сигнатуры контрактов.
 *
 * При сборке program2 НЕ компонуется ни с lib1.dll, ни с lib2.dll (макрос RUNTIME_LOADING
 * скрывает прямые объявления функций в contract.h). В каждый момент времени в адресное
 * пространство процесса загружена ровно одна библиотека: на старте - реализация №1, а по
 * команде "0" текущая DLL выгружается через FreeLibrary и загружается другая через LoadLibraryA.
 *
 * Запуск:
 *   program2                               - ищет lib1.dll и lib2.dll по стандартным относительным путям
 *   program2 <отн_путь_1> <отн_путь_2>     - использует переданные относительные пути к двум DLL
 *
 * Команды со стандартного ввода:
 *   0           - переключить реализацию контрактов (1 -> 2, 2 -> 1)
 *   1 <a> <dx>  - вычислить производную cos(x) в точке a с шагом dx текущей библиотекой
 *   2 <k>       - вычислить число пи по ряду длины k текущей библиотекой
 */

#define RUNTIME_LOADING
#include "contract.h"
#include "input.h"

/* Состояние загруженной в данный момент динамической библиотеки */
typedef struct {
    HMODULE handle;                       /* описатель модуля DLL в ОС (NULL - ничего не загружено) */
    cos_derivative_func cos_derivative;   /* адрес функции cos_derivative из текущей DLL */
    pi_func pi;                           /* адрес функции pi из текущей DLL */
} dynamic_library;

/*
 * Проверить, что путь к библиотеке относительный (условие прямо требует относительные пути).
 * Абсолютные пути Windows начинаются с буквы диска ("C:..."), с '\' или с '/' (включая UNC "\\server\...").
 */
static int is_relative_path(const char *path) {
    if (path == NULL || path[0] == '\0') {
        return 0;
    }
    if (path[0] == '\\' || path[0] == '/') {
        return 0;
    }
    if (((path[0] >= 'A' && path[0] <= 'Z') || (path[0] >= 'a' && path[0] <= 'z')) && path[1] == ':') {
        return 0;
    }
    return 1;
}

/* Выгрузить текущую библиотеку из адресного пространства процесса */
static void unload_library(dynamic_library *lib) {
    if (lib->handle != NULL) {
        if (!FreeLibrary(lib->handle)) {
            DWORD code = GetLastError();
            fprintf(stderr, "Error: program2: FreeLibrary failed (Windows error %lu)\n",
                    (unsigned long)code);
        }
        lib->handle = NULL;
    }
    lib->cos_derivative = NULL;
    lib->pi = NULL;
}

/*
 * Загрузить динамическую библиотеку по относительному пути rel_path через LoadLibraryA
 * и найти в ее таблице экспорта адреса обеих функций контракта через GetProcAddress.
 * Возвращает 0 при успехе, 1 при ошибке (сообщение уже выведено в stderr).
 */
static int load_library_by_path(dynamic_library *lib, const char *rel_path) {
    unload_library(lib);

    HMODULE module = LoadLibraryA(rel_path);
    if (module == NULL) {
        DWORD code = GetLastError();
        fprintf(stderr, "Error: program2: LoadLibrary failed for '%s' (Windows error %lu)\n",
                rel_path, (unsigned long)code);
        return 1;
    }

    FARPROC raw_cos = GetProcAddress(module, COS_DERIVATIVE_NAME);
    if (raw_cos == NULL) {
        DWORD code = GetLastError();
        fprintf(stderr, "Error: program2: symbol '%s' not found in '%s' (Windows error %lu)\n",
                COS_DERIVATIVE_NAME, rel_path, (unsigned long)code);
        FreeLibrary(module);
        return 1;
    }

    FARPROC raw_pi = GetProcAddress(module, PI_NAME);
    if (raw_pi == NULL) {
        DWORD code = GetLastError();
        fprintf(stderr, "Error: program2: symbol '%s' not found in '%s' (Windows error %lu)\n",
                PI_NAME, rel_path, (unsigned long)code);
        FreeLibrary(module);
        return 1;
    }

    /* В C99 FARPROC - указатель на функцию без прототипа; копируем адрес в типизированный
       указатель контракта без нарушения строгих правил приведения типов (-Wpedantic) */
    lib->handle = module;
    memcpy(&lib->cos_derivative, &raw_cos, sizeof(lib->cos_derivative));
    memcpy(&lib->pi, &raw_pi, sizeof(lib->pi));
    return 0;
}

int main(int argc, char *argv[]) {
    /* Относительные пути по умолчанию: LoadLibraryA ищет "lib1.dll" рядом с program2.exe и в текущей папке */
    const char *lib_paths[2] = {"lib1.dll", "lib2.dll"};

    /* Разбор аргументов командной строки: либо 0 аргументов, либо 2 относительных пути */
    if (argc == 1) {
        /* используются относительные имена по умолчанию */
    } else if (argc == 3) {
        if (!is_relative_path(argv[1])) {
            fprintf(stderr, "Error: program2: library path must be relative, got '%s'\n", argv[1]);
            return 1;
        }
        if (!is_relative_path(argv[2])) {
            fprintf(stderr, "Error: program2: library path must be relative, got '%s'\n", argv[2]);
            return 1;
        }
        lib_paths[0] = argv[1];
        lib_paths[1] = argv[2];
    } else {
        fprintf(stderr, "Usage: program2 [<relative path to lib1.dll> <relative path to lib2.dll>]\n");
        return 1;
    }

    /* На старте загружаем реализацию №1; также сразу проверяем, что вторая библиотека доступна?
       Нет: по смыслу динамической подгрузки вторая библиотека загружается только при переключении "0" */
    dynamic_library current = {NULL, NULL, NULL};
    int current_index = 0;   /* 0 - активна реализация №1, 1 - активна реализация №2 */

    if (load_library_by_path(&current, lib_paths[current_index]) != 0) {
        return 1;
    }

    int interactive = is_interactive_console();
    if (interactive) {
        fprintf(stderr, "program2 (runtime loading via LoadLibrary/GetProcAddress, active: library 1)\n");
        fprintf(stderr, "Commands:  0 (switch library)  |  1 <a> <dx>  |  2 <k>  |  Ctrl+Z then Enter to exit\n");
    }

    char *line = NULL;
    size_t capacity = 0;
    int first_line = 1;
    int exit_code = 0;

    while (1) {
        if (interactive) {
            fprintf(stderr, "[lib%d]> ", current_index + 1);
        }
        int eof = 0;
        if (read_command_line(&line, &capacity, &eof, first_line) != 0) {
            fprintf(stderr, "Error: program2: not enough memory\n");
            exit_code = 1;
            break;
        }
        first_line = 0;
        if (eof) {
            break;
        }

        char *words[4];
        size_t word_count = split_words(line, words, 4);
        if (word_count == 0) {
            continue;
        }

        /* Команда 0: выгрузить текущую DLL и загрузить другую реализацию контрактов */
        if (strcmp(words[0], "0") == 0) {
            if (word_count != 1) {
                fprintf(stderr, "Error: program2: command 0 takes no arguments\n");
                continue;
            }
            int next_index = 1 - current_index;
            if (load_library_by_path(&current, lib_paths[next_index]) != 0) {
                exit_code = 1;
                break;
            }
            current_index = next_index;
            printf("Switched to library %d\n", current_index + 1);
            fflush(stdout);
            continue;
        }

        /* Вызов функций идет по указателям, полученным через GetProcAddress */
        execute_contract_command("program2", words, word_count, current.cos_derivative, current.pi);
    }

    free(line);
    unload_library(&current);
    return exit_code;
}
