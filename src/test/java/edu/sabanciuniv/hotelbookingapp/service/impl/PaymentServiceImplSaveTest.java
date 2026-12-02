package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Booking;
import edu.sabanciuniv.hotelbookingapp.model.Payment;
import edu.sabanciuniv.hotelbookingapp.model.dto.BookingInitiationDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.Currency;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentMethod;
import edu.sabanciuniv.hotelbookingapp.model.enums.PaymentStatus;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.PaymentRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link PaymentServiceImpl#savePayment}.
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceImplSaveTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    @DisplayName("savePayment: collega la prenotazione, salva il totale della richiesta "
            + "con stato COMPLETED, metodo CREDIT_CARD e valuta USD e restituisce l'oggetto salvato")
    void savePayment_buildsCompletedCreditCardUsdPaymentAndReturnsSaved() {
        BookingInitiationDTO request = TestData.bookingRequest(3, TestData.selection(RoomType.SINGLE, 1));
        Booking booking = TestData.booking();
        Payment persisted = Payment.builder().id(1L).transactionId("tx-123").build();
        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        when(paymentRepository.save(any(Payment.class))).thenReturn(persisted);

        Payment result = paymentService.savePayment(request, booking);

        verify(paymentRepository).save(paymentCaptor.capture());
        Payment built = paymentCaptor.getValue();
        assertSame(persisted, result);
        assertSame(booking, built.getBooking());
        assertEquals(request.getTotalPrice(), built.getTotalPrice());
        assertEquals(PaymentStatus.COMPLETED, built.getPaymentStatus());
        assertEquals(PaymentMethod.CREDIT_CARD, built.getPaymentMethod());
        assertEquals(Currency.USD, built.getCurrency());
    }
}
