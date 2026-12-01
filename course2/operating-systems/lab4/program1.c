/*
 * Лабораторная 4 по ОС, вариант 11, Windows.
 * Тестовая программа №1 (program1.exe): использование динамической библиотеки №1 (lib1.dll),
 * подключенной на этапе компиляции (компоновки / linking).
 *
 * Как работает связывание:
 *   При сборке program1 компонуется с библиотекой импорта liblib1.dll.a. В исполняемый файл
 *   записывается таблица импорта (IAT) с именем "lib1.dll" и именами функций "cos_derivative"
 *   и "pi". При запуске процесса системный загрузчик Windows сам находит lib1.dll рядом с
 *   program1.exe, отображает ее в память процесса и подставляет адреса функций еще до входа в main.
 *   Никаких вызовов LoadLibrary / GetProcAddress в коде program1 нет.
 *
 * Команды со стандартного ввода:
 *   1 <a> <dx>  - производная cos(x) в точке a с шагом dx (правая разность из lib1.dll)
 *   2 <k>       - число пи по ряду Лейбница длины k (из lib1.dll)
 *   0           - выводит сообщение об ошибке: переключение доступно только в program2
 */

#include "contract.h"
#include "input.h"

int main(int argc, char *argv[]) {
    (void)argv;
    if (argc != 1) {
        fprintf(stderr, "Error: program1 takes no arguments, enter commands in standard input\n");
        return 1;
    }

    int interactive = is_interactive_console();
    if (interactive) {
        fprintf(stderr, "program1 (compile-time linked with lib1.dll)\n");
        fprintf(stderr, "Commands:  1 <a> <dx>  |  2 <k>  |  Ctrl+Z then Enter to exit\n");
    }

    char *line = NULL;
    size_t capacity = 0;
    int first_line = 1;

    while (1) {
        if (interactive) {
            fprintf(stderr, "> ");
        }
        int eof = 0;
        if (read_command_line(&line, &capacity, &eof, first_line) != 0) {
            fprintf(stderr, "Error: program1: not enough memory\n");
            free(line);
            return 1;
        }
        first_line = 0;
        if (eof) {
            break;
        }

        /* Разбиваем строку на слова (больше 4 слов хранить не нужно: 4-е - уже лишний аргумент) */
        char *words[4];
        size_t word_count = split_words(line, words, 4);
        if (word_count == 0) {
            continue;
        }

        /* Команда 0 в программе №1 не переключает библиотеки: реализация привязана при сборке */
        if (strcmp(words[0], "0") == 0) {
            fprintf(stderr, "Error: program1: switching libraries (command 0) is only supported in program2\n");
            continue;
        }

        /* Вызов функций cos_derivative и pi идет напрямую через таблицу импорта */
        execute_contract_command("program1", words, word_count, cos_derivative, pi);
    }

    free(line);
    return 0;
}
