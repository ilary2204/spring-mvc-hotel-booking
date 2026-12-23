package edu.sabanciuniv.hotelbookingapp.util;

/**
 * Prepara i valori forniti dall'utente prima di scriverli nei log.
 * Sostituisce i caratteri di a capo (CR e LF) con "_", così un utente non può
 * inserire righe di log false (CWE-117, CodeQL java/log-injection).
 */
public final class LogSanitizer {

    private LogSanitizer() {
    }

    public static String sanitize(Object value) {
        return String.valueOf(value).replaceAll("[\r\n]", "_");
    }
}
