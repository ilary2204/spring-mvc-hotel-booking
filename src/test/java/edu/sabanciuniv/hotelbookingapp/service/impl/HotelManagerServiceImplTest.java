package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.repository.HotelManagerRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link HotelManagerServiceImpl#findByUser}.
 */
@ExtendWith(MockitoExtension.class)
class HotelManagerServiceImplTest {

    @Mock
    private HotelManagerRepository hotelManagerRepository;

    @InjectMocks
    private HotelManagerServiceImpl hotelManagerService;

    @Test
    @DisplayName("findByUser: utente associato a un manager restituisce quel manager")
    void findByUser_whenManagerExists_returnsIt() {
        User user = TestData.user();
        HotelManager manager = HotelManager.builder().id(50L).user(user).build();
        when(hotelManagerRepository.findByUser(user)).thenReturn(Optional.of(manager));

        HotelManager result = hotelManagerService.findByUser(user);

        assertSame(manager, result);
    }

    @Test
    @DisplayName("findByUser: utente senza manager lancia EntityNotFoundException con lo username nel messaggio")
    void findByUser_whenManagerMissing_throwsWithUsername() {
        User user = TestData.user();
        when(hotelManagerRepository.findByUser(user)).thenReturn(Optional.empty());

        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> hotelManagerService.findByUser(user));
        assertTrue(ex.getMessage().contains(user.getUsername()));
    }
}
