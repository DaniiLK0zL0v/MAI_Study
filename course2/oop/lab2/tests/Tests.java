import java.util.Objects;

/**
 * Автоматические проверки для лабораторной работы № 2 (Hotel и вложенный Hotel.Builder).
 * Без внешних библиотек (JUnit не используется).
 */
public class Tests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testHotelDefaultsAndMethods();
        testBuilderChainingAndPresets();
        testValidation();

        System.out.println();
        if (failed == 0) {
            System.out.println("All tests passed: " + passed + " of " + passed);
        } else {
            System.out.println("Passed " + passed + " of " + (passed + failed) + ", failed " + failed);
            System.exit(1);
        }
    }

    /**
     * Проверка значений по умолчанию, обрезки пробелов, сеттеров и собственных методов Hotel.
     */
    private static void testHotelDefaultsAndMethods() {
        section("Hotel defaults and methods");
        Hotel h = new Hotel.Builder("  Grand Hotel ", " Sochi ").build();
        check("name stripped", h.getName(), "Grand Hotel");
        check("city stripped", h.getCity(), "Sochi");
        check("default stars", h.getStars(), 3);
        check("default rooms", h.getRooms(), 20);
        check("default price", h.getPricePerNight(), 3000);
        check("default pool", h.hasPool(), false);
        check("default spa", h.hasSpa(), false);
        check("default conf", h.hasConferenceHall(), false);
        check("default not luxury", h.isLuxury(), false);

        h.setStars(5);
        h.setRooms(100);
        h.setPricePerNight(10000);
        h.setHasPool(true);
        h.setHasSpa(true);
        check("luxury when 5* + pool + spa", h.isLuxury(), true);
        check("stay cost 3 nights", h.calculateStayCost(3), 30000);
        check("maxGuests 2 per room", h.maxGuests(2), 200);

        h.setStars(4);
        h.setHasConferenceHall(true);
        check("4* is not luxury", h.isLuxury(), false);
        check("getInfo", h.getInfo(),
                "Grand Hotel (Sochi, 4*, 100 rooms, 10000 RUB/night, pool=true, spa=true, conf=true)");
        check("toString equals getInfo", h.toString(), h.getInfo());
    }

    /**
     * Проверка цепочки вызовов, геттеров Builder, пресетов и безопасного переиспользования Builder.
     */
    private static void testBuilderChainingAndPresets() {
        section("Hotel.Builder chaining and presets");
        Hotel.Builder builder = new Hotel.Builder("Riviera", "Sochi")
                .setStars(5)
                .setRooms(120)
                .setPricePerNight(15000)
                .applyResortOptions();

        check("builder getName", builder.getName(), "Riviera");
        check("builder getCity", builder.getCity(), "Sochi");
        check("builder getStars", builder.getStars(), 5);
        check("builder getRooms", builder.getRooms(), 120);
        check("builder getPricePerNight", builder.getPricePerNight(), 15000);
        check("builder hasPool", builder.hasPool(), true);
        check("builder hasSpa", builder.hasSpa(), true);
        check("builder hasConferenceHall", builder.hasConferenceHall(), false);

        Hotel resort = builder.build();
        check("resort isLuxury", resort.isLuxury(), true);

        // Переиспользуем тот же builder после сброса опций — первый объект resort не должен измениться
        Hotel business = builder
                .setName("Plaza")
                .setCity("Moscow")
                .resetOptions()
                .setStars(4)
                .setRooms(80)
                .setPricePerNight(8300)
                .applyBusinessOptions()
                .build();

        check("resort unchanged after builder reuse", resort.getName(), "Riviera");
        check("resort city unchanged", resort.getCity(), "Sochi");
        check("business name", business.getName(), "Plaza");
        check("business city", business.getCity(), "Moscow");
        check("business conf", business.hasConferenceHall(), true);
        check("business pool reset", business.hasPool(), false);
        check("business spa reset", business.hasSpa(), false);
    }

    /**
     * Проверка валидации: некорректные аргументы должны бросать IllegalArgumentException.
     */
    private static void testValidation() {
        section("Validation");
        Hotel h = new Hotel.Builder("Test", "Sochi").build();
        Hotel.Builder b = new Hotel.Builder("Test", "Sochi");

        checkThrows("builder blank name", () -> new Hotel.Builder("  ", "Sochi"));
        checkThrows("builder null city", () -> new Hotel.Builder("A", null));
        checkThrows("builder setName blank", () -> b.setName(" "));
        checkThrows("builder setCity null", () -> b.setCity(null));
        checkThrows("builder stars < 1", () -> b.setStars(0));
        checkThrows("builder stars > 5", () -> b.setStars(6));
        checkThrows("builder rooms <= 0", () -> b.setRooms(0));
        checkThrows("builder price <= 0", () -> b.setPricePerNight(0));

        checkThrows("hotel blank name", () -> h.setName(" "));
        checkThrows("hotel null city", () -> h.setCity(null));
        checkThrows("hotel stars < 1", () -> h.setStars(0));
        checkThrows("hotel stars > 5", () -> h.setStars(6));
        checkThrows("hotel rooms <= 0", () -> h.setRooms(0));
        checkThrows("hotel price <= 0", () -> h.setPricePerNight(0));
        checkThrows("nights <= 0", () -> h.calculateStayCost(0));
        checkThrows("guests <= 0", () -> h.maxGuests(0));
    }

    private static void section(String title) {
        System.out.println("-- " + title + " --");
    }

    private static void check(String name, Object got, Object expected) {
        if (Objects.equals(got, expected)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL " + name + ": got [" + got + "], expected [" + expected + "]");
        }
    }

    private static void checkThrows(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL " + name + ": expected IllegalArgumentException, nothing thrown");
        } catch (IllegalArgumentException e) {
            passed++;
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL " + name + ": expected IllegalArgumentException, got " + t);
        }
    }
}
