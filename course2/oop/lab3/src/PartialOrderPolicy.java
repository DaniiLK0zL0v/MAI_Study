import java.util.Map;

/**
 * Правило принятия решения клиентом при неполном наличии товаров на складе (Задание 2).
 */
@FunctionalInterface
public interface PartialOrderPolicy {

    /**
     * Возвращает true, если клиент согласен получить доступную часть заказа,
     * или false, если клиент полностью отказывается от заказа.
     */
    boolean acceptPartialOrder(Map<Product, Integer> requestedItems, Map<Product, Integer> availableItems);
}
