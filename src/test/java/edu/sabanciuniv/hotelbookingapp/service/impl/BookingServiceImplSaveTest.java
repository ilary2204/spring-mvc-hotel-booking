package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.BookedRoom;
import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.Customer;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingInitiationDTO;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static edu.sabanciuniv.hotelbookingapp.support.TestData.selection;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link BookingServiceImpl#saveBooking}.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceImplSaveTest {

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

    /** Richiesta di prenotazione con le date passate dal test (calcolate una sola volta). */
    private static BookingInitiationDTO request(LocalDate in, LocalDate out) {
        BookingInitiationDTO request = TestData.bookingRequest(1,
                selection(RoomType.SINGLE, 2),
                selection(RoomType.DOUBLE, 0));
        request.setCheckinDate(in);
        request.setCheckoutDate(out);
        return request;
    }

    @Test
    @DisplayName("saveBooking: check-in nel passato lancia IllegalArgumentException senza chiamare alcun mock")
    void saveBooking_whenCheckinInPast_throwsIllegalArgument() {
        LocalDate in = LocalDate.now().minusDays(1);
        LocalDate out = in.plusDays(2);
        BookingInitiationDTO request = request(in, out);

        assertThrows(IllegalArgumentException.class, () -> bookingService.saveBooking(request, TestData.USER_ID));
        verifyNoInteractions(bookingRepository, availabilityService, paymentService, customerService, hotelService);
    }

    @Test
    @DisplayName("saveBooking: check-out uguale al check-in lancia IllegalArgumentException")
    void saveBooking_whenCheckoutEqualsCheckin_throwsIllegalArgument() {
        LocalDate in = TestData.checkin();
        BookingInitiationDTO request = request(in, in);

        assertThrows(IllegalArgumentException.class, () -> bookingService.saveBooking(request, TestData.USER_ID));
        verifyNoInteractions(bookingRepository, availabilityService, paymentService, customerService, hotelService);
    }

    @Test
    @DisplayName("saveBooking: cliente inesistente lancia EntityNotFoundException e non salva nulla")
    void saveBooking_whenCustomerNotFound_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        BookingInitiationDTO request = request(in, out);
        when(customerService.findByUserId(TestData.USER_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bookingService.saveBooking(request, TestData.USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("saveBooking: hotel inesistente lancia EntityNotFoundException e non salva nulla")
    void saveBooking_whenHotelNotFound_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        BookingInitiationDTO request = request(in, out);
        when(customerService.findByUserId(TestData.USER_ID)).thenReturn(Optional.of(TestData.customer()));
        when(hotelService.findHotelById(TestData.HOTEL_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bookingService.saveBooking(request, TestData.USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("saveBooking: salva cliente, hotel e date corretti e solo le camere con quantità maggiore di 0")
    void saveBooking_savesBookingWithOnlyNonZeroRooms() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        BookingInitiationDTO request = request(in, out);
        Customer customer = TestData.customer();
        Hotel hotel = TestData.hotel();
        when(customerService.findByUserId(TestData.USER_ID)).thenReturn(Optional.of(customer));
        when(hotelService.findHotelById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);

        bookingService.saveBooking(request, TestData.USER_ID);

        verify(bookingRepository).save(captor.capture());
        Booking saved = captor.getValue();
        assertSame(customer, saved.getCustomer());
        assertSame(hotel, saved.getHotel());
        assertEquals(in, saved.getCheckinDate());
        assertEquals(out, saved.getCheckoutDate());
        assertEquals(1, saved.getBookedRooms().size());
        BookedRoom bookedRoom = saved.getBookedRooms().get(0);
        assertEquals(RoomType.SINGLE, bookedRoom.getRoomType());
        assertEquals(2, bookedRoom.getCount());
        assertSame(saved, bookedRoom.getBooking());
    }
}
