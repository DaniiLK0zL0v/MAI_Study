import java.util.Locale;

/**
 * Директор (Director) в паттерне Строитель.
 * Управляет порядком шагов сборки, работая только с абстракцией HotelBuilder
 * без проверок конкретного типа строителя (соблюдение OCP и DIP).
 */
public class HotelDirector {

    private HotelBuilder builder;   // текущий строитель отелей
    private String directorName;    // имя руководителя проектов
    private int completedProjects;  // количество построенных отелей

    public HotelDirector(HotelBuilder builder, String directorName) {
        setBuilder(builder);
        setDirectorName(directorName);
        setCompletedProjects(0);
    }

    // ===== Геттеры и сеттеры =====

    public HotelBuilder getBuilder() {
        return builder;
    }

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

    // общий начальный шаг для всех рецептов директора
    private void startProject(String name, int stars, int rooms, int basePrice) {
        builder.reset();
        builder.setupBase(name, stars, rooms, basePrice);
        completedProjects++;
    }

    // ===== Собственные методы директора =====

    /**
     * Строит отель эконом-класса (2 звезды, без дополнительных зон).
     */
    public Hotel buildEconomyHotel(String name) {
        startProject(name, 2, 30, 3500);
        return builder.build();
    }

    /**
     * Строит стандартный отель (4 звезды + профильное удобство выбранного строителя).
     */
    public Hotel buildStandardHotel(String name) {
        startProject(name, 4, 80, 7500);
        builder.buildMainFeature();
        return builder.build();
    }

    /**
     * Строит отель класса люкс (5 звезд + профильное и люксовое удобства).
     */
    public Hotel buildLuxuryHotel(String name) {
        startProject(name, 5, 150, 15000);
        builder.buildMainFeature();
        builder.buildLuxuryFeatures();
        return builder.build();
    }

    /**
     * Возвращает краткую сводку о работе директора.
     */
    public String getSummary() {
        return String.format(
                Locale.ROOT,
                "Director %s: completed %d projects",
                directorName, completedProjects
        );
    }
}
