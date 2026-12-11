/**
 * Демонстрация работы паттерна «Строитель» (вложенный Hotel.Builder) на примере отелей.
 *
 * Показывает четыре сценария сборки через цепочку вызовов:
 * 1) эконом-отель с базовыми параметрами (удобства по умолчанию выключены);
 * 2) курортный люкс с пресетом applyResortOptions() и проверкой методов Hotel;
 * 3) деловой отель с пресетом applyBusinessOptions();
 * 4) нестандартный отель с точечным включением отдельной опции (только СПА).
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=== Economy hotel (defaults) ===");
        Hotel economy = new Hotel.Builder("Sea Breeze", "Sochi")
                .setStars(2)
                .setRooms(30)
                .setPricePerNight(3500)
                .build();
        System.out.println(economy);

        System.out.println();
        System.out.println("=== Luxury resort hotel ===");
        Hotel luxuryResort = new Hotel.Builder("Grand Riviera", "Sochi")
                .setStars(5)
                .setRooms(150)
                .setPricePerNight(16500)
                .applyResortOptions()
                .build();
        System.out.println(luxuryResort);
        System.out.println("Grand Riviera is luxury: " + luxuryResort.isLuxury());
        System.out.println("5 nights at Grand Riviera: " + luxuryResort.calculateStayCost(5) + " RUB");
        System.out.println("Max guests (2 per room): " + luxuryResort.maxGuests(2));

        System.out.println();
        System.out.println("=== Business hotel ===");
        Hotel business = new Hotel.Builder("Metro Plaza", "Moscow")
                .setStars(4)
                .setRooms(80)
                .setPricePerNight(8300)
                .applyBusinessOptions()
                .build();
        System.out.println(business);

        System.out.println();
        System.out.println("=== Custom hotel ===");
        Hotel custom = new Hotel.Builder("Mountain Chalet", "Sochi")
                .setStars(4)
                .setRooms(25)
                .setPricePerNight(11500)
                .setHasSpa(true)
                .build();
        System.out.println(custom);
    }
}
