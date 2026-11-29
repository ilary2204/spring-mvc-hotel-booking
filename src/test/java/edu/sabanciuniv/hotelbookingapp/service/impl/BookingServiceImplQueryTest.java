package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentMethod;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentStatus;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.BookingRepository;
import edu.sabanciuniv.hotelbookingapp.service.AvailabilityService;
import edu.sabanciuniv.hotelbookingapp.service.CustomerService;
import edu.sabanciuniv.hotelbookingapp.service.HotelService;
import edu.sabanciuniv.hotelbookingapp.service.PaymentService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * Test unitari delle ricerche e della mappatura in {@link BookingServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceImplQueryTest {

    private static final long MANAGER_ID = 400L;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private AvailabilityService availabilityService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private CustomerService customerService;

    @Mock
    private HotelService hotelService;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private static Booking booking(long id, LocalDate checkin) {
        Booking booking = TestData.booking();
        booking.setId(id);
        booking.setCheckinDate(checkin);
        return booking;
    }

    private static Hotel hotel(long id) {
        Hotel hotel = TestData.hotel();
        hotel.setId(id);
        return hotel;
    }

    @Test
    @DisplayName("findBookingById: id inesistente lancia EntityNotFoundException")
    void findBookingById_whenNotFound_throwsEntityNotFound() {
        when(bookingRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bookingService.findBookingById(999L));
    }

    @Test
    @DisplayName("findBookingsByCustomerId: restituisce le prenotazioni ordinate per data di check-in")
    void findBookingsByCustomerId_returnsBookingsSortedByCheckin() {
        LocalDate in = TestData.checkin();
        Booking later = booking(1L, in.plusDays(5));
        Booking earlier = booking(2L, in);
        when(bookingRepository.findBookingsByCustomerId(TestData.CUSTOMER_ID)).thenReturn(List.of(later, earlier));

        List<BookingDTO> result = bookingService.findBookingsByCustomerId(TestData.CUSTOMER_ID);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getId());
        assertEquals(1L, result.get(1).getId());
    }

    @Test
    @DisplayName("findBookingsByManagerId: unisce le prenotazioni di tutti gli hotel del manager")
    void findBookingsByManagerId_mergesBookingsOfAllManagerHotels() {
        LocalDate in = TestData.checkin();
        when(hotelService.findAllHotelsByManagerId(MANAGER_ID)).thenReturn(List.of(hotel(1L), hotel(2L)));
        when(bookingRepository.findBookingsByHotelId(1L)).thenReturn(List.of(booking(10L, in)));
        when(bookingRepository.findBookingsByHotelId(2L)).thenReturn(List.of(booking(20L, in), booking(21L, in)));

        List<BookingDTO> result = bookingService.findBookingsByManagerId(MANAGER_ID);

        Set<Long> ids = result.stream()
                .map(BookingDTO::getId)
                .collect(Collectors.toSet());
        assertEquals(3, result.size());
        assertEquals(Set.of(10L, 20L, 21L), ids);
    }

    @Test
    @DisplayName("mapBookingModelToBookingDto: mappa cliente, email, hotel, indirizzo, camere, prezzo e pagamento")
    void mapBookingModelToBookingDto_mapsAllFields() {
        Booking booking = TestData.booking();

        BookingDTO dto = bookingService.mapBookingModelToBookingDto(booking);

        assertEquals(TestData.BOOKING_ID, dto.getId());
        assertEquals("ABC12345", dto.getConfirmationNumber());
        assertEquals(TestData.CUSTOMER_ID, dto.getCustomerId());
        assertEquals("Mario Rossi", dto.getCustomerName());
        assertEquals("customer@test.com", dto.getCustomerEmail());
        assertEquals(TestData.HOTEL_ID, dto.getHotelId());
        assertEquals("Hotel Test", dto.getHotelName());
        assertEquals("Via Roma 1", dto.getHotelAddress().getAddressLine());
        assertEquals("Berlin", dto.getHotelAddress().getCity());
        assertEquals("Italy", dto.getHotelAddress().getCountry());
        assertEquals(booking.getCheckinDate(), dto.getCheckinDate());
        assertEquals(booking.getCheckoutDate(), dto.getCheckoutDate());
        assertEquals(1, dto.getRoomSelections().size());
        assertEquals(RoomType.SINGLE, dto.getRoomSelections().get(0).getRoomType());
        assertEquals(1, dto.getRoomSelections().get(0).getCount());
        assertEquals(new BigDecimal("240.00"), dto.getTotalPrice());
        assertEquals(PaymentStatus.COMPLETED, dto.getPaymentStatus());
        assertEquals(PaymentMethod.CREDIT_CARD, dto.getPaymentMethod());
    }
}
