import java.util.Locale;

/**
 * Конкретный строитель для курортных отелей (Resort).
 * Настраивает отель с учетом курортного сбора и ориентирован на отдых (бассейн, СПА).
 */
public class ResortHotelBuilder implements HotelBuilder {

    private Hotel hotel;                  // текущий собираемый объект отеля
    private String defaultCity;           // город по умолчанию, если город не передан явно
    private int resortTaxPercent;         // курортная наценка к цене номера в процентах
    private boolean beachAccessIncluded;  // включен ли выход к пляжу в стандарт сборки
    private int builtCount;               // количество построенных отелей

    /**
     * Создает строителя курортных отелей с заданными параметрами по умолчанию.
     */
    public ResortHotelBuilder(String defaultCity, int resortTaxPercent, boolean beachAccessIncluded) {
        setDefaultCity(defaultCity);
        setResortTaxPercent(resortTaxPercent);
        this.beachAccessIncluded = beachAccessIncluded;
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

    public int getResortTaxPercent() {
        return resortTaxPercent;
    }

    public final void setResortTaxPercent(int resortTaxPercent) {
        if (resortTaxPercent < 0 || resortTaxPercent > 50) {
            throw new IllegalArgumentException("Resort tax percent must be between 0 and 50");
        }
        this.resortTaxPercent = resortTaxPercent;
    }

    public boolean isBeachAccessIncluded() {
        return beachAccessIncluded;
    }

    public void setBeachAccessIncluded(boolean beachAccessIncluded) {
        this.beachAccessIncluded = beachAccessIncluded;
    }

    public int getBuiltCount() {
        return builtCount;
    }

    // ===== Вспомогательные и собственные методы =====

    // создает заготовку нового курортного отеля со значениями по умолчанию
    private void initNewHotel() {
        long initialPrice = applyResortMarkup(5000_00);
        this.hotel = new Hotel("Unnamed Resort", defaultCity, getBuilderType(), 3, 20, initialPrice);
        if (beachAccessIncluded) {
            this.hotel.setHasPool(true);
        }
    }

    /**
     * Рассчитывает цену номера с учетом курортного сбора.
     */
    public final long applyResortMarkup(long baseCents) {
        if (baseCents <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        return baseCents + (baseCents * resortTaxPercent) / 100;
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
                "ResortHotelBuilder[defaultCity=%s, tax=%d%%, beach=%s, built=%d]",
                defaultCity,
                resortTaxPercent,
                beachAccessIncluded,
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
        // если город не передан, подставляем курортный город по умолчанию
        String targetCity = (city == null || city.isBlank()) ? defaultCity : city;
        hotel.setCity(targetCity);
        return this;
    }

    @Override
    public HotelBuilder setCategory(int stars, int roomCount, long basePricePerNightCents) {
        hotel.setStars(stars);
        hotel.setRoomCount(roomCount);
        hotel.setBasePricePerNightCents(applyResortMarkup(basePricePerNightCents));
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
        return "Resort";
    }

    @Override
    public Hotel build() {
        Hotel result = hotel;
        builtCount++;
        // после выдачи готового объекта сбрасываем внутреннее состояние,
        // чтобы дальнейшие вызовы не изменили уже отданный отель
        initNewHotel();
        return result;
    }
}
