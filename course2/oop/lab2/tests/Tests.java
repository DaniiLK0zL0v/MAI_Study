import java.util.Objects;

/**
 * Автоматические проверки классов лабораторной работы 2 (паттерн Строитель — Отель).
 */
public class Tests {

    private static int passed = 0; // число успешных проверок
    private static int failed = 0; // число проваленных проверок

    public static void main(String[] args) {
        testHotel();
        testResortHotelBuilder();
        testBusinessHotelBuilder();
        testHotelDirector();

        System.out.println();
        if (failed == 0) {
            System.out.println("All tests passed: " + passed + " of " + passed);
        } else {
            System.out.println("Passed " + passed + " of " + (passed + failed) + ", failed " + failed);
            System.exit(1);
        }
    }

    // ===== Класс Hotel =====

    private static void testHotel() {
        section("Hotel");
        Hotel h = new Hotel("  Grand Hotel ", " Sochi ", 5, 100, 10000);
        check("name stripped", h.getName(), "Grand Hotel");
        check("city stripped", h.getCity(), "Sochi");
        check("stars", h.getStars(), 5);
        check("rooms", h.getRooms(), 100);
        check("pricePerNight", h.getPricePerNight(), 10000);
        check("pool false initially", h.hasPool(), false);
        check("spa false initially", h.hasSpa(), false);
        check("conf false initially", h.hasConferenceHall(), false);
        check("not luxury without pool/spa", h.isLuxury(), false);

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

        checkThrows("blank name", () -> new Hotel("  ", "Sochi", 3, 10, 1000));
        checkThrows("null city", () -> new Hotel("A", null, 3, 10, 1000));
        checkThrows("stars < 1", () -> h.setStars(0));
        checkThrows("stars > 5", () -> h.setStars(6));
        checkThrows("rooms <= 0", () -> h.setRooms(0));
        checkThrows("price <= 0", () -> h.setPricePerNight(0));
        checkThrows("nights <= 0", () -> h.calculateStayCost(0));
        checkThrows("guests <= 0", () -> h.maxGuests(0));
    }

    // ===== Конкретный строитель ResortHotelBuilder =====

    private static void testResortHotelBuilder() {
        section("ResortHotelBuilder");
        ResortHotelBuilder rb = new ResortHotelBuilder("Sochi", 80, 2, 500);
        check("defaultCity", rb.getDefaultCity(), "Sochi");
        check("seaDistanceMeters", rb.getSeaDistanceMeters(), 80);
        check("poolCount", rb.getPoolCount(), 2);
        check("resortFee", rb.getResortFee(), 500);
        check("isFirstLine <= 100m", rb.isFirstLine(), true);
        check("adjustPrice first line", rb.adjustPrice(5000), 6500);

        rb.setSeaDistanceMeters(300);
        check("isFirstLine > 100m", rb.isFirstLine(), false);
        check("adjustPrice second line", rb.adjustPrice(5000), 5500);

        rb.reset();
        rb.setupBase("Sunny", 4, 50, 7000);
        rb.buildMainFeature();
        Hotel h = rb.build();
        check("built city", h.getCity(), "Sochi");
        check("built price", h.getPricePerNight(), 7500);
        check("main feature sets pool", h.hasPool(), true);
        check("spa still false", h.hasSpa(), false);
        check("builtCount incremented", rb.getBuiltCount(), 1);

        checkThrows("negative sea distance", () -> rb.setSeaDistanceMeters(-1));
        checkThrows("zero pools", () -> rb.setPoolCount(0));
        checkThrows("negative fee", () -> rb.setResortFee(-10));
        checkThrows("non-positive basePrice", () -> rb.adjustPrice(0));
    }

    // ===== Конкретный строитель BusinessHotelBuilder =====

    private static void testBusinessHotelBuilder() {
        section("BusinessHotelBuilder");
        BusinessHotelBuilder bb = new BusinessHotelBuilder("Moscow", 100, 3, true);
        check("defaultCity", bb.getDefaultCity(), "Moscow");
        check("conferenceSeats", bb.getConferenceSeats(), 100);
        check("meetingRooms", bb.getMeetingRooms(), 3);
        check("airportTransfer", bb.hasAirportTransfer(), true);
        check("totalEventCapacity", bb.totalEventCapacity(), 130);
        check("adjustPrice with transfer", bb.adjustPrice(6000), 6800);

        bb.setAirportTransfer(false);
        check("adjustPrice without transfer", bb.adjustPrice(6000), 6000);

        bb.reset();
        bb.setupBase("Plaza", 4, 90, 8000);
        bb.buildMainFeature();
        Hotel h = bb.build();
        check("main feature sets conf hall", h.hasConferenceHall(), true);
        check("pool false on standard business", h.hasPool(), false);
        check("builtCount", bb.getBuiltCount(), 1);

        checkThrows("zero conf seats", () -> bb.setConferenceSeats(0));
        checkThrows("negative meeting rooms", () -> bb.setMeetingRooms(-1));
        checkThrows("null hotel", () -> bb.setHotel(null));
        checkThrows("negative builtCount", () -> bb.setBuiltCount(-1));
    }

    // ===== Класс HotelDirector =====

    private static void testHotelDirector() {
        section("HotelDirector");
        ResortHotelBuilder rb = new ResortHotelBuilder("Sochi", 50, 2, 500);
        BusinessHotelBuilder bb = new BusinessHotelBuilder("Moscow", 150, 5, true);
        HotelDirector director = new HotelDirector(rb, "Petrov");

        check("directorName", director.getDirectorName(), "Petrov");
        check("initial completed", director.getCompletedProjects(), 0);

        // курортные отели через директора
        Hotel ecoResort = director.buildEconomyHotel("Eco Sea");
        check("ecoResort 2*", ecoResort.getStars(), 2);
        check("ecoResort no pool", ecoResort.hasPool(), false);
        check("ecoResort price (3500+500+1000)", ecoResort.getPricePerNight(), 5000);

        Hotel stdResort = director.buildStandardHotel("Std Sea");
        check("stdResort has pool", stdResort.hasPool(), true);
        check("stdResort no conf", stdResort.hasConferenceHall(), false);

        Hotel luxResort = director.buildLuxuryHotel("Lux Sea");
        check("luxResort isLuxury", luxResort.isLuxury(), true);

        // смена строителя без ветвлений внутри директора (OCP / DIP)
        director.setBuilder(bb);
        Hotel stdBiz = director.buildStandardHotel("Std Biz");
        check("stdBiz has conf", stdBiz.hasConferenceHall(), true);
        check("stdBiz no pool", stdBiz.hasPool(), false);
        check("stdBiz price (7500+800)", stdBiz.getPricePerNight(), 8300);

        Hotel luxBiz = director.buildLuxuryHotel("Lux Biz");
        check("luxBiz has conf", luxBiz.hasConferenceHall(), true);
        check("luxBiz isLuxury", luxBiz.isLuxury(), true);

        check("completedProjects = 5", director.getCompletedProjects(), 5);
        check("getSummary", director.getSummary(), "Director Petrov: completed 5 projects");

        checkThrows("null builder", () -> director.setBuilder(null));
        checkThrows("blank director name", () -> director.setDirectorName(" "));
        checkThrows("negative completedProjects", () -> director.setCompletedProjects(-1));
    }

    // ===== Вспомогательные методы тестирования =====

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
