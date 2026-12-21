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

    @org.openjdk.jmh.annotations.State(org.openjdk.jmh.annotations.Scope.Thread)
    public static class _Benchmark extends se.chalmers.ju2jmh.api.JU2JmhBenchmark {

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_constructorKeepsAvailableRooms() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::constructorKeepsAvailableRooms, this.description("constructorKeepsAvailableRooms"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_zeroAvailableIsValid() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::zeroAvailableIsValid, this.description("zeroAvailableIsValid"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_negativeAvailableIsRejected() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::negativeAvailableIsRejected, this.description("negativeAvailableIsRejected"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_canReserveAllRooms() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::canReserveAllRooms, this.description("canReserveAllRooms"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_cannotReserveOneMoreThanAvailable() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::cannotReserveOneMoreThanAvailable, this.description("cannotReserveOneMoreThanAvailable"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_reserveDecreasesAvailable() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::reserveDecreasesAvailable, this.description("reserveDecreasesAvailable"));
        }

        @org.openjdk.jmh.annotations.Benchmark
        public void benchmark_reserveAllLeavesZero() throws java.lang.Throwable {
            this.createImplementation();
            this.runBenchmark(this.implementation()::reserveAllLeavesZero, this.description("reserveAllLeavesZero"));
        }

        private RoomStockTest implementation;

        @java.lang.Override
        public void createImplementation() throws java.lang.Throwable {
            this.implementation = new RoomStockTest();
        }

        @java.lang.Override
        public RoomStockTest implementation() {
            return this.implementation;
        }
    }
}
