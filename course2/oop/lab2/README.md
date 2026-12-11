# Лабораторная работа № 2 по курсу «Объектно-ориентированное программирование»

М8О-213БВ-25

Козлов Даниил Ильич

Вариант 11 — «Строитель. Отель». Язык Java (совместимость с Java 17).

## Архитектура (паттерн Строитель — вложенный static class Builder)

- `Hotel` — продукт (заданный класс) с приватным конструктором `private Hotel(Builder builder)`, 8 приватными полями, геттерами/сеттерами и собственными методами `calculateStayCost()`, `maxGuests()`, `isLuxury()`, `getInfo()`.
- `Hotel.Builder` — вложенный статический класс (`public static class Builder`) внутри `Hotel`, использующий **только поля отеля** (`name`, `city`, `stars`, `rooms`, `pricePerNight`, `hasPool`, `hasSpa`, `hasConferenceHall`), цепочку методов (`return this`), геттеры/сеттеры и собственные методы `resetOptions()`, `applyResortOptions()`, `applyBusinessOptions()`, `build()`.

## Сборка и проверка

```sh
make            # javac -encoding UTF-8 --release 17 -Xlint:all -Werror  ->  build/classes
make run        # демонстрация (Main)
make test       # Tests + сравнение вывода Main с tests/main_expected.txt
make clean      # удалить build/
```
