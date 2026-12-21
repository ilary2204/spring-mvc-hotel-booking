package edu.sabanciuniv.hotelbookingapp.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit test per l'invariante di Availability (camere disponibili mai negative),
 * aggiunto dopo che ESC ha trovato il difetto nel costruttore generato da Lombok.
 */
class AvailabilityTest {

    @Test
    @DisplayName("Il builder accetta zero camere disponibili (caso limite)")
    void builderAcceptsZero() {
        Availability availability = Availability.builder().availableRooms(0).build();
        assertEquals(0, availability.getAvailableRooms());
    }

    @Test
    @DisplayName("Il builder rifiuta un numero negativo di camere")
    void builderRejectsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> Availability.builder().availableRooms(-1).build());
    }

    @Test
    @DisplayName("Il setter aggiorna le camere disponibili")
    void setterUpdatesValue() {
        Availability availability = Availability.builder().availableRooms(5).build();
        availability.setAvailableRooms(2);
        assertEquals(2, availability.getAvailableRooms());
    }

    @Test
    @DisplayName("Il setter rifiuta un valore negativo e lascia invariato lo stato")
    void setterRejectsNegative() {
        Availability availability = Availability.builder().availableRooms(5).build();
        assertThrows(IllegalArgumentException.class, () -> availability.setAvailableRooms(-1));
        assertEquals(5, availability.getAvailableRooms());
    }
}
