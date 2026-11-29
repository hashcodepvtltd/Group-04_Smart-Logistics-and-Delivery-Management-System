package com.logiflow.customer.service;

import com.logiflow.customer.dto.*;
import com.logiflow.customer.entity.Address;
import com.logiflow.customer.entity.Customer;
import com.logiflow.customer.exception.CustomerAlreadyExistsException;
import com.logiflow.customer.exception.CustomerNotFoundException;
import com.logiflow.customer.repository.AddressRepository;
import com.logiflow.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private CustomerService customerService;

    private Customer sampleCustomer;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder()
                .id(1L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@logiflow.io")
                .phone("+1-555-0100")
                .companyName("Acme Logistics")
                .active(true)
                .addresses(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("createCustomer: Creates and returns new customer with initial address")
    void createCustomer_Success() {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@logiflow.io")
                .phone("+1-555-0100")
                .companyName("Acme Logistics")
                .initialAddress(AddressRequest.builder()
                        .label("OFFICE")
                        .street("100 Industrial Parkway")
                        .city("Seattle")
                        .state("WA")
                        .postalCode("98101")
                        .country("USA")
                        .isDefault(true)
                        .build())
                .build();

        when(customerRepository.existsByEmail("john.doe@logiflow.io")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer c = invocation.getArgument(0);
            c.setId(1L);
            return c;
        });

        CustomerResponse response = customerService.createCustomer(request);

        assertNotNull(response);
        assertEquals("John", response.getFirstName());
        assertEquals("john.doe@logiflow.io", response.getEmail());
        assertEquals(1, response.getAddresses().size());
        assertEquals("Seattle", response.getAddresses().get(0).getCity());
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    @DisplayName("createCustomer: Throws CustomerAlreadyExistsException when email is taken")
    void createCustomer_DuplicateEmail_ThrowsException() {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@logiflow.io")
                .build();

        when(customerRepository.existsByEmail("john.doe@logiflow.io")).thenReturn(true);

        assertThrows(CustomerAlreadyExistsException.class, () -> customerService.createCustomer(request));
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    @DisplayName("getCustomerById: Returns customer response when ID exists")
    void getCustomerById_Success() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));

        CustomerResponse response = customerService.getCustomerById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("john.doe@logiflow.io", response.getEmail());
    }

    @Test
    @DisplayName("getCustomerById: Throws CustomerNotFoundException when ID is not found")
    void getCustomerById_NotFound_ThrowsException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> customerService.getCustomerById(99L));
    }

    @Test
    @DisplayName("updateCustomer: Updates customer fields and saves changes")
    void updateCustomer_Success() {
        UpdateCustomerRequest request = UpdateCustomerRequest.builder()
                .firstName("Johnny")
                .phone("+1-555-9999")
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse updated = customerService.updateCustomer(1L, request);

        assertEquals("Johnny", updated.getFirstName());
        assertEquals("+1-555-9999", updated.getPhone());
        verify(customerRepository, times(1)).save(sampleCustomer);
    }

    @Test
    @DisplayName("deleteCustomer: Soft-deletes customer by setting active to false")
    void deleteCustomer_SoftDeletes() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));

        customerService.deleteCustomer(1L);

        assertFalse(sampleCustomer.isActive());
        verify(customerRepository, times(1)).save(sampleCustomer);
    }

    @Test
    @DisplayName("addAddress: Appends new address to customer and resets other defaults when required")
    void addAddress_Success() {
        AddressRequest request = AddressRequest.builder()
                .label("WAREHOUSE")
                .street("500 Logistics Blvd")
                .city("Tacoma")
                .state("WA")
                .postalCode("98401")
                .country("USA")
                .isDefault(true)
                .build();

        Address savedAddress = Address.builder()
                .id(10L)
                .label("WAREHOUSE")
                .street("500 Logistics Blvd")
                .city("Tacoma")
                .state("WA")
                .postalCode("98401")
                .country("USA")
                .isDefault(true)
                .customer(sampleCustomer)
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(addressRepository.save(any(Address.class))).thenReturn(savedAddress);

        AddressResponse response = customerService.addAddress(1L, request);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("Tacoma", response.getCity());
        assertTrue(response.isDefault());
    }

    @Test
    @DisplayName("getCustomerAddresses: Returns all addresses for customer")
    void getCustomerAddresses_Success() {
        Address addr = Address.builder()
                .id(10L)
                .street("100 Main St")
                .city("Seattle")
                .country("USA")
                .postalCode("98101")
                .isDefault(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findByCustomerId(1L)).thenReturn(List.of(addr));

        List<AddressResponse> addresses = customerService.getCustomerAddresses(1L);

        assertEquals(1, addresses.size());
        assertEquals("Seattle", addresses.get(0).getCity());
    }
}
