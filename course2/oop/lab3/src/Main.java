import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Демонстрация работы системы экспресс-доставки заказов (Задание 1 и Задание 2).
 * Весь сценарий построен как взаимодействие между объектами предметной области.
 */
public class Main {

    public static void main(String[] args) {
        runTask1Demo();
        System.out.println();
        runTask2Demo();
    }

    // ===== Задание 1: работа одного склада, смен, сборки, доставки, возврата и оплаты =====
    private static void runTask1Demo() {
        System.out.println("=== Task 1: Single Warehouse Flow ===");

        // товары и поставщик
        Product milk = new Product(1, "Milk", 100);
        Product bread = new Product(2, "Bread", 60);
        Product cheese = new Product(3, "Cheese", 250);

        Supplier supplier = new Supplier("AgroTrade");
        supplier.addStock(milk, 10);
        supplier.addStock(bread, 2);

        // склад делает закупки у поставщика (хлеба привезут только 2 шт. вместо запрошенных 5)
        Warehouse warehouse = new Warehouse("Central", new Location(10, 10));
        int milkDelivered = warehouse.requestSupply(supplier, milk, 5);
        int breadDelivered = warehouse.requestSupply(supplier, bread, 5);
        System.out.println("Restocked milk=" + milkDelivered + ", bread=" + breadDelivered);

        // работники выходят на 2-часовую смену в 09:00:00 (32400 с)
        long morning = 9 * 3600L;
        Storekeeper picker = new Storekeeper(101, "Alexey");
        Courier courier = new Courier(201, "Dmitry");
        System.out.println("Picker shift: " + picker.startShift(warehouse, 2, morning));
        System.out.println("Courier shift: " + courier.startShift(warehouse, 2, morning));

        // пользователь на расстоянии 5 у.е. (13, 14) делает заказ (сыра нет на складе — он пропустится)
        Customer customer = new Customer(1, "Ivan", new Location(13, 14));
        Map<Product, Integer> cart = new LinkedHashMap<>();
        cart.put(milk, 2);
        cart.put(bread, 1);
        cart.put(cheese, 1);

        Order order1 = customer.createOrder(1, cart, morning);
        warehouse.processOrder(order1, morning);
        System.out.println(order1);
        System.out.println("Courier busy until (with return): " + Product.formatClock(courier.getBusyUntilSeconds()));

        // второй заказ через 1 минуту ждет, пока курьер вернется на склад в 09:08:30
        Map<Product, Integer> secondCart = new LinkedHashMap<>();
        secondCart.put(milk, 1);
        Order order2 = customer.createOrder(2, secondCart, morning + 60);
        warehouse.processOrder(order2, morning + 60);
        System.out.println(order2);

        // в 11:00:00 смена (2 часа) заканчивается: работники получают по 600 руб. и могут взять новую смену
        long shiftEnd = 11 * 3600L;
        System.out.println("Picker finish: " + picker.finishShift(shiftEnd) + " -> " + picker);
        System.out.println("Courier finish: " + courier.finishShift(shiftEnd) + " -> " + courier);
        System.out.println("Courier new shift at 12:00: " + courier.startShift(warehouse, 3, 12 * 3600L));
    }

    // ===== Задание 2: сеть складов, часы работы, выбор быстрейшего, отказ клиента и штраф курьера =====
    private static void runTask2Demo() {
        System.out.println("=== Task 2: Multi-Warehouse Network ===");

        Product coffee = new Product(10, "Coffee", 400);
        Product cake = new Product(11, "Cake", 300);

        Supplier supplier = new Supplier("FoodHub");
        supplier.addStock(coffee, 20);
        supplier.addStock(cake, 5);

        // три склада: дневной близкий (09:00-21:00), круглосуточный средний и круглосуточный дальний
        Warehouse nearDayWarehouse = new Warehouse("NearDay", new Location(20, 20), 9, 21);
        Warehouse midNightWarehouse = new Warehouse("Mid24h", new Location(26, 28));
        Warehouse farWarehouse = new Warehouse("Far24h", new Location(70, 70));

        nearDayWarehouse.requestSupply(supplier, coffee, 5);
        nearDayWarehouse.requestSupply(supplier, cake, 5);
        midNightWarehouse.requestSupply(supplier, coffee, 5); // на Mid24h нет пирожных (cake)
        farWarehouse.requestSupply(supplier, coffee, 5);

        DeliveryService service = new DeliveryService();
        service.addWarehouse(nearDayWarehouse);
        service.addWarehouse(midNightWarehouse);
        service.addWarehouse(farWarehouse);

        // курьер с вероятностью неявки 0.5 и штрафом 500 руб.: первая попытка (0.2 < 0.5) — неявка!
        double[] rolls = {0.2, 0.8};
        int[] idx = {0};
        Courier riskyCourier = new Courier(301, "Oleg", 0.5, 500, () -> rolls[idx[0]++]);
        long dayTime = 14 * 3600L;
        System.out.println("Risky courier 1st shift attempt: "
                + riskyCourier.startShift(nearDayWarehouse, 4, dayTime)
                + ", balance=" + riskyCourier.getBalance() + " RUB");
        System.out.println("Risky courier 2nd shift attempt: "
                + riskyCourier.startShift(nearDayWarehouse, 4, dayTime));

        new Storekeeper(102, "Maria").startShift(nearDayWarehouse, 4, dayTime);

        // днем (14:00) открыт близкий склад NearDay — заказ уходит на него как самый быстрый
        Customer anna = new Customer(2, "Anna", new Location(23, 24), Customer.CANCEL_IF_MISSING);
        Map<Product, Integer> fullCart = new LinkedHashMap<>();
        fullCart.put(coffee, 1);
        fullCart.put(cake, 1);

        Order dayOrder = anna.createOrder(10, fullCart, dayTime);
        service.placeOrder(dayOrder, dayTime);
        System.out.println(dayOrder);

        // ночью (22:00) NearDay уже закрыт; работает Mid24h, но там нет Cake
        long nightTime = 22 * 3600L;
        new Storekeeper(103, "Pavel").startShift(midNightWarehouse, 4, nightTime);
        new Courier(302, "Nikita").startShift(midNightWarehouse, 4, nightTime);
        new Storekeeper(104, "Igor").startShift(farWarehouse, 4, nightTime);
        new Courier(303, "Sergey").startShift(farWarehouse, 4, nightTime);

        // Анна не согласна на частичный заказ -> заказ отменяется без списания стоков
        Order cancelledOrder = anna.createOrder(11, fullCart, nightTime);
        service.placeOrder(cancelledOrder, nightTime);
        System.out.println(cancelledOrder + " (coffee left on Mid24h: "
                + midNightWarehouse.getStockQuantity(coffee) + ")");

        // Борис соглашается получить доступную часть -> заказ выполняет ближайший открытый Mid24h
        Customer boris = new Customer(3, "Boris", new Location(23, 24), Customer.ACCEPT_PARTIAL);
        Order partialNightOrder = boris.createOrder(12, fullCart, nightTime);
        service.placeOrder(partialNightOrder, nightTime);
        System.out.println(partialNightOrder);
    }
}
