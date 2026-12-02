package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.dto.AddressDTO;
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
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    private static final long OWN_ADDRESS_ID = 1L;
    private static final long FOREIGN_ADDRESS_ID = 77L;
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

    private static HotelDTO update(String name, long addressId, List<RoomDTO> roomDTOs) {
        AddressDTO addressDTO = AddressDTO.builder()
                .id(addressId)
                .addressLine("Via Roma 1")
                .city("Berlin")
                .country("Italy")
                .build();
        return HotelDTO.builder()
                .id(TestData.HOTEL_ID)
                .name(name)
                .addressDTO(addressDTO)
                .roomDTOs(roomDTOs)
                .build();
    }

    private static RoomDTO roomDto(long roomId) {
        return RoomDTO.builder()
                .id(roomId)
                .roomType(RoomType.SINGLE)
                .roomCount(0)
                .pricePerNight(1.0)
                .build();
    }

    @Test
    @DisplayName("updateHotelByManagerId: hotel di un altro manager lancia EntityNotFoundException "
            + "e non modifica nulla")
    void updateHotelByManagerId_whenHotelOfOtherManager_throwsAndChangesNothing() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, OTHER_MANAGER_ID))
                .thenReturn(Optional.empty());
        HotelDTO dto = update("Hotel Test", OWN_ADDRESS_ID, new ArrayList<>());

        assertThrows(EntityNotFoundException.class,
                () -> hotelService.updateHotelByManagerId(dto, OTHER_MANAGER_ID));
        verify(hotelRepository, never()).findByName(any());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotelByManagerId: un RoomDTO con id di una stanza che non appartiene all'hotel "
            + "lancia AccessDeniedException e non modifica nulla")
    void updateHotelByManagerId_whenRoomNotOfHotel_throwsAccessDeniedAndChangesNothing() {
        Hotel hotel = managedHotel();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(hotel));
        List<RoomDTO> rooms = new ArrayList<>(List.of(roomDto(TestData.SINGLE_ROOM_ID), roomDto(FOREIGN_ROOM_ID)));
        HotelDTO dto = update("Hotel Test", OWN_ADDRESS_ID, rooms);

        assertThrows(AccessDeniedException.class,
                () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        assertEquals("Hotel Test", hotel.getName());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotelByManagerId: un AddressDTO con id diverso dall'indirizzo dell'hotel "
            + "lancia AccessDeniedException e non modifica nulla")
    void updateHotelByManagerId_whenAddressNotOfHotel_throwsAccessDeniedAndChangesNothing() {
        Hotel hotel = managedHotel();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(hotel));
        List<RoomDTO> rooms = new ArrayList<>(List.of(roomDto(TestData.SINGLE_ROOM_ID)));
        HotelDTO dto = update("Hotel Test", FOREIGN_ADDRESS_ID, rooms);

        assertThrows(AccessDeniedException.class,
                () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        assertEquals("Hotel Test", hotel.getName());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotelByManagerId: stanze e indirizzo dell'hotel vengono aggiornati "
            + "e il nome è salvato con trim e iniziale maiuscola")
    void updateHotelByManagerId_whenRoomsAndAddressOfHotel_updatesAndFormatsName() {
        Hotel hotel = managedHotel();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(hotel));
        RoomDTO single = roomDto(TestData.SINGLE_ROOM_ID);
        RoomDTO doubleRoom = roomDto(TestData.DOUBLE_ROOM_ID);
        HotelDTO dto = update("  hotel rinnovato ", OWN_ADDRESS_ID, new ArrayList<>(List.of(single, doubleRoom)));

        hotelService.updateHotelByManagerId(dto, MANAGER_ID);

        assertEquals("Hotel rinnovato", hotel.getName());
        verify(addressService).updateAddress(dto.getAddressDTO());
        verify(roomService).updateRoom(single);
        verify(roomService).updateRoom(doubleRoom);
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
