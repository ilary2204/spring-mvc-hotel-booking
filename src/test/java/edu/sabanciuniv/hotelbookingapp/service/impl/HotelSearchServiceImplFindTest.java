package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Hotel;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.dto.HotelAvailabilityDTO;
import edu.sabanciuniv.hotelbookingapp.repository.HotelRepository;
import edu.sabanciuniv.hotelbookingapp.service.AddressService;
import edu.sabanciuniv.hotelbookingapp.service.AvailabilityService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link HotelSearchServiceImpl#findAvailableHotelsByCityAndDate}
 * e {@link HotelSearchServiceImpl#findAvailableHotelById}.
 */
@ExtendWith(MockitoExtension.class)
class HotelSearchServiceImplFindTest {

    private static final String CITY = "Berlin";
    private static final long MANAGER_ID = 400L;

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

    private static Hotel hotel(long id, String name) {
        Hotel hotel = TestData.hotel();
        hotel.setId(id);
        hotel.setName(name);
        return hotel;
    }

    private void stubQueries(LocalDate in, LocalDate out, long nights,
                             List<Hotel> available, List<Hotel> withoutRecords, List<Hotel> partial) {
        when(hotelRepository.findHotelsWithAvailableRooms(CITY, in, out, nights)).thenReturn(available);
        when(hotelRepository.findHotelsWithoutAvailabilityRecords(CITY, in, out)).thenReturn(withoutRecords);
        when(hotelRepository.findHotelsWithPartialAvailabilityRecords(CITY, in, out, nights)).thenReturn(partial);
    }

    private static Set<Long> idsOf(List<HotelAvailabilityDTO> result) {
        return result.stream()
                .map(HotelAvailabilityDTO::getId)
                .collect(Collectors.toSet());
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: passa al repository il numero di notti corretto (3 notti -> 3)")
    void findByCity_passesNumberOfNightsToRepository() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(3);

        hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        verify(hotelRepository).findHotelsWithAvailableRooms(CITY, in, out, 3L);
        verify(hotelRepository).findHotelsWithoutAvailabilityRecords(CITY, in, out);
        verify(hotelRepository).findHotelsWithPartialAvailabilityRecords(CITY, in, out, 3L);
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: lo stesso hotel restituito da più query compare una sola volta")
    void findByCity_whenSameHotelFromSeveralQueries_returnsItOnce() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Hotel hotel = hotel(1L, "Hotel Uno");
        stubQueries(in, out, 2L, List.of(hotel), List.of(hotel), List.of(hotel));

        List<HotelAvailabilityDTO> result = hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: due istanze distinte ma uguali (stessi id, nome e manager) "
            + "compaiono una sola volta, quindi la deduplica usa equals")
    void findByCity_whenDistinctButEqualInstances_returnsOnlyOne() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Hotel fromFirstQuery = hotel(1L, "Hotel Uno");
        Hotel fromSecondQuery = hotel(1L, "Hotel Uno");
        fromFirstQuery.setHotelManager(HotelManager.builder().id(MANAGER_ID).build());
        fromSecondQuery.setHotelManager(HotelManager.builder().id(MANAGER_ID).build());
        assertNotSame(fromFirstQuery, fromSecondQuery);
        stubQueries(in, out, 2L, List.of(fromFirstQuery), List.of(fromSecondQuery), List.of());

        List<HotelAvailabilityDTO> result = hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: hotel diversi dalle tre query vengono tutti inclusi")
    void findByCity_whenDifferentHotelsFromEachQuery_includesAll() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        Hotel first = hotel(1L, "Hotel Uno");
        Hotel second = hotel(2L, "Hotel Due");
        Hotel third = hotel(3L, "Hotel Tre");
        stubQueries(in, out, 2L, List.of(first), List.of(second), List.of(third));

        List<HotelAvailabilityDTO> result = hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        assertEquals(3, result.size());
        assertEquals(Set.of(1L, 2L, 3L), idsOf(result));
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: nessun hotel trovato restituisce una lista vuota")
    void findByCity_whenNoHotelFound_returnsEmptyList() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        stubQueries(in, out, 2L, List.of(), List.of(), List.of());

        List<HotelAvailabilityDTO> result = hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("findAvailableHotelById: hotel inesistente lancia EntityNotFoundException")
    void findById_whenHotelNotFound_throwsEntityNotFound() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        when(hotelRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> hotelSearchService.findAvailableHotelById(99L, in, out));
    }

    @Test
    @DisplayName("findAvailableHotelById: hotel esistente restituito con le camere disponibili nel periodo")
    void findById_whenHotelFound_returnsAvailabilityDto() {
        LocalDate in = TestData.checkin();
        LocalDate out = TestData.checkout(2);
        when(hotelRepository.findById(TestData.HOTEL_ID)).thenReturn(Optional.of(TestData.hotel()));
        when(availabilityService.getMinAvailableRooms(TestData.SINGLE_ROOM_ID, in, out)).thenReturn(2);
        when(availabilityService.getMinAvailableRooms(TestData.DOUBLE_ROOM_ID, in, out)).thenReturn(1);

        HotelAvailabilityDTO dto = hotelSearchService.findAvailableHotelById(TestData.HOTEL_ID, in, out);

        assertEquals(TestData.HOTEL_ID, dto.getId());
        assertEquals(2, dto.getMaxAvailableSingleRooms());
        assertEquals(1, dto.getMaxAvailableDoubleRooms());
    }
}
