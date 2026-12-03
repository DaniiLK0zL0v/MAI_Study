/**
 * Абстрактный строитель (Builder) для пошагового конструирования объектов Hotel.
 *
 * Почему абстрактный класс, а не интерфейс:
 * у всех строителей отелей есть общее состояние (текущий собираемый отель, город по умолчанию,
 * счетчик построенных объектов) и одинаковые базовые шаги (reset, setupBase, build).
 * Вынесение их в абстрактный родительский класс полностью устраняет дублирование кода в подклассах.
 *
 * Собственные атрибуты (3): hotel, defaultCity, builtCount.
 * Собственные методы (6):   reset(), setupBase(), build(),
 *                           adjustPrice(), buildMainFeature(), buildLuxuryFeatures().
 */
public abstract class HotelBuilder {

    // общие приватные поля для любого строителя отелей
    private Hotel hotel;         // текущая заготовка отеля, которую сейчас настраивает строитель
    private String defaultCity;  // город, в котором данный строитель возводит отели
    private int builtCount;      // сколько готовых отелей уже выпустил этот строитель

    /**
     * Конструктор базового строителя: сохраняет город, обнуляет счетчик и сразу создает
     * чистую черновую заготовку отеля через reset(), чтобы строитель был готов к работе.
     */
    public HotelBuilder(String defaultCity) {
        setDefaultCity(defaultCity);
        setBuiltCount(0);
        reset();
    }

    // ===== Геттеры и сеттеры =====

    public Hotel getHotel() {
        return hotel;
    }

    public final void setHotel(Hotel hotel) {
        // нельзя подставить пустую ссылку вместо собираемого отеля
        if (hotel == null) {
            throw new IllegalArgumentException("Hotel must not be null");
        }
        this.hotel = hotel;
    }

    public String getDefaultCity() {
        return defaultCity;
    }

    public final void setDefaultCity(String defaultCity) {
        // используем общую проверку непустой строки из класса Hotel
        this.defaultCity = Hotel.checkText(defaultCity, "Default city");
    }

    public int getBuiltCount() {
        return builtCount;
    }

    public final void setBuiltCount(int builtCount) {
        // количество построенных отелей не может быть отрицательным
        if (builtCount < 0) {
            throw new IllegalArgumentException("Built count must not be negative");
        }
        this.builtCount = builtCount;
    }

    // ===== Конкретные (общие) и абстрактные методы строителя =====

    /**
     * Метод 1: сбрасывает строителя - создает новый объект Hotel с начальными параметрами.
     * Объявлен final, так как вызывается в конструкторе HotelBuilder.
     */
    public final void reset() {
        this.hotel = new Hotel("Draft", defaultCity, 3, 20, 3000);
    }

    /**
     * Метод 2: заполняет общие параметры отеля (название, город, звезды, число номеров)
     * и вычисляет итоговую цену ночи через полиморфный метод adjustPrice() подкласса.
     */
    public void setupBase(String name, int stars, int rooms, int basePrice) {
        hotel.setName(name);
        hotel.setCity(defaultCity);
        hotel.setStars(stars);
        hotel.setRooms(rooms);
        // каждый подкласс считает свою надбавку к базовой цене (курортный сбор или трансфер)
        hotel.setPricePerNight(adjustPrice(basePrice));
    }

    /**
     * Метод 3: завершает постройку отеля и отдает готовый продукт клиенту или директору.
     * После выдачи результата сразу вызывает reset(), чтобы следующая сборка не меняла старый отель.
     */
    public Hotel build() {
        Hotel result = hotel;
        builtCount++;
        reset();
        return result;
    }

    /**
     * Метод 4 (абстрактный): пересчитывает базовую цену за ночь с учетом специфики конкретного строителя.
     */
    public abstract int adjustPrice(int basePrice);

    /**
     * Метод 5 (абстрактный): строит главную профильную зону отеля
     * (например, бассейн у курортного строителя или конференц-зал у делового).
     */
    public abstract void buildMainFeature();

    /**
     * Метод 6 (абстрактный): добавляет расширенный набор удобств для отеля класса люкс.
     */
    public abstract void buildLuxuryFeatures();
}
