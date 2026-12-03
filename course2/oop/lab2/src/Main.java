/**
 * Демонстрация работы порождающего паттерна "Строитель" (вариант 11 - Отель).
 * Показывает:
 * 1) сборку отелей разных категорий через директора с курортным строителем;
 * 2) переключение того же директора на бизнес-строителя (полиморфизм, соблюдение OCP и DIP);
 * 3) прямую пошаговую сборку нестандартного отеля через строителя без участия директора.
 */
public class Main {

    public static void main(String[] args) {
        // 1. Создаем двух конкретных строителей с их собственными параметрами:
        // курортный в Сочи (80 м до моря - первая линия, 2 бассейна, курортный сбор 500 руб.)
        ResortHotelBuilder resortBuilder = new ResortHotelBuilder("Sochi", 80, 2, 500);
        // деловой в Москве (зал на 120 мест, 4 переговорные, включен трансфер из аэропорта)
        BusinessHotelBuilder businessBuilder = new BusinessHotelBuilder("Moscow", 120, 4, true);

        // 2. Создаем директора и поручаем ему построить три курортных отеля разного уровня
        HotelDirector director = new HotelDirector(resortBuilder, "Ivanov");

        System.out.println("=== Resort hotels via Director ===");
        Hotel ecoResort = director.buildEconomyHotel("Sea Breeze");
        Hotel stdResort = director.buildStandardHotel("Palm Bay");
        Hotel luxResort = director.buildLuxuryHotel("Grand Riviera");

        // выводим карточки построенных отелей и проверяем собственные методы Hotel и ResortHotelBuilder
        System.out.println(ecoResort);
        System.out.println(stdResort);
        System.out.println(luxResort);
        System.out.println("First line resort: " + resortBuilder.isFirstLine());
        System.out.println("Grand Riviera is luxury: " + luxResort.isLuxury());
        System.out.println("5 nights at Grand Riviera: " + luxResort.calculateStayCost(5) + " RUB");
        System.out.println("Max guests (2 per room): " + luxResort.maxGuests(2));

        // 3. Переключаем директора на бизнес-строителя: те же самые методы директора
        // теперь создают деловые отели с конференц-залами без единого if внутри HotelDirector
        System.out.println();
        System.out.println("=== Business hotels via Director ===");
        director.setBuilder(businessBuilder);

        Hotel stdBusiness = director.buildStandardHotel("Metro Plaza");
        Hotel luxBusiness = director.buildLuxuryHotel("Sky Tower");

        System.out.println(stdBusiness);
        System.out.println(luxBusiness);
        System.out.println("Business event capacity: " + businessBuilder.totalEventCapacity() + " seats");
        System.out.println(director.getSummary());
        System.out.println("Built by resort builder: " + resortBuilder.getBuiltCount());
        System.out.println("Built by business builder: " + businessBuilder.getBuiltCount());

        // 4. Паттерн Строитель позволяет собирать нестандартную конфигурацию напрямую без директора:
        // например, 4-звездочное горное шале без обычного бассейна, но со СПА-комплексом
        System.out.println();
        System.out.println("=== Custom build without Director ===");
        resortBuilder.reset();
        resortBuilder.setupBase("Mountain Chalet", 4, 25, 10000);
        resortBuilder.buildLuxuryFeatures();
        Hotel customHotel = resortBuilder.build();
        System.out.println(customHotel);
    }
}
