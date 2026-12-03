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
        if (id <= 0) {
            throw new IllegalArgumentException("Product id must be positive");
        }
        if (price <= 0) {
            throw new IllegalArgumentException("Product price must be positive");
        }
        this.id = id;
        this.name = checkText(name, "Product name");
        this.price = price;
    }

    // общая проверка непустых строк для классов пакета без дублирования кода
    static String checkText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.strip();
    }

    // переводит время симуляции (в секундах от начала суток) в строку HH:MM:SS
    static String formatClock(long totalSeconds) {
        long day = totalSeconds / 86_400L;
        long secOfDay = Math.floorMod(totalSeconds, 86_400L);
        long hours = secOfDay / 3600L;
        long minutes = (secOfDay % 3600L) / 60L;
        long seconds = secOfDay % 60L;
        if (day == 0) {
            return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.ROOT, "day+%d %02d:%02d:%02d", day, hours, minutes, seconds);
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
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (#%d, %d RUB)", name, id, price);
    }
}
