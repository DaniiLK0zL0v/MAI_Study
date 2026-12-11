import java.util.Locale;

/**
 * Продукт (Product) в порождающем паттерне «Строитель» — класс Отель (вариант 11).
 *
 * Экземпляры создаются только через вложенный статический класс {@link Builder},
 * потому что конструктор {@code Hotel(Builder)} объявлен {@code private}.
 *
 * Собственные атрибуты (8): name, city, stars, rooms, pricePerNight,
 *                           hasPool, hasSpa, hasConferenceHall.
 * Собственные методы (4):   calculateStayCost(), maxGuests(), isLuxury(), getInfo().
 */
public class Hotel {

    // private — поля закрыты внутри класса, доступ снаружи только через геттеры и сеттеры (инкапсуляция)
    private String name;               // название отеля, например "Grand Riviera"
    private String city;               // город расположения отеля
    private int stars;                 // категория отеля от 1 до 5 звезд
    private int rooms;                 // общее количество номеров в отеле
    private int pricePerNight;         // стоимость проживания за одну ночь в целых рублях
    private boolean hasPool;           // есть ли бассейн (true — да, false — нет)
    private boolean hasSpa;            // есть ли СПА-комплекс
    private boolean hasConferenceHall; // есть ли конференц-зал для деловых встреч

    /**
     * Приватный конструктор: вызывается только из {@link Builder#build()}.
     * Все поля в {@code builder} уже прошли проверку валидаторами, поэтому
     * здесь просто переносим готовые значения в новый объект {@code Hotel}.
     */
    private Hotel(Builder builder) {
        this.name = builder.name;
        this.city = builder.city;
        this.stars = builder.stars;
        this.rooms = builder.rooms;
        this.pricePerNight = builder.pricePerNight;
        this.hasPool = builder.hasPool;
        this.hasSpa = builder.hasSpa;
        this.hasConferenceHall = builder.hasConferenceHall;
    }

    // --- Единые методы-валидаторы (DRY): используются и в сеттерах Hotel, и в Hotel.Builder ---

    private static String checkText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.strip();
    }

    private static int checkStars(int stars) {
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        return stars;
    }

    private static int checkRooms(int rooms) {
        if (rooms <= 0) {
            throw new IllegalArgumentException("Rooms count must be positive");
        }
        return rooms;
    }

    private static int checkPrice(int pricePerNight) {
        if (pricePerNight <= 0) {
            throw new IllegalArgumentException("Price per night must be positive");
        }
        return pricePerNight;
    }

    // --- Геттеры и сеттеры для всех 8 полей ---

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = checkText(name, "Hotel name");
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = checkText(city, "City");
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = checkStars(stars);
    }

    public int getRooms() {
        return rooms;
    }

    public void setRooms(int rooms) {
        this.rooms = checkRooms(rooms);
    }

    public int getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(int pricePerNight) {
        this.pricePerNight = checkPrice(pricePerNight);
    }

    public boolean hasPool() {
        return hasPool;
    }

    public void setHasPool(boolean hasPool) {
        this.hasPool = hasPool;
    }

    public boolean hasSpa() {
        return hasSpa;
    }

    public void setHasSpa(boolean hasSpa) {
        this.hasSpa = hasSpa;
    }

    public boolean hasConferenceHall() {
        return hasConferenceHall;
    }

    public void setHasConferenceHall(boolean hasConferenceHall) {
        this.hasConferenceHall = hasConferenceHall;
    }

    // --- Собственные методы класса Hotel (4 штуки, не считая геттеров/сеттеров и toString) ---

    /**
     * Собственный метод 1: стоимость проживания за указанное количество ночей.
     */
    public int calculateStayCost(int nights) {
        if (nights <= 0) {
            throw new IllegalArgumentException("Nights must be positive");
        }
        return nights * pricePerNight;
    }

    /**
     * Собственный метод 2: максимальная вместимость отеля (число номеров * гостей в номере).
     */
    public int maxGuests(int guestsPerRoom) {
        if (guestsPerRoom <= 0) {
            throw new IllegalArgumentException("Guests per room must be positive");
        }
        return rooms * guestsPerRoom;
    }

    /**
     * Собственный метод 3: относится ли отель к классу люкс (5 звезд, бассейн и СПА).
     */
    public boolean isLuxury() {
        return stars == 5 && hasPool && hasSpa;
    }

    /**
     * Собственный метод 4: строка с полной информацией об отеле.
     * Используем Locale.ROOT, чтобы форматирование не зависело от языка системы.
     */
    public String getInfo() {
        return String.format(
                Locale.ROOT,
                "%s (%s, %d*, %d rooms, %d RUB/night, pool=%s, spa=%s, conf=%s)",
                name, city, stars, rooms, pricePerNight, hasPool, hasSpa, hasConferenceHall
        );
    }

    @Override
    public String toString() {
        return getInfo();
    }

    /**
     * Вложенный статический строитель (паттерн Builder, вариант из «Effective Java»).
     *
     * Почему {@code static}: чтобы создать {@code new Hotel.Builder(...)} до того,
     * как существует сам объект {@code Hotel}.
     * Почему внутри {@code Hotel}: чтобы иметь доступ к {@code private Hotel(Builder)}
     * и общим {@code private static} проверкам.
     *
     * Содержит только 8 полей самого отеля (обязательные {@code name}, {@code city}
     * и необязательные со значениями по умолчанию).
     * Собственные методы (4): resetOptions(), applyResortOptions(), applyBusinessOptions(), build().
     */
    public static class Builder {

        // Только поля отеля: обязательные задаются в конструкторе, у остальных есть значения по умолчанию
        private String name;
        private String city;
        private int stars = 3;
        private int rooms = 20;
        private int pricePerNight = 3000;
        private boolean hasPool = false;
        private boolean hasSpa = false;
        private boolean hasConferenceHall = false;

        /**
         * Обязательные параметры отеля (название и город) передаются сразу при создании строителя.
         */
        public Builder(String name, String city) {
            this.name = checkText(name, "Hotel name");
            this.city = checkText(city, "City");
        }

        // --- Геттеры и fluent-сеттеры (возвращают this для цепочки вызовов) ---

        public String getName() {
            return name;
        }

        public Builder setName(String name) {
            this.name = checkText(name, "Hotel name");
            return this;
        }

        public String getCity() {
            return city;
        }

        public Builder setCity(String city) {
            this.city = checkText(city, "City");
            return this;
        }

        public int getStars() {
            return stars;
        }

        public Builder setStars(int stars) {
            this.stars = checkStars(stars);
            return this;
        }

        public int getRooms() {
            return rooms;
        }

        public Builder setRooms(int rooms) {
            this.rooms = checkRooms(rooms);
            return this;
        }

        public int getPricePerNight() {
            return pricePerNight;
        }

        public Builder setPricePerNight(int pricePerNight) {
            this.pricePerNight = checkPrice(pricePerNight);
            return this;
        }

        public boolean hasPool() {
            return hasPool;
        }

        public Builder setHasPool(boolean hasPool) {
            this.hasPool = hasPool;
            return this;
        }

        public boolean hasSpa() {
            return hasSpa;
        }

        public Builder setHasSpa(boolean hasSpa) {
            this.hasSpa = hasSpa;
            return this;
        }

        public boolean hasConferenceHall() {
            return hasConferenceHall;
        }

        public Builder setHasConferenceHall(boolean hasConferenceHall) {
            this.hasConferenceHall = hasConferenceHall;
            return this;
        }

        // --- Собственные методы класса Hotel.Builder (4 штуки) ---

        /**
         * Собственный метод 1: сброс необязательных параметров к значениям по умолчанию.
         * Удобно, когда один и тот же Builder переиспользуется для сборки другого отеля.
         */
        public Builder resetOptions() {
            this.stars = 3;
            this.rooms = 20;
            this.pricePerNight = 3000;
            this.hasPool = false;
            this.hasSpa = false;
            this.hasConferenceHall = false;
            return this;
        }

        /**
         * Собственный метод 2: включить курортный набор удобств (бассейн и СПА).
         */
        public Builder applyResortOptions() {
            this.hasPool = true;
            this.hasSpa = true;
            return this;
        }

        /**
         * Собственный метод 3: включить деловой набор удобств (конференц-зал).
         */
        public Builder applyBusinessOptions() {
            this.hasConferenceHall = true;
            return this;
        }

        /**
         * Собственный метод 4: финальный шаг сборки — создает новый независимый объект {@link Hotel}.
         */
        public Hotel build() {
            return new Hotel(this);
        }
    }
}
