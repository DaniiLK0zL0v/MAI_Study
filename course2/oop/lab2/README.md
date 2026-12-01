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
HotelDirector  ──(использует)──▶  «abstract» HotelBuilder
                                           ▲
                        ┌──────────────────┴──────────────────┐
               ResortHotelBuilder                    BusinessHotelBuilder
                        │                                     │
                        └──────────(создают)──────────────────┘
                                           ▼
                                         Hotel
```

| Класс | Роль в паттерне | Собственные атрибуты (все с геттерами и сеттерами) | Собственные методы (без геттеров и сеттеров) |
|---|---|---|---|
| `Hotel` | Продукт (заданный класс) | `name`, `city`, `stars`, `rooms`, `pricePerNight`, `hasPool`, `hasSpa`, `hasConferenceHall` | `calculateStayCost()`, `maxGuests()`, `isLuxury()`, `getInfo()` |
| `HotelBuilder` | Абстрактный строитель | `hotel`, `defaultCity`, `builtCount` | `reset()`, `setupBase()`, `build()`, `adjustPrice()`, `buildMainFeature()`, `buildLuxuryFeatures()` |
| `ResortHotelBuilder` | Конкретный строитель (курортный) | `seaDistanceMeters`, `poolCount`, `resortFee` | `isFirstLine()`, `adjustPrice()`, `buildMainFeature()`, `buildLuxuryFeatures()` |
| `BusinessHotelBuilder` | Конкретный строитель (деловой) | `conferenceSeats`, `meetingRooms`, `airportTransfer` | `totalEventCapacity()`, `adjustPrice()`, `buildMainFeature()`, `buildLuxuryFeatures()` |
| `HotelDirector` | Директор | `builder`, `directorName`, `completedProjects` | `buildEconomyHotel()`, `buildStandardHotel()`, `buildLuxuryHotel()`, `getSummary()` |

## Соблюдение SOLID и отсутствие дублирования

- **SRP**: `Hotel` хранит данные и расчёты отеля; строители отвечают за пошаговую конфигурацию своего типа отеля; `HotelDirector` задаёт порядок шагов сборки.
- **OCP и DIP**: `HotelDirector` работает только с абстрактным классом `HotelBuilder` и вызывает единые полиморфные шаги (`buildMainFeature()`, `buildLuxuryFeatures()`) без единой проверки типа конкретного строителя. Новый тип строителя добавляется без изменения `HotelDirector`.
- **LSP**: любой наследник `HotelBuilder` корректно подставляется в `HotelDirector`.
- **DRY**: общее состояние сборки (`hotel`, `defaultCity`, `builtCount`) и общие шаги (`reset()`, `setupBase()`, `build()`) вынесены в `HotelBuilder` и не дублируются в подклассах.

## Сборка и проверка

```sh
make            # javac -encoding UTF-8 --release 17 -Xlint:all -Werror  ->  build/classes
make run        # демонстрация (Main)
make test       # Tests + сравнение вывода Main с tests/main_expected.txt
make clean      # удалить build/
```
