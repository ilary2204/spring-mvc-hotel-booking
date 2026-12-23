package edu.sabanciuniv.hotelbookingapp.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit test per LogSanitizer (CodeQL java/log-injection, CWE-117).
 */
class LogSanitizerTest {

    @Test
    @DisplayName("Un testo normale resta invariato")
    void plainTextIsUnchanged() {
        assertEquals("mario.rossi", LogSanitizer.sanitize("mario.rossi"));
    }

    @Test
    @DisplayName("Gli a capo vengono sostituiti: non si possono creare righe di log false")
    void lineBreaksAreReplaced() {
        String forged = "mario\r\n2026-12-23 INFO User admin logged in";
        assertEquals("mario__2026-12-23 INFO User admin logged in", LogSanitizer.sanitize(forged));
    }

    @Test
    @DisplayName("Un valore null diventa il testo \"null\", senza eccezioni")
    void nullBecomesText() {
        assertEquals("null", LogSanitizer.sanitize(null));
    }

    @Test
    @DisplayName("Gli oggetti vengono convertiti con toString e poi ripuliti")
    void objectsUseToString() {
        Object dto = new Object() {
            @Override
            public String toString() {
                return "RoomDTO(type=SINGLE\n)";
            }
        };
        assertEquals("RoomDTO(type=SINGLE_)", LogSanitizer.sanitize(dto));
    }
}
