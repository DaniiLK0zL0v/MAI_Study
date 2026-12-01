/**
 * Демонстрация порождающего паттерна Строитель (вариант 11 — Отель).
 */
public class Main {

    public static void main(String[] args) {
        // 1. Создаем двух конкретных строителей: курортного и делового
        ResortHotelBuilder resortBuilder = new ResortHotelBuilder("Sochi", 80, 2, 500);
        BusinessHotelBuilder businessBuilder = new BusinessHotelBuilder("Moscow", 120, 4, true);

        // 2. Директор строит линейку курортных отелей по единым шагам
        HotelDirector director = new HotelDirector(resortBuilder, "Ivanov");

        System.out.println("=== Resort hotels via Director ===");
        Hotel ecoResort = director.buildEconomyHotel("Sea Breeze");
        Hotel stdResort = director.buildStandardHotel("Palm Bay");
        Hotel luxResort = director.buildLuxuryHotel("Grand Riviera");

        System.out.println(ecoResort);
        System.out.println(stdResort);
        System.out.println(luxResort);
        System.out.println("First line resort: " + resortBuilder.isFirstLine());
        System.out.println("Grand Riviera is luxury: " + luxResort.isLuxury());
        System.out.println("5 nights at Grand Riviera: " + luxResort.calculateStayCost(5) + " RUB");
        System.out.println("Max guests (2 per room): " + luxResort.maxGuests(2));

        // 3. Переключаем директора на бизнес-строителя без изменения кода директора (OCP и DIP)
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

        // 4. Ручная пошаговая сборка без директора
        System.out.println();
        System.out.println("=== Custom build without Director ===");
        resortBuilder.reset();
        resortBuilder.setupBase("Mountain Chalet", 4, 25, 10000);
        resortBuilder.buildLuxuryFeatures();
        Hotel customHotel = resortBuilder.build();
        System.out.println(customHotel);
    }
}
