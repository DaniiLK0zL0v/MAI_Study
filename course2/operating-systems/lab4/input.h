/*
 * Лабораторная 4 по ОС, вариант 11, Windows.
 * Общие вспомогательные функции пользовательского ввода и разбора аргументов
 * для тестовых программ program1 (линковка при компиляции) и program2 (загрузка во время работы).
 *
 * Формат команд пользователя (по одной команде в строке):
 *   0           - переключить реализацию библиотеки (только в program2)
 *   1 <a> <dx>  - вычислить производную cos(x) в точке a с приращением dx
 *   2 <k>       - вычислить приближение числа пи при длине ряда k
 */

#ifndef INPUT_H
#define INPUT_H

#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <ctype.h>
#include <float.h>
#include <limits.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* Начальный размер буфера строки; при нехватке места буфер удваивается через realloc */
#define INITIAL_LINE_CAPACITY 64

/*
 * Проверить, подключен ли стандартный ввод к живой консоли (клавиатуре), а не к файлу/каналу.
 * Подсказки печатаются только при вводе с клавиатуры, чтобы не засорять вывод в автотестах.
 */
static int is_interactive_console(void) {
    HANDLE in_handle = GetStdHandle(STD_INPUT_HANDLE);
    DWORD mode = 0;
    if (in_handle == NULL || in_handle == INVALID_HANDLE_VALUE) {
        return 0;
    }
    return GetConsoleMode(in_handle, &mode) != 0;
}

/*
 * Прочитать одну строку любой длины из stdin в буфер *line (без '\n' в конце).
 * Буфер выделяется динамически и при необходимости растет вдвое.
 * *eof = 1 означает, что достигнут конец ввода и символов больше нет.
 * Возвращает 0 при успехе, 1 при нехватке памяти.
 */
static int read_command_line(char **line, size_t *capacity, int *eof, int is_first_line) {
    if (*line == NULL) {
        *capacity = INITIAL_LINE_CAPACITY;
        *line = (char *)malloc(*capacity);
        if (*line == NULL) {
            return 1;
        }
    }

    size_t length = 0;
    *eof = 0;
    int ch = getchar();
    if (ch == EOF) {
        *eof = 1;
        return 0;
    }

    while (ch != EOF && ch != '\n') {
        if (length + 1 >= *capacity) {
            if (*capacity > SIZE_MAX / 2) {
                return 1;
            }
            size_t new_capacity = (*capacity) * 2;
            char *grown = (char *)realloc(*line, new_capacity);
            if (grown == NULL) {
                return 1;
            }
            *line = grown;
            *capacity = new_capacity;
        }
        (*line)[length] = (char)ch;
        length++;
        ch = getchar();
    }
    (*line)[length] = '\0';

    /* Если входной файл в Windows сохранен в UTF-8 с BOM (EF BB BF), убираем эти 3 байта */
    if (is_first_line && length >= 3 &&
        (unsigned char)(*line)[0] == 0xEF &&
        (unsigned char)(*line)[1] == 0xBB &&
        (unsigned char)(*line)[2] == 0xBF) {
        memmove(*line, *line + 3, length - 3 + 1);
    }
    return 0;
}

/*
 * Разбить строку на слова, разделенные пробельными символами (пробел, табуляция, '\r').
 * После каждого слова в самой строке записывается '\0', в words[] сохраняются указатели
 * на начала первых max_words слов, а возвращается общее число слов в строке.
 */
static size_t split_words(char *line, char **words, size_t max_words) {
    size_t count = 0;
    size_t i = 0;
    while (line[i] != '\0') {
        while (line[i] != '\0' && isspace((unsigned char)line[i])) {
            i++;
        }
        if (line[i] == '\0') {
            break;
        }
        if (count < max_words) {
            words[count] = &line[i];
        }
        count++;
        while (line[i] != '\0' && !isspace((unsigned char)line[i])) {
            i++;
        }
        if (line[i] != '\0') {
            line[i] = '\0';
            i++;
        }
    }
    return count;
}

/*
 * Разобрать вещественное число типа float (поддерживаются обычная и экспоненциальная запись:
 * 0, -1.5, 0.01, 1e-3). Отвергаются мусор на конце, бесконечности (inf), NaN и числа,
 * выходящие по модулю за FLT_MAX. Возвращает 0 при успехе, 1 при ошибке.
 */
static int parse_float_arg(const char *str, float *out_value) {
    if (str == NULL || str[0] == '\0') {
        return 1;
    }
    /* Запрещаем текстовые "inf"/"infinity" и "nan", а также шестнадцатеричную запись 0x... */
    for (size_t i = 0; str[i] != '\0'; i++) {
        char c = str[i];
        if (c == 'x' || c == 'X' || c == 'n' || c == 'N' || c == 'i' || c == 'I') {
            return 1;
        }
    }
    char *end = NULL;
    double value = strtod(str, &end);
    if (end == str || *end != '\0') {
        return 1;
    }
    if (!isfinite(value) || fabs(value) > (double)FLT_MAX) {
        return 1;
    }
    *out_value = (float)value;
    return 0;
}

/*
 * Разобрать длину ряда k - натуральное число типа int (от 1 до INT_MAX).
 * Разбор посимвольный с проверкой переполнения до умножения (без scanf и без errno).
 * Возвращает 0 при успехе, 1 при ошибке.
 */
static int parse_positive_int(const char *str, int *out_value) {
    if (str == NULL || str[0] == '\0') {
        return 1;
    }
    size_t i = 0;
    if (str[i] == '+') {
        i++;
        if (str[i] == '\0') {
            return 1;
        }
    }
    int acc = 0;
    for (; str[i] != '\0'; i++) {
        if (str[i] < '0' || str[i] > '9') {
            return 1;
        }
        int digit = str[i] - '0';
        if (acc > (INT_MAX - digit) / 10) {
            return 1;
        }
        acc = acc * 10 + digit;
    }
    if (acc < 1) {
        return 1;
    }
    *out_value = acc;
    return 0;
}

/*
 * Выполнить одну разобранную команду "1 a dx" или "2 k", используя переданные функции контракта.
 * Так логика проверки аргументов и печати результата одинакова в обеих программах.
 */
static void execute_contract_command(const char *prog_name, char **words, size_t word_count,
                                     cos_derivative_func fn_cos, pi_func fn_pi) {
    if (strcmp(words[0], "1") == 0) {
        if (word_count != 3) {
            fprintf(stderr, "Error: %s: usage: 1 <a> <dx>\n", prog_name);
            return;
        }
        float a = 0.0f;
        float dx = 0.0f;
        if (parse_float_arg(words[1], &a) != 0 || parse_float_arg(words[2], &dx) != 0) {
            fprintf(stderr, "Error: %s: arguments a and dx must be finite float numbers\n", prog_name);
            return;
        }
        if (dx == 0.0f) {
            fprintf(stderr, "Error: %s: step dx must not be zero\n", prog_name);
            return;
        }
        float result = fn_cos(a, dx);
        printf("%.6f\n", (double)result);
        fflush(stdout);
    } else if (strcmp(words[0], "2") == 0) {
        if (word_count != 2) {
            fprintf(stderr, "Error: %s: usage: 2 <k>\n", prog_name);
            return;
        }
        int k = 0;
        if (parse_positive_int(words[1], &k) != 0) {
            fprintf(stderr, "Error: %s: k must be an integer from 1 to %d\n", prog_name, INT_MAX);
            return;
        }
        float result = fn_pi(k);
        printf("%.6f\n", (double)result);
        fflush(stdout);
    } else {
        fprintf(stderr, "Error: %s: unknown command '%s' (use 0, 1 or 2)\n", prog_name, words[0]);
    }
}

#endif
