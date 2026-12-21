package edu.sabanciuniv.hotelbookingapp.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.Objects;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Availability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unidirectional relationship due to business logic and performance considerations
    // Logic: Querying Availability based on specific dates, rather than getting all Availability entities for a Hotel
    @ManyToOne
    @JoinColumn(nullable = false)
    private Hotel hotel;

    @Column(nullable = false)
    private LocalDate date;

    @ManyToOne
    @JoinColumn(nullable = false)
    private Room room;

    @Column(nullable = false)
    private /*@ spec_public @*/ int availableRooms;

    /** Invariante di classe: le camere disponibili salvate non sono mai negative (niente overbooking). */
    //@ public invariant availableRooms >= 0;

    /**
     * Costruttore usato dal builder. Scritto a mano (non generato da Lombok)
     * perché ESC ha mostrato che quello generato poteva violare l'invariante.
     */
    /*@ public normal_behavior
      @   requires availableRooms >= 0;
      @   ensures this.availableRooms == availableRooms;
      @ also public exceptional_behavior
      @   requires availableRooms < 0;
      @   signals_only IllegalArgumentException;
      @*/
    @Builder
    public Availability(Long id, Hotel hotel, LocalDate date, Room room, int availableRooms) {
        if (availableRooms < 0) {
            throw new IllegalArgumentException("Available rooms cannot be negative");
        }
        this.id = id;
        this.hotel = hotel;
        this.date = date;
        this.room = room;
        this.availableRooms = availableRooms;
    }

    /** Setter scritto a mano per lo stesso motivo: Lombok non lo genera se esiste già. */
    /*@ public normal_behavior
      @   requires availableRooms >= 0;
      @   assignable this.availableRooms;
      @   ensures this.availableRooms == availableRooms;
      @ also public exceptional_behavior
      @   requires availableRooms < 0;
      @   assignable \nothing;
      @   signals_only IllegalArgumentException;
      @*/
    public void setAvailableRooms(int availableRooms) {
        if (availableRooms < 0) {
            throw new IllegalArgumentException("Available rooms cannot be negative");
        }
        this.availableRooms = availableRooms;
    }

    @Override
    public String toString() {
        return "Availability{" +
                "id=" + id +
                ", hotel=" + hotel +
                ", date=" + date +
                ", room=" + room +
                ", availableRooms=" + availableRooms +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Availability that = (Availability) o;
        return Objects.equals(id, that.id) && Objects.equals(hotel, that.hotel) && Objects.equals(room, that.room);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, hotel, room);
    }
}
