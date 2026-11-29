package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Availability;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.Room;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.AvailabilityRepository;
import edu.sabanciuniv.hotelbookingapp.service.HotelService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static edu.sabanciuniv.hotelbookingapp.support.TestData.selection;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link AvailabilityServiceImpl#updateAvailabilities}:
 * casi in cui l'aggiornamento viene rifiutato con un'eccezione.
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplUpdateRejectionTest {

    @Mock
    private AvailabilityRepository availabilityRepository;

    @Mock
    private HotelService hotelService;

    @Mock
    private RoomService roomService;

    @InjectMocks
    private AvailabilityServiceImpl availabilityService;

    private final ArgumentCaptor<Availability> captor = ArgumentCaptor.forClass(Availability.class);

    private Hotel hotel;
    private Room single;

    @BeforeEach
    void setUp() {
        hotel = TestData.hotel();
        single = TestData.roomOf(hotel, RoomType.SINGLE);
    }

    private void stubHotelFound() {
        when(hotelService.findHotelById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));
    }

    private void stubAvailability(LocalDate date, int availableRooms) {
        when(availabilityRepository.findByRoomIdAndDate(TestData.SINGLE_ROOM_ID, date))
                .thenReturn(Optional.of(TestData.availability(hotel, single, date, availableRooms)));
    }

    @Test
    @DisplayName("updateAvailabilities: camere scelte superiori a quelle disponibili lancia IllegalArgumentException")
    void updateAvailabilities_whenSelectionExceedsAvailability_throwsIllegalArgument() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Availability existing = TestData.availability(hotel, single, in, 1);
        stubHotelFound();
        when(availabilityRepository.findByRoomIdAndDate(TestData.SINGLE_ROOM_ID, in))
                .thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class, () -> availabilityService.updateAvailabilities(
                TestData.HOTEL_ID, in, out, List.of(selection(RoomType.SINGLE, 2))));
        verify(availabilityRepository, never()).save(any());
        // il controllo avviene prima di setAvailableRooms: l'entità (gestita da JPA) resta invariata
        assertEquals(1, existing.getAvailableRooms());
    }

    @Test
    @DisplayName("updateAvailabilities: seconda notte esaurita lancia IllegalArgumentException dopo aver salvato "
            + "la prima (l'atomicità è garantita dalla transazione del chiamante)")
    void updateAvailabilities_whenSecondNightSoldOut_throwsAfterSavingFirstNight() {
        LocalDate in = TestData.checkin();
        LocalDate secondNight = in.plusDays(1);
        LocalDate out = TestData.checkout(2);
        stubHotelFound();
        stubAvailability(in, 2);
        stubAvailability(secondNight, 0);

        assertThrows(IllegalArgumentException.class, () -> availabilityService.updateAvailabilities(
                TestData.HOTEL_ID, in, out, List.of(selection(RoomType.SINGLE, 1))));
        verify(availabilityRepository, times(1)).save(captor.capture());
        assertEquals(in, captor.getValue().getDate());
        assertEquals(1, captor.getValue().getAvailableRooms());
    }

    @Test
    @DisplayName("updateAvailabilities: tipo di stanza non presente nell'hotel lancia EntityNotFoundException")
    void updateAvailabilities_whenRoomTypeNotInHotel_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        hotel.getRooms().removeIf(r -> r.getRoomType() == RoomType.DOUBLE);
        stubHotelFound();

        assertThrows(EntityNotFoundException.class, () -> availabilityService.updateAvailabilities(
                TestData.HOTEL_ID, in, out, List.of(selection(RoomType.DOUBLE, 1))));
        verifyNoInteractions(availabilityRepository);
    }

    @Test
    @DisplayName("updateAvailabilities: hotel inesistente lancia EntityNotFoundException")
    void updateAvailabilities_whenHotelNotFound_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        when(hotelService.findHotelById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> availabilityService.updateAvailabilities(
                99L, in, out, List.of(selection(RoomType.SINGLE, 1))));
        verifyNoInteractions(availabilityRepository);
    }
}
