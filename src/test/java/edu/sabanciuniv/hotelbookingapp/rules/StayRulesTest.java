package edu.sabanciuniv.hotelbookingapp.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit test per StayRules: "oggi" è un parametro,
 * quindi i test non dipendono dalla data di esecuzione (Repeatable).
 */
public class StayRulesTest {

    private static final long TODAY = 20_000L;

    @Test
    @DisplayName("Check-in oggi e check-out domani è valido (casi limite di entrambe le regole)")
    public void checkinTodayCheckoutTomorrowIsValid() {
        assertDoesNotThrow(() -> StayRules.validateStay(TODAY, TODAY, TODAY + 1));
    }

    @Test
    @DisplayName("Soggiorno futuro di più notti è valido")
    public void futureMultiNightStayIsValid() {
        assertDoesNotThrow(() -> StayRules.validateStay(TODAY, TODAY + 10, TODAY + 14));
    }

    @Test
    @DisplayName("Check-in ieri non è valido")
    public void checkinYesterdayIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> StayRules.validateStay(TODAY, TODAY - 1, TODAY + 1));
        assertEquals("Check-in date cannot be in the past", ex.getMessage());
    }

    @Test
    @DisplayName("Check-out uguale al check-in non è valido")
    public void checkoutSameDayIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> StayRules.validateStay(TODAY, TODAY + 3, TODAY + 3));
        assertEquals("Check-out date must be after check-in date", ex.getMessage());
    }

    @Test
    @DisplayName("Check-out prima del check-in non è valido")
    public void checkoutBeforeCheckinIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> StayRules.validateStay(TODAY, TODAY + 5, TODAY + 2));
        assertEquals("Check-out date must be after check-in date", ex.getMessage());
    }

    @Test
    @DisplayName("Con check-in nel passato prevale il messaggio sul check-in")
    public void pastCheckinIsReportedFirst() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> StayRules.validateStay(TODAY, TODAY - 2, TODAY - 3));
        assertEquals("Check-in date cannot be in the past", ex.getMessage());
    }
}
