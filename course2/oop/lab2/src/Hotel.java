import java.util.Locale;

/**
 * Продукт в паттерне Строитель — Отель (вариант 11).
 */
public class Hotel {

    private String name;               // название отеля
    private String city;               // город расположения
    private int stars;                 // категория от 1 до 5 звезд
    private int rooms;                 // количество номеров
    private int pricePerNight;         // цена за одну ночь в рублях
    private boolean hasPool;           // наличие бассейна
    private boolean hasSpa;            // наличие СПА-зоны
    private boolean hasConferenceHall; // наличие конференц-зала

    /**
     * Создает отель с основными параметрами. Дополнительные зоны по умолчанию выключены.
     */
    public Hotel(String name, String city, int stars, int rooms, int pricePerNight) {
        setName(name);
        setCity(city);
        setStars(stars);
        setRooms(rooms);
        setPricePerNight(pricePerNight);
    }

    // общая проверка непустых строковых параметров без дублирования в классах пакета
    static String checkText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.strip();
    }

    // ===== Геттеры и сеттеры =====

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
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        this.stars = stars;
    }

    public int getRooms() {
        return rooms;
    }

    public final void setRooms(int rooms) {
        if (rooms <= 0) {
            throw new IllegalArgumentException("Rooms count must be positive");
        }
        this.rooms = rooms;
    }

    public int getPricePerNight() {
        return pricePerNight;
    }

    public final void setPricePerNight(int pricePerNight) {
        if (pricePerNight <= 0) {
            throw new IllegalArgumentException("Price per night must be positive");
        }
        this.pricePerNight = pricePerNight;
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

    // ===== Собственные методы класса =====

    /**
     * Считает стоимость проживания за указанное число ночей.
     */
    public int calculateStayCost(int nights) {
        if (nights <= 0) {
            throw new IllegalArgumentException("Nights must be positive");
        }
        return nights * pricePerNight;
    }

    /**
     * Считает максимальную вместимость отеля при заданном числе гостей в номере.
     */
    public int maxGuests(int guestsPerRoom) {
        if (guestsPerRoom <= 0) {
            throw new IllegalArgumentException("Guests per room must be positive");
        }
        return rooms * guestsPerRoom;
    }

    /**
     * Проверяет, относится ли отель к классу люкс (5 звезд, бассейн и СПА).
     */
    public boolean isLuxury() {
        return stars == 5 && hasPool && hasSpa;
    }

    /**
     * Возвращает краткое текстовое описание отеля.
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
}
