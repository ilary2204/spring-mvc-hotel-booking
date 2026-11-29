package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Availability;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.Room;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.AvailabilityRepository;
import edu.sabanciuniv.hotelbookingapp.service.HotelService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link AvailabilityServiceImpl#updateAvailabilities}:
 * casi in cui l'aggiornamento va a buon fine.
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplUpdateTest {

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
    private Room doubleRoom;

    @BeforeEach
    void setUp() {
        hotel = TestData.hotel();
        single = TestData.roomOf(hotel, RoomType.SINGLE);
        doubleRoom = TestData.roomOf(hotel, RoomType.DOUBLE);
        when(hotelService.findHotelById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));
    }

    private void stubAvailability(long roomId, LocalDate date, Availability availability) {
        when(availabilityRepository.findByRoomIdAndDate(roomId, date))
                .thenReturn(Optional.ofNullable(availability));
    }

    @Test
    @DisplayName("updateAvailabilities: senza record crea una disponibilità pari al totale meno le camere scelte")
    void updateAvailabilities_whenNoRecord_createsAvailabilityWithReducedCount() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        stubAvailability(TestData.SINGLE_ROOM_ID, in, null);

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out, List.of(selection(RoomType.SINGLE, 2)));

        verify(availabilityRepository, times(1)).save(captor.capture());
        Availability saved = captor.getValue();
        assertEquals(TestData.SINGLE_ROOM_COUNT - 2, saved.getAvailableRooms());
        assertSame(hotel, saved.getHotel());
        assertSame(single, saved.getRoom());
        assertEquals(in, saved.getDate());
    }

    @Test
    @DisplayName("updateAvailabilities: con record esistente scala le camere scelte e salva lo stesso record")
    void updateAvailabilities_whenRecordExists_decrementsAndSaves() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        Availability existing = TestData.availability(hotel, single, in, 4);
        stubAvailability(TestData.SINGLE_ROOM_ID, in, existing);

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out, List.of(selection(RoomType.SINGLE, 3)));

        verify(availabilityRepository, times(1)).save(captor.capture());
        assertSame(existing, captor.getValue());
        assertEquals(1, captor.getValue().getAvailableRooms());
    }

    @Test
    @DisplayName("updateAvailabilities: prenotare esattamente tutte le camere disponibili è consentito e lascia 0 camere")
    void updateAvailabilities_whenSelectionEqualsAvailability_savesZero() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        stubAvailability(TestData.SINGLE_ROOM_ID, in, TestData.availability(hotel, single, in, 4));

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out, List.of(selection(RoomType.SINGLE, 4)));

        verify(availabilityRepository, times(1)).save(captor.capture());
        assertEquals(0, captor.getValue().getAvailableRooms());
    }

    @Test
    @DisplayName("updateAvailabilities: un salvataggio per ogni notte, giorno di check-out escluso")
    void updateAvailabilities_savesOncePerNight_excludingCheckoutDay() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(3);
        when(availabilityRepository.findByRoomIdAndDate(eq(TestData.DOUBLE_ROOM_ID), any()))
                .thenReturn(Optional.empty());

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out, List.of(selection(RoomType.DOUBLE, 1)));

        verify(availabilityRepository, times(3)).save(captor.capture());
        List<Availability> saved = captor.getAllValues();
        for (int night = 0; night < 3; night++) {
            assertEquals(in.plusDays(night), saved.get(night).getDate());
            assertSame(doubleRoom, saved.get(night).getRoom());
            assertEquals(TestData.DOUBLE_ROOM_COUNT - 1, saved.get(night).getAvailableRooms());
        }
        verify(availabilityRepository, never()).findByRoomIdAndDate(TestData.DOUBLE_ROOM_ID, out);
    }

    @Test
    @DisplayName("updateAvailabilities: una singola e una doppia nella stessa prenotazione "
            + "scalano ciascuna la propria disponibilità")
    void updateAvailabilities_withSingleAndDouble_decrementsEachRoomTypeSeparately() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        stubAvailability(TestData.SINGLE_ROOM_ID, in, null);
        stubAvailability(TestData.DOUBLE_ROOM_ID, in, null);

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out,
                List.of(selection(RoomType.SINGLE, 1), selection(RoomType.DOUBLE, 1)));

        verify(availabilityRepository, times(2)).save(captor.capture());
        assertEquals(TestData.SINGLE_ROOM_COUNT - 1, savedFor(single).getAvailableRooms());
        assertEquals(TestData.DOUBLE_ROOM_COUNT - 1, savedFor(doubleRoom).getAvailableRooms());
    }

    @Test
    @DisplayName("updateAvailabilities: le selezioni con zero camere vengono ignorate (nessun salvataggio)")
    void updateAvailabilities_whenSelectionCountIsZero_ignoresIt() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);

        availabilityService.updateAvailabilities(TestData.HOTEL_ID, in, out,
                List.of(selection(RoomType.SINGLE, 0), selection(RoomType.DOUBLE, 0)));

        verifyNoInteractions(availabilityRepository);
    }

    private Availability savedFor(Room room) {
        return captor.getAllValues().stream()
                .filter(a -> a.getRoom() == room)
                .findFirst()
                .orElseThrow();
    }
}
