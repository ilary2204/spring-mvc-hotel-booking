package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Address;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.dto.AddressDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.HotelDTO;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari delle ricerche e della cancellazione vincolate al manager in {@link HotelServiceImpl}
 * (casi di successo e casi non coperti da {@link HotelServiceImplManagerTest}).
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplManagerQueryTest {

    private static final long MANAGER_ID = 50L;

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

    /** Hotel di TestData con id e nome dati, assegnato al manager MANAGER_ID. */
    private static Hotel managedHotel(long id, String name) {
        Hotel hotel = TestData.hotel();
        hotel.setId(id);
        hotel.setName(name);
        hotel.setHotelManager(HotelManager.builder().id(MANAGER_ID).user(TestData.user()).build());
        return hotel;
    }

    @Test
    @DisplayName("findAllHotelsByManagerId: restituisce gli hotel del manager trovati dal repository")
    void findAllHotelsByManagerId_returnsRepositoryHotels() {
        List<Hotel> hotels = List.of(managedHotel(1L, "Hotel Uno"));
        when(hotelRepository.findAllByHotelManager_Id(MANAGER_ID)).thenReturn(hotels);

        List<Hotel> result = hotelService.findAllHotelsByManagerId(MANAGER_ID);

        assertSame(hotels, result);
    }

    @Test
    @DisplayName("findAllHotelsByManagerId: repository che restituisce null produce una lista vuota")
    void findAllHotelsByManagerId_whenRepositoryReturnsNull_returnsEmptyList() {
        when(hotelRepository.findAllByHotelManager_Id(MANAGER_ID)).thenReturn(null);

        List<Hotel> result = hotelService.findAllHotelsByManagerId(MANAGER_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("findAllHotelDtosByManagerId: gli hotel del manager vengono restituiti come DTO")
    void findAllHotelDtosByManagerId_mapsManagerHotels() {
        when(hotelRepository.findAllByHotelManager_Id(MANAGER_ID)).thenReturn(List.of(managedHotel(1L, "Hotel Uno")));

        List<HotelDTO> result = hotelService.findAllHotelDtosByManagerId(MANAGER_ID);

        assertEquals(1, result.size());
        assertEquals("Hotel Uno", result.get(0).getName());
    }

    @Test
    @DisplayName("findHotelByIdAndManagerId: hotel del manager viene restituito come DTO")
    void findHotelByIdAndManagerId_whenOwned_returnsDto() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID))
                .thenReturn(Optional.of(managedHotel(TestData.HOTEL_ID, "Hotel Test")));

        HotelDTO dto = hotelService.findHotelByIdAndManagerId(TestData.HOTEL_ID, MANAGER_ID);

        assertEquals(TestData.HOTEL_ID, dto.getId());
    }

    @Test
    @DisplayName("findHotelByIdAndManagerId: hotel non del manager lancia EntityNotFoundException")
    void findHotelByIdAndManagerId_whenNotOwned_throwsEntityNotFound() {
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> hotelService.findHotelByIdAndManagerId(TestData.HOTEL_ID, MANAGER_ID));
    }

    @Test
    @DisplayName("updateHotelByManagerId: l'hotel riceve l'indirizzo aggiornato e viene restituito come DTO")
    void updateHotelByManagerId_whenOwned_setsUpdatedAddressAndReturnsDto() {
        Hotel hotel = managedHotel(TestData.HOTEL_ID, "Hotel Test");
        Address updatedAddress = TestData.address("Munich");
        AddressDTO addressDTO = AddressDTO.builder().id(hotel.getAddress().getId()).city("Munich").build();
        HotelDTO dto = HotelDTO.builder().id(TestData.HOTEL_ID).name("Hotel Test").addressDTO(addressDTO)
                .roomDTOs(new ArrayList<>()).build();
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID)).thenReturn(Optional.of(hotel));
        when(addressService.updateAddress(addressDTO)).thenReturn(updatedAddress);

        HotelDTO result = hotelService.updateHotelByManagerId(dto, MANAGER_ID);

        assertSame(updatedAddress, hotel.getAddress());
        assertEquals(TestData.HOTEL_ID, result.getId());
        assertEquals("Hotel Test", result.getName());
    }

    @Test
    @DisplayName("deleteHotelByIdAndManagerId: hotel del manager viene cancellato")
    void deleteHotelByIdAndManagerId_whenOwned_deletesHotel() {
        Hotel hotel = managedHotel(TestData.HOTEL_ID, "Hotel Test");
        when(hotelRepository.findByIdAndHotelManager_Id(TestData.HOTEL_ID, MANAGER_ID)).thenReturn(Optional.of(hotel));

        hotelService.deleteHotelByIdAndManagerId(TestData.HOTEL_ID, MANAGER_ID);

        verify(hotelRepository).delete(hotel);
    }
}
