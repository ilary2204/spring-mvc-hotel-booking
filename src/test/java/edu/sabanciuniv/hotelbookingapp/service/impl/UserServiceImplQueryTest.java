package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Role;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.UserDTO;
import edu.sabanciuniv.hotelbookingapp.model.dto.UserRegistrationDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoleType;
import edu.sabanciuniv.hotelbookingapp.repository.CustomerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.HotelManagerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.RoleRepository;
import edu.sabanciuniv.hotelbookingapp.repository.UserRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari delle ricerche, della cancellazione e della registrazione ADMIN in {@link UserServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplQueryTest {

    private static final String USERNAME = "customer@test.com";
    private static final long MISSING_ID = 999L;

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

    /** Utente di TestData con ruolo CUSTOMER. */
    private static User userWithRole(long id, String username) {
        User user = TestData.user();
        user.setId(id);
        user.setUsername(username);
        user.setRole(Role.builder().id(2L).roleType(RoleType.CUSTOMER).build());
        return user;
    }

    @Test
    @DisplayName("findUserByUsername: restituisce l'utente trovato dal repository")
    void findUserByUsername_returnsRepositoryUser() {
        User user = TestData.user();
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);

        User result = userService.findUserByUsername(USERNAME);

        assertSame(user, result);
    }

    @Test
    @DisplayName("findUserDTOByUsername: utente esistente viene mappato in DTO con id, username, nome, cognome e ruolo")
    void findUserDTOByUsername_whenFound_mapsAllFields() {
        User user = userWithRole(TestData.USER_ID, USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);

        UserDTO dto = userService.findUserDTOByUsername(USERNAME);

        assertEquals(TestData.USER_ID, dto.getId());
        assertEquals(USERNAME, dto.getUsername());
        assertEquals("Mario", dto.getName());
        assertEquals("Rossi", dto.getLastName());
        assertSame(user.getRole(), dto.getRole());
    }

    @Test
    @DisplayName("findUserDTOByUsername: username sconosciuto lancia UsernameNotFoundException")
    void findUserDTOByUsername_whenMissing_throwsUsernameNotFound() {
        when(userRepository.findByUsername("unknown@test.com")).thenReturn(null);

        assertThrows(UsernameNotFoundException.class, () -> userService.findUserDTOByUsername("unknown@test.com"));
    }

    @Test
    @DisplayName("findUserById: utente esistente viene restituito come DTO")
    void findUserById_whenFound_returnsDto() {
        when(userRepository.findById(TestData.USER_ID)).thenReturn(Optional.of(TestData.user()));

        UserDTO dto = userService.findUserById(TestData.USER_ID);

        assertEquals(TestData.USER_ID, dto.getId());
        assertEquals(USERNAME, dto.getUsername());
    }

    @Test
    @DisplayName("findUserById: id inesistente lancia EntityNotFoundException")
    void findUserById_whenMissing_throwsEntityNotFound() {
        when(userRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> userService.findUserById(MISSING_ID));
    }

    @Test
    @DisplayName("findAllUsers: ogni utente del repository diventa un DTO, nello stesso ordine")
    void findAllUsers_mapsEveryUserInOrder() {
        User first = userWithRole(1L, "a@test.com");
        User second = userWithRole(2L, "b@test.com");
        when(userRepository.findAll()).thenReturn(List.of(first, second));

        List<UserDTO> result = userService.findAllUsers();

        assertEquals(2, result.size());
        assertEquals("a@test.com", result.get(0).getUsername());
        assertEquals("b@test.com", result.get(1).getUsername());
    }

    @Test
    @DisplayName("findAllUsers: nessun utente restituisce una lista vuota")
    void findAllUsers_whenNoUsers_returnsEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<UserDTO> result = userService.findAllUsers();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("deleteUserById: delega la cancellazione al repository con lo stesso id")
    void deleteUserById_deletesById() {
        userService.deleteUserById(TestData.USER_ID);

        verify(userRepository).deleteById(TestData.USER_ID);
    }

    @Test
    @DisplayName("saveUser: ruolo ADMIN salva solo l'utente, senza Customer né HotelManager")
    void saveUser_whenAdmin_savesOnlyUser() {
        UserRegistrationDTO dto = UserRegistrationDTO.builder()
                .username("admin@test.com")
                .password("Secret123")
                .name("Anna")
                .lastName("Bianchi")
                .roleType(RoleType.ADMIN)
                .build();

        userService.saveUser(dto);

        verify(userRepository).save(any(User.class));
        verifyNoInteractions(customerRepository, hotelManagerRepository);
    }
}
