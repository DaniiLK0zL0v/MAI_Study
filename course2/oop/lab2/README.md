# Лабораторная работа № 2 по курсу «Объектно-ориентированное программирование»

М8О-213БВ-25

Козлов Даниил Ильич

Вариант 11 — «Строитель. Отель». Язык Java (совместимость с Java 17).

## Задание

Реализовать несколько классов для демонстрации структуры порождающего паттерна («Строитель») вокруг заданного класса («Отель»).
Каждый класс должен содержать не менее 3 собственных атрибутов и не менее 3 собственных методов (геттеры и сеттеры обязательны и в число методов не входят).
Структура должна быть логически корректной и соответствовать принципам SOLID.

## Архитектура (паттерн Строитель)

```
HotelDirector  ──(использует)──▶  «interface» HotelBuilder
                                         ▲
                      ┌──────────────────┴──────────────────┐
             ResortHotelBuilder                    BusinessHotelBuilder
                      │                                     │
                      └──────────(создают)──────────────────┘
                                         ▼
                                       Hotel
```

| Класс / интерфейс | Роль в паттерне | Собственные атрибуты | Собственные методы (без геттеров и сеттеров) |
|---|---|---|---|
| `Hotel` | Продукт (заданный класс) | `name`, `city`, `hotelType`, `stars`, `roomCount`, `basePricePerNightCents`, `hasPool`, `hasConferenceHall`, `hasSpa`, `freeWifi` | `countAmenities()`, `calculateStayCost()`, `estimateMaxGuests()`, `isLuxury()`, `getSummary()` |
| `HotelBuilder` | Абстрактный строитель (интерфейс) | — | `reset()`, `setLocation()`, `setCategory()`, `buildPool()`, `buildConferenceHall()`, `buildSpa()`, `enableWifi()`, `getBuilderType()`, `build()` |
| `ResortHotelBuilder` | Конкретный строитель (курортный отель) | `hotel`, `defaultCity`, `resortTaxPercent`, `beachAccessIncluded`, `builtCount` | методы `HotelBuilder`, `applyResortMarkup()`, `resetStatistics()`, `getStatusReport()` |
| `BusinessHotelBuilder` | Конкретный строитель (бизнес-отель) | `hotel`, `defaultCity`, `conferenceSeats`, `airportTransfer`, `builtCount` | методы `HotelBuilder`, `calculateAdjustedPrice()`, `resetStatistics()`, `getStatusReport()` |
| `HotelDirector` | Директор | `builder`, `directorName`, `projectsCompleted`, `totalNightlyRate` | `buildEconomyHotel()`, `buildStandardHotel()`, `buildLuxuryHotel()`, `resetStats()`, `getDirectorStats()` |

Вспомогательный класс `Money` форматирует суммы в копейках (`long`) в строку вида `"15000.50"` с использованием `Locale.ROOT`.

## Соблюдение SOLID

- **SRP (Единственная ответственность)**: `Hotel` отвечает за данные и расчёты отеля; конкретные строители — только за пошаговую сборку своего типа отеля; `HotelDirector` — за стандартные сценарии сборки.
- **OCP (Открытость/закрытость)**: новый тип отеля (например, `BoutiqueHotelBuilder`) добавляется реализацией `HotelBuilder` без изменения `HotelDirector` и `Hotel`.
- **LSP (Подстановка Лисков)**: любой `HotelBuilder` свободно подставляется в `HotelDirector` и возвращает корректный `Hotel`.
- **ISP (Разделение интерфейсов)**: интерфейс `HotelBuilder` содержит только методы пошаговой сборки отеля.
- **DIP (Инверсия зависимостей)**: `HotelDirector` зависит от абстракции `HotelBuilder`, а не от конкретных классов строителей.

## Сборка и проверка

Нужен JDK 17 или новее.

```sh
make            # javac -encoding UTF-8 --release 17 -Xlint:all -Werror  ->  build/classes
make run        # демонстрация (Main)
make test       # Tests + сравнение вывода Main с tests/main_expected.txt
make clean      # удалить build/
```
