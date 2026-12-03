/**
 * Конкретный строитель (ConcreteBuilder) для курортных отелей.
 * Наследует общее состояние сборки от HotelBuilder и добавляет только курортные параметры.
 *
 * Собственные атрибуты (3): seaDistanceMeters, poolCount, resortFee.
 * Собственные методы (4):   isFirstLine(), adjustPrice(), buildMainFeature(), buildLuxuryFeatures().
 */
public class ResortHotelBuilder extends HotelBuilder {

    // собственные атрибуты курортного направления (не повторяются ни в родителе, ни в бизнес-строителе)
    private int seaDistanceMeters; // расстояние от корпуса отеля до моря в метрах
    private int poolCount;         // количество открытых или подогреваемых бассейнов
    private int resortFee;         // фиксированный курортный сбор в рублях за ночь

    /**
     * Конструктор курортного строителя: сначала инициализирует родительскую часть super(defaultCity),
     * затем проверяет и сохраняет собственные курортные настройки.
     */
    public ResortHotelBuilder(String defaultCity, int seaDistanceMeters, int poolCount, int resortFee) {
        super(defaultCity);
        setSeaDistanceMeters(seaDistanceMeters);
        setPoolCount(poolCount);
        setResortFee(resortFee);
    }

    // ===== Геттеры и сеттеры собственных полей =====

    public int getSeaDistanceMeters() {
        return seaDistanceMeters;
    }

    public final void setSeaDistanceMeters(int seaDistanceMeters) {
        // расстояние до моря может быть 0 (прямо на пляже) или положительным, но не отрицательным
        if (seaDistanceMeters < 0) {
            throw new IllegalArgumentException("Sea distance must not be negative");
        }
        this.seaDistanceMeters = seaDistanceMeters;
    }

    public int getPoolCount() {
        return poolCount;
    }

    public final void setPoolCount(int poolCount) {
        // у курортного проекта должен быть запланирован хотя бы один бассейн
        if (poolCount <= 0) {
            throw new IllegalArgumentException("Pool count must be positive");
        }
        this.poolCount = poolCount;
    }

    public int getResortFee() {
        return resortFee;
    }

    public final void setResortFee(int resortFee) {
        // курортный сбор может быть нулевым (если отменен), но не отрицательным
        if (resortFee < 0) {
            throw new IllegalArgumentException("Resort fee must not be negative");
        }
        this.resortFee = resortFee;
    }

    // ===== Собственные методы курортного строителя =====

    /**
     * Метод 1: проверяет, находится ли курортный отель на первой береговой линии (не дальше 100 м от моря).
     */
    public boolean isFirstLine() {
        return seaDistanceMeters <= 100;
    }

    /**
     * Метод 2: рассчитывает курортную стоимость ночи.
     * К базовой ставке добавляется курортный сбор и доплата 1000 руб. за первую береговую линию.
     */
    @Override
    public int adjustPrice(int basePrice) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        int seaBonus = isFirstLine() ? 1000 : 0;
        return basePrice + resortFee + seaBonus;
    }

    /**
     * Метод 3: строит главное профильное удобство курортного отеля - водный комплекс с бассейном.
     * Вызывается директором при постройке стандартных и люксовых отелей.
     */
    @Override
    public void buildMainFeature() {
        getHotel().setHasPool(true);
    }

    /**
     * Метод 4: добавляет курортное люкс-оснащение - полноценный СПА-комплекс.
     */
    @Override
    public void buildLuxuryFeatures() {
        getHotel().setHasSpa(true);
    }
}
