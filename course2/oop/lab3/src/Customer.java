import java.util.Map;

/**
 * Зарегистрированный пользователь системы доставки.
 * Все поля строго приватные, класс закрыт для наследования (final).
 */
public final class Customer {

    // стандартные стратегии ответа клиента при неполном наличии товаров
    public static final PartialOrderPolicy ACCEPT_PARTIAL = (requested, available) -> true;
    public static final PartialOrderPolicy CANCEL_IF_MISSING = (requested, available) -> false;

    private final int id;                   // идентификатор пользователя
    private final String name;              // имя пользователя
    private Location address;               // координаты адреса доставки
    private PartialOrderPolicy orderPolicy; // решение клиента при отсутствии части товаров

    /**
     * Конструктор Задания 1: пользователь по умолчанию соглашается на доступные товары.
     */
    public Customer(int id, String name, Location address) {
        this(id, name, address, ACCEPT_PARTIAL);
    }

    /**
     * Конструктор Задания 2: пользователь с явным правилом согласования неполного заказа.
     */
    public Customer(int id, String name, Location address, PartialOrderPolicy orderPolicy) {
        this.id = Checks.checkPositive(id, "Customer id");
        this.name = Checks.checkText(name, "Customer name");
        setAddress(address);
        setOrderPolicy(orderPolicy);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Location getAddress() {
        return address;
    }

    public void setAddress(Location address) {
        this.address = Checks.checkNotNull(address, "Customer address");
    }

    public PartialOrderPolicy getOrderPolicy() {
        return orderPolicy;
    }

    public void setOrderPolicy(PartialOrderPolicy orderPolicy) {
        this.orderPolicy = Checks.checkNotNull(orderPolicy, "Partial order policy");
    }

    /**
     * Создает новый заказ от имени данного пользователя.
     */
    public Order createOrder(int orderId, Map<Product, Integer> items, long createdAtSeconds) {
        return new Order(orderId, this, items, createdAtSeconds);
    }

    /**
     * Запрашивает у пользователя подтверждение, если на складе есть не все позиции заказа.
     */
    public boolean confirmPartialOrder(Map<Product, Integer> requested, Map<Product, Integer> available) {
        return orderPolicy.acceptPartialOrder(requested, available);
    }
}
