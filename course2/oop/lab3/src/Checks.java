import java.util.Locale;

/**
 * Общие проверки аргументов и форматирование времени для классов модели.
 */
public final class Checks {

    private Checks() {
    }

    /**
     * Проверяет, что строка не null и не пустая, и убирает лишние пробелы по краям.
     */
    public static String checkText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.strip();
    }

    /**
     * Проверяет, что ссылка не равна null.
     */
    public static <T> T checkNotNull(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be null");
        }
        return value;
    }

    /**
     * Проверяет, что целое число строго больше нуля.
     */
    public static int checkPositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive");
        }
        return value;
    }

    /**
     * Проверяет, что целое число неотрицательно.
     */
    public static int checkNotNegative(int value, String fieldName) {
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " must not be negative");
        }
        return value;
    }

    /**
     * Проверяет, что время или счетчик (long) неотрицательны.
     */
    public static long checkNotNegative(long value, String fieldName) {
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " must not be negative");
        }
        return value;
    }

    /**
     * Переводит время симуляции (в секундах от начала суток) в строку HH:MM:SS.
     */
    public static String formatClock(long totalSeconds) {
        checkNotNegative(totalSeconds, "Time");
        long day = totalSeconds / 86_400L;
        long secOfDay = totalSeconds % 86_400L;
        long hours = secOfDay / 3600L;
        long minutes = (secOfDay % 3600L) / 60L;
        long seconds = secOfDay % 60L;
        if (day == 0) {
            return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.ROOT, "day+%d %02d:%02d:%02d", day, hours, minutes, seconds);
    }
}
