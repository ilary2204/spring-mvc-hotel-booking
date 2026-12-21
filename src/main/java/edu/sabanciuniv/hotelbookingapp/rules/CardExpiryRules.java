package edu.sabanciuniv.hotelbookingapp.rules;

/**
 * Regola di scadenza della carta di pagamento, senza dipendenze da Spring.
 * Il mese corrente è un parametro, così la regola non dipende dall'orologio di sistema.
 * Usata da CardExpiryValidator.
 */
public final class CardExpiryRules {

    private CardExpiryRules() {
    }

    /**
     * Una carta è valida fino all'ultimo giorno del mese di scadenza:
     * non è scaduta se il suo mese è uguale o successivo a quello corrente.
     * La postcondizione usa una formulazione diversa dal codice (mesi totali),
     * così ESC deve dimostrare che le due sono equivalenti.
     */
    /*@ public normal_behavior
      @   requires 1 <= month && month <= 12;
      @   requires 1 <= currentMonth && currentMonth <= 12;
      @   assignable \nothing;
      @   ensures \result <==> (long) year * 12 + month >= (long) currentYear * 12 + currentMonth;
      @*/
    public static /*@ pure @*/ boolean isNotExpired(int year, int month, int currentYear, int currentMonth) {
        return year > currentYear || (year == currentYear && month >= currentMonth);
    }
}
