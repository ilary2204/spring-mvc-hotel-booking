package edu.sabanciuniv.hotelbookingapp.validation.validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test per CardExpiryValidator.
 * Le date sono calcolate rispetto al mese corrente, così il test
 * resta valido nel tempo (principio "Repeatable").
 */
class CardExpiryValidatorTest {

    private CardExpiryValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CardExpiryValidator();
    }

    /** Converte un YearMonth nel formato MM/YY usato dal form di pagamento. */
    private static String format(YearMonth ym) {
        return String.format("%02d/%02d", ym.getMonthValue(), ym.getYear() % 100);
    }

    @Test
    @DisplayName("Carta che scade nel mese corrente è valida (caso limite)")
    void currentMonthIsValid() {
        assertTrue(validator.isValid(format(YearMonth.now()), null));
    }

    @Test
    @DisplayName("Carta che scade il mese prossimo è valida")
    void nextMonthIsValid() {
        assertTrue(validator.isValid(format(YearMonth.now().plusMonths(1)), null));
    }

    @Test
    @DisplayName("Carta scaduta il mese scorso non è valida (caso limite)")
    void previousMonthIsInvalid() {
        assertFalse(validator.isValid(format(YearMonth.now().minusMonths(1)), null));
    }

    @Test
    @DisplayName("Carta con scadenza lontana nel futuro è valida")
    void farFutureIsValid() {
        assertTrue(validator.isValid(format(YearMonth.now().plusYears(5)), null));
    }

    @Test
    @DisplayName("initialize non altera il comportamento: dopo l'inizializzazione valida come prima")
    void initializeKeepsValidationBehaviour() {
        YearMonth now = YearMonth.now();

        validator.initialize(null);

        assertTrue(validator.isValid(format(now), null));
        assertFalse(validator.isValid(format(now.minusMonths(1)), null));
    }

    @ParameterizedTest(name = "Valore nullo o vuoto [{0}] non è valido")
    @NullAndEmptySource
    void nullOrEmptyIsInvalid(String value) {
        assertFalse(validator.isValid(value, null));
    }

    @ParameterizedTest(name = "Formato errato \"{0}\" non è valido")
    @ValueSource(strings = {
            "13/30",    // mese inesistente
            "00/30",    // mese zero
            "1/30",     // mese senza zero iniziale
            "01/2030",  // anno a 4 cifre
            "01-30",    // separatore sbagliato
            "ab/cd",    // lettere
            " 01/30",   // spazio iniziale
            "01/30 "    // spazio finale
    })
    void wrongFormatIsInvalid(String value) {
        assertFalse(validator.isValid(value, null));
    }
}