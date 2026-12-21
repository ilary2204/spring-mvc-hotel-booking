package edu.sabanciuniv.hotelbookingapp.rules;

/**
 * Camere disponibili di un tipo per una notte, senza dipendenze da Spring.
 * L'invariante garantisce che non si vada mai in overbooking.
 * Usata da AvailabilityServiceImpl.updateAvailabilities.
 */
public final class RoomStock {

    private /*@ spec_public @*/ int available;

    /** Invariante di classe: le camere disponibili non sono mai negative. */
    //@ public invariant available >= 0;

    /*@ public normal_behavior
      @   requires available >= 0;
      @   ensures this.available == available;
      @ also public exceptional_behavior
      @   requires available < 0;
      @   assignable \nothing;
      @   signals_only IllegalArgumentException;
      @*/
    public RoomStock(int available) {
        if (available < 0) {
            throw new IllegalArgumentException("Available rooms cannot be negative");
        }
        this.available = available;
    }

    /*@ public normal_behavior
      @   ensures \result == available;
      @*/
    public /*@ pure @*/ int getAvailable() {
        return available;
    }

    /** Indica se si possono prenotare count camere senza overbooking. */
    /*@ public normal_behavior
      @   requires count > 0;
      @   ensures \result <==> count <= available;
      @*/
    public /*@ pure @*/ boolean canReserve(int count) {
        return count <= available;
    }

    /** Prenota count camere: il chiamante deve aver controllato canReserve. */
    /*@ public normal_behavior
      @   requires 0 < count && count <= available;
      @   assignable this.available;
      @   ensures available == \old(available) - count;
      @*/
    public void reserve(int count) {
        available -= count;
    }
}
