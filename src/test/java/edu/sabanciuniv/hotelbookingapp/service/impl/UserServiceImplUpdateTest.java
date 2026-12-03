package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.exception.UsernameAlreadyExistsException;
import edu.sabanciuniv.hotelbookingapp.model.Role;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.UserDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoleType;
import edu.sabanciuniv.hotelbookingapp.repository.CustomerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.HotelManagerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.RoleRepository;
import edu.sabanciuniv.hotelbookingapp.repository.UserRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link UserServiceImpl#updateUser}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplUpdateTest {

    private static final long OTHER_USER_ID = 101L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private HotelManagerRepository hotelManagerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static void logIn(String username) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(username, null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private static UserDTO update(long id, String username) {
        return UserDTO.builder()
                .id(id)
                .username(username)
                .name(" mario ")
                .lastName(" rossi ")
                .build();
    }

    @Test
    @DisplayName("updateUser: utente inesistente lancia IllegalArgumentException")
    void updateUser_whenUserNotFound_throwsIllegalArgument() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        UserDTO dto = update(999L, "nobody@test.com");

        assertThrows(IllegalArgumentException.class, () -> userService.updateUser(dto));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateUser: nuovo username già usato da un altro utente lancia UsernameAlreadyExistsException")
    void updateUser_whenUsernameUsedByAnotherUser_throwsUsernameAlreadyExists() {
        User user = TestData.user();
        User otherUser = TestData.user();
        otherUser.setId(OTHER_USER_ID);
        otherUser.setUsername("other@test.com");
        when(userRepository.findById(TestData.USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("other@test.com")).thenReturn(otherUser);
        UserDTO dto = update(TestData.USER_ID, "other@test.com");

        assertThrows(UsernameAlreadyExistsException.class, () -> userService.updateUser(dto));
        verify(userRepository, never()).save(any());
        assertEquals("customer@test.com", user.getUsername());
    }

    @Test
    @DisplayName("updateUser: lo stesso username dell'utente stesso non è un conflitto e l'aggiornamento avviene")
    void updateUser_whenUsernameBelongsToSameUser_updates() {
        User user = TestData.user();
        when(userRepository.findById(TestData.USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.findByUsername(user.getUsername())).thenReturn(user);
        UserDTO dto = update(TestData.USER_ID, user.getUsername());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        userService.updateUser(dto);

        verify(userRepository).save(captor.capture());
        assertSame(user, captor.getValue());
        assertEquals("customer@test.com", captor.getValue().getUsername());
        assertEquals("Mario", captor.getValue().getName());
        assertEquals("Rossi", captor.getValue().getLastName());
    }

    @Test
    @DisplayName("updateUser: username con spazi viene controllato e salvato nella versione ripulita (trim)")
    void updateUser_whenUsernameHasSurroundingSpaces_checksAndSavesTrimmed() {
        User user = TestData.user();
        when(userRepository.findById(TestData.USER_ID)).thenReturn(Optional.of(user));
        UserDTO dto = update(TestData.USER_ID, " altro@test.com ");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        userService.updateUser(dto);

        verify(userRepository).findByUsername("altro@test.com");
        verify(userRepository).save(captor.capture());
        assertEquals("altro@test.com", captor.getValue().getUsername());
    }

    @Test
    @DisplayName("updateUser: nome e cognome diversi da quelli attuali vengono sostituiti (trim + maiuscola)")
    void updateUser_whenNamesChange_replacesNameAndLastName() {
        User user = TestData.user();
        when(userRepository.findById(TestData.USER_ID)).thenReturn(Optional.of(user));
        UserDTO dto = update(TestData.USER_ID, user.getUsername());
        dto.setName("  luigi ");
        dto.setLastName(" verdi  ");

        userService.updateUser(dto);

        assertEquals("Luigi", user.getName());
        assertEquals("Verdi", user.getLastName());
    }

    // ---------- updateLoggedInUser (legge e aggiorna SecurityContextHolder) ----------

    @Test
    @DisplayName("updateLoggedInUser: username con spazi già usato da un altro utente lancia UsernameAlreadyExistsException")
    void updateLoggedInUser_whenTrimmedUsernameUsedByAnotherUser_throwsUsernameAlreadyExists() {
        User loggedIn = TestData.user();
        User otherUser = TestData.user();
        otherUser.setId(OTHER_USER_ID);
        otherUser.setUsername("altro@test.com");
        logIn(loggedIn.getUsername());
        when(userRepository.findByUsername(loggedIn.getUsername())).thenReturn(loggedIn);
        when(userRepository.findByUsername("altro@test.com")).thenReturn(otherUser);
        UserDTO dto = update(TestData.USER_ID, " altro@test.com ");

        assertThrows(UsernameAlreadyExistsException.class, () -> userService.updateLoggedInUser(dto));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateLoggedInUser: username libero con spazi viene salvato ripulito e l'autenticazione lo riporta")
    void updateLoggedInUser_whenUsernameFreeWithSpaces_savesTrimmedAndRefreshesAuthentication() {
        User loggedIn = TestData.user();
        loggedIn.setRole(Role.builder().roleType(RoleType.CUSTOMER).build());
        logIn(loggedIn.getUsername());
        when(userRepository.findByUsername(loggedIn.getUsername())).thenReturn(loggedIn);
        // prima chiamata: controllo duplicati (libero); seconda: ricerca in updateAuthentication
        when(userRepository.findByUsername("nuovo@test.com")).thenReturn(null, loggedIn);
        UserDTO dto = update(TestData.USER_ID, " nuovo@test.com ");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        userService.updateLoggedInUser(dto);

        verify(userRepository).save(captor.capture());
        assertEquals("nuovo@test.com", captor.getValue().getUsername());
        assertEquals("nuovo@test.com", SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
