import java.util.Random;

/**
 * Курьер, доставляющий собранные заказы со склада пользователю и возвращающийся обратно.
 * В Задании 2 с заданной вероятностью может не явиться на смену и получить штраф.
 */
public final class Courier extends Worker {

    public static final int WAREHOUSE_EXIT_SECONDS = 60;   // выход со склада — 1 минута
    public static final int HANDOVER_SECONDS = 60;         // передача заказа клиенту — 1 минута
    public static final int SECONDS_PER_DISTANCE_UNIT = 30; // 1 у.е. расстояния — 30 секунд

    private final double noShowProbability; // вероятность неявки на смену от 0.0 до 1.0
    private final int noShowFine;           // размер штрафа за неявку в рублях
    private final Random random;            // генератор случайных чисел [0.0, 1.0)
    private int noShowCount;                // количество зафиксированных неявок

    /**
     * Конструктор Задания 1: курьер всегда является на смену без штрафов.
     */
    public Courier(int id, String name) {
        this(id, name, 0.0, 0, new Random());
    }

    /**
     * Конструктор Задания 2: курьер с вероятностью неявки на склад и штрафом.
     */
    public Courier(int id, String name, double noShowProbability, int noShowFine) {
        this(id, name, noShowProbability, noShowFine, new Random());
    }

    /**
     * Конструктор Задания 2 с заданным генератором Random (удобно для воспроизводимых тестов).
     */
    public Courier(int id, String name, double noShowProbability, int noShowFine, Random random) {
        super(id, name);
        if (Double.isNaN(noShowProbability) || noShowProbability < 0.0 || noShowProbability > 1.0) {
            throw new IllegalArgumentException("No-show probability must be between 0.0 and 1.0");
        }
        if (noShowFine < 0) {
            throw new IllegalArgumentException("No-show fine must not be negative");
        }
        if (random == null) {
            throw new IllegalArgumentException("Random must not be null");
        }
        this.noShowProbability = noShowProbability;
        this.noShowFine = noShowFine;
        this.random = random;
    }

    public double getNoShowProbability() {
        return noShowProbability;
    }

    public int getNoShowFine() {
        return noShowFine;
    }

    public int getNoShowCount() {
        return noShowCount;
    }

    /**
     * Считает время ходьбы между двумя точками (30 секунд на каждую единицу расстояния).
     * Это же время требуется курьеру для возврата от клиента обратно на склад.
     */
    public static long walkSeconds(Location from, Location to) {
        return Math.round(SECONDS_PER_DISTANCE_UNIT * from.distanceTo(to));
    }

    /**
     * Считает время доставки от момента взятия заказа на складе до выдачи клиенту:
     * 60 с (выход со склада) + 30 * расстояние + 60 с (вручение заказа).
     */
    public static long deliverySeconds(Location warehouseLocation, Location customerLocation) {
        return WAREHOUSE_EXIT_SECONDS
                + walkSeconds(warehouseLocation, customerLocation)
                + HANDOVER_SECONDS;
    }

    @Override
    public String getRole() {
        return "Courier";
    }

    @Override
    protected boolean checkAttendanceOnShiftStart() {
        // если выпала неявка, смена не открывается, а курьеру начисляется штраф
        if (noShowProbability > 0.0 && random.nextDouble() < noShowProbability) {
            noShowCount++;
            applyFine(noShowFine);
            return false;
        }
        return true;
    }

    @Override
    void attachToWarehouse(Warehouse warehouse) {
        warehouse.registerCourier(this);
    }

    @Override
    void detachFromWarehouse(Warehouse warehouse) {
        warehouse.unregisterCourier(this);
    }
}
