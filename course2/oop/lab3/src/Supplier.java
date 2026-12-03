import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Поставщик товаров, пополняющий запасы складов.
 */
public final class Supplier {

    private final String name;                      // название компании-поставщика
    private final Map<Product, Integer> stock;      // текущие остатки товаров у поставщика

    public Supplier(String name) {
        this.name = Product.checkText(name, "Supplier name");
        this.stock = new LinkedHashMap<>();
    }

    public String getName() {
        return name;
    }

    /**
     * Добавляет партию товара на склад самого поставщика.
     */
    public void addStock(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Supply quantity must be positive");
        }
        int current = stock.getOrDefault(product, 0);
        stock.put(product, current + quantity);
    }

    /**
     * Возвращает доступное количество товара у поставщика.
     */
    public int getAvailable(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        return stock.getOrDefault(product, 0);
    }

    /**
     * Отгружает товар складу: отдает запрошенное количество, а если не хватает — сколько есть.
     */
    public int supply(Product product, int requestedQuantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("Requested quantity must be positive");
        }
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

    /**
     * Возвращает защитную копию остатков поставщика.
     */
    public Map<Product, Integer> getStockSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(stock));
    }
}
