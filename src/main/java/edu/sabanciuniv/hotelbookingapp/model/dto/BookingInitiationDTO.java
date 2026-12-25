package edu.sabanciuniv.hotelbookingapp.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingInitiationDTO implements Serializable {

    // Lab 8 (SonarQube java:S1948): l'oggetto e' salvato nella sessione HTTP
    @Serial
    private static final long serialVersionUID = 1L;

    private long hotelId;
    private LocalDate checkinDate;
    private LocalDate checkoutDate;
    private long durationDays;
    private List<RoomSelectionDTO> roomSelections = new ArrayList<>();
    private BigDecimal totalPrice;

}
