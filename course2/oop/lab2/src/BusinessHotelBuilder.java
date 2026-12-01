/**
 * Конкретный строитель бизнес-отелей.
 * Добавляет только деловые параметры (места в конференц-зале, переговорные, трансфер).
 */
public class BusinessHotelBuilder extends HotelBuilder {

    private int conferenceSeats;     // число мест в главном конференц-зале
    private int meetingRooms;        // количество переговорных комнат
    private boolean airportTransfer; // наличие трансфера из аэропорта

    public BusinessHotelBuilder(String defaultCity, int conferenceSeats, int meetingRooms, boolean airportTransfer) {
        super(defaultCity);
        setConferenceSeats(conferenceSeats);
        setMeetingRooms(meetingRooms);
        setAirportTransfer(airportTransfer);
    }

    // ===== Геттеры и сеттеры =====

    public int getConferenceSeats() {
        return conferenceSeats;
    }

    public final void setConferenceSeats(int conferenceSeats) {
        if (conferenceSeats <= 0) {
            throw new IllegalArgumentException("Conference seats must be positive");
        }
        this.conferenceSeats = conferenceSeats;
    }

    public int getMeetingRooms() {
        return meetingRooms;
    }

    public final void setMeetingRooms(int meetingRooms) {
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
     * Считает суммарную деловую вместимость (зал + переговорные по 10 человек).
     */
    public int totalEventCapacity() {
        return conferenceSeats + meetingRooms * 10;
    }

    @Override
    public int adjustPrice(int basePrice) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }
        // если включен трансфер из аэропорта, к цене добавляется сервисный сбор
        return airportTransfer ? basePrice + 800 : basePrice;
    }

    @Override
    public void buildMainFeature() {
        // главное удобство бизнес-отеля — конференц-зал
        getHotel().setHasConferenceHall(true);
    }

    @Override
    public void buildLuxuryFeatures() {
        // для бизнес-люкса дополнительно строятся бассейн и СПА-зона
        getHotel().setHasPool(true);
        getHotel().setHasSpa(true);
    }
}
