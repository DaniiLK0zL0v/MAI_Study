import java.util.Locale;

/**
 * Конкретный строитель для бизнес-отелей (Business).
 * Ориентирован на деловых путешественников: конференц-залы, Wi-Fi и трансфер.
 */
public class BusinessHotelBuilder implements HotelBuilder {

    private Hotel hotel;               // текущий собираемый объект отеля
    private String defaultCity;        // деловой город по умолчанию
    private int conferenceSeats;       // вместимость конференц-зала
    private boolean airportTransfer;   // наличие трансфера из аэропорта
    private int builtCount;            // количество собранных отелей

    /**
     * Создает строителя бизнес-отелей с указанными параметрами.
     */
    public BusinessHotelBuilder(String defaultCity, int conferenceSeats, boolean airportTransfer) {
        setDefaultCity(defaultCity);
        setConferenceSeats(conferenceSeats);
        this.airportTransfer = airportTransfer;
        this.builtCount = 0;
        initNewHotel();
    }

    // ===== Геттеры и сеттеры =====

    public String getDefaultCity() {
        return defaultCity;
    }

    public final void setDefaultCity(String defaultCity) {
        if (defaultCity == null || defaultCity.isBlank()) {
            throw new IllegalArgumentException("Default city must not be blank");
        }
        this.defaultCity = defaultCity.strip();
    }

    public int getConferenceSeats() {
        return conferenceSeats;
    }

    public final void setConferenceSeats(int conferenceSeats) {
        if (conferenceSeats <= 0) {
            throw new IllegalArgumentException("Conference seats must be positive");
        }
        this.conferenceSeats = conferenceSeats;
    }

    public boolean hasAirportTransfer() {
        return airportTransfer;
    }

    public void setAirportTransfer(boolean airportTransfer) {
        this.airportTransfer = airportTransfer;
    }

    public int getBuiltCount() {
        return builtCount;
    }

    // ===== Вспомогательные и собственные методы =====

    // создает заготовку нового бизнес-отеля со значениями по умолчанию
    private void initNewHotel() {
        this.hotel = new Hotel("Unnamed Business", defaultCity, getBuilderType(), 3, 40, 6000_00);
        // в бизнес-отеле быстрый Wi-Fi включен по умолчанию
        this.hotel.setFreeWifi(true);
    }

    /**
     * Добавляет сервисную надбавку за трансфер к стоимости ночи, если трансфер включен.
     */
    public long calculateAdjustedPrice(long baseCents) {
        if (baseCents <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        return airportTransfer ? baseCents + 1000_00 : baseCents;
    }

    /**
     * Сбрасывает счетчик построенных отелей.
     */
    public void resetStatistics() {
        this.builtCount = 0;
    }

    /**
     * Возвращает отчет о состоянии строителя.
     */
    public String getStatusReport() {
        return String.format(
                Locale.ROOT,
                "BusinessHotelBuilder[defaultCity=%s, confSeats=%d, transfer=%s, built=%d]",
                defaultCity,
                conferenceSeats,
                airportTransfer,
                builtCount
        );
    }

    // ===== Методы интерфейса HotelBuilder =====

    @Override
    public HotelBuilder reset() {
        initNewHotel();
        return this;
    }

    @Override
    public HotelBuilder setLocation(String name, String city) {
        hotel.setName(name);
        String targetCity = (city == null || city.isBlank()) ? defaultCity : city;
        hotel.setCity(targetCity);
        return this;
    }

    @Override
    public HotelBuilder setCategory(int stars, int roomCount, long basePricePerNightCents) {
        hotel.setStars(stars);
        hotel.setRoomCount(roomCount);
        hotel.setBasePricePerNightCents(calculateAdjustedPrice(basePricePerNightCents));
        return this;
    }

    @Override
    public HotelBuilder buildPool() {
        hotel.setHasPool(true);
        return this;
    }

    @Override
    public HotelBuilder buildConferenceHall() {
        hotel.setHasConferenceHall(true);
        return this;
    }

    @Override
    public HotelBuilder buildSpa() {
        hotel.setHasSpa(true);
        return this;
    }

    @Override
    public HotelBuilder enableWifi() {
        hotel.setFreeWifi(true);
        return this;
    }

    @Override
    public final String getBuilderType() {
        return "Business";
    }

    @Override
    public Hotel build() {
        Hotel result = hotel;
        builtCount++;
        // сбрасываем состояние, чтобы следующий build() создавал независимый объект
        initNewHotel();
        return result;
    }
}
