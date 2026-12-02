package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.dto.HotelDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.RoomDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.HotelRepository;
import edu.sabanciuniv.hotelbookingapp.service.AddressService;
import edu.sabanciuniv.hotelbookingapp.service.HotelManagerService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.service.UserService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari dei metodi di {@link HotelServiceImpl} vincolati al manager
 * (updateHotelByManagerId, findAllHotelDtosByManagerId, deleteHotelByIdAndManagerId).
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplManagerTest {

    private static final long MANAGER_ID = 50L;
    private static final long OTHER_MANAGER_ID = 51L;
    private static final long OTHER_HOTEL_ID = 2L;
    private static final long FOREIGN_ROOM_ID = 99L;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private RoomService roomService;

    @Mock
    private UserService userService;

    @Mock
    private HotelManagerService hotelManagerService;

    @InjectMocks
    private HotelServiceImpl hotelService;

    /** Hotel di TestData assegnato al manager MANAGER_ID. */
    private static Hotel managedHotel() {
        Hotel hotel = TestData.hotel();
        HotelManager manager = HotelManager.builder().id(MANAGER_ID).user(TestData.user()).build();
        hotel.setHotelManager(manager);
        return hotel;
    }

    private static HotelDTO update(List<RoomDTO> roomDTOs) {
        return HotelDTO.builder()
                .id(TestData.HOTEL_ID)
                .name("Hotel Test")
                .roomDTOs(roomDTOs)
                .build();
    }

    @Test
    @DisplayName("updateHotelByManagerId: hotel di un altro manager lancia EntityNotFoundException "
            + "e non modifica nulla")
    void updateHotelByManagerId_whenHotelOfOtherManager_throwsAndChangesNothing() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, OTHER_MANAGER_ID))
                .thenReturn(Optional.empty());
        HotelDTO dto = update(new ArrayList<>());

        assertThrows(EntityNotFoundException.class,
                () -> hotelService.updateHotelByManagerId(dto, OTHER_MANAGER_ID));
        verify(hotelRepository, never()).findByName(any());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("[SICUREZZA] updateHotelByManagerId: un RoomDTO con id di una stanza di UN ALTRO hotel "
            + "viene comunque passato a roomService.updateRoom (nessun controllo di appartenenza)")
    void updateHotelByManagerId_whenRoomBelongsToOtherHotel_currentlyStillUpdatesRoom() {
        Hotel hotel = managedHotel();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(hotel));
        RoomDTO foreignRoom = RoomDTO.builder()
                .id(FOREIGN_ROOM_ID)
                .hotelId(OTHER_HOTEL_ID)
                .roomType(RoomType.SINGLE)
                .roomCount(0)
                .pricePerNight(1.0)
                .build();
        HotelDTO dto = update(new ArrayList<>(List.of(foreignRoom)));

        hotelService.updateHotelByManagerId(dto, MANAGER_ID);

        verify(roomService).updateRoom(foreignRoom);
        verify(hotelRepository).save(hotel);
    }

    @Test
    @DisplayName("findAllHotelDtosByManagerId: repository che restituisce null produce una lista vuota")
    void findAllHotelDtosByManagerId_whenRepositoryReturnsNull_returnsEmptyList() {
        when(hotelRepository.findAllByHotelManager_Id(MANAGER_ID)).thenReturn(null);

        List<HotelDTO> result = hotelService.findAllHotelDtosByManagerId(MANAGER_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("deleteHotelByIdAndManagerId: hotel non del manager lancia EntityNotFoundException "
            + "e non cancella nulla")
    void deleteHotelByIdAndManagerId_whenHotelOfOtherManager_throwsAndDeletesNothing() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, OTHER_MANAGER_ID))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> hotelService.deleteHotelByIdAndManagerId(TestData.HOTEL_ID, OTHER_MANAGER_ID));
        verify(hotelRepository, never()).delete(any());
        verify(hotelRepository, never()).deleteById(any());
    }
}
