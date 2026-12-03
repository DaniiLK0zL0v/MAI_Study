import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Диспетчер сети складов (Задание 2).
 * Направляет заказ на тот работающий склад, который доставит его клиенту быстрее всех.
 */
public final class DeliveryService {

    private final List<Warehouse> warehouses; // зарегистрированные склады сети

    public DeliveryService() {
        this.warehouses = new ArrayList<>();
    }

    /**
     * Добавляет склад в сеть доставки.
     */
    public void addWarehouse(Warehouse warehouse) {
        if (warehouse == null) {
            throw new IllegalArgumentException("Warehouse must not be null");
        }
        if (!warehouses.contains(warehouse)) {
            warehouses.add(warehouse);
        }
    }

    public List<Warehouse> getWarehouses() {
        return Collections.unmodifiableList(new ArrayList<>(warehouses));
    }

    /**
     * Подбирает открытый склад с минимальным ожидаемым временем доставки и передает ему заказ.
     */
    public OrderStatus placeOrder(Order order, long currentTimeSeconds) {
        if (order == null) {
            throw new IllegalArgumentException("Order must not be null");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("Order has already been processed");
        }
        if (warehouses.isEmpty()) {
            throw new IllegalArgumentException("Delivery service has no warehouses");
        }

        Warehouse bestWarehouse = null;
        long earliestDelivery = Long.MAX_VALUE;
        OrderStatus bestFailureReason = OrderStatus.WAREHOUSE_CLOSED;

        for (Warehouse warehouse : warehouses) {
            Warehouse.DeliveryPlan plan = warehouse.estimateOrder(order, currentTimeSeconds);
            if (plan.isReady()) {
                if (plan.expectedDelivery < earliestDelivery) {
                    earliestDelivery = plan.expectedDelivery;
                    bestWarehouse = warehouse;
                }
            } else {
                bestFailureReason = pickMoreSpecificReason(bestFailureReason, plan.status);
            }
        }

        if (bestWarehouse == null) {
            order.markFailed(bestFailureReason, null);
            return bestFailureReason;
        }
        return bestWarehouse.processOrder(order, currentTimeSeconds);
    }

    // выбирает наиболее информативную причину отказа, если ни один склад не смог взять заказ
    private static OrderStatus pickMoreSpecificReason(OrderStatus current, OrderStatus candidate) {
        if (current == OrderStatus.NO_AVAILABLE_WORKERS || candidate == OrderStatus.NO_AVAILABLE_WORKERS) {
            return OrderStatus.NO_AVAILABLE_WORKERS;
        }
        if (current == OrderStatus.OUT_OF_STOCK || candidate == OrderStatus.OUT_OF_STOCK) {
            return OrderStatus.OUT_OF_STOCK;
        }
        return OrderStatus.WAREHOUSE_CLOSED;
    }
}
