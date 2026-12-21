package edu.sabanciuniv.hotelbookingapp.benchmarks;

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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.concurrent.TimeUnit;

/**
 * Hash delle password con BCrypt (SecurityConfig usa la forza di default, 10).
 * encode = registrazione e cambio password; matches = ogni login.
 * È il metodo più costoso dell'applicazione lato CPU, ma lo è per scelta di sicurezza.
 */
@Warmup(iterations = 2, time = 2, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 3, time = 2, timeUnit = TimeUnit.SECONDS)
@Fork(1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
public class PasswordHashingBenchmark {

    private static final String PASSWORD = "Password123!";

    /** 10 = valore usato dall'applicazione; 12 = valore più sicuro, per confronto. */
    @Param({"10", "12"})
    private int strength;

    private BCryptPasswordEncoder encoder;
    private String storedHash;

    @Setup
    public void setup() {
        encoder = new BCryptPasswordEncoder(strength);
        storedHash = encoder.encode(PASSWORD);
    }

    @Benchmark
    public String encode() {
        return encoder.encode(PASSWORD);
    }

    @Benchmark
    public boolean matches() {
        return encoder.matches(PASSWORD, storedHash);
    }
}
