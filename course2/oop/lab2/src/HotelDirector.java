import java.util.Locale;

/**
 * Директор (Director) в порождающем паттерне "Строитель".
 * Хранит стандартные сценарии (рецепты) постройки отелей разного класса: эконом, стандарт и люкс.
 *
 * Соблюдение SOLID:
 * - DIP (инверсия зависимостей): зависит только от абстрактного класса HotelBuilder;
 * - OCP (открытость/закрытость): внутри директора нет ни одной проверки типа конкретного строителя
 *   (никаких if / instanceof). Если добавить новый класс строителя (например, горнолыжного отеля),
 *   код HotelDirector менять не придется.
 *
 * Собственные атрибуты (3): builder, directorName, completedProjects.
 * Собственные методы (4):   buildEconomyHotel(), buildStandardHotel(), buildLuxuryHotel(), getSummary().
 */
public class HotelDirector {

    private HotelBuilder builder;   // ссылка на текущего строителя (можно менять на лету через setBuilder)
    private String directorName;    // фамилия или название управляющего проектами
    private int completedProjects;  // счетчик отелей, построенных под управлением этого директора

    /**
     * Конструктор: связывает директора с выбранным строителем и задает имя руководителя.
     */
    public HotelDirector(HotelBuilder builder, String directorName) {
        setBuilder(builder);
        setDirectorName(directorName);
        setCompletedProjects(0);
    }

    // ===== Геттеры и сеттеры =====

    public HotelBuilder getBuilder() {
        return builder;
    }

    /**
     * Позволяет в любой момент переключить директора на другого строителя (например, с курортного на деловой).
     */
    public final void setBuilder(HotelBuilder builder) {
        if (builder == null) {
            throw new IllegalArgumentException("Builder must not be null");
        }
        this.builder = builder;
    }

    public String getDirectorName() {
        return directorName;
    }

    public final void setDirectorName(String directorName) {
        this.directorName = Hotel.checkText(directorName, "Director name");
    }

    public int getCompletedProjects() {
        return completedProjects;
    }

    public final void setCompletedProjects(int completedProjects) {
        if (completedProjects < 0) {
            throw new IllegalArgumentException("Completed projects must not be negative");
        }
        this.completedProjects = completedProjects;
    }

    /**
     * Приватный вспомогательный метод: выполняет общий начальный этап любого проекта
     * (сброс заготовки, установка базовых параметров и учет проекта в статистике),
     * чтобы не повторять эти три строки в каждом из трех рецептов сборки.
     */
    private void startProject(String name, int stars, int rooms, int basePrice) {
        builder.reset();
        builder.setupBase(name, stars, rooms, basePrice);
        completedProjects++;
    }

    // ===== Собственные методы директора =====

    /**
     * Метод 1: рецепт отеля эконом-класса (2 звезды, 30 номеров, без дополнительных зон).
     */
    public Hotel buildEconomyHotel(String name) {
        startProject(name, 2, 30, 3500);
        return builder.build();
    }

    /**
     * Метод 2: рецепт стандартного отеля (4 звезды, 80 номеров + главная профильная зона строителя).
     * Курортный строитель в buildMainFeature() сам добавит бассейн, а деловой - конференц-зал.
     */
    public Hotel buildStandardHotel(String name) {
        startProject(name, 4, 80, 7500);
        builder.buildMainFeature();
        return builder.build();
    }

    /**
     * Метод 3: рецепт отеля класса люкс (5 звезд, 150 номеров + профильная и люксовая зоны).
     */
    public Hotel buildLuxuryHotel(String name) {
        startProject(name, 5, 150, 15000);
        builder.buildMainFeature();
        builder.buildLuxuryFeatures();
        return builder.build();
    }

    /**
     * Метод 4: возвращает краткий текстовый отчет о числе завершенных директором проектов.
     */
    public String getSummary() {
        return String.format(
                Locale.ROOT,
                "Director %s: completed %d projects",
                directorName, completedProjects
        );
    }
}
