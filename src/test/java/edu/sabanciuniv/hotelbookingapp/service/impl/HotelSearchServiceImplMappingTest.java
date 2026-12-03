package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.dto.HotelAvailabilityDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoomType;
import edu.sabanciuniv.hotelbookingapp.repository.HotelRepository;
import edu.sabanciuniv.hotelbookingapp.service.AddressService;
import edu.sabanciuniv.hotelbookingapp.service.AvailabilityService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link HotelSearchServiceImpl#mapHotelToHotelAvailabilityDto}.
 */
@ExtendWith(MockitoExtension.class)
class HotelSearchServiceImplMappingTest {

    private static final long SECOND_SINGLE_ROOM_ID = 12L;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private RoomService roomService;

    @Mock
    private AvailabilityService availabilityService;

    @InjectMocks
    private HotelSearchServiceImpl hotelSearchService;

    private Hotel hotel;

    @BeforeEach
    void setUp() {
        hotel = TestData.hotel();
    }

    @Test
    @DisplayName("mapHotelToHotelAvailabilityDto: camere singole e doppie disponibili prese da AvailabilityService")
    void map_takesAvailableRoomsFromAvailabilityService() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        when(availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out)).thenReturn(4);
        when(availabilityService.getMinAvailableRooms(TestData.DOUBLE_ROOM_ID, in, out)).thenReturn(2);

        HotelAvailabilityDTO dto = hotelSearchService.mapHotelToHotelAvailabilityDto(hotel, in, out);

        assertEquals(TestData.HOTEL_ID, dto.getId());
        assertEquals(hotel.getName(), dto.getName());
        assertEquals(4, dto.getMaxAvailableSingleRooms());
        assertEquals(2, dto.getMaxAvailableDoubleRooms());
    }

    @Test
    @DisplayName("mapHotelToHotelAvailabilityDto: con più stanze dello stesso tipo prende il massimo tra i minimi")
    void map_withSeveralRoomsOfSameType_takesMaxOfMinimums() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        hotel.getRooms().add(TestData.room(SECOND_SINGLE_ROOM_ID, hotel, RoomType.SINGLE, 4, 90.0));
        when(availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out)).thenReturn(1);
        when(availabilityService.getMinAvailableRooms(SECOND_SINGLE_ROOM_ID, in, out)).thenReturn(3);
        when(availabilityService.getMinAvailableRooms(TestData.DOUBLE_ROOM_ID, in, out)).thenReturn(2);

        HotelAvailabilityDTO dto = hotelSearchService.mapHotelToHotelAvailabilityDto(hotel, in, out);

        assertEquals(3, dto.getMaxAvailableSingleRooms());
        assertEquals(2, dto.getMaxAvailableDoubleRooms());
    }

    @Test
    @DisplayName("mapHotelToHotelAvailabilityDto: le doppie non vengono contate tra le singole "
            + "anche se hanno più disponibilità")
    void map_whenDoublesMoreAvailable_singlesIgnoreDoubles() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        when(availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out)).thenReturn(1);
        when(availabilityService.getMinAvailableRooms(TestData.DOUBLE_ROOM_ID, in, out)).thenReturn(3);

        HotelAvailabilityDTO dto = hotelSearchService.mapHotelToHotelAvailabilityDto(hotel, in, out);

        assertEquals(1, dto.getMaxAvailableSingleRooms());
        assertEquals(3, dto.getMaxAvailableDoubleRooms());
    }

    @Test
    @DisplayName("mapHotelToHotelAvailabilityDto: hotel senza stanze doppie ha 0 doppie disponibili")
    void map_whenHotelHasNoDoubleRooms_returnsZeroDoubles() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        hotel.getRooms().removeIf(r -> r.getRoomType() == RoomType.DOUBLE);
        when(availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out)).thenReturn(5);

        HotelAvailabilityDTO dto = hotelSearchService.mapHotelToHotelAvailabilityDto(hotel, in, out);

        assertEquals(5, dto.getMaxAvailableSingleRooms());
        assertEquals(0, dto.getMaxAvailableDoubleRooms());
        verify(availabilityService, never()).getMinAvailableRooms(eq(TestData.DOUBLE_ROOM_ID), any(), any());
    }
}
