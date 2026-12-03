package edu.sabanciuniv.hotelbookingapp.service.impl;

import edu.sabanciuniv.hotelbookingapp.model.Address;
import edu.sabanciuniv.hotelbookingapp.model.dto.AddressDTO;
import edu.sabanciuniv.hotelbookingapp.repository.AddressRepository;
import edu.sabanciuniv.hotelbookingapp.support.TestData;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di {@link AddressServiceImpl}: salvataggio, ricerca, aggiornamento, cancellazione e mappature.
 */
@ExtendWith(MockitoExtension.class)
class AddressServiceImplTest {

    private static final long ADDRESS_ID = 1L;
    private static final long MISSING_ID = 999L;

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private AddressServiceImpl addressService;

    private final ArgumentCaptor<Address> addressCaptor = ArgumentCaptor.forClass(Address.class);

    private static AddressDTO addressDto(Long id, String line, String city, String country) {
        return AddressDTO.builder()
                .id(id)
                .addressLine(line)
                .city(city)
                .country(country)
                .build();
    }

    @Test
    @DisplayName("mapAddressDtoToAddress: i campi vengono salvati senza spazi e con l'iniziale maiuscola")
    void mapAddressDtoToAddress_trimsAndCapitalizes() {
        AddressDTO dto = addressDto(null, "  via roma 1 ", " berlin", "germany  ");

        Address address = addressService.mapAddressDtoToAddress(dto);

        assertEquals("Via roma 1", address.getAddressLine());
        assertEquals("Berlin", address.getCity());
        assertEquals("Germany", address.getCountry());
    }

    @Test
    @DisplayName("mapAddressToAddressDto: copia id, via, città e paese")
    void mapAddressToAddressDto_copiesAllFields() {
        Address address = TestData.address("Berlin");

        AddressDTO dto = addressService.mapAddressToAddressDto(address);

        assertEquals(ADDRESS_ID, dto.getId());
        assertEquals("Via Roma 1", dto.getAddressLine());
        assertEquals("Berlin", dto.getCity());
        assertEquals("Italy", dto.getCountry());
    }

    @Test
    @DisplayName("saveAddress: salva l'indirizzo formattato e restituisce quello salvato dal repository")
    void saveAddress_savesFormattedAddress() {
        Address saved = TestData.address("Rome");
        when(addressRepository.save(any(Address.class))).thenReturn(saved);

        Address result = addressService.saveAddress(addressDto(null, "via roma 1", " rome ", "italy"));

        assertSame(saved, result);
        verify(addressRepository).save(addressCaptor.capture());
        assertEquals("Rome", addressCaptor.getValue().getCity());
        assertEquals("Italy", addressCaptor.getValue().getCountry());
    }

    @Test
    @DisplayName("findAddressById: indirizzo esistente viene restituito come DTO")
    void findAddressById_whenFound_returnsDto() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(TestData.address("Berlin")));

        AddressDTO dto = addressService.findAddressById(ADDRESS_ID);

        assertEquals(ADDRESS_ID, dto.getId());
        assertEquals("Berlin", dto.getCity());
    }

    @Test
    @DisplayName("findAddressById: indirizzo inesistente lancia EntityNotFoundException")
    void findAddressById_whenMissing_throwsEntityNotFound() {
        when(addressRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> addressService.findAddressById(MISSING_ID));
    }

    @Test
    @DisplayName("updateAddress: aggiorna l'indirizzo esistente con i dati formattati e lo salva")
    void updateAddress_whenFound_updatesFormattedFieldsAndSaves() {
        Address existing = TestData.address("Berlin");
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(existing));
        when(addressRepository.save(existing)).thenReturn(existing);
        AddressDTO dto = addressDto(ADDRESS_ID, " corso italia 5", "milan ", " france");

        Address result = addressService.updateAddress(dto);

        assertSame(existing, result);
        assertEquals("Corso italia 5", existing.getAddressLine());
        assertEquals("Milan", existing.getCity());
        assertEquals("France", existing.getCountry());
        verify(addressRepository).save(existing);
    }

    @Test
    @DisplayName("updateAddress: indirizzo inesistente lancia EntityNotFoundException e non salva nulla")
    void updateAddress_whenMissing_throwsAndSavesNothing() {
        when(addressRepository.findById(MISSING_ID)).thenReturn(Optional.empty());
        AddressDTO dto = addressDto(MISSING_ID, "Via", "City", "Country");

        assertThrows(EntityNotFoundException.class, () -> addressService.updateAddress(dto));
        verify(addressRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteAddress: indirizzo esistente viene cancellato")
    void deleteAddress_whenExists_deletesById() {
        when(addressRepository.existsById(ADDRESS_ID)).thenReturn(true);

        addressService.deleteAddress(ADDRESS_ID);

        verify(addressRepository).deleteById(ADDRESS_ID);
    }

    @Test
    @DisplayName("deleteAddress: indirizzo inesistente lancia EntityNotFoundException e non cancella nulla")
    void deleteAddress_whenMissing_throwsAndDeletesNothing() {
        when(addressRepository.existsById(MISSING_ID)).thenReturn(false);

        assertThrows(EntityNotFoundException.class, () -> addressService.deleteAddress(MISSING_ID));
        verify(addressRepository, never()).deleteById(anyLong());
    }
}
