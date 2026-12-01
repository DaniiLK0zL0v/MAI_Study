/*
 * Лабораторная 4 по ОС, вариант 11, Windows.
 * Общий заголовок контрактов динамических библиотек:
 *   1) float cos_derivative(float a, float dx) - производная cos(x) в точке a с шагом dx;
 *   2) float pi(int k)                         - приближение числа пи по ряду длины k.
 *
 * Этот файл подключается в трех режимах:
 *   1) Сборка самой библиотеки (lib1.c, lib2.c определяют BUILDING_DLL):
 *      функции помечаются __declspec(dllexport) - компоновщик заносит их имена в таблицу
 *      экспорта DLL, чтобы их могли найти другие программы.
 *   2) Сборка программы №1 (program1.c, обычное подключение):
 *      функции помечаются __declspec(dllimport) - программа вызывает их напрямую, а
 *      компоновщик связывает вызовы с таблицей импорта через библиотеку импорта (.dll.a).
 *   3) Сборка программы №2 (program2.c определяет RUNTIME_LOADING):
 *      объявления функций скрыты, доступны только типы указателей на функции (контракты)
 *      и имена символов для поиска через LoadLibraryA и GetProcAddress во время работы.
 */

#ifndef CONTRACT_H
#define CONTRACT_H

/* Типы указателей на функции контракта (нужны программе №2 при загрузке во время работы) */
typedef float (*cos_derivative_func)(float a, float dx);
typedef float (*pi_func)(int k);

/* Имена экспортируемых функций в таблице символов DLL */
#define COS_DERIVATIVE_NAME "cos_derivative"
#define PI_NAME             "pi"

/* Прямые объявления функций - только для самих библиотек и программы №1 (связывание при сборке) */
#ifndef RUNTIME_LOADING
#ifdef BUILDING_DLL
#define CONTRACT_API __declspec(dllexport)
#else
#define CONTRACT_API __declspec(dllimport)
#endif

CONTRACT_API float cos_derivative(float a, float dx);
CONTRACT_API float pi(int k);
#endif

#endif
