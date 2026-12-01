import java.util.Locale;

/**
 * Продукт в паттерне Строитель — Отель (заданный класс по варианту 11).
 * Содержит характеристики отеля и методы расчета стоимости проживания,
 * вместимости и уровня сервиса.
 */
public class Hotel {

    private String name;                  // название отеля
    private String city;                  // город расположения
    private String hotelType;             // тип отеля (Resort, Business, Custom)
    private int stars;                    // категория в звездах (от 1 до 5)
    private int roomCount;                // общее количество номеров
    private long basePricePerNightCents;  // базовая стоимость ночи в копейках
    private boolean hasPool;              // наличие бассейна
    private boolean hasConferenceHall;    // наличие конференц-зала
    private boolean hasSpa;               // наличие СПА-зоны
    private boolean freeWifi;             // наличие бесплатного Wi-Fi

    /**
     * Создает отель с базовыми параметрами.
     * Все методы проверки объявлены final, чтобы исключить предупреждение this-escape.
     */
    public Hotel(String name, String city, String hotelType, int stars, int roomCount, long basePricePerNightCents) {
        setName(name);
        setCity(city);
        setHotelType(hotelType);
        setStars(stars);
        setRoomCount(roomCount);
        setBasePricePerNightCents(basePricePerNightCents);
        this.hasPool = false;
        this.hasConferenceHall = false;
        this.hasSpa = false;
        this.freeWifi = false;
    }

    // ===== Геттеры и сеттеры =====

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        // название отеля не может быть пустым или состоять только из пробелов
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Hotel name must not be blank");
        }
        this.name = name.strip();
    }

    public String getCity() {
        return city;
    }

    public final void setCity(String city) {
        // город должен быть указан корректно
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City must not be blank");
        }
        this.city = city.strip();
    }

    public String getHotelType() {
        return hotelType;
    }

    public final void setHotelType(String hotelType) {
        if (hotelType == null || hotelType.isBlank()) {
            throw new IllegalArgumentException("Hotel type must not be blank");
        }
        this.hotelType = hotelType.strip();
    }

    public int getStars() {
        return stars;
    }

    public final void setStars(int stars) {
        // стандартная классификация отелей — от 1 до 5 звезд
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        this.stars = stars;
    }

    public int getRoomCount() {
        return roomCount;
    }

    public final void setRoomCount(int roomCount) {
        if (roomCount <= 0) {
            throw new IllegalArgumentException("Room count must be positive");
        }
        this.roomCount = roomCount;
    }

    public long getBasePricePerNightCents() {
        return basePricePerNightCents;
    }

    public final void setBasePricePerNightCents(long basePricePerNightCents) {
        if (basePricePerNightCents <= 0) {
            throw new IllegalArgumentException("Base price per night must be positive");
        }
        this.basePricePerNightCents = basePricePerNightCents;
    }

    public boolean hasPool() {
        return hasPool;
    }

    public void setHasPool(boolean hasPool) {
        this.hasPool = hasPool;
    }

    public boolean hasConferenceHall() {
        return hasConferenceHall;
    }

    public void setHasConferenceHall(boolean hasConferenceHall) {
        this.hasConferenceHall = hasConferenceHall;
    }

    public boolean hasSpa() {
        return hasSpa;
    }

    public void setHasSpa(boolean hasSpa) {
        this.hasSpa = hasSpa;
    }

    public boolean hasFreeWifi() {
        return freeWifi;
    }

    public void setFreeWifi(boolean freeWifi) {
        this.freeWifi = freeWifi;
    }

    // ===== Собственные методы класса (не входят в геттеры/сеттеры) =====

    /**
     * Подсчитывает количество дополнительных удобств в отеле.
     */
    public int countAmenities() {
        int count = 0;
        if (hasPool) {
            count++;
        }
        if (hasConferenceHall) {
            count++;
        }
        if (hasSpa) {
            count++;
        }
        if (freeWifi) {
            count++;
        }
        return count;
    }

    /**
     * Рассчитывает итоговую стоимость проживания за указанное число ночей.
     * Если запрошен СПА-пакет, проверяет его наличие и добавляет 15% к стоимости.
     */
    public long calculateStayCost(int nights, boolean includeSpa) {
        if (nights <= 0) {
            throw new IllegalArgumentException("Nights must be positive");
        }
        if (includeSpa && !hasSpa) {
            throw new IllegalArgumentException("Spa service is not available in this hotel");
        }
        long total = basePricePerNightCents * nights;
        if (includeSpa) {
            // надбавка 15% за СПА-обслуживание в целых копейках
            total += (total * 15) / 100;
        }
        return total;
    }

    /**
     * Оценивает максимальную вместимость отеля при заданном среднем числе гостей в номере.
     */
    public int estimateMaxGuests(int averageGuestsPerRoom) {
        if (averageGuestsPerRoom <= 0) {
            throw new IllegalArgumentException("Average guests per room must be positive");
        }
        return roomCount * averageGuestsPerRoom;
    }

    /**
     * Определяет, относится ли отель к классу люкс (5 звезд и не менее 3 удобств).
     */
    public boolean isLuxury() {
        return stars == 5 && countAmenities() >= 3;
    }

    /**
     * Формирует подробную строку с описанием всех характеристик отеля.
     */
    public String getSummary() {
        return String.format(
                Locale.ROOT,
                "%s [%s] (%s, %d*, %d rooms, %s/night, pool=%s, conf=%s, spa=%s, wifi=%s)",
                name,
                hotelType,
                city,
                stars,
                roomCount,
                Money.format(basePricePerNightCents),
                hasPool,
                hasConferenceHall,
                hasSpa,
                freeWifi
        );
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
