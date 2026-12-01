/**
 * Абстрактный строитель отеля (Builder).
 * Хранит общее состояние сборки (текущий отель, город, счетчик проектов),
 * чтобы не дублировать поля и базовые шаги в конкретных строителях.
 */
public abstract class HotelBuilder {

    private Hotel hotel;         // текущий собираемый объект отеля
    private String defaultCity;  // город строительства для данного строителя
    private int builtCount;      // количество завершенных проектов

    /**
     * Инициализирует строителя и подготавливает пустую заготовку отеля.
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
        if (hotel == null) {
            throw new IllegalArgumentException("Hotel must not be null");
        }
        this.hotel = hotel;
    }

    public String getDefaultCity() {
        return defaultCity;
    }

    public final void setDefaultCity(String defaultCity) {
        this.defaultCity = Hotel.checkText(defaultCity, "Default city");
    }

    public int getBuiltCount() {
        return builtCount;
    }

    public final void setBuiltCount(int builtCount) {
        if (builtCount < 0) {
            throw new IllegalArgumentException("Built count must not be negative");
        }
        this.builtCount = builtCount;
    }

    // ===== Общие и абстрактные методы сборки =====

    /**
     * Начинает сборку нового отеля с начальными параметрами.
     */
    public final void reset() {
        this.hotel = new Hotel("Draft", defaultCity, 3, 20, 3000);
    }

    /**
     * Заполняет базовые характеристики отеля и рассчитывает цену через adjustPrice().
     */
    public void setupBase(String name, int stars, int rooms, int basePrice) {
        hotel.setName(name);
        hotel.setCity(defaultCity);
        hotel.setStars(stars);
        hotel.setRooms(rooms);
        hotel.setPricePerNight(adjustPrice(basePrice));
    }

    /**
     * Завершает сборку, увеличивает счетчик и подготавливает строителя к следующему проекту.
     */
    public Hotel build() {
        Hotel result = hotel;
        builtCount++;
        reset();
        return result;
    }

    /**
     * Пересчитывает базовую стоимость ночи с учетом специфики конкретного типа отеля.
     */
    public abstract int adjustPrice(int basePrice);

    /**
     * Добавляет главное профильное удобство (реализуется каждым строителем по-своему).
     */
    public abstract void buildMainFeature();

    /**
     * Добавляет дополнительные удобства класса люкс.
     */
    public abstract void buildLuxuryFeatures();
}
