package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.exception.HotelAlreadyExistsException;
import edu.sabanciuniv.hotelbookingapp.model.Hotel;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link HotelServiceImpl#updateHotel}.
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceImplUpdateTest {

    private static final long OTHER_HOTEL_ID = 2L;
    private static final String OTHER_HOTEL_NAME = "Altro Hotel";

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

    private static HotelDTO update(long id, String name) {
        return HotelDTO.builder()
                .id(id)
                .name(name)
                .roomDTOs(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("updateHotel: hotel inesistente lancia EntityNotFoundException e non salva nulla")
    void updateHotel_whenHotelMissing_throwsEntityNotFound() {
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.empty());
        HotelDTO dto = update(TestData.HOTEL_ID, "Hotel Test");

        assertThrows(EntityNotFoundException.class, () -> hotelService.updateHotel(dto));
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotel: nome già usato da un ALTRO hotel lancia HotelAlreadyExistsException "
            + "e lascia invariato l'hotel")
    void updateHotel_whenNameUsedByOtherHotel_throwsAndLeavesHotelUnchanged() {
        Hotel existing = TestData.hotel();
        Hotel other = Hotel.builder().id(OTHER_HOTEL_ID).name(OTHER_HOTEL_NAME).build();
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(existing));
        when(hotelRepository.findByName(OTHER_HOTEL_NAME)).thenReturn(Optional.of(other));
        HotelDTO dto = update(TestData.HOTEL_ID, OTHER_HOTEL_NAME);

        assertThrows(HotelAlreadyExistsException.class, () -> hotelService.updateHotel(dto));
        assertEquals("Hotel Test", existing.getName());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }

    @Test
    @DisplayName("updateHotel: nome già usato da un altro hotel ma scritto con spazi "
            + "lancia HotelAlreadyExistsException e non salva nulla")
    void updateHotel_whenTakenNameHasSurroundingSpaces_throwsAndSavesNothing() {
        Hotel existing = TestData.hotel();
        existing.setName("Hotel Originale");
        Hotel other = Hotel.builder().id(OTHER_HOTEL_ID).name("Hotel Test").build();
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(existing));
        when(hotelRepository.findByName("Hotel Test")).thenReturn(Optional.of(other));
        HotelDTO dto = update(TestData.HOTEL_ID, " Hotel Test ");

        assertThrows(HotelAlreadyExistsException.class, () -> hotelService.updateHotel(dto));
        assertEquals("Hotel Originale", existing.getName());
        verify(hotelRepository, never()).save(any());
        verifyNoInteractions(addressService, roomService);
    }
}
