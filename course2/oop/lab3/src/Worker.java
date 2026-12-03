import java.util.Locale;

/**
 * Абстрактный базовый класс работника склада (кладовщика или курьера).
 * Хранит приватные данные о текущей смене, занятости и заработанных средствах.
 */
public abstract class Worker {

    public static final int HOURLY_RATE = 300; // ставка оплаты труда: 300 рублей в час

    private final int id;                  // уникальный табельный номер работника
    private final String name;             // имя работника
    private Warehouse currentWarehouse;    // склад текущей активной смены (null, если не на смене)
    private int shiftHours;                // длительность текущей смены в часах
    private long shiftStartSeconds;        // момент начала смены (в секундах)
    private long shiftEndSeconds;          // момент окончания смены (в секундах)
    private long busyUntilSeconds;         // момент, до которого работник занят текущей задачей
    private int balance;                   // баланс работника в рублях (зарплата минус штрафы)
    private int completedOrders;           // количество выполненных заказов

    protected Worker(int id, String name) {
        if (id <= 0) {
            throw new IllegalArgumentException("Worker id must be positive");
        }
        this.id = id;
        this.name = Product.checkText(name, "Worker name");
    }

    // ===== Геттеры состояния работника =====

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Warehouse getCurrentWarehouse() {
        return currentWarehouse;
    }

    public boolean isOnShift() {
        return currentWarehouse != null;
    }

    public int getShiftHours() {
        return shiftHours;
    }

    public long getShiftStartSeconds() {
        return shiftStartSeconds;
    }

    public long getShiftEndSeconds() {
        return shiftEndSeconds;
    }

    public long getBusyUntilSeconds() {
        return busyUntilSeconds;
    }

    public int getBalance() {
        return balance;
    }

    public int getCompletedOrders() {
        return completedOrders;
    }

    // ===== Полиморфные точки расширения для подклассов =====

    /**
     * Возвращает название роли работника (например, Storekeeper или Courier).
     */
    public abstract String getRole();

    /**
     * Проверяет, явился ли работник к началу смены (переопределяется у курьера в Задании 2).
     */
    protected abstract boolean checkAttendanceOnShiftStart();

    // полиморфная привязка к списку нужной роли на складе без проверок instanceof
    abstract void attachToWarehouse(Warehouse warehouse);

    // полиморфное удаление из списка активной смены склада
    abstract void detachFromWarehouse(Warehouse warehouse);

    // начисляет штраф работнику (используется подклассом при неявке на смену)
    protected final void applyFine(int fineAmount) {
        if (fineAmount < 0) {
            throw new IllegalArgumentException("Fine amount must not be negative");
        }
        this.balance -= fineAmount;
    }

    // ===== Управление сменами и занятостью =====

    /**
     * Работник приходит на склад и сам назначает длительность смены в часах.
     */
    public ShiftStatus startShift(Warehouse warehouse, int hours, long currentTimeSeconds) {
        if (warehouse == null) {
            throw new IllegalArgumentException("Warehouse must not be null");
        }
        if (hours <= 0) {
            throw new IllegalArgumentException("Shift hours must be positive");
        }
        if (currentTimeSeconds < 0) {
            throw new IllegalArgumentException("Time must not be negative");
        }
        if (currentWarehouse != null) {
            return ShiftStatus.ALREADY_ON_SHIFT;
        }
        // проверяем явку работника (курьер может не прийти и получить штраф)
        if (!checkAttendanceOnShiftStart()) {
            return ShiftStatus.NO_SHOW_FINED;
        }
        this.currentWarehouse = warehouse;
        this.shiftHours = hours;
        this.shiftStartSeconds = currentTimeSeconds;
        this.shiftEndSeconds = currentTimeSeconds + hours * 3600L;
        if (this.busyUntilSeconds < currentTimeSeconds) {
            this.busyUntilSeconds = currentTimeSeconds;
        }
        attachToWarehouse(warehouse);
        return ShiftStatus.STARTED;
    }

    /**
     * Завершает смену после истечения ее времени и начисляет оплату (300 руб./час).
     * После завершения работник может взять новую смену.
     */
    public ShiftEndStatus finishShift(long currentTimeSeconds) {
        if (currentTimeSeconds < 0) {
            throw new IllegalArgumentException("Time must not be negative");
        }
        if (currentWarehouse == null) {
            return ShiftEndStatus.NO_ACTIVE_SHIFT;
        }
        if (currentTimeSeconds < shiftEndSeconds) {
            return ShiftEndStatus.SHIFT_NOT_FINISHED;
        }
        if (currentTimeSeconds < busyUntilSeconds) {
            return ShiftEndStatus.STILL_BUSY;
        }
        // выплачиваем заработную плату за отработанные часы и освобождаем смену
        this.balance += shiftHours * HOURLY_RATE;
        Warehouse finishedAt = this.currentWarehouse;
        this.currentWarehouse = null;
        this.shiftHours = 0;
        this.shiftStartSeconds = 0;
        this.shiftEndSeconds = 0;
        detachFromWarehouse(finishedAt);
        return ShiftEndStatus.COMPLETED;
    }

    /**
     * Проверяет, находится ли работник на смене в указанный момент времени.
     */
    public boolean isOnShiftAt(long timeSeconds) {
        return currentWarehouse != null
                && timeSeconds >= shiftStartSeconds
                && timeSeconds < shiftEndSeconds;
    }

    /**
     * Проверяет, укладывается ли интервал работы [startSeconds, endSeconds] целиком в смену.
     */
    public boolean isOnShiftDuring(long startSeconds, long endSeconds) {
        return currentWarehouse != null
                && startSeconds >= shiftStartSeconds
                && endSeconds <= shiftEndSeconds;
    }

    // резервирует время работника под выполнение заказа (вызывается складом)
    void assignBusyUntil(long finishTimeSeconds) {
        this.busyUntilSeconds = finishTimeSeconds;
        this.completedOrders++;
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "%s %s (#%d, balance=%d RUB, orders=%d)",
                getRole(), name, id, balance, completedOrders
        );
    }
}
