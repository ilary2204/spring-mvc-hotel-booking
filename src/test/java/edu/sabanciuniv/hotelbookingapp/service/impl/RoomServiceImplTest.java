package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.Room;
import edu.sabanciuniv.hotelbookingapp.model.dto.RoomDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.RoomRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link RoomServiceImpl}: salvataggio, ricerca, aggiornamento e mappature.
 */
@ExtendWith(MockitoExtension.class)
class RoomServiceImplTest {

    @Mock
    private RoomRepository roomRepository;

    @InjectMocks
    private RoomServiceImpl roomService;

    private final ArgumentCaptor<Room> roomCaptor = ArgumentCaptor.forClass(Room.class);

    private static RoomDTO roomDto(Long id, RoomType type, int count, double price) {
        return RoomDTO.builder()
                .id(id)
                .roomType(type)
                .roomCount(count)
                .pricePerNight(price)
                .build();
    }

    @Test
    @DisplayName("mapRoomDtoToRoom: copia tipo, numero e prezzo e collega la stanza all'hotel, senza id")
    void mapRoomDtoToRoom_copiesFieldsAndLinksHotel() {
        Hotel hotel = TestData.hotel();
        RoomDTO dto = roomDto(99L, RoomType.DOUBLE, 4, 150.0);

        Room room = roomService.mapRoomDtoToRoom(dto, hotel);

        assertSame(hotel, room.getHotel());
        assertEquals(RoomType.DOUBLE, room.getRoomType());
        assertEquals(4, room.getRoomCount());
        assertEquals(150.0, room.getPricePerNight());
        assertNull(room.getId());
    }

    @Test
    @DisplayName("mapRoomToRoomDto: copia id, id dell'hotel, tipo, numero e prezzo")
    void mapRoomToRoomDto_copiesAllFields() {
        Hotel hotel = TestData.hotel();
        Room room = TestData.roomOf(hotel, RoomType.SINGLE);

        RoomDTO dto = roomService.mapRoomToRoomDto(room);

        assertEquals(TestData.SINGLE_ROOM_ID, dto.getId());
        assertEquals(TestData.HOTEL_ID, dto.getHotelId());
        assertEquals(RoomType.SINGLE, dto.getRoomType());
        assertEquals(TestData.SINGLE_ROOM_COUNT, dto.getRoomCount());
        assertEquals(80.0, dto.getPricePerNight());
    }

    @Test
    @DisplayName("saveRoom: salva la stanza mappata dal DTO e restituisce quella salvata dal repository")
    void saveRoom_savesMappedRoomAndReturnsSavedOne() {
        Hotel hotel = TestData.hotel();
        Room saved = TestData.room(TestData.SINGLE_ROOM_ID, hotel, RoomType.SINGLE, 2, 70.0);
        when(roomRepository.save(any(Room.class))).thenReturn(saved);

        Room result = roomService.saveRoom(roomDto(null, RoomType.SINGLE, 2, 70.0), hotel);

        assertSame(saved, result);
        verify(roomRepository).save(roomCaptor.capture());
        assertSame(hotel, roomCaptor.getValue().getHotel());
        assertEquals(2, roomCaptor.getValue().getRoomCount());
        assertEquals(70.0, roomCaptor.getValue().getPricePerNight());
    }

    @Test
    @DisplayName("saveRooms: salva ogni stanza della lista e restituisce le stanze salvate nello stesso ordine")
    void saveRooms_savesEachRoomInOrder() {
        Hotel hotel = TestData.hotel();
        Room single = TestData.roomOf(hotel, RoomType.SINGLE);
        Room doubleRoom = TestData.roomOf(hotel, RoomType.DOUBLE);
        when(roomRepository.save(any(Room.class))).thenReturn(single, doubleRoom);
        List<RoomDTO> dtos = List.of(roomDto(null, RoomType.SINGLE, 5, 80.0), roomDto(null, RoomType.DOUBLE, 3, 120.0));

        List<Room> result = roomService.saveRooms(dtos, hotel);

        assertEquals(List.of(single, doubleRoom), result);
        verify(roomRepository, times(2)).save(any(Room.class));
    }

    @Test
    @DisplayName("findRoomById: restituisce l'Optional fornito dal repository")
    void findRoomById_returnsRepositoryResult() {
        Room room = TestData.roomOf(TestData.hotel(), RoomType.SINGLE);
        when(roomRepository.findById(TestData.SINGLE_ROOM_ID)).thenReturn(Optional.of(room));

        Optional<Room> result = roomService.findRoomById(TestData.SINGLE_ROOM_ID);

        assertSame(room, result.orElseThrow());
    }

    @Test
    @DisplayName("updateRoom: aggiorna tipo, numero e prezzo della stanza esistente e la salva")
    void updateRoom_whenRoomExists_updatesFieldsAndSaves() {
        Room existing = TestData.roomOf(TestData.hotel(), RoomType.SINGLE);
        when(roomRepository.findById(TestData.SINGLE_ROOM_ID)).thenReturn(Optional.of(existing));
        when(roomRepository.save(existing)).thenReturn(existing);
        RoomDTO dto = roomDto(TestData.SINGLE_ROOM_ID, RoomType.DOUBLE, 7, 99.5);

        Room result = roomService.updateRoom(dto);

        assertSame(existing, result);
        assertEquals(RoomType.DOUBLE, existing.getRoomType());
        assertEquals(7, existing.getRoomCount());
        assertEquals(99.5, existing.getPricePerNight());
        verify(roomRepository).save(existing);
    }

    @Test
    @DisplayName("updateRoom: stanza inesistente lancia EntityNotFoundException e non salva nulla")
    void updateRoom_whenRoomMissing_throwsAndSavesNothing() {
        when(roomRepository.findById(999L)).thenReturn(Optional.empty());
        RoomDTO dto = roomDto(999L, RoomType.SINGLE, 1, 50.0);

        assertThrows(EntityNotFoundException.class, () -> roomService.updateRoom(dto));
        verify(roomRepository, never()).save(any());
    }
}
