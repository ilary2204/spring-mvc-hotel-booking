package edu.sabanciuniv.hotelbookingapp.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test per CardExpiryRules: il mese corrente è un parametro,
 * quindi i test non dipendono dalla data di esecuzione (Repeatable).
 */
class CardExpiryRulesTest {

    @Test
    @DisplayName("Carta che scade nel mese corrente non è scaduta (caso limite)")
    void sameMonthIsNotExpired() {
        assertTrue(CardExpiryRules.isNotExpired(2030, 6, 2030, 6));
    }

    @Test
    @DisplayName("Carta che scade il mese successivo non è scaduta")
    void nextMonthIsNotExpired() {
        assertTrue(CardExpiryRules.isNotExpired(2030, 7, 2030, 6));
    }

    @Test
    @DisplayName("Carta scaduta il mese precedente è scaduta (caso limite)")
    void previousMonthIsExpired() {
        assertFalse(CardExpiryRules.isNotExpired(2030, 5, 2030, 6));
    }

    @Test
    @DisplayName("Anno successivo con mese minore non è scaduta (conta l'anno)")
    void nextYearSmallerMonthIsNotExpired() {
        assertTrue(CardExpiryRules.isNotExpired(2031, 1, 2030, 12));
    }

    @Test
    @DisplayName("Anno precedente con mese maggiore è scaduta (conta l'anno)")
    void previousYearBiggerMonthIsExpired() {
        assertFalse(CardExpiryRules.isNotExpired(2029, 12, 2030, 1));
    }
}
