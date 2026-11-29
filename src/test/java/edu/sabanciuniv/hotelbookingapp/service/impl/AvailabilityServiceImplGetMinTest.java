package edu.sabanciuniv.hotelbookingapp.service.impl;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link AvailabilityServiceImpl#getMinAvailableRooms}.
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplGetMinTest {

    @Mock
    private AvailabilityRepository availabilityRepository;

    @Mock
    private HotelService hotelService;

    @Mock
    private RoomService roomService;

    @InjectMocks
    private AvailabilityServiceImpl availabilityService;

    private Room single;

    @BeforeEach
    void setUp() {
        Hotel hotel = TestData.hotel();
        single = TestData.roomOf(hotel, RoomType.SINGLE);
    }

    @Test
    @DisplayName("getMinAvailableRooms: con un record di disponibilità restituisce quel valore")
    void getMinAvailableRooms_whenRecordExists_returnsRecordValue() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(3);
        when(roomService.findRoomById(TestData.SINGLE_ROOM_ID)).thenReturn(Optional.of(single));
        when(availabilityRepository.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out))
                .thenReturn(Optional.of(2));

        Integer result = availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out);

        assertEquals(2, result);
    }

    @Test
    @DisplayName("getMinAvailableRooms: senza record restituisce il numero totale di camere (disponibilità piena)")
    void getMinAvailableRooms_whenNoRecord_returnsRoomCount() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(3);
        when(roomService.findRoomById(TestData.SINGLE_ROOM_ID)).thenReturn(Optional.of(single));
        when(availabilityRepository.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out))
                .thenReturn(Optional.empty());

        Integer result = availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out);

        assertEquals(TestData.SINGLE_ROOM_COUNT, result);
    }

    @Test
    @DisplayName("getMinAvailableRooms: stanza inesistente lancia EntityNotFoundException")
    void getMinAvailableRooms_whenRoomNotFound_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(1);
        when(roomService.findRoomById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> availabilityService.getMinAvailableRooms(99L, in, out));
        verifyNoInteractions(availabilityRepository);
    }
}
