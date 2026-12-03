import java.util.Locale;

/**
 * Продукт (Product) в порождающем паттерне "Строитель" - класс Отель (вариант 11).
 * Именно этот сложный объект пошагово создают строители (HotelBuilder и его подклассы).
 *
 * Собственные атрибуты (8): name, city, stars, rooms, pricePerNight,
 *                           hasPool, hasSpa, hasConferenceHall.
 * Собственные методы (4):   calculateStayCost(), maxGuests(), isLuxury(), getInfo().
 */
public class Hotel {

    // private - поля закрыты внутри класса, доступ снаружи только через геттеры и сеттеры (инкапсуляция)
    private String name;               // название отеля, например "Grand Riviera"
    private String city;               // город расположения отеля
    private int stars;                 // категория отеля от 1 до 5 звезд
    private int rooms;                 // общее количество номеров в отеле
    private int pricePerNight;         // стоимость проживания за одну ночь в целых рублях
    private boolean hasPool;           // есть ли бассейн (true - есть, false - нет)
    private boolean hasSpa;            // есть ли СПА-комплекс
    private boolean hasConferenceHall; // есть ли конференц-зал для деловых встреч

    /**
     * Конструктор: создает отель с базовыми параметрами.
     * Все входные данные проходят через final-сеттеры с проверкой корректности.
     * Дополнительные удобства (бассейн, СПА, конференц-зал) по умолчанию выключены (false) -
     * их при необходимости пошагово включают строители.
     */
    public Hotel(String name, String city, int stars, int rooms, int pricePerNight) {
        setName(name);
        setCity(city);
        setStars(stars);
        setRooms(rooms);
        setPricePerNight(pricePerNight);
        // булевы поля в Java по умолчанию инициализируются значением false
    }

    /**
     * Общий вспомогательный метод пакета для проверки строковых параметров:
     * вынесен в одно место (принцип DRY), чтобы не дублировать проверку на null и пустую строку
     * в Hotel, HotelBuilder и HotelDirector.
     */
    static String checkText(String value, String fieldName) {
        // null - строки нет совсем; isBlank() - строка пустая или состоит из одних пробелов
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        // strip() убирает случайные пробелы по краям: " Sochi " -> "Sochi"
        return value.strip();
    }

    // ===== Геттеры и сеттеры (обязательны по условию и не входят в счет собственных методов) =====
    // Сеттеры, вызываемые из конструктора, объявлены final: подкласс не сможет их переопределить,
    // что защищает от обращения к еще не созданному объекту (предупреждение компилятора this-escape).

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        this.name = checkText(name, "Hotel name");
    }

    public String getCity() {
        return city;
    }

    public final void setCity(String city) {
        this.city = checkText(city, "City");
    }

    public int getStars() {
        return stars;
    }

    public final void setStars(int stars) {
        // по гостиничному стандарту категория может быть только от 1 до 5 звезд
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        this.stars = stars;
    }

    public int getRooms() {
        return rooms;
    }

    public final void setRooms(int rooms) {
        // в отеле должен быть хотя бы один номер
        if (rooms <= 0) {
            throw new IllegalArgumentException("Rooms count must be positive");
        }
        this.rooms = rooms;
    }

    public int getPricePerNight() {
        return pricePerNight;
    }

    public final void setPricePerNight(int pricePerNight) {
        // цена за ночь должна быть строго положительной
        if (pricePerNight <= 0) {
            throw new IllegalArgumentException("Price per night must be positive");
        }
        this.pricePerNight = pricePerNight;
    }

    // для логических (boolean) свойств геттеры читаемо называют hasXxx / isXxx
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

    // ===== Собственные методы класса (не геттеры и не сеттеры) =====

    /**
     * Метод 1: рассчитывает полную стоимость проживания за указанное число ночей.
     */
    public int calculateStayCost(int nights) {
        // число ночей не может быть нулевым или отрицательным
        if (nights <= 0) {
            throw new IllegalArgumentException("Nights must be positive");
        }
        return nights * pricePerNight;
    }

    /**
     * Метод 2: считает максимальное число гостей отеля при заданном размещении в одном номере.
     */
    public int maxGuests(int guestsPerRoom) {
        if (guestsPerRoom <= 0) {
            throw new IllegalArgumentException("Guests per room must be positive");
        }
        return rooms * guestsPerRoom;
    }

    /**
     * Метод 3: проверяет, относится ли отель к категории люкс.
     * Люксовым считается пятизвездочный отель, в котором есть и бассейн, и СПА-зона.
     */
    public boolean isLuxury() {
        return stars == 5 && hasPool && hasSpa;
    }

    /**
     * Метод 4: формирует наглядную текстовую карточку отеля со всеми характеристиками.
     * Locale.ROOT гарантирует одинаковое форматирование независимо от языка операционной системы.
     */
    public String getInfo() {
        return String.format(
                Locale.ROOT,
                "%s (%s, %d*, %d rooms, %d RUB/night, pool=%s, spa=%s, conf=%s)",
                name, city, stars, rooms, pricePerNight, hasPool, hasSpa, hasConferenceHall
        );
    }

    // стандартный метод Object.toString() делегирует работу getInfo() для удобного вывода в println
    @Override
    public String toString() {
        return getInfo();
    }
}
