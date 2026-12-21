package edu.sabanciuniv.hotelbookingapp.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test per RoomStock: invariante "camere disponibili mai negative".
 */
public class RoomStockTest {

    @Test
    @DisplayName("Il costruttore conserva le camere disponibili")
    public void constructorKeepsAvailableRooms() {
        RoomStock stock = new RoomStock(4);
        assertEquals(4, stock.getAvailable());
    }

    @Test
    @DisplayName("Zero camere disponibili è uno stato valido (caso limite)")
    public void zeroAvailableIsValid() {
        RoomStock stock = new RoomStock(0);
        assertEquals(0, stock.getAvailable());
    }

    @Test
    @DisplayName("Un numero negativo di camere viene rifiutato dal costruttore")
    public void negativeAvailableIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RoomStock(-1));
    }

    @Test
    @DisplayName("canReserve: si possono prenotare esattamente tutte le camere (caso limite)")
    public void canReserveAllRooms() {
        RoomStock stock = new RoomStock(4);
        assertTrue(stock.canReserve(4));
    }

    @Test
    @DisplayName("canReserve: una camera in più del disponibile è overbooking")
    public void cannotReserveOneMoreThanAvailable() {
        RoomStock stock = new RoomStock(4);
        assertFalse(stock.canReserve(5));
    }

    @Test
    @DisplayName("reserve: scala le camere prenotate")
    public void reserveDecreasesAvailable() {
        RoomStock stock = new RoomStock(4);
        stock.reserve(3);
        assertEquals(1, stock.getAvailable());
    }

    @Test
    @DisplayName("reserve: prenotare tutte le camere lascia 0 disponibili")
    public void reserveAllLeavesZero() {
        RoomStock stock = new RoomStock(2);
        stock.reserve(2);
        assertEquals(0, stock.getAvailable());
    }
}
