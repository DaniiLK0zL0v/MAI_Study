import java.util.Locale;

/**
 * Координаты точки на плоскости от 1 до 100 (адрес склада или пользователя).
 */
public final class Location {

    public static final int MIN_COORD = 1;   // минимальная координата по условию
    public static final int MAX_COORD = 100; // максимальная координата по условию

    private final int x; // координата по горизонтали
    private final int y; // координата по вертикали

    /**
     * Создает точку с проверкой диапазона координат [1..100].
     */
    public Location(int x, int y) {
        checkCoord(x, "x");
        checkCoord(y, "y");
        this.x = x;
        this.y = y;
    }

    // проверяет попадание координаты в допустимый диапазон
    private static void checkCoord(int value, String axis) {
        if (value < MIN_COORD || value > MAX_COORD) {
            throw new IllegalArgumentException(
                    "Coordinate " + axis + " must be between " + MIN_COORD + " and " + MAX_COORD
            );
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /**
     * Вычисляет евклидово расстояние до другой точки на плоскости.
     */
    public double distanceTo(Location other) {
        if (other == null) {
            throw new IllegalArgumentException("Target location must not be null");
        }
        int dx = this.x - other.x;
        int dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "(%d, %d)", x, y);
    }
}
