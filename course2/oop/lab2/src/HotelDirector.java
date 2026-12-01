import java.util.Locale;

/**
 * Директор (Director) в паттерне Строитель.
 * Инкапсулирует стандартные сценарии (рецепты) сборки отелей разного уровня,
 * работая с любым строителем через интерфейс HotelBuilder.
 */
public class HotelDirector {

    private HotelBuilder builder;    // текущий строитель отеля
    private String directorName;     // имя руководителя проектов или компании
    private int projectsCompleted;   // количество завершенных проектов
    private long totalNightlyRate;   // суммарная стоимость одной ночи по всем проектам (в копейках)

    /**
     * Создает директора с заданным строителем и именем.
     */
    public HotelDirector(HotelBuilder builder, String directorName) {
        setBuilder(builder);
        setDirectorName(directorName);
        this.projectsCompleted = 0;
        this.totalNightlyRate = 0;
    }

    // ===== Геттеры и сеттеры =====

    public HotelBuilder getBuilder() {
        return builder;
    }

    public final void setBuilder(HotelBuilder builder) {
        if (builder == null) {
            throw new IllegalArgumentException("Hotel builder must not be null");
        }
        this.builder = builder;
    }

    public String getDirectorName() {
        return directorName;
    }

    public final void setDirectorName(String directorName) {
        if (directorName == null || directorName.isBlank()) {
            throw new IllegalArgumentException("Director name must not be blank");
        }
        this.directorName = directorName.strip();
    }

    public int getProjectsCompleted() {
        return projectsCompleted;
    }

    public long getTotalNightlyRate() {
        return totalNightlyRate;
    }

    // ===== Собственные методы директора =====

    // фиксирует завершенный проект в статистике директора
    private Hotel finalizeProject(Hotel hotel) {
        projectsCompleted++;
        totalNightlyRate += hotel.getBasePricePerNightCents();
        return hotel;
    }

    /**
     * Строит отель эконом-класса: 2 звезды, 30 номеров, базовый набор (Wi-Fi).
     */
    public Hotel buildEconomyHotel(String name, String city) {
        Hotel hotel = builder.reset()
                .setLocation(name, city)
                .setCategory(2, 30, 3500_00)
                .enableWifi()
                .build();
        return finalizeProject(hotel);
    }

    /**
     * Строит стандартный отель: 4 звезды, 80 номеров, Wi-Fi и профильная зона.
     */
    public Hotel buildStandardHotel(String name, String city) {
        builder.reset()
                .setLocation(name, city)
                .setCategory(4, 80, 7500_00)
                .enableWifi();
        // для курортного отеля добавляем бассейн, для бизнес-отеля — конференц-зал
        if ("Resort".equals(builder.getBuilderType())) {
            builder.buildPool();
        } else {
            builder.buildConferenceHall();
        }
        return finalizeProject(builder.build());
    }

    /**
     * Строит отель класса люкс: 5 звезд, 150 номеров и полный набор удобств.
     */
    public Hotel buildLuxuryHotel(String name, String city) {
        Hotel hotel = builder.reset()
                .setLocation(name, city)
                .setCategory(5, 150, 18000_00)
                .buildPool()
                .buildConferenceHall()
                .buildSpa()
                .enableWifi()
                .build();
        return finalizeProject(hotel);
    }

    /**
     * Сбрасывает статистику директора.
     */
    public void resetStats() {
        this.projectsCompleted = 0;
        this.totalNightlyRate = 0;
    }

    /**
     * Возвращает текстовый отчет о выполненных директором проектах.
     */
    public String getDirectorStats() {
        return String.format(
                Locale.ROOT,
                "Director %s (%s builder): completed=%d, sumNightlyRate=%s",
                directorName,
                builder.getBuilderType(),
                projectsCompleted,
                Money.format(totalNightlyRate)
        );
    }
}
