package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.exception.HotelAlreadyExistsException;
import edu.sabanciuniv.hotelbookingapp.model.Address;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.Room;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.AddressDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.HotelRegistrationDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.RoomDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.HotelRepository;
import edu.sabanciuniv.hotelbookingapp.service.AddressService;
import edu.sabanciuniv.hotelbookingapp.service.HotelManagerService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.service.UserService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link HotelServiceImpl#saveHotel}.
 * <p>
 * Il metodo legge il manager loggato da SecurityContextHolder: il contesto
 * viene pulito dopo ogni test.
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplSaveTest {

    private static final String MANAGER_USERNAME = "manager@test.com";
    private static final String EXISTING_NAME = "Hotel Test";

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

    private final ArgumentCaptor<Hotel> hotelCaptor = ArgumentCaptor.forClass(Hotel.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static void logIn(String username) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(username, null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private static HotelRegistrationDTO registration(String name, AddressDTO addressDTO, List<RoomDTO> roomDTOs) {
        return HotelRegistrationDTO.builder()
                .name(name)
                .addressDTO(addressDTO)
                .roomDTOs(roomDTOs)
                .build();
    }

    private static AddressDTO addressDto() {
        return AddressDTO.builder()
                .addressLine("Via Roma 1")
                .city("Berlin")
                .country("Italy")
                .build();
    }

    /** Prepara manager loggato e save che restituisce l'hotel ricevuto. */
    private HotelManager stubLoggedInManager() {
        logIn(MANAGER_USERNAME);
        User user = TestData.user();
        HotelManager manager = HotelManager.builder().id(1L).user(user).build();
        when(userService.findUserByUsername(MANAGER_USERNAME)).thenReturn(user);
        when(hotelManagerService.findByUser(user)).thenReturn(manager);
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        return manager;
    }

    @Test
    @DisplayName("saveHotel: nome già registrato lancia HotelAlreadyExistsException e non salva nulla")
    void saveHotel_whenNameTaken_throwsAndSavesNothing() {
        when(hotelRepository.findByName(EXISTING_NAME)).thenReturn(Optional.of(TestData.hotel()));
        HotelRegistrationDTO dto = registration(EXISTING_NAME, addressDto(), new ArrayList<>());

        assertThrows(HotelAlreadyExistsException.class, () -> hotelService.saveHotel(dto));
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService, userService, hotelManagerService);
    }

    @Test
    @DisplayName("saveHotel: salva il nome con trim e iniziale maiuscola, "
            + "collega indirizzo, manager loggato e stanze")
    void saveHotel_formatsNameAndLinksAddressManagerAndRooms() {
        HotelManager manager = stubLoggedInManager();
        AddressDTO addressDTO = addressDto();
        Address savedAddress = TestData.address("Berlin");
        List<RoomDTO> roomDTOs = new ArrayList<>();
        Room savedRoom = TestData.room(TestData.SINGLE_ROOM_ID, null, RoomType.SINGLE, 5, 80.0);
        List<Room> savedRooms = new ArrayList<>(List.of(savedRoom));
        when(addressService.saveAddress(addressDTO)).thenReturn(savedAddress);
        when(roomService.saveRooms(same(roomDTOs), any(Hotel.class))).thenReturn(savedRooms);
        HotelRegistrationDTO dto = registration("  hotel nuovo  ", addressDTO, roomDTOs);

        Hotel result = hotelService.saveHotel(dto);

        verify(hotelRepository, times(2)).save(hotelCaptor.capture());
        Hotel saved = hotelCaptor.getValue();
        assertSame(saved, result);
        assertEquals("Hotel nuovo", saved.getName());
        assertSame(savedAddress, saved.getAddress());
        assertSame(manager, saved.getHotelManager());
        assertSame(savedRooms, saved.getRooms());
    }

    @Test
    @DisplayName("[POSSIBILE BUG] saveHotel: nome già registrato ma scritto con spazi/minuscole "
            + "supera il controllo (fatto sul nome grezzo) e viene salvato con lo stesso nome formattato")
    void saveHotel_whenTakenNameDiffersOnlyByFormatting_currentlySavesDuplicate() {
        stubLoggedInManager();
        String rawName = "  hotel Test  ";
        HotelRegistrationDTO dto = registration(rawName, addressDto(), new ArrayList<>());

        hotelService.saveHotel(dto);

        verify(hotelRepository).findByName(rawName);
        verify(hotelRepository, never()).findByName(EXISTING_NAME);
        verify(hotelRepository, times(2)).save(hotelCaptor.capture());
        assertEquals(EXISTING_NAME, hotelCaptor.getValue().getName());
    }
}
