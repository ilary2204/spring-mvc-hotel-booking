package edu.sabanciuniv.hotelbookingapp.rules;

/**
 * Regole sulle date di un soggiorno, senza dipendenze da Spring.
 * Le date sono espresse in giorni dall'epoca (LocalDate.toEpochDay()):
 * "oggi" è un parametro, così la regola non dipende dall'orologio di sistema.
 * Usata da BookingServiceImpl e HotelSearchServiceImpl.
 */
public final class StayRules {

    private StayRules() {
    }

    /**
     * Verifica che il soggiorno sia valido: check-in non nel passato,
     * check-out almeno un giorno dopo il check-in.
     */
    /*@ public normal_behavior
      @   requires today <= checkin && checkin < checkout;
      @   assignable \nothing;
      @ also public exceptional_behavior
      @   requires checkin < today || checkout <= checkin;
      @   assignable \nothing;
      @   signals_only IllegalArgumentException;
      @*/
    public static void validateStay(long today, long checkin, long checkout) {
        if (checkin < today) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
        if (checkout <= checkin) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
    }
}
