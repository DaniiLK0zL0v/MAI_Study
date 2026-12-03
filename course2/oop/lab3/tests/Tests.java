import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Автоматические проверки домашнего задания по ООП (модель системы доставки заказов).
 * Проверяет инкапсуляцию, все сущности, формулы времени, смены, Задание 1 и Задание 2.
 */
public class Tests {

    private static int passed = 0; // число успешных проверок
    private static int failed = 0; // число проваленных проверок

    public static void main(String[] args) {
        testEncapsulation();
        testLocationAndProduct();
        testSupplierAndRestock();
        testWorkersShiftsAndFines();
        testSingleWarehouseFlow();
        testMultiWarehouseAndTask2();

        System.out.println();
        if (failed == 0) {
            System.out.println("All tests passed: " + passed + " of " + passed);
        } else {
            System.out.println("Passed " + passed + " of " + (passed + failed) + ", failed " + failed);
            System.exit(1);
        }
    }

    // ===== 1. Проверка приватности всех полей и защиты коллекций =====

    private static void testEncapsulation() {
        section("Encapsulation");
        Class<?>[] modelClasses = {
                Location.class, Product.class, Supplier.class, Worker.class,
                Storekeeper.class, Courier.class, Customer.class, Order.class,
                Warehouse.class, DeliveryService.class
        };
        // проверяем, что ни у одного класса нет неконстантных публичных или пакетных полей
        for (Class<?> cls : modelClasses) {
            boolean allPrivate = true;
            for (Field field : cls.getDeclaredFields()) {
                int mod = field.getModifiers();
                boolean isPublicConstant = Modifier.isPublic(mod)
                        && Modifier.isStatic(mod)
                        && Modifier.isFinal(mod);
                if (!isPublicConstant && !Modifier.isPrivate(mod)) {
                    allPrivate = false;
                }
            }
            check(cls.getSimpleName() + " fields are private", allPrivate, true);
        }
        check("Worker is abstract", Modifier.isAbstract(Worker.class.getModifiers()), true);
        check("Customer is final", Modifier.isFinal(Customer.class.getModifiers()), true);
        check("Courier is final", Modifier.isFinal(Courier.class.getModifiers()), true);
        check("Warehouse is final", Modifier.isFinal(Warehouse.class.getModifiers()), true);
    }

    // ===== 2. Координаты, евклидово расстояние и товары =====

    private static void testLocationAndProduct() {
        section("Location and Product");
        Location a = new Location(1, 1);
        Location b = new Location(4, 5);
        check("x=1", a.getX(), 1);
        check("y=1", a.getY(), 1);
        check("3-4-5 triangle distance", a.distanceTo(b), 5.0);
        check("max coord 100", new Location(100, 100).getX(), 100);

        checkThrows("coord x < 1", () -> new Location(0, 10));
        checkThrows("coord y > 100", () -> new Location(10, 101));
        checkThrows("distanceTo null", () -> a.distanceTo(null));

        Product p1 = new Product(1, "  Milk ", 120);
        Product p1SameId = new Product(1, "Milk 3.2%", 130);
        Product p2 = new Product(2, "Bread", 55);
        check("name stripped", p1.getName(), "Milk");
        check("price", p1.getPrice(), 120);
        check("products equal by id", p1.equals(p1SameId), true);
        check("different products", p1.equals(p2), false);
        check("formatClock same day", Product.formatClock(9 * 3600L + 5 * 60L + 7L), "09:05:07");
        check("formatClock next day", Product.formatClock(86_400L + 60L), "day+1 00:01:00");

        checkThrows("id <= 0", () -> new Product(0, "Milk", 100));
        checkThrows("blank name", () -> new Product(1, "  ", 100));
        checkThrows("price <= 0", () -> new Product(1, "Milk", 0));
    }

    // ===== 3. Поставщик и пополнение стоков склада =====

    private static void testSupplierAndRestock() {
        section("Supplier and Warehouse Restock");
        Product apples = new Product(1, "Apples", 150);
        Product water = new Product(2, "Water", 50);

        Supplier supplier = new Supplier("FreshCo");
        supplier.addStock(apples, 7);

        Warehouse warehouse = new Warehouse("Main", new Location(10, 10));
        // запрашиваем 5 из 7 — привозят ровно 5
        check("full supply", warehouse.requestSupply(supplier, apples, 5), 5);
        check("warehouse stock = 5", warehouse.getStockQuantity(apples), 5);
        check("supplier left = 2", supplier.getAvailable(apples), 2);

        // запрашиваем еще 10, но у поставщика осталось только 2 — привозят 2
        check("partial supply", warehouse.requestSupply(supplier, apples, 10), 2);
        check("warehouse stock = 7", warehouse.getStockQuantity(apples), 7);
        check("supplier left = 0", supplier.getAvailable(apples), 0);

        // товара нет совсем — привозят 0
        check("zero supply", warehouse.requestSupply(supplier, water, 3), 0);
        check("water stock = 0", warehouse.getStockQuantity(water), 0);

        checkThrows("unmodifiable warehouse stock",
                () -> warehouse.getStockSnapshot().put(water, 99),
                UnsupportedOperationException.class);
        checkThrows("negative supply qty", () -> supplier.addStock(apples, 0));
    }

    // ===== 4. Работники, смены, оплата 300 руб./ч и штраф за неявку курьера =====

    private static void testWorkersShiftsAndFines() {
        section("Workers, Shifts, Pay and Fines");
        Warehouse wh = new Warehouse("North", new Location(50, 50));
        Storekeeper picker = new Storekeeper(1, "Ivan");

        check("assembly 1 ID = 45s", Storekeeper.assemblyDurationSeconds(1), 45L);
        check("assembly 3 IDs = 135s", Storekeeper.assemblyDurationSeconds(3), 135L);

        // формула доставки: расстояние 5 у.е. -> ходьба 150с, доставка 60+150+60=270с
        Location whLoc = new Location(10, 10);
        Location custLoc = new Location(13, 14);
        check("walk 5 units = 150s", Courier.walkSeconds(whLoc, custLoc), 150L);
        check("delivery 5 units = 270s", Courier.deliverySeconds(whLoc, custLoc), 270L);

        // смена на 3 часа с 10:00 (36000с) до 13:00 (46800с)
        check("start shift", picker.startShift(wh, 3, 36_000L), ShiftStatus.STARTED);
        check("cannot start twice", picker.startShift(wh, 2, 36_100L), ShiftStatus.ALREADY_ON_SHIFT);
        check("too early to finish", picker.finishShift(40_000L), ShiftEndStatus.SHIFT_NOT_FINISHED);
        check("finish at 13:00", picker.finishShift(46_800L), ShiftEndStatus.COMPLETED);
        check("3h * 300 RUB = 900 RUB", picker.getBalance(), 900);
        check("can start new shift", picker.startShift(wh, 1, 50_000L), ShiftStatus.STARTED);

        // курьер с вероятностью неявки 0.4 и штрафом 500 руб.
        double[] seq = {0.15, 0.39, 0.40};
        int[] pos = {0};
        Courier c = new Courier(2, "Petr", 0.4, 500, () -> seq[pos[0]++]);

        check("1st roll 0.15 < 0.4 -> no show", c.startShift(wh, 2, 1000L), ShiftStatus.NO_SHOW_FINED);
        check("not on shift after no show", c.isOnShift(), false);
        check("balance -500", c.getBalance(), -500);
        check("2nd roll 0.39 < 0.4 -> no show", c.startShift(wh, 2, 1000L), ShiftStatus.NO_SHOW_FINED);
        check("balance -1000", c.getBalance(), -1000);
        check("noShowCount = 2", c.getNoShowCount(), 2);

        check("3rd roll 0.40 >= 0.4 -> started", c.startShift(wh, 4, 1000L), ShiftStatus.STARTED);
        check("finish 4h shift (+1200)", c.finishShift(1000L + 4 * 3600L), ShiftEndStatus.COMPLETED);
        check("net balance = -1000 + 1200 = 200", c.getBalance(), 200);

        checkThrows("prob > 1", () -> new Courier(3, "X", 1.1, 100, () -> 0.5));
        checkThrows("negative fine", () -> new Courier(3, "X", 0.5, -1, () -> 0.5));
        checkThrows("hours <= 0", () -> picker.startShift(wh, 0, 100L));
    }

    // ===== 5. Задание 1: полный цикл заказа, возврат курьера и границы смены =====

    private static void testSingleWarehouseFlow() {
        section("Task 1: Single Warehouse Order Flow");
        Product p1 = new Product(1, "Juice", 100);
        Product p2 = new Product(2, "Cookies", 80);
        Product p3 = new Product(3, "Tea", 200);

        Supplier supplier = new Supplier("Sup");
        supplier.addStock(p1, 10);
        supplier.addStock(p2, 1);

        Warehouse wh = new Warehouse("Single", new Location(10, 10));
        wh.requestSupply(supplier, p1, 5);
        wh.requestSupply(supplier, p2, 1);

        Storekeeper sk = new Storekeeper(10, "Picker");
        Courier cr = new Courier(20, "Runner");
        sk.startShift(wh, 1, 0L); // смена [0..3600)
        cr.startShift(wh, 1, 0L); // смена [0..3600)

        // клиент в точке (13, 14): расстояние = 5, ходьба = 150с, доставка = 270с, возврат = 150с
        Customer cust = new Customer(1, "Client", new Location(13, 14));
        Map<Product, Integer> items = new LinkedHashMap<>();
        items.put(p1, 2);
        items.put(p2, 3); // на складе только 1 шт.
        items.put(p3, 1); // на складе 0 шт. -> пропускается

        Order o1 = cust.createOrder(1, items, 100L);
        check("o1 delivered", wh.processOrder(o1, 100L), OrderStatus.DELIVERED);
        check("o1 partial", o1.isPartial(), true);
        check("fulfilled 2 distinct IDs", o1.getFulfilledItems().size(), 2);
        check("p2 fulfilled qty = 1", o1.getFulfilledItems().get(p2), 1);
        check("total price = 2*100 + 1*80 = 280", o1.calculateTotalPrice(), 280);
        // сборка 2 ID = 90с -> конец сборки 190с, забор 190с, доставка 190+270=460с, возврат 460+150=610с
        check("assemblyEnd = 190", o1.getAssemblyEndSeconds(), 190L);
        check("pickup = 190", o1.getPickupSeconds(), 190L);
        check("ETA = 460", o1.getExpectedDeliverySeconds(), 460L);
        check("courier return = 610", o1.getCourierReturnSeconds(), 610L);
        check("stock p1 left = 3", wh.getStockQuantity(p1), 3);
        check("stock p2 left = 0", wh.getStockQuantity(p2), 0);

        // второй заказ в момент 200с: сборщик свободен (190 <= 200), соберет 1 ID к 245с,
        // но курьер еще идет обратно до 610с -> заберет заказ только в 610с!
        Map<Product, Integer> items2 = new LinkedHashMap<>();
        items2.put(p1, 1);
        Order o2 = cust.createOrder(2, items2, 200L);
        check("o2 delivered after courier return", wh.processOrder(o2, 200L), OrderStatus.DELIVERED);
        check("o2 assemblyEnd = 245", o2.getAssemblyEndSeconds(), 245L);
        check("o2 pickup waits until 610", o2.getPickupSeconds(), 610L);
        check("o2 ETA = 610 + 270 = 880", o2.getExpectedDeliverySeconds(), 880L);

        // заказ за 20 секунд до конца смены (3580с): сборка закончится в 3625 > 3600 -> нет работников
        Order lateOrder = cust.createOrder(3, items2, 3580L);
        check("shift ending blocks assembly", wh.processOrder(lateOrder, 3580L), OrderStatus.NO_AVAILABLE_WORKERS);
        check("stock unchanged on failure", wh.getStockQuantity(p1), 2);
    }

    // ===== 6. Задание 2: несколько складов, график работы и согласование с клиентом =====

    private static void testMultiWarehouseAndTask2() {
        section("Task 2: Multi-Warehouse Routing and Customer Confirmation");
        Product bread = new Product(1, "Bread", 60);
        Product butter = new Product(2, "Butter", 180);

        Supplier sup = new Supplier("Sup2");
        sup.addStock(bread, 50);
        sup.addStock(butter, 50);

        // склад 1: близкий (10, 10), но работает с 08:00 до 20:00
        Warehouse nearDay = new Warehouse("NearDay", new Location(10, 10), 8, 20);
        // склад 2: средний (16, 18), круглосуточный
        Warehouse mid24 = new Warehouse("Mid24", new Location(16, 18));
        // склад 3: ночной график с 22:00 до 06:00 в точке (10, 12)
        Warehouse nightOnly = new Warehouse("NightOnly", new Location(10, 12), 22, 6);

        check("nightOnly open at 23:00", nightOnly.isOpenAt(23 * 3600L), true);
        check("nightOnly open at 03:00", nightOnly.isOpenAt(3 * 3600L), true);
        check("nightOnly closed at 12:00", nightOnly.isOpenAt(12 * 3600L), false);

        nearDay.requestSupply(sup, bread, 10);
        nearDay.requestSupply(sup, butter, 10);
        mid24.requestSupply(sup, bread, 10); // на mid24 нет масла!

        DeliveryService service = new DeliveryService();
        service.addWarehouse(mid24);
        service.addWarehouse(nearDay);

        long noon = 12 * 3600L;
        new Storekeeper(1, "S1").startShift(nearDay, 8, noon);
        Courier nearCourier = new Courier(2, "C1");
        nearCourier.startShift(nearDay, 8, noon);

        new Storekeeper(3, "S2").startShift(mid24, 12, noon);
        new Courier(4, "C2").startShift(mid24, 12, noon);

        Customer strictCust = new Customer(1, "Strict", new Location(10, 10), Customer.CANCEL_IF_MISSING);
        Map<Product, Integer> justBread = new LinkedHashMap<>();
        justBread.put(bread, 1);

        // в 12:00 NearDay ближе к (10,10) (расстояние 0 против 10) -> выбирается NearDay
        Order o1 = strictCust.createOrder(1, justBread, noon);
        check("routed to fastest warehouse", service.placeOrder(o1, noon), OrderStatus.DELIVERED);
        check("chosen NearDay", o1.getWarehouse(), nearDay);

        // если курьер NearDay надолго занят дальней доставкой, более далекий Mid24 становится быстрее!
        Customer farCust = new Customer(2, "Far", new Location(90, 90));
        Order heavy = farCust.createOrder(2, justBread, noon);
        nearDay.processOrder(heavy, noon); // займет nearCourier на ~6900 секунд

        Order o3 = strictCust.createOrder(3, justBread, noon + 10);
        check("rerouted when near courier busy", service.placeOrder(o3, noon + 10), OrderStatus.DELIVERED);
        check("chosen Mid24 because faster now", o3.getWarehouse(), mid24);

        // в 21:00 NearDay закрыт; на открытом Mid24 нет масла -> строгий клиент отменяет весь заказ
        long evening = 21 * 3600L;
        Map<Product, Integer> breadAndButter = new LinkedHashMap<>();
        breadAndButter.put(bread, 2);
        breadAndButter.put(butter, 1);

        int breadBefore = mid24.getStockQuantity(bread);
        Order cancelled = strictCust.createOrder(4, breadAndButter, evening);
        check("strict customer cancels partial", service.placeOrder(cancelled, evening), OrderStatus.CANCELLED_BY_CUSTOMER);
        check("stock untouched after cancel", mid24.getStockQuantity(bread), breadBefore);

        // лояльный клиент соглашается на один хлеб без масла -> заказ выполняется на Mid24
        Customer flexCust = new Customer(3, "Flex", new Location(10, 10), Customer.ACCEPT_PARTIAL);
        Order accepted = flexCust.createOrder(5, breadAndButter, evening);
        check("flexible customer accepts partial", service.placeOrder(accepted, evening), OrderStatus.DELIVERED);
        check("bread deducted by 2", mid24.getStockQuantity(bread), breadBefore - 2);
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
        checkThrows(name, action, IllegalArgumentException.class);
    }

    private static void checkThrows(String name, Runnable action, Class<? extends Throwable> expectedType) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL " + name + ": expected " + expectedType.getSimpleName() + ", nothing thrown");
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                passed++;
            } else {
                failed++;
                System.out.println("FAIL " + name + ": expected " + expectedType.getSimpleName() + ", got " + t);
            }
        }
    }
}
