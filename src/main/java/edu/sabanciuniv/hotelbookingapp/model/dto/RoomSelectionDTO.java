package edu.sabanciuniv.hotelbookingapp.model.dto;

import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomSelectionDTO implements Serializable {

    // Lab 8 (SonarQube java:S1948): l'oggetto e' salvato nella sessione HTTP
    @Serial
    private static final long serialVersionUID = 1L;

    private RoomType roomType;
    private int count;
}
