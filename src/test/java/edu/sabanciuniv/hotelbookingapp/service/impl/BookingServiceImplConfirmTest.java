package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.Payment;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingInitiationDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.BookingRepository;
import edu.sabanciuniv.hotelbookingapp.service.AvailabilityService;
import edu.sabanciuniv.hotelbookingapp.service.CustomerService;
import edu.sabanciuniv.hotelbookingapp.service.HotelService;
import edu.sabanciuniv.hotelbookingapp.service.PaymentService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static edu.sabanciuniv.hotelbookingapp.support.TestData.selection;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link BookingServiceImpl#confirmBooking}.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceImplConfirmTest {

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

    /** Pagamento collegato alla prenotazione nel momento di ogni save (l'oggetto viene poi modificato). */
    private final List<Payment> paymentAtEachSave = new ArrayList<>();

    /** Prepara richiesta, cliente, hotel, salvataggio e pagamento; restituisce la richiesta. */
    private BookingInitiationDTO stubConfirmFlow(LocalDate in, LocalDate out, Payment payment) {
        BookingInitiationDTO request = TestData.bookingRequest(1, selection(RoomType.SINGLE, 1));
        request.setCheckinDate(in);
        request.setCheckoutDate(out);
        when(customerService.findByUserId(TestData.USER_ID)).thenReturn(Optional.of(TestData.customer()));
        when(hotelService.findHotelById(TestData.HOTEL_ID)).thenReturn(Optional.of(TestData.hotel()));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            paymentAtEachSave.add(booking.getPayment());
            return booking;
        });
        when(paymentService.savePayment(eq(request), any(Booking.class))).thenReturn(payment);
        return request;
    }

    @Test
    @DisplayName("confirmBooking: salva la prenotazione, poi il pagamento, poi la prenotazione col pagamento "
            + "collegato e infine aggiorna le disponibilità con gli stessi parametri")
    void confirmBooking_executesOperationsInOrder() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Payment payment = TestData.booking().getPayment();
        BookingInitiationDTO request = stubConfirmFlow(in, out, payment);

        BookingDTO result = bookingService.confirmBooking(request, TestData.USER_ID);

        InOrder inOrder = inOrder(bookingRepository, paymentService, availabilityService);
        inOrder.verify(bookingRepository).save(any(Booking.class));
        inOrder.verify(paymentService).savePayment(eq(request), any(Booking.class));
        inOrder.verify(bookingRepository).save(any(Booking.class));
        inOrder.verify(availabilityService).updateAvailabilities(
                TestData.HOTEL_ID, in, out, request.getRoomSelections());
        inOrder.verifyNoMoreInteractions();
        assertEquals(2, paymentAtEachSave.size());
        assertNull(paymentAtEachSave.get(0));
        assertSame(payment, paymentAtEachSave.get(1));
        assertEquals(payment.getTotalPrice(), result.getTotalPrice());
        assertEquals(in, result.getCheckinDate());
    }

    @Test
    @DisplayName("confirmBooking: un'eccezione di updateAvailabilities si propaga al chiamante "
            + "(il rollback di prenotazione e pagamento è affidato a @Transactional)")
    void confirmBooking_whenUpdateAvailabilitiesFails_propagatesException() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Payment payment = TestData.booking().getPayment();
        BookingInitiationDTO request = stubConfirmFlow(in, out, payment);
        IllegalArgumentException failure = new IllegalArgumentException("Selected rooms exceed available rooms");
        doThrow(failure).when(availabilityService)
                .updateAvailabilities(TestData.HOTEL_ID, in, out, request.getRoomSelections());

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> bookingService.confirmBooking(request, TestData.USER_ID));

        assertSame(failure, thrown);
    }
}
