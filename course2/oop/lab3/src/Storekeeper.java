/**
 * Кладовщик (сборщик заказов), работающий внутри склада.
 */
public final class Storekeeper extends Worker {

    public static final int SECONDS_PER_PRODUCT_ID = 45; // сборка одного ID товара занимает 45 секунд

    public Storekeeper(int id, String name) {
        super(id, name);
    }

    /**
     * Считает время сборки заказа по количеству различных ID товаров в нем.
     */
    public static long assemblyDurationSeconds(int distinctProductIds) {
        if (distinctProductIds <= 0) {
            throw new IllegalArgumentException("Distinct product IDs count must be positive");
        }
        return (long) distinctProductIds * SECONDS_PER_PRODUCT_ID;
    }

    @Override
    public String getRole() {
        return "Storekeeper";
    }

    @Override
    protected boolean checkAttendanceOnShiftStart() {
        // кладовщик всегда выходит на назначенную смену
        return true;
    }

    @Override
    void attachToWarehouse(Warehouse warehouse) {
        warehouse.registerStorekeeper(this);
    }

    @Override
    void detachFromWarehouse(Warehouse warehouse) {
        warehouse.unregisterStorekeeper(this);
    }
}
