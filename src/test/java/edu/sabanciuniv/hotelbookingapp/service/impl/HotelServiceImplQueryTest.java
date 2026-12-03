package edu.sabanciuniv.hotelbookingapp.service.impl;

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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari delle ricerche generiche, della cancellazione per id e della mappatura in {@link HotelServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplQueryTest {

    private static final long MANAGER_ID = 50L;
    private static final long MISSING_ID = 999L;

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
    @DisplayName("mapHotelToHotelDto: mappa id, nome, indirizzo, stanze e username del manager")
    void mapHotelToHotelDto_mapsAllFields() {
        Hotel hotel = managedHotel(TestData.HOTEL_ID, "Hotel Test");
        AddressDTO addressDTO = AddressDTO.builder().id(1L).city("Berlin").build();
        when(addressService.mapAddressToAddressDto(hotel.getAddress())).thenReturn(addressDTO);

        HotelDTO dto = hotelService.mapHotelToHotelDto(hotel);

        assertEquals(TestData.HOTEL_ID, dto.getId());
        assertEquals("Hotel Test", dto.getName());
        assertSame(addressDTO, dto.getAddressDTO());
        assertEquals(2, dto.getRoomDTOs().size());
        assertEquals("customer@test.com", dto.getManagerUsername());
        verify(roomService).mapRoomToRoomDto(hotel.getRooms().get(0));
        verify(roomService).mapRoomToRoomDto(hotel.getRooms().get(1));
    }

    @Test
    @DisplayName("findHotelDtoByName: hotel esistente viene restituito come DTO")
    void findHotelDtoByName_whenFound_returnsDto() {
        when(hotelRepository.findByName("Hotel Test")).thenReturn(Optional.of(managedHotel(TestData.HOTEL_ID, "Hotel Test")));

        HotelDTO dto = hotelService.findHotelDtoByName("Hotel Test");

        assertEquals(TestData.HOTEL_ID, dto.getId());
        assertEquals("Hotel Test", dto.getName());
    }

    @Test
    @DisplayName("findHotelDtoByName: nome sconosciuto lancia EntityNotFoundException")
    void findHotelDtoByName_whenMissing_throwsEntityNotFound() {
        when(hotelRepository.findByName("Sconosciuto")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> hotelService.findHotelDtoByName("Sconosciuto"));
    }

    @Test
    @DisplayName("findHotelDtoById: hotel esistente viene restituito come DTO")
    void findHotelDtoById_whenFound_returnsDto() {
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(managedHotel(TestData.HOTEL_ID, "Hotel Test")));

        HotelDTO dto = hotelService.findHotelDtoById(TestData.HOTEL_ID);

        assertEquals(TestData.HOTEL_ID, dto.getId());
    }

    @Test
    @DisplayName("findHotelDtoById: id inesistente lancia EntityNotFoundException")
    void findHotelDtoById_whenMissing_throwsEntityNotFound() {
        when(hotelRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> hotelService.findHotelDtoById(MISSING_ID));
    }

    @Test
    @DisplayName("findHotelById: restituisce l'Optional fornito dal repository")
    void findHotelById_returnsRepositoryResult() {
        Hotel hotel = TestData.hotel();
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(hotel));

        Optional<Hotel> result = hotelService.findHotelById(TestData.HOTEL_ID);

        assertSame(hotel, result.orElseThrow());
    }

    @Test
    @DisplayName("findAllHotels: ogni hotel del repository diventa un DTO, nello stesso ordine")
    void findAllHotels_mapsEveryHotelInOrder() {
        when(hotelRepository.findAll()).thenReturn(List.of(managedHotel(1L, "Hotel Uno"), managedHotel(2L, "Hotel Due")));

        List<HotelDTO> result = hotelService.findAllHotels();

        assertEquals(2, result.size());
        assertEquals("Hotel Uno", result.get(0).getName());
        assertEquals("Hotel Due", result.get(1).getName());
    }

    @Test
    @DisplayName("deleteHotelById: delega la cancellazione al repository con lo stesso id")
    void deleteHotelById_deletesById() {
        hotelService.deleteHotelById(TestData.HOTEL_ID);

        verify(hotelRepository).deleteById(TestData.HOTEL_ID);
    }
}
