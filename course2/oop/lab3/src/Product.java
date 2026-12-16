import java.util.Locale;

/**
 * Товар в системе доставки заказов.
 */
public final class Product {

    private final int id;       // уникальный идентификатор товара
    private final String name;  // название товара
    private final int price;    // цена за одну единицу в рублях

    /**
     * Создает товар с заданным идентификатором, названием и ценой.
     */
    public Product(int id, String name, int price) {
        this.id = Checks.checkPositive(id, "Product id");
        this.name = Checks.checkText(name, "Product name");
        this.price = Checks.checkPositive(price, "Product price");
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }

    // сравнение товаров по неизменяемому идентификатору (класс final, симметрия сохранена)
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Product other = (Product) obj;
        return this.id == other.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (#%d, %d RUB)", name, id, price);
    }
}
