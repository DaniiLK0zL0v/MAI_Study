import java.util.Objects;

/**
 * Автоматические проверки классов лабораторной 2 (без внешних библиотек вроде JUnit).
 * Каждая проверка сравнивает результат работы метода с эталонным значением.
 * При любой ошибке программа завершается с кодом 1 (для make test и CI).
 *
 * Запуск: make test (Linux) или windows\run_tests.bat (Windows).
 */
public class Tests {

    private static int passed = 0;   // число успешных проверок
    private static int failed = 0;   // число проваленных проверок

    public static void main(String[] args) {
        testMoney();
        testHotel();
        testResortHotelBuilder();
        testBusinessHotelBuilder();
        testHotelDirector();

        // итоговая сводка: код 0 только если все проверки прошли
        System.out.println();
        if (failed == 0) {
            System.out.println("All tests passed: " + passed + " of " + passed);
        } else {
            System.out.println("Passed " + passed + " of " + (passed + failed) + ", failed " + failed);
            System.exit(1);
        }
    }

    // ===== Класс Money =====

    private static void testMoney() {
        section("Money.format");
        check("0 cents", Money.format(0), "0.00");
        check("5 cents", Money.format(5), "0.05");
        check("15000.50", Money.format(15000_50), "15000.50");
        check("-1.50", Money.format(-150), "-1.50");
        check("Long.MIN_VALUE", Money.format(Long.MIN_VALUE), "-92233720368547758.08");
    }

    // ===== Класс Hotel (Продукт) =====

    private static void testHotel() {
        section("Hotel");
        Hotel h = new Hotel("  Grand Hotel ", " Sochi ", " Resort ", 5, 100, 10000_00);
        check("name stripped", h.getName(), "Grand Hotel");
        check("city stripped", h.getCity(), "Sochi");
        check("type stripped", h.getHotelType(), "Resort");
        check("stars", h.getStars(), 5);
        check("roomCount", h.getRoomCount(), 100);
        check("basePrice", h.getBasePricePerNightCents(), 10000_00L);

        // изначально все удобства выключены
        check("initial amenities", h.countAmenities(), 0);
        check("not luxury without amenities", h.isLuxury(), false);

        // включаем удобства
        h.setHasPool(true);
        h.setHasSpa(true);
        h.setFreeWifi(true);
        check("3 amenities", h.countAmenities(), 3);
        check("isLuxury when 5 stars and 3 amenities", h.isLuxury(), true);

        // расчет стоимости и вместимости
        check("stay cost 3 nights no spa", h.calculateStayCost(3, false), 30000_00L);
        check("stay cost 2 nights with spa (+15%)", h.calculateStayCost(2, true), 23000_00L);
        check("estimateMaxGuests", h.estimateMaxGuests(2), 200);

        // если звезд 4, отель не люкс даже со всеми удобствами
        h.setHasConferenceHall(true);
        h.setStars(4);
        check("4 amenities", h.countAmenities(), 4);
        check("4 stars is not luxury", h.isLuxury(), false);

        // проверка getSummary и toString
        String expectedSummary = "Grand Hotel [Resort] (Sochi, 4*, 100 rooms, 10000.00/night, pool=true, conf=true, spa=true, wifi=true)";
        check("getSummary", h.getSummary(), expectedSummary);
        check("toString equals getSummary", h.toString(), expectedSummary);

        // проверка исключений при некорректных значениях
        checkThrows("blank name", () -> new Hotel("  ", "Sochi", "Resort", 3, 10, 1000_00));
        checkThrows("null city", () -> new Hotel("A", null, "Resort", 3, 10, 1000_00));
        checkThrows("blank type", () -> new Hotel("A", "Sochi", "", 3, 10, 1000_00));
        checkThrows("stars < 1", () -> h.setStars(0));
        checkThrows("stars > 5", () -> h.setStars(6));
        checkThrows("roomCount <= 0", () -> h.setRoomCount(0));
        checkThrows("price <= 0", () -> h.setBasePricePerNightCents(-100));
        checkThrows("nights <= 0", () -> h.calculateStayCost(0, false));
        checkThrows("guests <= 0", () -> h.estimateMaxGuests(0));

        // если СПА нет, заказ СПА должен бросать исключение
        Hotel noSpa = new Hotel("Simple", "Tver", "Standard", 3, 20, 2000_00);
        checkThrows("spa requested when absent", () -> noSpa.calculateStayCost(2, true));
    }

    // ===== Конкретный строитель: ResortHotelBuilder =====

    private static void testResortHotelBuilder() {
        section("ResortHotelBuilder");
        ResortHotelBuilder rb = new ResortHotelBuilder("Sochi", 10, true);
        check("builder type", rb.getBuilderType(), "Resort");
        check("default city", rb.getDefaultCity(), "Sochi");
        check("resort tax", rb.getResortTaxPercent(), 10);
        check("beach access", rb.isBeachAccessIncluded(), true);
        check("initial builtCount", rb.getBuiltCount(), 0);
        check("applyResortMarkup", rb.applyResortMarkup(1000_00), 1100_00L);

        // сборка с пустым городом должна подставить defaultCity
        Hotel h1 = rb.reset()
                .setLocation("Sunny", "")
                .setCategory(4, 50, 10000_00)
                .buildSpa()
                .enableWifi()
                .build();
        check("built city fallback", h1.getCity(), "Sochi");
        check("built price with 10% tax", h1.getBasePricePerNightCents(), 11000_00L);
        check("beach access adds pool", h1.hasPool(), true);
        check("spa added", h1.hasSpa(), true);
        check("wifi added", h1.hasFreeWifi(), true);
        check("builtCount = 1", rb.getBuiltCount(), 1);

        // повторная сборка не должна портить h1
        Hotel h2 = rb.setLocation("Second", "Yalta")
                .setCategory(3, 20, 4000_00)
                .build();
        check("h1 name unchanged", h1.getName(), "Sunny");
        check("h2 name", h2.getName(), "Second");
        check("h2 city", h2.getCity(), "Yalta");
        check("builtCount = 2", rb.getBuiltCount(), 2);

        // статистика и сброс
        check("status report contains built=2", rb.getStatusReport().contains("built=2"), true);
        rb.resetStatistics();
        check("builtCount after reset", rb.getBuiltCount(), 0);

        // валидация параметров строителя
        checkThrows("blank defaultCity", () -> new ResortHotelBuilder(" ", 10, false));
        checkThrows("tax < 0", () -> rb.setResortTaxPercent(-1));
        checkThrows("tax > 50", () -> rb.setResortTaxPercent(51));
        checkThrows("markup <= 0", () -> rb.applyResortMarkup(0));
    }

    // ===== Конкретный строитель: BusinessHotelBuilder =====

    private static void testBusinessHotelBuilder() {
        section("BusinessHotelBuilder");
        BusinessHotelBuilder bb = new BusinessHotelBuilder("Moscow", 150, true);
        check("builder type", bb.getBuilderType(), "Business");
        check("default city", bb.getDefaultCity(), "Moscow");
        check("conference seats", bb.getConferenceSeats(), 150);
        check("airport transfer", bb.hasAirportTransfer(), true);
        check("adjusted price with transfer", bb.calculateAdjustedPrice(5000_00), 6000_00L);

        Hotel h1 = bb.reset()
                .setLocation("City Plaza", null)
                .setCategory(4, 60, 8000_00)
                .buildConferenceHall()
                .build();
        check("city fallback to Moscow", h1.getCity(), "Moscow");
        check("price with transfer (+1000)", h1.getBasePricePerNightCents(), 9000_00L);
        check("wifi enabled by default", h1.hasFreeWifi(), true);
        check("conference hall", h1.hasConferenceHall(), true);
        check("builtCount = 1", bb.getBuiltCount(), 1);

        // отключаем трансфер: надбавки быть не должно
        bb.setAirportTransfer(false);
        check("adjusted price without transfer", bb.calculateAdjustedPrice(5000_00), 5000_00L);
        bb.resetStatistics();
        check("builtCount after reset", bb.getBuiltCount(), 0);

        checkThrows("blank defaultCity", () -> new BusinessHotelBuilder("", 50, false));
        checkThrows("seats <= 0", () -> bb.setConferenceSeats(0));
        checkThrows("price <= 0", () -> bb.calculateAdjustedPrice(-10));
    }

    // ===== Директор: HotelDirector =====

    private static void testHotelDirector() {
        section("HotelDirector");
        ResortHotelBuilder rb = new ResortHotelBuilder("Sochi", 0, false);
        BusinessHotelBuilder bb = new BusinessHotelBuilder("Kazan", 80, false);
        HotelDirector director = new HotelDirector(rb, "Petrov");

        check("director name", director.getDirectorName(), "Petrov");
        check("initial projectsCompleted", director.getProjectsCompleted(), 0);

        Hotel eco = director.buildEconomyHotel("Eco", "Sochi");
        check("eco stars", eco.getStars(), 2);
        check("eco rooms", eco.getRoomCount(), 30);
        check("eco wifi", eco.hasFreeWifi(), true);
        check("eco pool", eco.hasPool(), false);

        Hotel stdResort = director.buildStandardHotel("StdResort", "Sochi");
        check("stdResort stars", stdResort.getStars(), 4);
        check("stdResort has pool", stdResort.hasPool(), true);
        check("stdResort no confHall", stdResort.hasConferenceHall(), false);

        // меняем строителя у директора на бизнес-строителя
        director.setBuilder(bb);
        Hotel stdBiz = director.buildStandardHotel("StdBiz", "Kazan");
        check("stdBiz type", stdBiz.getHotelType(), "Business");
        check("stdBiz has confHall", stdBiz.hasConferenceHall(), true);

        Hotel luxBiz = director.buildLuxuryHotel("LuxBiz", "Kazan");
        check("luxBiz isLuxury", luxBiz.isLuxury(), true);
        check("luxBiz amenities", luxBiz.countAmenities(), 4);

        check("projectsCompleted = 4", director.getProjectsCompleted(), 4);
        long expectedSum = 3500_00L + 7500_00L + 7500_00L + 18000_00L;
        check("totalNightlyRate", director.getTotalNightlyRate(), expectedSum);
        check("stats contains completed=4", director.getDirectorStats().contains("completed=4"), true);

        director.resetStats();
        check("projectsCompleted after reset", director.getProjectsCompleted(), 0);
        check("totalNightlyRate after reset", director.getTotalNightlyRate(), 0L);

        checkThrows("null builder", () -> director.setBuilder(null));
        checkThrows("blank director name", () -> new HotelDirector(rb, "  "));
    }

    // ===== Вспомогательные методы тестирования =====

    private static void section(String title) {
        System.out.println("-- " + title + " --");
    }

    private static void check(String name, Object actual, Object expected) {
        if (Objects.equals(actual, expected)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL [" + name + "]: expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void checkThrows(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL [" + name + "]: expected IllegalArgumentException, nothing thrown");
        } catch (IllegalArgumentException expected) {
            passed++;
        } catch (Throwable other) {
            failed++;
            System.out.println("FAIL [" + name + "]: expected IllegalArgumentException, got " + other.getClass().getSimpleName());
        }
    }
}
