package edu.sabanciuniv.hotelbookingapp.support;

import edu.sabanciuniv.hotelbookingapp.model.Address;
import edu.sabanciuniv.hotelbookingapp.model.Availability;
import edu.sabanciuniv.hotelbookingapp.model.BookedRoom;
import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.Customer;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.Payment;
import edu.sabanciuniv.hotelbookingapp.model.Room;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingInitiationDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.RoomSelectionDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.Currency;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentMethod;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentStatus;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * "Database di test" in memoria: crea oggetti di dominio pronti all'uso.
 * <p>
 * Non salva nulla: i test unitari simulano i repository con Mockito
 * (@Mock + when(...).thenReturn(...)) e usano questi oggetti come dati restituiti.
 * Ogni metodo crea oggetti NUOVI, così i test restano indipendenti (FIRST - Independent).
 * Le date sono sempre relative a oggi, così i test restano ripetibili (FIRST - Repeatable).
 */
public final class TestData {

    public static final long HOTEL_ID = 1L;
    public static final long SINGLE_ROOM_ID = 10L;
    public static final long DOUBLE_ROOM_ID = 11L;
    public static final long USER_ID = 100L;
    public static final long CUSTOMER_ID = 200L;
    public static final long BOOKING_ID = 300L;

    public static final int SINGLE_ROOM_COUNT = 5;
    public static final int DOUBLE_ROOM_COUNT = 3;

    private TestData() {
        // classe di utilità: non istanziabile
    }

    // ---------- Date (sempre nel futuro, relative a oggi) ----------

    public static LocalDate checkin() {
        return LocalDate.now().plusDays(10);
    }

    /** Check-out dopo il numero di notti indicato. */
    public static LocalDate checkout(int nights) {
        return checkin().plusDays(nights);
    }

    // ---------- Hotel, indirizzo, stanze ----------

    public static Address address(String city) {
        return Address.builder()
                .id(1L)
                .addressLine("Via Roma 1")
                .city(city)
                .country("Italy")
                .build();
    }

    /** Hotel con 5 camere singole e 3 doppie, collegate in entrambe le direzioni. */
    public static Hotel hotel() {
        Hotel hotel = Hotel.builder()
                .id(HOTEL_ID)
                .name("Hotel Test")
                .address(address("Berlin"))
                .build();
        hotel.getRooms().add(room(SINGLE_ROOM_ID, hotel, RoomType.SINGLE, SINGLE_ROOM_COUNT, 80.0));
        hotel.getRooms().add(room(DOUBLE_ROOM_ID, hotel, RoomType.DOUBLE, DOUBLE_ROOM_COUNT, 120.0));
        return hotel;
    }

    public static Room room(long id, Hotel hotel, RoomType type, int count, double price) {
        return Room.builder()
                .id(id)
                .hotel(hotel)
                .roomType(type)
                .roomCount(count)
                .pricePerNight(price)
                .build();
    }

    /** Restituisce la stanza del tipo richiesto dall'hotel passato. */
    public static Room roomOf(Hotel hotel, RoomType type) {
        return hotel.getRooms().stream()
                .filter(r -> r.getRoomType() == type)
                .findFirst()
                .orElseThrow();
    }

    public static Availability availability(Hotel hotel, Room room, LocalDate date, int availableRooms) {
        return Availability.builder()
                .hotel(hotel)
                .room(room)
                .date(date)
                .availableRooms(availableRooms)
                .build();
    }

    // ---------- Utenti e clienti ----------

    public static User user() {
        return User.builder()
                .id(USER_ID)
                .username("customer@test.com")
                .password("encoded-password")
                .name("Mario")
                .lastName("Rossi")
                .createdDate(LocalDateTime.now())
                .build();
    }

    public static Customer customer() {
        return Customer.builder()
                .id(CUSTOMER_ID)
                .user(user())
                .build();
    }

    // ---------- Prenotazioni ----------

    public static RoomSelectionDTO selection(RoomType type, int count) {
        return RoomSelectionDTO.builder().roomType(type).count(count).build();
    }

    public static BookingInitiationDTO bookingRequest(int nights, RoomSelectionDTO... selections) {
        return BookingInitiationDTO.builder()
                .hotelId(HOTEL_ID)
                .checkinDate(checkin())
                .checkoutDate(checkout(nights))
                .durationDays(nights)
                .roomSelections(new ArrayList<>(List.of(selections)))
                .totalPrice(new BigDecimal("240.00"))
                .build();
    }

    /** Prenotazione completa (cliente, hotel, una camera singola, pagamento). */
    public static Booking booking() {
        Hotel hotel = hotel();
        Booking booking = Booking.builder()
                .id(BOOKING_ID)
                .confirmationNumber("ABC12345")
                .bookingDate(LocalDateTime.now())
                .customer(customer())
                .hotel(hotel)
                .checkinDate(checkin())
                .checkoutDate(checkout(3))
                .build();
        booking.getBookedRooms().add(BookedRoom.builder()
                .booking(booking).roomType(RoomType.SINGLE).count(1).build());
        booking.setPayment(Payment.builder()
                .booking(booking)
                .totalPrice(new BigDecimal("240.00"))
                .paymentStatus(PaymentStatus.COMPLETED)
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .currency(Currency.USD)
                .build());
        return booking;
    }
}