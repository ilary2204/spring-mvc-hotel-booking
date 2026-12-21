package edu.sabanciuniv.hotelbookingapp.benchmarks;

import edu.sabanciuniv.hotelbookingapp.rules.StayRules;
import edu.sabanciuniv.hotelbookingapp.validation.validator.CardExpiryValidator;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.DynamicHalt;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.concurrent.TimeUnit;

/**
 * Warm-up dinamico con AMBER: dopo una finestra di 100 iterazioni chiede al modello OSCNN
 * (servizio JPT su localhost:5001) se le misure sono stabili e in quel caso ferma il warm-up,
 * usando le ultime 100 iterazioni come misura. Iterazioni da 100 ms: con AMBER il warm-up
 * dura almeno 100 iterazioni, quindi da 1 s durerebbe almeno 100 s (vedi benchmarking.md).
 * Gli input sono campi dello stato e non costanti, per evitare il dead code elimination.
 */
@Warmup(iterations = 5, time = 100, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 10, time = 100, timeUnit = TimeUnit.MILLISECONDS)
@Fork(1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
@DynamicHalt(model = "oscnn")
public class AmberDynamicHaltBenchmark {

    private long today = 20_000L;
    private long checkin = today + 3;
    private long checkout = today + 10;
    private String expiry = "12/30";

    private final CardExpiryValidator validator = new CardExpiryValidator();

    @Benchmark
    public boolean cardExpiryValidation() {
        return validator.isValid(expiry, null);
    }

    @Benchmark
    public long stayValidation() {
        StayRules.validateStay(today, checkin, checkout);
        return checkout - checkin;
    }
}