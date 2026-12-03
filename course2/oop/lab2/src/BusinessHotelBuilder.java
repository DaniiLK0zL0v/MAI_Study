/**
 * Конкретный строитель (ConcreteBuilder) для деловых (бизнес) отелей.
 * Наследует общее состояние от HotelBuilder и добавляет только инфраструктуру для деловых поездок.
 *
 * Собственные атрибуты (3): conferenceSeats, meetingRooms, airportTransfer.
 * Собственные методы (4):   totalEventCapacity(), adjustPrice(), buildMainFeature(), buildLuxuryFeatures().
 */
public class BusinessHotelBuilder extends HotelBuilder {

    // собственные атрибуты делового направления
    private int conferenceSeats;     // вместимость главного конференц-зала (число посадочных мест)
    private int meetingRooms;        // количество отдельных малых переговорных комнат
    private boolean airportTransfer; // включен ли трансфер гостей из аэропорта в стандарт сети

    /**
     * Конструктор бизнес-строителя: передает город в родительский конструктор super(defaultCity)
     * и настраивает параметры деловой инфраструктуры.
     */
    public BusinessHotelBuilder(String defaultCity, int conferenceSeats, int meetingRooms, boolean airportTransfer) {
        super(defaultCity);
        setConferenceSeats(conferenceSeats);
        setMeetingRooms(meetingRooms);
        setAirportTransfer(airportTransfer);
    }

    // ===== Геттеры и сеттеры собственных полей =====

    public int getConferenceSeats() {
        return conferenceSeats;
    }

    public final void setConferenceSeats(int conferenceSeats) {
        // конференц-зал должен вмещать хотя бы одного участника
        if (conferenceSeats <= 0) {
            throw new IllegalArgumentException("Conference seats must be positive");
        }
        this.conferenceSeats = conferenceSeats;
    }

    public int getMeetingRooms() {
        return meetingRooms;
    }

    public final void setMeetingRooms(int meetingRooms) {
        // малых переговорных может быть 0 или больше, но не отрицательное число
        if (meetingRooms < 0) {
            throw new IllegalArgumentException("Meeting rooms must not be negative");
        }
        this.meetingRooms = meetingRooms;
    }

    public boolean hasAirportTransfer() {
        return airportTransfer;
    }

    public final void setAirportTransfer(boolean airportTransfer) {
        this.airportTransfer = airportTransfer;
    }

    // ===== Собственные методы бизнес-строителя =====

    /**
     * Метод 1: считает общую деловую вместимость отеля для мероприятий
     * (места главного зала плюс по 10 мест на каждую переговорную комнату).
     */
    public int totalEventCapacity() {
        return conferenceSeats + meetingRooms * 10;
    }

    /**
     * Метод 2: рассчитывает деловой тариф за ночь.
     * Если в стандарт включен трансфер из аэропорта, к базовой цене добавляется 800 руб.
     */
    @Override
    public int adjustPrice(int basePrice) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        return airportTransfer ? basePrice + 800 : basePrice;
    }

    /**
     * Метод 3: строит главное профильное удобство бизнес-отеля - конференц-зал.
     * Благодаря полиморфизму директору не нужно проверять тип строителя через if.
     */
    @Override
    public void buildMainFeature() {
        getHotel().setHasConferenceHall(true);
    }

    /**
     * Метод 4: добавляет оснащение для представительского (люкс) бизнес-отеля -
     * помимо конференц-зала открываются бассейн и СПА-зона для отдыха после переговоров.
     */
    @Override
    public void buildLuxuryFeatures() {
        getHotel().setHasPool(true);
        getHotel().setHasSpa(true);
    }
}
