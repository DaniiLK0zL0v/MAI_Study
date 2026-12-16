import java.util.HashMap;
import java.util.Map;

/**
 * Поставщик товаров, пополняющий запасы складов.
 */
public final class Supplier {

    private final String name;                      // название компании-поставщика
    private final Map<Product, Integer> stock;      // текущие остатки товаров у поставщика

    public Supplier(String name) {
        this.name = Checks.checkText(name, "Supplier name");
        this.stock = new HashMap<>();
    }

    public String getName() {
        return name;
    }

    /**
     * Добавляет партию товара на склад самого поставщика.
     */
    public void addStock(Product product, int quantity) {
        Checks.checkNotNull(product, "Product");
        Checks.checkPositive(quantity, "Supply quantity");
        int current = stock.getOrDefault(product, 0);
        stock.put(product, current + quantity);
    }

    /**
     * Возвращает доступное количество товара у поставщика.
     */
    public int getAvailable(Product product) {
        Checks.checkNotNull(product, "Product");
        return stock.getOrDefault(product, 0);
    }

    /**
     * Отгружает товар складу: отдает запрошенное количество, а если не хватает — сколько есть.
     */
    public int supply(Product product, int requestedQuantity) {
        Checks.checkNotNull(product, "Product");
        Checks.checkPositive(requestedQuantity, "Requested quantity");
        int available = stock.getOrDefault(product, 0);
        int shipped = Math.min(available, requestedQuantity);
        if (shipped > 0) {
            int remaining = available - shipped;
            if (remaining == 0) {
                stock.remove(product);
            } else {
                stock.put(product, remaining);
            }
        }
        return shipped;
    }
}
