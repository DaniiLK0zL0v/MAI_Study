import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Склад системы экспресс-доставки.
 * Управляет остатками товаров, сменами работников, графиком работы и сборкой/доставкой заказов.
 */
public final class Warehouse {

    // внутренний результат предварительного расчета доставки заказа со склада
    static final class DeliveryPlan {
        final OrderStatus status;
        final Map<Product, Integer> availableItems;
        final Storekeeper storekeeper;
        final Courier courier;
        final long assemblyEnd;
        final long pickupTime;
        final long expectedDelivery;
        final long courierReturn;

        private DeliveryPlan(
                OrderStatus status,
                Map<Product, Integer> availableItems,
                Storekeeper storekeeper,
                Courier courier,
                long assemblyEnd,
                long pickupTime,
                long expectedDelivery,
                long courierReturn
        ) {
            this.status = status;
            this.availableItems = availableItems;
            this.storekeeper = storekeeper;
            this.courier = courier;
            this.assemblyEnd = assemblyEnd;
            this.pickupTime = pickupTime;
            this.expectedDelivery = expectedDelivery;
            this.courierReturn = courierReturn;
        }

        static DeliveryPlan failed(OrderStatus status) {
            return new DeliveryPlan(status, Collections.emptyMap(), null, null, 0, 0, 0, 0);
        }

        static DeliveryPlan ready(
                Map<Product, Integer> items,
                Storekeeper storekeeper,
                Courier courier,
                long assemblyEnd,
                long pickupTime,
                long expectedDelivery,
                long courierReturn
        ) {
            return new DeliveryPlan(
                    OrderStatus.DELIVERED,
                    items,
                    storekeeper,
                    courier,
                    assemblyEnd,
                    pickupTime,
                    expectedDelivery,
                    courierReturn
            );
        }

        boolean isReady() {
            return status == OrderStatus.DELIVERED;
        }
    }

    private final String name;                      // название склада
    private final Location location;                // координаты склада (1..100)
    private final boolean alwaysOpen;               // круглосуточный ли режим работы
    private final int openHour;                     // час открытия (0..23)
    private final int closeHour;                    // час закрытия (1..24)
    private final Map<Product, Integer> stock;      // инвентаризация (остатки товаров)
    private final List<Storekeeper> storekeepers;   // сборщики на активной смене
    private final List<Courier> couriers;           // курьеры на активной смене

    /**
     * Создает круглосуточный склад (используется в Задании 1 и для 24/7 складов Задания 2).
     */
    public Warehouse(String name, Location location) {
        this.name = Product.checkText(name, "Warehouse name");
        if (location == null) {
            throw new IllegalArgumentException("Warehouse location must not be null");
        }
        this.location = location;
        this.alwaysOpen = true;
        this.openHour = 0;
        this.closeHour = 24;
        this.stock = new LinkedHashMap<>();
        this.storekeepers = new ArrayList<>();
        this.couriers = new ArrayList<>();
    }

    /**
     * Создает склад с ограниченными часами работы (Задание 2).
     */
    public Warehouse(String name, Location location, int openHour, int closeHour) {
        this.name = Product.checkText(name, "Warehouse name");
        if (location == null) {
            throw new IllegalArgumentException("Warehouse location must not be null");
        }
        if (openHour < 0 || openHour > 23) {
            throw new IllegalArgumentException("Open hour must be between 0 and 23");
        }
        if (closeHour < 1 || closeHour > 24) {
            throw new IllegalArgumentException("Close hour must be between 1 and 24");
        }
        if (openHour == closeHour) {
            throw new IllegalArgumentException("Open and close hours must differ");
        }
        this.location = location;
        this.alwaysOpen = false;
        this.openHour = openHour;
        this.closeHour = closeHour;
        this.stock = new LinkedHashMap<>();
        this.storekeepers = new ArrayList<>();
        this.couriers = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }

    public boolean isAlwaysOpen() {
        return alwaysOpen;
    }

    public int getOpenHour() {
        return openHour;
    }

    public int getCloseHour() {
        return closeHour;
    }

    /**
     * Проверяет, открыт ли склад в указанный момент времени (в секундах).
     */
    public boolean isOpenAt(long timeSeconds) {
        if (timeSeconds < 0) {
            throw new IllegalArgumentException("Time must not be negative");
        }
        if (alwaysOpen) {
            return true;
        }
        long secOfDay = Math.floorMod(timeSeconds, 86_400L);
        long openSec = openHour * 3600L;
        long closeSec = closeHour * 3600L;
        if (openSec < closeSec) {
            return secOfDay >= openSec && secOfDay < closeSec;
        }
        // поддержка ночного графика (например, с 20:00 до 06:00)
        return secOfDay >= openSec || secOfDay < closeSec;
    }

    /**
     * Заказывает товар у поставщика и пополняет сток фактически привезенным количеством.
     */
    public int requestSupply(Supplier supplier, Product product, int quantity) {
        if (supplier == null) {
            throw new IllegalArgumentException("Supplier must not be null");
        }
        int delivered = supplier.supply(product, quantity);
        if (delivered > 0) {
            int current = stock.getOrDefault(product, 0);
            stock.put(product, current + delivered);
        }
        return delivered;
    }

    /**
     * Возвращает текущий остаток конкретного товара на складе.
     */
    public int getStockQuantity(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        return stock.getOrDefault(product, 0);
    }

    /**
     * Возвращает неизменяемую копию всех остатков склада.
     */
    public Map<Product, Integer> getStockSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(stock));
    }

    public List<Storekeeper> getActiveStorekeepers() {
        return Collections.unmodifiableList(new ArrayList<>(storekeepers));
    }

    public List<Courier> getActiveCouriers() {
        return Collections.unmodifiableList(new ArrayList<>(couriers));
    }

    // методы регистрации работников текущей смены (вызываются из Worker)
    void registerStorekeeper(Storekeeper storekeeper) {
        if (!storekeepers.contains(storekeeper)) {
            storekeepers.add(storekeeper);
        }
    }

    void unregisterStorekeeper(Storekeeper storekeeper) {
        storekeepers.remove(storekeeper);
    }

    void registerCourier(Courier courier) {
        if (!couriers.contains(courier)) {
            couriers.add(courier);
        }
    }

    void unregisterCourier(Courier courier) {
        couriers.remove(courier);
    }

    // рассчитывает план сборки и доставки без списания стоков (используется и складом, и диспетчером)
    DeliveryPlan estimateOrder(Order order, long currentTimeSeconds) {
        if (order == null) {
            throw new IllegalArgumentException("Order must not be null");
        }
        if (currentTimeSeconds < 0) {
            throw new IllegalArgumentException("Time must not be negative");
        }
        if (!isOpenAt(currentTimeSeconds)) {
            return DeliveryPlan.failed(OrderStatus.WAREHOUSE_CLOSED);
        }

        // определяем, какие позиции заказа реально есть в стоке склада
        Map<Product, Integer> availableItems = new LinkedHashMap<>();
        for (Map.Entry<Product, Integer> entry : order.getRequestedItems().entrySet()) {
            Product product = entry.getKey();
            int inStock = stock.getOrDefault(product, 0);
            int take = Math.min(entry.getValue(), inStock);
            if (take > 0) {
                availableItems.put(product, take);
            }
        }
        if (availableItems.isEmpty()) {
            return DeliveryPlan.failed(OrderStatus.OUT_OF_STOCK);
        }

        // ищем сборщика, который закончит сборку раньше всех в пределах своей смены и работы склада
        long assemblyDuration = Storekeeper.assemblyDurationSeconds(availableItems.size());
        Storekeeper bestPicker = null;
        long bestAssemblyEnd = Long.MAX_VALUE;
        for (Storekeeper picker : storekeepers) {
            long start = Math.max(currentTimeSeconds, picker.getBusyUntilSeconds());
            long end = start + assemblyDuration;
            if (picker.isOnShiftDuring(start, end) && isOpenAt(start) && isOpenAt(end - 1)) {
                if (end < bestAssemblyEnd) {
                    bestAssemblyEnd = end;
                    bestPicker = picker;
                }
            }
        }
        if (bestPicker == null) {
            return DeliveryPlan.failed(OrderStatus.NO_AVAILABLE_WORKERS);
        }

        // ищем курьера, который сможет забрать собранный заказ со склада раньше всех (с учетом возврата)
        Courier bestCourier = null;
        long bestPickup = Long.MAX_VALUE;
        for (Courier courier : couriers) {
            long pickup = Math.max(bestAssemblyEnd, courier.getBusyUntilSeconds());
            if (courier.isOnShiftAt(pickup) && isOpenAt(pickup)) {
                if (pickup < bestPickup) {
                    bestPickup = pickup;
                    bestCourier = courier;
                }
            }
        }
        if (bestCourier == null) {
            return DeliveryPlan.failed(OrderStatus.NO_AVAILABLE_WORKERS);
        }

        Location customerAddress = order.getCustomer().getAddress();
        long walkSec = Courier.walkSeconds(location, customerAddress);
        long deliverySec = Courier.deliverySeconds(location, customerAddress);
        long expectedDelivery = bestPickup + deliverySec;
        long courierReturn = expectedDelivery + walkSec;

        return DeliveryPlan.ready(
                availableItems,
                bestPicker,
                bestCourier,
                bestAssemblyEnd,
                bestPickup,
                expectedDelivery,
                courierReturn
        );
    }

    /**
     * Принимает заказ на склад, согласует неполное наличие с клиентом,
     * обновляет стоки и назначает сборщика и курьера.
     */
    public OrderStatus processOrder(Order order, long currentTimeSeconds) {
        if (order == null) {
            throw new IllegalArgumentException("Order must not be null");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("Order has already been processed");
        }

        DeliveryPlan plan = estimateOrder(order, currentTimeSeconds);
        if (!plan.isReady()) {
            order.markFailed(plan.status, this);
            return plan.status;
        }

        // если каких-то товаров не хватило, спрашиваем подтверждение у клиента
        if (!order.getRequestedItems().equals(plan.availableItems)) {
            boolean accepted = order.getCustomer().confirmPartialOrder(
                    order.getRequestedItems(),
                    plan.availableItems
            );
            if (!accepted) {
                order.markFailed(OrderStatus.CANCELLED_BY_CUSTOMER, this);
                return OrderStatus.CANCELLED_BY_CUSTOMER;
            }
        }

        // списываем фактически собранные товары из инвентаря склада
        for (Map.Entry<Product, Integer> entry : plan.availableItems.entrySet()) {
            Product product = entry.getKey();
            int remaining = stock.get(product) - entry.getValue();
            if (remaining == 0) {
                stock.remove(product);
            } else {
                stock.put(product, remaining);
            }
        }

        // резервируем сборщика на время сборки, а курьера — с учетом обратной дороги на склад
        plan.storekeeper.assignBusyUntil(plan.assemblyEnd);
        plan.courier.assignBusyUntil(plan.courierReturn);

        order.markScheduled(
                this,
                plan.availableItems,
                plan.storekeeper,
                plan.courier,
                plan.assemblyEnd,
                plan.pickupTime,
                plan.expectedDelivery,
                plan.courierReturn
        );
        return OrderStatus.DELIVERED;
    }

    @Override
    public String toString() {
        String hours = alwaysOpen
                ? "24/7"
                : String.format(Locale.ROOT, "%02d:00-%02d:00", openHour, closeHour);
        return String.format(Locale.ROOT, "Warehouse %s at %s (%s)", name, location, hours);
    }
}
