import edu.sabanciuniv.hotelbookingapp.rules.CardExpiryRules;
import edu.sabanciuniv.hotelbookingapp.rules.RoomStock;
import edu.sabanciuniv.hotelbookingapp.rules.StayRules;

/**
 * Programma per la verifica a runtime (RAC) delle specifiche JML del package rules.
 * Non fa parte dell'applicazione: si compila con "openjml -rac" (vedi verification.md).
 * Le sezioni 1-2 rispettano i contratti; la sezione 3 li viola di proposito.
 */
public class RacDemo {

    public static void main(String[] args) {
        System.out.println("=== 1. Chiamate corrette: nessuna violazione attesa ===");
        StayRules.validateStay(100, 100, 101);
        System.out.println("validateStay(100, 100, 101): ok");
        System.out.println("isNotExpired(2030, 6, 2030, 6) = " + CardExpiryRules.isNotExpired(2030, 6, 2030, 6));
        RoomStock stock = new RoomStock(4);
        if (stock.canReserve(4)) {
            stock.reserve(4);
        }
        System.out.println("reserve(4) su 4 camere -> disponibili = " + stock.getAvailable());

        System.out.println("=== 2. Comportamento eccezionale previsto dalla specifica ===");
        try {
            StayRules.validateStay(100, 99, 101);
        } catch (IllegalArgumentException e) {
            System.out.println("validateStay con check-in nel passato -> " + e.getMessage());
        }
        try {
            new RoomStock(-1);
        } catch (IllegalArgumentException e) {
            System.out.println("new RoomStock(-1) -> " + e.getMessage());
        }

        System.out.println("=== 3. Violazioni di contratto: RAC deve segnalarle ===");
        System.out.println("isNotExpired con mese 13 (precondizione violata):");
        CardExpiryRules.isNotExpired(2030, 13, 2030, 6);
        System.out.println("reserve(0) (precondizione count > 0 violata):");
        new RoomStock(4).reserve(0);
        System.out.println("reserve(5) su 4 camere senza canReserve (overbooking):");
        RoomStock overbooked = new RoomStock(4);
        overbooked.reserve(5);
        System.out.println("disponibili dopo l'overbooking = " + overbooked.getAvailable());
    }
}
