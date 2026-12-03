package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingDTO;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Test unitari delle ricerche per id (generica, per cliente, per manager) e di findAllBookings
 * in {@link BookingServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceImplLookupTest {

    private static final long MANAGER_ID = 400L;
    private static final long MISSING_ID = 999L;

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

    private static Booking booking(long id) {
        Booking booking = TestData.booking();
        booking.setId(id);
        return booking;
    }

    @Test
    @DisplayName("findAllBookings: ogni prenotazione del repository diventa un DTO, nello stesso ordine")
    void findAllBookings_mapsEveryBookingInOrder() {
        when(bookingRepository.findAll()).thenReturn(List.of(booking(1L), booking(2L)));

        List<BookingDTO> result = bookingService.findAllBookings();

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(2L, result.get(1).getId());
    }

    @Test
    @DisplayName("findAllBookings: nessuna prenotazione restituisce una lista vuota")
    void findAllBookings_whenNoBookings_returnsEmptyList() {
        when(bookingRepository.findAll()).thenReturn(List.of());

        List<BookingDTO> result = bookingService.findAllBookings();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("findBookingById: prenotazione esistente viene restituita come DTO")
    void findBookingById_whenFound_returnsDto() {
        when(bookingRepository.findById(TestData.BOOKING_ID)).thenReturn(Optional.of(TestData.booking()));

        BookingDTO dto = bookingService.findBookingById(TestData.BOOKING_ID);

        assertEquals(TestData.BOOKING_ID, dto.getId());
        assertEquals("ABC12345", dto.getConfirmationNumber());
    }

    @Test
    @DisplayName("findBookingByIdAndCustomerId: prenotazione del cliente viene restituita come DTO")
    void findBookingByIdAndCustomerId_whenOwned_returnsDto() {
        when(bookingRepository.findBookingByIdAndCustomerId(TestData.BOOKING_ID, TestData.CUSTOMER_ID))
                .thenReturn(Optional.of(TestData.booking()));

        BookingDTO dto = bookingService.findBookingByIdAndCustomerId(TestData.BOOKING_ID, TestData.CUSTOMER_ID);

        assertEquals(TestData.BOOKING_ID, dto.getId());
        assertEquals(TestData.CUSTOMER_ID, dto.getCustomerId());
    }

    @Test
    @DisplayName("findBookingByIdAndCustomerId: prenotazione di un altro cliente lancia EntityNotFoundException")
    void findBookingByIdAndCustomerId_whenNotOwned_throwsEntityNotFound() {
        when(bookingRepository.findBookingByIdAndCustomerId(MISSING_ID, TestData.CUSTOMER_ID))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> bookingService.findBookingByIdAndCustomerId(MISSING_ID, TestData.CUSTOMER_ID));
    }

    @Test
    @DisplayName("findBookingByIdAndManagerId: prenotazione di un hotel del manager viene restituita come DTO")
    void findBookingByIdAndManagerId_whenOwned_returnsDto() {
        when(bookingRepository.findBookingByIdAndHotel_HotelManagerId(TestData.BOOKING_ID, MANAGER_ID))
                .thenReturn(Optional.of(TestData.booking()));

        BookingDTO dto = bookingService.findBookingByIdAndManagerId(TestData.BOOKING_ID, MANAGER_ID);

        assertEquals(TestData.BOOKING_ID, dto.getId());
        assertEquals(TestData.HOTEL_ID, dto.getHotelId());
    }

    @Test
    @DisplayName("findBookingByIdAndManagerId: prenotazione non di un hotel del manager lancia EntityNotFoundException "
            + "con id prenotazione e id manager nel messaggio")
    void findBookingByIdAndManagerId_whenNotOwned_throwsWithIdsInMessage() {
        when(bookingRepository.findBookingByIdAndHotel_HotelManagerId(MISSING_ID, MANAGER_ID))
                .thenReturn(Optional.empty());

        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> bookingService.findBookingByIdAndManagerId(MISSING_ID, MANAGER_ID));
        assertTrue(ex.getMessage().contains(String.valueOf(MISSING_ID)));
        assertTrue(ex.getMessage().contains(String.valueOf(MANAGER_ID)));
    }
}
