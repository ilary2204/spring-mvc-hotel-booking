package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.ResetPasswordDTO;
import edu.sabanciuniv.hotelbookingapp.repository.CustomerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.HotelManagerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.RoleRepository;
import edu.sabanciuniv.hotelbookingapp.repository.UserRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link UserServiceImpl#resetPassword}.
 * Il metodo legge l'utente loggato da SecurityContextHolder: ogni test parte con
 * un'autenticazione finta e il contesto viene ripulito dopo ogni test.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplResetPasswordTest {

    private static final String USERNAME = "customer@test.com";
    private static final String STORED_PASSWORD = "encoded-password";
    private static final String OLD_PASSWORD = "OldSecret1";
    private static final String NEW_PASSWORD = "NewSecret2";
    private static final String NEW_ENCODED_PASSWORD = "encoded-new-password";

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

    @BeforeEach
    void logIn() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(USERNAME, null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static ResetPasswordDTO reset(String oldPassword) {
        return ResetPasswordDTO.builder()
                .oldPassword(oldPassword)
                .newPassword(NEW_PASSWORD)
                .confirmNewPassword(NEW_PASSWORD)
                .build();
    }

    @Test
    @DisplayName("resetPassword: vecchia password errata lancia IllegalArgumentException e la password non cambia")
    void resetPassword_whenOldPasswordWrong_throwsAndKeepsPassword() {
        User user = TestData.user();
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);
        when(passwordEncoder.matches("wrong", STORED_PASSWORD)).thenReturn(false);
        ResetPasswordDTO dto = reset("wrong");

        assertThrows(IllegalArgumentException.class, () -> userService.resetPassword(dto));
        assertEquals(STORED_PASSWORD, user.getPassword());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("resetPassword: vecchia password corretta salva la nuova password cifrata")
    void resetPassword_whenOldPasswordCorrect_savesEncodedNewPassword() {
        User user = TestData.user();
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);
        when(passwordEncoder.matches(OLD_PASSWORD, STORED_PASSWORD)).thenReturn(true);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_ENCODED_PASSWORD);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        userService.resetPassword(reset(OLD_PASSWORD));

        verify(userRepository).save(captor.capture());
        assertEquals(NEW_ENCODED_PASSWORD, captor.getValue().getPassword());
    }

    @Test
    @DisplayName("resetPassword: restituisce l'utente salvato dal repository")
    void resetPassword_returnsSavedUser() {
        User user = TestData.user();
        User saved = TestData.user();
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);
        when(passwordEncoder.matches(OLD_PASSWORD, STORED_PASSWORD)).thenReturn(true);
        when(userRepository.save(user)).thenReturn(saved);

        User result = userService.resetPassword(reset(OLD_PASSWORD));

        assertSame(saved, result);
    }

    @Test
    @DisplayName("resetPassword: utente loggato non trovato lancia UsernameNotFoundException")
    void resetPassword_whenLoggedInUserNotFound_throwsUsernameNotFound() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(null);
        ResetPasswordDTO dto = reset(OLD_PASSWORD);

        assertThrows(UsernameNotFoundException.class, () -> userService.resetPassword(dto));
        verify(userRepository, never()).save(any());
    }
}
