package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Customer;
import edu.sabanciuniv.hotelbookingapp.repository.CustomerRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link CustomerServiceImpl}: le ricerche delegano al repository.
 */
@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Test
    @DisplayName("findByUserId: restituisce il cliente trovato dal repository per id utente")
    void findByUserId_returnsCustomerFromRepository() {
        Customer customer = TestData.customer();
        when(customerRepository.findByUserId(TestData.USER_ID)).thenReturn(Optional.of(customer));

        Optional<Customer> result = customerService.findByUserId(TestData.USER_ID);

        assertSame(customer, result.orElseThrow());
    }

    @Test
    @DisplayName("findByUsername: restituisce il cliente trovato dal repository per username")
    void findByUsername_returnsCustomerFromRepository() {
        Customer customer = TestData.customer();
        when(customerRepository.findByUsername("customer@test.com")).thenReturn(Optional.of(customer));

        Optional<Customer> result = customerService.findByUsername("customer@test.com");

        assertSame(customer, result.orElseThrow());
    }

    @Test
    @DisplayName("findByUsername: username sconosciuto restituisce un Optional vuoto")
    void findByUsername_whenUnknown_returnsEmpty() {
        when(customerRepository.findByUsername("unknown@test.com")).thenReturn(Optional.empty());

        Optional<Customer> result = customerService.findByUsername("unknown@test.com");

        assertTrue(result.isEmpty());
    }
}
