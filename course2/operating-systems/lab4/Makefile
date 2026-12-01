# platform: windows
# (эта строка - метка для GitHub Actions: лабу собирает и проверяет задача на Windows, а не на Linux)
#
# Сборка на Windows в Git Bash или MSYS2 компилятором zig cc (или gcc из MinGW: make CC=gcc).
# Все DLL и exe собираются в папку build/:
#   lib1.dll, lib2.dll  - две динамические библиотеки с реализациями контрактов варианта 11
#   program1.exe        - связывание с lib1.dll на этапе компиляции (через библиотеку импорта)
#   program2.exe        - загрузка lib1.dll и lib2.dll во время исполнения (LoadLibrary/GetProcAddress)
#
# Команды:
#   make           - собрать библиотеки и обе программы
#   make test      - собрать и запустить все тесты
#   make memcheck  - собрать и запустить все тесты под Dr. Memory (ошибки памяти и утечки)
#   make clean     - удалить папку build/

CC = zig cc
# -fno-sanitize=undefined: без него zig добавляет проверку UB, и Dr. Memory видит ложные ошибки
CFLAGS = -std=c99 -Wall -Wextra -Wpedantic -g -fno-sanitize=undefined

LIBS = build/lib1.dll build/lib2.dll
PROGS = build/program1.exe build/program2.exe

all: $(LIBS) $(PROGS)

# Сборка динамических библиотек; для lib1 также создается библиотека импорта build/liblib1.dll.a,
# с которой на этапе компоновки связывается program1.exe
build/lib1.dll: lib1.c contract.h | build
	$(CC) $(CFLAGS) -shared -o build/lib1.dll lib1.c -Wl,--out-implib,build/liblib1.dll.a

build/lib2.dll: lib2.c contract.h | build
	$(CC) $(CFLAGS) -shared -o build/lib2.dll lib2.c

# Программа №1 связывается с библиотекой импорта lib1 на этапе компиляции
build/program1.exe: program1.c contract.h input.h build/lib1.dll | build
	$(CC) $(CFLAGS) -o $@ program1.c build/liblib1.dll.a

# Программа №2 НЕ связывается ни с одной из наших DLL на этапе компиляции
build/program2.exe: program2.c contract.h input.h | build
	$(CC) $(CFLAGS) -o $@ program2.c

build:
	mkdir -p build

test: all
	bash ./run_tests.sh

memcheck: all
	bash ./run_tests.sh --memcheck

clean:
	rm -rf build

.PHONY: all test memcheck clean
