/**
 * Демонстрация работы порождающего паттерна "Строитель" (Builder) на примере отелей.
 * Показывает сборку через директора, смену строителя, ручную цепочку вызовов
 * и проверку некорректных входных данных.
 */
public class Main {

    public static void main(String[] args) {
        // 1. Создаем двух разных строителей: курортного и бизнес-отеля
        ResortHotelBuilder resortBuilder = new ResortHotelBuilder("Sochi", 10, true);
        BusinessHotelBuilder businessBuilder = new BusinessHotelBuilder("Moscow", 120, true);

        // 2. Создаем директора и строим отели через курортного строителя
        HotelDirector director = new HotelDirector(resortBuilder, "Ivanov");

        System.out.println("=== Building via Director (ResortBuilder) ===");
        Hotel ecoResort = director.buildEconomyHotel("Sea Breeze", "Anapa");
        Hotel stdResort = director.buildStandardHotel("Palm Bay", "");
        Hotel luxResort = director.buildLuxuryHotel("Grand Riviera", "Sochi");

        System.out.println(ecoResort.getSummary());
        System.out.println(stdResort.getSummary());
        System.out.println(luxResort.getSummary());
        System.out.println("Luxury check for Grand Riviera: " + luxResort.isLuxury());
        System.out.println("5 nights with SPA at Grand Riviera: " + Money.format(luxResort.calculateStayCost(5, true)));
        System.out.println("Estimated guests (2 per room): " + luxResort.estimateMaxGuests(2));

        // 3. Переключаем директора на бизнес-строителя (полиморфизм и DIP)
        System.out.println();
        System.out.println("=== Switching Director to BusinessBuilder ===");
        director.setBuilder(businessBuilder);

        Hotel stdBusiness = director.buildStandardHotel("Metro Plaza", "");
        Hotel luxBusiness = director.buildLuxuryHotel("Sky Tower", "Saint Petersburg");

        System.out.println(stdBusiness.getSummary());
        System.out.println(luxBusiness.getSummary());
        System.out.println(director.getDirectorStats());
        System.out.println(resortBuilder.getStatusReport());
        System.out.println(businessBuilder.getStatusReport());

        // 4. Ручная сборка кастомного отеля без директора (цепочка вызовов)
        System.out.println();
        System.out.println("=== Custom Build without Director ===");
        Hotel customHotel = resortBuilder.reset()
                .setLocation("Mountain Chalet", "Krasnaya Polyana")
                .setCategory(4, 25, 12000_00)
                .buildSpa()
                .enableWifi()
                .build();
        System.out.println(customHotel.getSummary());
        System.out.println("Amenities count: " + customHotel.countAmenities());

        // 5. Проверка обработки некорректных параметров
        System.out.println();
        System.out.println("=== Validation checks ===");
        try {
            ecoResort.calculateStayCost(2, true);
        } catch (IllegalArgumentException e) {
            System.out.println("Expected error (no SPA): " + e.getMessage());
        }

        try {
            new Hotel("", "Moscow", "Custom", 3, 10, 1000_00);
        } catch (IllegalArgumentException e) {
            System.out.println("Expected error (blank name): " + e.getMessage());
        }
    }
}
