/**
 * Интерфейс Строителя (Builder) для пошагового создания объекта Hotel.
 * Позволяет отделить алгоритм конструирования отеля от его конкретного представления
 * (соблюдение принципа инверсии зависимостей DIP и открытости/закрытости OCP).
 */
public interface HotelBuilder {

    /**
     * Сбрасывает состояние строителя и начинает сборку нового отеля.
     */
    HotelBuilder reset();

    /**
     * Задает название и город расположения отеля.
     */
    HotelBuilder setLocation(String name, String city);

    /**
     * Задает звездность, число номеров и базовую цену за ночь в копейках.
     */
    HotelBuilder setCategory(int stars, int roomCount, long basePricePerNightCents);

    /**
     * Добавляет бассейн в проект отеля.
     */
    HotelBuilder buildPool();

    /**
     * Добавляет конференц-зал в проект отеля.
     */
    HotelBuilder buildConferenceHall();

    /**
     * Добавляет СПА-центр в проект отеля.
     */
    HotelBuilder buildSpa();

    /**
     * Включает бесплатный Wi-Fi для гостей.
     */
    HotelBuilder enableWifi();

    /**
     * Возвращает тип строителя для идентификации и отчетов.
     */
    String getBuilderType();

    /**
     * Завершает сборку и возвращает готовый объект Hotel.
     */
    Hotel build();
}
