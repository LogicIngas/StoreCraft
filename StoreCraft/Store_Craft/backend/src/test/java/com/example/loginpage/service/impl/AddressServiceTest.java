package com.example.loginpage.service.impl;

import com.example.loginpage.model.Address;
import com.example.loginpage.repository.IAddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private IAddressRepository addressRepository;

    private AddressService addressService;

    @BeforeEach
    void setUp() {
        addressService = new AddressService(addressRepository);
    }

    @Test
    void createAddressUsesShippingAsDefaultTypeAndSavesAddress() {
        when(addressRepository.save(any(Address.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Address result = addressService.createAddress(
                "user-1", null, "Recipient", "123456789",
                "1 Main Street", "City", "State", "12345", "Country", null);

        assertEquals("user-1", result.getUserId());
        assertEquals("SHIPPING", result.getType());
        assertEquals("Recipient", result.getRecipientName());
        assertEquals("123456789", result.getPhoneNumber());
        assertEquals("1 Main Street", result.getStreetAddress());
        assertEquals("City", result.getCity());
        assertEquals("State", result.getStateProvince());
        assertEquals("12345", result.getPostalCode());
        assertEquals("Country", result.getCountry());
        assertFalse(result.getIsDefault());
        verify(addressRepository, never()).findByUserId(anyString());
        verify(addressRepository).save(result);
    }

    @Test
    void createAddressClearsExistingDefaultWhenNewAddressIsDefault() {
        Address oldDefault = address("old", "user-1", true);
        Address nonDefault = address("other", "user-1", false);
        when(addressRepository.findByUserId("user-1"))
                .thenReturn(List.of(oldDefault, nonDefault));
        when(addressRepository.save(any(Address.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Address result = addressService.createAddress(
                "user-1", "BILLING", "Recipient", "123456789",
                "1 Main Street", "City", "State", "12345", "Country", true);

        assertFalse(oldDefault.getIsDefault());
        assertTrue(result.getIsDefault());
        assertEquals("BILLING", result.getType());
        verify(addressRepository).save(oldDefault);
        verify(addressRepository).save(result);
        verify(addressRepository, times(2)).save(any(Address.class));
    }

    @Test
    void getAddressByIdReturnsAddressWhenFound() {
        Address address = address("address-1", "user-1", false);
        when(addressRepository.findById("address-1")).thenReturn(Optional.of(address));

        assertSame(address, addressService.getAddressById("address-1"));
    }

    @Test
    void getAddressByIdReturnsNullWhenMissing() {
        when(addressRepository.findById("missing")).thenReturn(Optional.empty());

        assertNull(addressService.getAddressById("missing"));
    }

    @Test
    void getAddressesByUserIdReturnsRepositoryResults() {
        List<Address> addresses = List.of(
                address("address-1", "user-1", false),
                address("address-2", "user-1", true));
        when(addressRepository.findByUserId("user-1")).thenReturn(addresses);

        assertSame(addresses, addressService.getAddressesByUserId("user-1"));
    }

    @Test
    void getDefaultAddressByUserIdReturnsDefaultWhenFound() {
        Address address = address("address-1", "user-1", true);
        when(addressRepository.findDefaultAddressByUserId("user-1"))
                .thenReturn(Optional.of(address));

        assertSame(address, addressService.getDefaultAddressByUserId("user-1"));
    }

    @Test
    void getDefaultAddressByUserIdReturnsNullWhenMissing() {
        when(addressRepository.findDefaultAddressByUserId("user-1"))
                .thenReturn(Optional.empty());

        assertNull(addressService.getDefaultAddressByUserId("user-1"));
    }

    @Test
    void getAddressesByTypeReturnsRepositoryResults() {
        List<Address> addresses = List.of(address("address-1", "user-1", false));
        when(addressRepository.findByUserIdAndType("user-1", "BILLING"))
                .thenReturn(addresses);

        assertSame(addresses, addressService.getAddressesByType("user-1", "BILLING"));
    }

    @Test
    void updateAddressUpdatesFieldsAndClearsOtherDefaultAddresses() {
        Address address = address("address-1", "user-1", false);
        Address oldDefault = address("address-2", "user-1", true);
        when(addressRepository.findById("address-1")).thenReturn(Optional.of(address));
        when(addressRepository.findByUserId("user-1"))
                .thenReturn(List.of(address, oldDefault));
        when(addressRepository.save(any(Address.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime beforeUpdate = LocalDateTime.now();

        Address result = addressService.updateAddress(
                "address-1", "BILLING", "Updated Recipient", "987654321",
                "2 New Street", "New City", "New State", "54321", "New Country", true);

        LocalDateTime afterUpdate = LocalDateTime.now();
        assertSame(address, result);
        assertEquals("BILLING", result.getType());
        assertEquals("Updated Recipient", result.getRecipientName());
        assertEquals("987654321", result.getPhoneNumber());
        assertEquals("2 New Street", result.getStreetAddress());
        assertEquals("New City", result.getCity());
        assertEquals("New State", result.getStateProvince());
        assertEquals("54321", result.getPostalCode());
        assertEquals("New Country", result.getCountry());
        assertTrue(result.getIsDefault());
        assertFalse(oldDefault.getIsDefault());
        assertNotNull(result.getUpdatedAt());
        assertFalse(result.getUpdatedAt().isBefore(beforeUpdate));
        assertFalse(result.getUpdatedAt().isAfter(afterUpdate));
        verify(addressRepository).save(oldDefault);
        verify(addressRepository).save(address);
    }

    @Test
    void updateAddressThrowsWhenAddressDoesNotExist() {
        when(addressRepository.findById("missing")).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                addressService.updateAddress(
                        "missing", "SHIPPING", "Recipient", "123456789",
                        "1 Main Street", "City", "State", "12345", "Country", false));

        assertEquals("Address not found: missing", exception.getMessage());
        verify(addressRepository, never()).save(any(Address.class));
    }

    @Test
    void deleteAddressPromotesAnotherAddressWhenDeletingDefault() {
        Address defaultAddress = address("address-1", "user-1", true);
        Address replacement = address("address-2", "user-1", false);
        when(addressRepository.findById("address-1"))
                .thenReturn(Optional.of(defaultAddress));
        when(addressRepository.findByUserId("user-1"))
                .thenReturn(List.of(defaultAddress, replacement));

        addressService.deleteAddress("address-1");

        assertTrue(replacement.getIsDefault());
        verify(addressRepository).save(replacement);
        verify(addressRepository).delete(defaultAddress);
    }

    @Test
    void deleteAddressDoesNotPromoteAnotherAddressWhenDeletedAddressIsNotDefault() {
        Address address = address("address-1", "user-1", false);
        when(addressRepository.findById("address-1")).thenReturn(Optional.of(address));

        addressService.deleteAddress("address-1");

        verify(addressRepository, never()).findByUserId(anyString());
        verify(addressRepository).delete(address);
        verify(addressRepository, never()).save(any(Address.class));
    }

    @Test
    void deleteAddressDoesNothingWhenAddressDoesNotExist() {
        when(addressRepository.findById("missing")).thenReturn(Optional.empty());

        addressService.deleteAddress("missing");

        verify(addressRepository, never()).delete(any(Address.class));
        verify(addressRepository, never()).save(any(Address.class));
    }

    @Test
    void setAsDefaultClearsOtherDefaultsAndUpdatesSelectedAddress() {
        Address address = address("address-1", "user-1", false);
        Address oldDefault = address("address-2", "user-1", true);
        when(addressRepository.findById("address-1")).thenReturn(Optional.of(address));
        when(addressRepository.findByUserId("user-1"))
                .thenReturn(List.of(address, oldDefault));
        when(addressRepository.save(any(Address.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime beforeUpdate = LocalDateTime.now();

        Address result = addressService.setAsDefault("address-1");

        LocalDateTime afterUpdate = LocalDateTime.now();
        assertSame(address, result);
        assertFalse(oldDefault.getIsDefault());
        assertTrue(result.getIsDefault());
        assertNotNull(result.getUpdatedAt());
        assertFalse(result.getUpdatedAt().isBefore(beforeUpdate));
        assertFalse(result.getUpdatedAt().isAfter(afterUpdate));
        verify(addressRepository).save(oldDefault);
        verify(addressRepository).save(address);
    }

    @Test
    void setAsDefaultThrowsWhenAddressDoesNotExist() {
        when(addressRepository.findById("missing")).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> addressService.setAsDefault("missing"));

        assertEquals("Address not found: missing", exception.getMessage());
        verify(addressRepository, never()).findByUserId(anyString());
        verify(addressRepository, never()).save(any(Address.class));
    }

    @Test
    void userHasAddressesReturnsRepositoryResult() {
        when(addressRepository.existsByUserId("user-1")).thenReturn(true);

        assertTrue(addressService.userHasAddresses("user-1"));

        when(addressRepository.existsByUserId("user-2")).thenReturn(false);
        assertFalse(addressService.userHasAddresses("user-2"));
    }

    @Test
    void getAddressCountReturnsRepositoryResult() {
        when(addressRepository.countByUserId("user-1")).thenReturn(3L);

        assertEquals(3L, addressService.getAddressCount("user-1"));
    }

    private Address address(String addressId, String userId, boolean isDefault) {
        Address address = new Address.Builder()
                .setUserId(userId)
                .setType("SHIPPING")
                .setRecipientName("Recipient")
                .setPhoneNumber("123456789")
                .setStreetAddress("1 Main Street")
                .setCity("City")
                .setStateProvince("State")
                .setPostalCode("12345")
                .setCountry("Country")
                .setIsDefault(isDefault)
                .build();
        address.setAddressId(addressId);
        return address;
    }
}
