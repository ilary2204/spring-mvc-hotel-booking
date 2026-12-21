package edu.sabanciuniv.hotelbookingapp.benchmarks;

import edu.sabanciuniv.hotelbookingapp.validation.validator.CardExpiryValidator;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Validazione della scadenza della carta, eseguita a ogni pagamento.
 * Confronta due implementazioni del controllo di formato (String.matches,
 * che ricompila la regex a ogni chiamata, e Pattern precompilato)
 * e misura il validatore reale prima e dopo l'ottimizzazione.
 */
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
public class CardExpiryValidationBenchmark {

    private static final String EXPIRY_REGEX = "^(0[1-9]|1[0-2])/\\d{2}$";
    private static final Pattern EXPIRY_PATTERN = Pattern.compile(EXPIRY_REGEX);

    /** Una scadenza valida e una con formato errato. */
    @Param({"12/30", "1230"})
    private String expiry;

    private final CardExpiryValidator validator = new CardExpiryValidator();

    @Benchmark
    public boolean formatWithStringMatches() {
        return expiry.matches(EXPIRY_REGEX);
    }

    @Benchmark
    public boolean formatWithPrecompiledPattern() {
        return EXPIRY_PATTERN.matcher(expiry).matches();
    }

    @Benchmark
    public boolean validatorIsValid() {
        return validator.isValid(expiry, null);
    }
}
