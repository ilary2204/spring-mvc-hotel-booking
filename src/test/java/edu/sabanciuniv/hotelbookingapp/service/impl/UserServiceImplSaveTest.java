package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.exception.UsernameAlreadyExistsException;
import edu.sabanciuniv.hotelbookingapp.model.Customer;
import edu.sabanciuniv.hotelbookingapp.model.HotelManager;
import edu.sabanciuniv.hotelbookingapp.model.User;
import edu.sabanciuniv.hotelbookingapp.model.dto.UserRegistrationDTO;
import edu.sabanciuniv.hotelbookingapp.model.enums.RoleType;
import edu.sabanciuniv.hotelbookingapp.repository.CustomerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.HotelManagerRepository;
import edu.sabanciuniv.hotelbookingapp.repository.RoleRepository;
import edu.sabanciuniv.hotelbookingapp.repository.UserRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link UserServiceImpl#saveUser}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplSaveTest {

    private static final String USERNAME = "customer@test.com";
    private static final String PLAIN_PASSWORD = "Secret123";
    private static final String ENCODED_PASSWORD = "{bcrypt}encoded";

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

    private final ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

    private static UserRegistrationDTO registration(String username, String name, String lastName, RoleType role) {
        return UserRegistrationDTO.builder()
                .username(username)
                .password(PLAIN_PASSWORD)
                .name(name)
                .lastName(lastName)
                .roleType(role)
                .build();
    }

    @Test
    @DisplayName("saveUser: username già registrato lancia UsernameAlreadyExistsException e non salva nulla")
    void saveUser_whenUsernameTaken_throwsAndSavesNothing() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(TestData.user());
        UserRegistrationDTO dto = registration(USERNAME, "Mario", "Rossi", RoleType.CUSTOMER);

        assertThrows(UsernameAlreadyExistsException.class, () -> userService.saveUser(dto));
        verify(userRepository, never()).save(any());
        verifyNoInteractions(customerRepository, hotelManagerRepository);
    }

    @Test
    @DisplayName("saveUser: username già registrato ma scritto con spazi iniziali/finali "
            + "lancia UsernameAlreadyExistsException e non salva nulla")
    void saveUser_whenTakenUsernameHasSurroundingSpaces_throwsAndSavesNothing() {
        String paddedUsername = "  " + USERNAME + "  ";
        when(userRepository.findByUsername(USERNAME)).thenReturn(TestData.user());
        UserRegistrationDTO dto = registration(paddedUsername, "Mario", "Rossi", RoleType.CUSTOMER);

        assertThrows(UsernameAlreadyExistsException.class, () -> userService.saveUser(dto));
        verify(userRepository, never()).save(any());
        verifyNoInteractions(customerRepository, hotelManagerRepository);
    }

    @Test
    @DisplayName("saveUser: la password viene salvata cifrata, mai in chiaro")
    void saveUser_storesEncodedPassword() {
        when(passwordEncoder.encode(PLAIN_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        UserRegistrationDTO dto = registration(USERNAME, "Mario", "Rossi", RoleType.CUSTOMER);

        userService.saveUser(dto);

        verify(userRepository).save(userCaptor.capture());
        assertEquals(ENCODED_PASSWORD, userCaptor.getValue().getPassword());
        assertNotEquals(PLAIN_PASSWORD, userCaptor.getValue().getPassword());
    }

    @Test
    @DisplayName("saveUser: nome e cognome salvati senza spazi e con l'iniziale maiuscola")
    void saveUser_trimsAndCapitalizesNames() {
        UserRegistrationDTO dto = registration(USERNAME, "  mario ", " rossi  ", RoleType.CUSTOMER);

        userService.saveUser(dto);

        verify(userRepository).save(userCaptor.capture());
        assertEquals("Mario", userCaptor.getValue().getName());
        assertEquals("Rossi", userCaptor.getValue().getLastName());
    }

    @Test
    @DisplayName("saveUser: restituisce l'utente salvato dal repository")
    void saveUser_returnsSavedUser() {
        User saved = TestData.user();
        when(userRepository.save(any(User.class))).thenReturn(saved);
        UserRegistrationDTO dto = registration(USERNAME, "Mario", "Rossi", RoleType.CUSTOMER);

        User result = userService.saveUser(dto);

        assertSame(saved, result);
    }

    @Test
    @DisplayName("saveUser: ruolo CUSTOMER salva un Customer collegato all'utente e nessun HotelManager")
    void saveUser_whenCustomer_savesLinkedCustomer() {
        UserRegistrationDTO dto = registration(USERNAME, "Mario", "Rossi", RoleType.CUSTOMER);
        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);

        userService.saveUser(dto);

        verify(userRepository).save(userCaptor.capture());
        verify(customerRepository).save(customerCaptor.capture());
        assertSame(userCaptor.getValue(), customerCaptor.getValue().getUser());
        verifyNoInteractions(hotelManagerRepository);
    }

    @Test
    @DisplayName("saveUser: ruolo HOTEL_MANAGER salva un HotelManager collegato all'utente e nessun Customer")
    void saveUser_whenHotelManager_savesLinkedHotelManager() {
        UserRegistrationDTO dto = registration("manager@test.com", "Luigi", "Verdi", RoleType.HOTEL_MANAGER);
        ArgumentCaptor<HotelManager> managerCaptor = ArgumentCaptor.forClass(HotelManager.class);

        userService.saveUser(dto);

        verify(userRepository).save(userCaptor.capture());
        verify(hotelManagerRepository).save(managerCaptor.capture());
        assertSame(userCaptor.getValue(), managerCaptor.getValue().getUser());
        verifyNoInteractions(customerRepository);
    }
}
