package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.exception.HotelAlreadyExistsException;
import edu.sabanciuniv.hotelbookingapp.model.Address;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari dei casi limite di {@link HotelServiceImpl#updateHotel}
 * e {@link HotelServiceImpl#updateHotelByManagerId} non coperti dagli altri test.
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplUpdateEdgeCaseTest {

    private static final long MANAGER_ID = 50L;
    private static final long OWN_ADDRESS_ID = 1L;
    private static final long OTHER_HOTEL_ID = 2L;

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

    private static Hotel managedHotel() {
        Hotel hotel = TestData.hotel();
        hotel.setHotelManager(HotelManager.builder().id(MANAGER_ID).user(TestData.user()).build());
        return hotel;
    }

    private static HotelDTO update(String name, AddressDTO addressDTO, List<RoomDTO> roomDTOs) {
        return HotelDTO.builder()
                .id(TestData.HOTEL_ID)
                .name(name)
                .addressDTO(addressDTO)
                .roomDTOs(roomDTOs)
                .build();
    }

    private static AddressDTO ownAddress() {
        return AddressDTO.builder().id(OWN_ADDRESS_ID).addressLine("Via Roma 1").city("Berlin").country("Italy").build();
    }

    private static RoomDTO roomDto(Long roomId) {
        return RoomDTO.builder().id(roomId).roomType(RoomType.SINGLE).roomCount(1).pricePerNight(1.0).build();
    }

    @Test
    @DisplayName("updateHotel: nome invariato dello stesso hotel aggiorna indirizzo, stanze e salva")
    void updateHotel_whenNameBelongsToSameHotel_updatesAndSaves() {
        Hotel hotel = managedHotel();
        Address newAddress = TestData.address("Munich");
        RoomDTO room = roomDto(TestData.SINGLE_ROOM_ID);
        HotelDTO dto = update(" hotel Test ", ownAddress(), new ArrayList<>(List.of(room)));
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));
        when(hotelRepository.findByName("Hotel Test")).thenReturn(Optional.of(hotel));
        when(addressService.updateAddress(dto.getAddressDTO())).thenReturn(newAddress);

        HotelDTO result = hotelService.updateHotel(dto);

        assertEquals("Hotel Test", hotel.getName());
        assertSame(newAddress, hotel.getAddress());
        assertEquals(TestData.HOTEL_ID, result.getId());
        verify(roomService).updateRoom(room);
        verify(hotelRepository).save(hotel);
    }

    @Test
    @DisplayName("updateHotel: nome nuovo e libero sostituisce quello attuale (trim + maiuscola)")
    void updateHotel_whenNewNameFree_renamesHotel() {
        Hotel hotel = managedHotel();
        HotelDTO dto = update("  hotel rinnovato ", ownAddress(), new ArrayList<>());
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));
        when(hotelRepository.findByName("Hotel rinnovato")).thenReturn(Optional.empty());

        HotelDTO result = hotelService.updateHotel(dto);

        assertEquals("Hotel rinnovato", hotel.getName());
        assertEquals("Hotel rinnovato", result.getName());
        verify(hotelRepository).save(hotel);
    }

    @Test
    @DisplayName("updateHotelByManagerId: nome già usato da un altro hotel lancia HotelAlreadyExistsException "
            + "e non salva nulla")
    void updateHotelByManagerId_whenNameUsedByOtherHotel_throwsAndSavesNothing() {
        Hotel hotel = managedHotel();
        Hotel other = Hotel.builder().id(OTHER_HOTEL_ID).name("Altro Hotel").build();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID)).thenReturn(Optional.of(hotel));
        when(hotelRepository.findByName("Altro Hotel")).thenReturn(Optional.of(other));
        HotelDTO dto = update("Altro Hotel", ownAddress(), new ArrayList<>());

        assertThrows(HotelAlreadyExistsException.class, () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        assertEquals("Hotel Test", hotel.getName());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotelByManagerId: un RoomDTO senza id lancia AccessDeniedException")
    void updateHotelByManagerId_whenRoomWithoutId_throwsAccessDenied() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(managedHotel()));
        HotelDTO dto = update("Hotel Test", ownAddress(), new ArrayList<>(List.of(roomDto(null))));

        assertThrows(AccessDeniedException.class, () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        verify(hotelRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateHotelByManagerId: AddressDTO mancante lancia AccessDeniedException")
    void updateHotelByManagerId_whenAddressDtoMissing_throwsAccessDenied() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(managedHotel()));
        HotelDTO dto = update("Hotel Test", null, new ArrayList<>());

        assertThrows(AccessDeniedException.class, () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        verify(hotelRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateHotelByManagerId: hotel senza indirizzo registrato lancia AccessDeniedException")
    void updateHotelByManagerId_whenHotelHasNoAddress_throwsAccessDenied() {
        Hotel hotel = managedHotel();
        hotel.setAddress(null);
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID)).thenReturn(Optional.of(hotel));
        HotelDTO dto = update("Hotel Test", ownAddress(), new ArrayList<>());

        assertThrows(AccessDeniedException.class, () -> hotelService.updateHotelByManagerId(dto, MANAGER_ID));
        verify(hotelRepository, never()).save(any());
    }
}
