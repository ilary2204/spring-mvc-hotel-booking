package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.dto.HotelAvailabilityDTO;
import edu.sabanciuniv.hotelbookingapp.repository.HotelRepository;
import edu.sabanciuniv.hotelbookingapp.service.AddressService;
import edu.sabanciuniv.hotelbookingapp.service.AvailabilityService;
import edu.sabanciuniv.hotelbookingapp.service.RoomService;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Test unitari della validazione delle date in {@link HotelSearchServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class HotelSearchServiceImplDateValidationTest {

    private static final String CITY = "Berlin";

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

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: check-in nel passato lancia IllegalArgumentException senza interrogare il repository")
    void findByCity_whenCheckinInPast_throwsIllegalArgument() {
        LocalDate in = LocalDate.now().minusDays(1);
        LocalDate out = in.plusDays(2);

        assertThrows(IllegalArgumentException.class,
                () -> hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out));
        verifyNoInteractions(hotelRepository);
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: check-in oggi è consentito (caso limite)")
    void findByCity_whenCheckinToday_isAllowed() {
        LocalDate in = LocalDate.now();
        LocalDate out = in.plusDays(1);

        List<HotelAvailabilityDTO> result = hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out);

        assertTrue(result.isEmpty());
        verify(hotelRepository).findHotelsWithAvailableRooms(CITY, in, out, 1L);
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: check-out uguale al check-in lancia IllegalArgumentException (caso limite)")
    void findByCity_whenCheckoutEqualsCheckin_throwsIllegalArgument() {
        LocalDate in = TestData.checkin();

        assertThrows(IllegalArgumentException.class,
                () -> hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, in));
        verifyNoInteractions(hotelRepository);
    }

    @Test
    @DisplayName("findAvailableHotelsByCityAndDate: check-out prima del check-in lancia IllegalArgumentException")
    void findByCity_whenCheckoutBeforeCheckin_throwsIllegalArgument() {
        LocalDate in = TestData.checkin();
        LocalDate out = in.minusDays(1);

        assertThrows(IllegalArgumentException.class,
                () -> hotelSearchService.findAvailableHotelsByCityAndDate(CITY, in, out));
        verifyNoInteractions(hotelRepository);
    }

    @Test
    @DisplayName("findAvailableHotelById: date non valide vengono rifiutate prima di cercare l'hotel")
    void findById_whenDatesInvalid_throwsBeforeLookingUpHotel() {
        LocalDate in = TestData.checkin();

        assertThrows(IllegalArgumentException.class,
                () -> hotelSearchService.findAvailableHotelById(TestData.HOTEL_ID, in, in));
        verifyNoInteractions(hotelRepository);
    }
}
