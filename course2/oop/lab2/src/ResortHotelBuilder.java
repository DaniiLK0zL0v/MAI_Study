/**
 * Конкретный строитель курортных отелей.
 * Добавляет только курортные параметры (расстояние до моря, число бассейнов, курортный сбор).
 */
public class ResortHotelBuilder extends HotelBuilder {

    private int seaDistanceMeters; // расстояние до моря в метрах
    private int poolCount;         // количество бассейнов на территории
    private int resortFee;         // курортный сбор в рублях за ночь

    public ResortHotelBuilder(String defaultCity, int seaDistanceMeters, int poolCount, int resortFee) {
        super(defaultCity);
        setSeaDistanceMeters(seaDistanceMeters);
        setPoolCount(poolCount);
        setResortFee(resortFee);
    }

    // ===== Геттеры и сеттеры =====

    public int getSeaDistanceMeters() {
        return seaDistanceMeters;
    }

    public final void setSeaDistanceMeters(int seaDistanceMeters) {
        if (seaDistanceMeters < 0) {
            throw new IllegalArgumentException("Sea distance must not be negative");
        }
        this.seaDistanceMeters = seaDistanceMeters;
    }

    public int getPoolCount() {
        return poolCount;
    }

    public final void setPoolCount(int poolCount) {
        if (poolCount <= 0) {
            throw new IllegalArgumentException("Pool count must be positive");
        }
        this.poolCount = poolCount;
    }

    public int getResortFee() {
        return resortFee;
    }

    public final void setResortFee(int resortFee) {
        if (resortFee < 0) {
            throw new IllegalArgumentException("Resort fee must not be negative");
        }
        this.resortFee = resortFee;
    }

    // ===== Собственные методы курортного строителя =====

    /**
     * Проверяет, расположен ли отель на первой береговой линии (до 100 м от моря).
     */
    public boolean isFirstLine() {
        return seaDistanceMeters <= 100;
    }

    @Override
    public int adjustPrice(int basePrice) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        // к базовой цене прибавляется курортный сбор и надбавка за первую линию у моря
        int seaBonus = isFirstLine() ? 1000 : 0;
        return basePrice + resortFee + seaBonus;
    }

    @Override
    public void buildMainFeature() {
        // главное удобство курортного отеля — бассейн
        getHotel().setHasPool(true);
    }

    @Override
    public void buildLuxuryFeatures() {
        // для курортного люкса добавляется СПА-комплекс
        getHotel().setHasSpa(true);
    }
}
