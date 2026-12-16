import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Заказ пользователя со списком запрошенных и фактически собранных товаров,
 * назначенными работниками и расчетным временем доставки.
 */
public final class Order {

    private final int id;                                // номер заказа
    private final Customer customer;                     // заказчик
    private final Map<Product, Integer> requestedItems;  // изначально запрошенные товары
    private final long createdAtSeconds;                 // момент оформления заказа

    private Map<Product, Integer> fulfilledItems;        // фактически собранные со склада товары
    private OrderStatus status;                          // текущий статус заказа
    private Warehouse warehouse;                         // склад, выполняющий заказ
    private Storekeeper storekeeper;                     // назначенный сборщик
    private Courier courier;                             // назначенный курьер
    private long assemblyEndSeconds;                     // момент окончания сборки
    private long pickupSeconds;                          // момент передачи заказа курьеру на складе
    private long expectedDeliverySeconds;                // ожидаемый момент вручения клиенту
    private long courierReturnSeconds;                   // момент возврата курьера на склад

    public Order(int id, Customer customer, Map<Product, Integer> items, long createdAtSeconds) {
        this.id = Checks.checkPositive(id, "Order id");
        this.customer = Checks.checkNotNull(customer, "Customer");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items must not be empty");
        }
        this.createdAtSeconds = Checks.checkNotNegative(createdAtSeconds, "Order creation time");
        Map<Product, Integer> copy = new LinkedHashMap<>();
        for (Map.Entry<Product, Integer> entry : items.entrySet()) {
            Product product = Checks.checkNotNull(entry.getKey(), "Order product");
            Integer qty = entry.getValue();
            if (qty == null || qty <= 0) {
                throw new IllegalArgumentException("Product quantity must be positive");
            }
            copy.put(product, qty);
        }
        this.requestedItems = Collections.unmodifiableMap(copy);
        this.fulfilledItems = Collections.emptyMap();
        this.status = OrderStatus.PENDING;
    }

    public int getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Map<Product, Integer> getRequestedItems() {
        return requestedItems;
    }

    public Map<Product, Integer> getFulfilledItems() {
        return fulfilledItems;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public Storekeeper getStorekeeper() {
        return storekeeper;
    }

    public Courier getCourier() {
        return courier;
    }

    public long getCreatedAtSeconds() {
        return createdAtSeconds;
    }

    public long getAssemblyEndSeconds() {
        return assemblyEndSeconds;
    }

    public long getPickupSeconds() {
        return pickupSeconds;
    }

    public long getExpectedDeliverySeconds() {
        return expectedDeliverySeconds;
    }

    public long getCourierReturnSeconds() {
        return courierReturnSeconds;
    }

    /**
     * Считает итоговую стоимость фактически собранных товаров в рублях.
     */
    public int calculateTotalPrice() {
        int sum = 0;
        for (Map.Entry<Product, Integer> entry : fulfilledItems.entrySet()) {
            sum += entry.getKey().getPrice() * entry.getValue();
        }
        return sum;
    }

    /**
     * Проверяет, отличается ли собранный состав заказа от изначально запрошенного.
     */
    public boolean isPartial() {
        return !requestedItems.equals(fulfilledItems);
    }

    // фиксирует отказ по заказу (вызывается складом или диспетчером)
    void markFailed(OrderStatus failureStatus, Warehouse sourceWarehouse) {
        this.status = failureStatus;
        this.warehouse = sourceWarehouse;
        this.fulfilledItems = Collections.emptyMap();
    }

    // фиксирует успешное назначение и все временные отметки доставки
    void markScheduled(
            Warehouse assignedWarehouse,
            Map<Product, Integer> actualItems,
            Storekeeper assignedStorekeeper,
            Courier assignedCourier,
            long assemblyEnd,
            long pickup,
            long expectedDelivery,
            long courierReturn
    ) {
        this.status = OrderStatus.DELIVERED;
        this.warehouse = assignedWarehouse;
        this.fulfilledItems = Collections.unmodifiableMap(new LinkedHashMap<>(actualItems));
        this.storekeeper = assignedStorekeeper;
        this.courier = assignedCourier;
        this.assemblyEndSeconds = assemblyEnd;
        this.pickupSeconds = pickup;
        this.expectedDeliverySeconds = expectedDelivery;
        this.courierReturnSeconds = courierReturn;
    }

    /**
     * Возвращает наглядную сводку по заказу для вывода в демонстрации.
     */
    public String getSummary() {
        if (status != OrderStatus.DELIVERED) {
            String whName = (warehouse == null) ? "none" : warehouse.getName();
            return String.format(
                    Locale.ROOT,
                    "Order #%d [%s] customer=%s, warehouse=%s",
                    id, status, customer.getName(), whName
            );
        }
        return String.format(
                Locale.ROOT,
                "Order #%d [%s] warehouse=%s, items=%d IDs (%d RUB), picker=%s, courier=%s, ETA=%s (in %ds)",
                id,
                status,
                warehouse.getName(),
                fulfilledItems.size(),
                calculateTotalPrice(),
                storekeeper.getName(),
                courier.getName(),
                Checks.formatClock(expectedDeliverySeconds),
                expectedDeliverySeconds - createdAtSeconds
        );
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
