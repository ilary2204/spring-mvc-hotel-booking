package edu.sabanciuniv.hotelbookingapp.benchmarks;

import edu.sabanciuniv.hotelbookingapp.rules.RoomStock;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Controllo anti-overbooking di AvailabilityServiceImpl.updateAvailabilities, notte per notte.
 * Confronta il codice prima del Lab 5 (sottrazione e controllo inline)
 * con quello dopo il refactoring JML (un oggetto RoomStock per ogni notte).
 */
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
public class RoomReservationBenchmark {

    private static final int SELECTED_ROOMS = 2;

    /** Una settimana e un mese di soggiorno. */
    @Param({"7", "30"})
    private int nights;

    private int[] availablePerNight;

    @Setup
    public void setup() {
        availablePerNight = new int[nights];
        Arrays.fill(availablePerNight, 10);
    }

    @Benchmark
    public int beforeLab5InlineCheck() {
        int total = 0;
        for (int night = 0; night < nights; night++) {
            int updated = availablePerNight[night] - SELECTED_ROOMS;
            if (updated < 0) {
                throw new IllegalArgumentException("Selected rooms exceed available rooms");
            }
            total += updated;
        }
        return total;
    }

    @Benchmark
    public int afterLab5RoomStock() {
        int total = 0;
        for (int night = 0; night < nights; night++) {
            RoomStock stock = new RoomStock(availablePerNight[night]);
            if (!stock.canReserve(SELECTED_ROOMS)) {
                throw new IllegalArgumentException("Selected rooms exceed available rooms");
            }
            stock.reserve(SELECTED_ROOMS);
            total += stock.getAvailable();
        }
        return total;
    }
}
