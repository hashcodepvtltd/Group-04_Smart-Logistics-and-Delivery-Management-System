package com.logiflow.customer.service;

import com.logiflow.customer.dto.*;
import com.logiflow.customer.entity.Address;
import com.logiflow.customer.entity.Customer;
import com.logiflow.customer.exception.CustomerAlreadyExistsException;
import com.logiflow.customer.exception.CustomerNotFoundException;
import com.logiflow.customer.repository.AddressRepository;
import com.logiflow.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        log.info("Creating new customer with email: {}", request.getEmail());

        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new CustomerAlreadyExistsException(request.getEmail());
        }

        Customer customer = Customer.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .phone(request.getPhone())
                .companyName(request.getCompanyName())
                .active(true)
                .build();

        if (request.getInitialAddress() != null) {
            AddressRequest addrReq = request.getInitialAddress();
            Address address = Address.builder()
                    .label(addrReq.getLabel() != null ? addrReq.getLabel() : "PRIMARY")
                    .street(addrReq.getStreet())
                    .city(addrReq.getCity())
                    .state(addrReq.getState())
                    .postalCode(addrReq.getPostalCode())
                    .country(addrReq.getCountry())
                    .isDefault(addrReq.getIsDefault() != null ? addrReq.getIsDefault() : true)
                    .build();
            customer.addAddress(address);
        }

        Customer saved = customerRepository.save(customer);
        log.info("Customer created with ID: {}", saved.getId());
        return mapToCustomerResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        log.debug("Fetching all customers");
        return customerRepository.findAll().stream()
                .map(this::mapToCustomerResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        log.debug("Fetching customer by ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        return mapToCustomerResponse(customer);
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, UpdateCustomerRequest request) {
        log.info("Updating customer ID: {}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim().toLowerCase();
            if (!newEmail.equalsIgnoreCase(customer.getEmail()) && customerRepository.existsByEmail(newEmail)) {
                throw new CustomerAlreadyExistsException(newEmail);
            }
            customer.setEmail(newEmail);
        }

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            customer.setFirstName(request.getFirstName().trim());
        }
        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            customer.setLastName(request.getLastName().trim());
        }
        if (request.getPhone() != null) {
            customer.setPhone(request.getPhone());
        }
        if (request.getCompanyName() != null) {
            customer.setCompanyName(request.getCompanyName());
        }
        if (request.getActive() != null) {
            customer.setActive(request.getActive());
        }

        Customer updated = customerRepository.save(customer);
        return mapToCustomerResponse(updated);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        log.info("Soft-deleting customer ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        customer.setActive(false);
        customerRepository.save(customer);
    }

    @Transactional
    public AddressResponse addAddress(Long customerId, AddressRequest request) {
        log.info("Adding new address for customer ID: {}", customerId);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        boolean isDefault = Boolean.TRUE.equals(request.getIsDefault());

        if (isDefault && customer.getAddresses() != null) {
            customer.getAddresses().forEach(a -> a.setDefault(false));
        }

        Address address = Address.builder()
                .label(request.getLabel())
                .street(request.getStreet())
                .city(request.getCity())
                .state(request.getState())
                .postalCode(request.getPostalCode())
                .country(request.getCountry())
                .isDefault(isDefault)
                .build();

        customer.addAddress(address);
        Address savedAddress = addressRepository.save(address);

        return mapToAddressResponse(savedAddress);
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getCustomerAddresses(Long customerId) {
        log.debug("Fetching addresses for customer ID: {}", customerId);

        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }

        return addressRepository.findByCustomerId(customerId).stream()
                .map(this::mapToAddressResponse)
                .collect(Collectors.toList());
    }

    private CustomerResponse mapToCustomerResponse(Customer customer) {
        List<AddressResponse> addressResponses = customer.getAddresses() != null
                ? customer.getAddresses().stream().map(this::mapToAddressResponse).collect(Collectors.toList())
                : Collections.emptyList();

        return CustomerResponse.builder()
                .id(customer.getId())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .companyName(customer.getCompanyName())
                .active(customer.isActive())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .addresses(addressResponses)
                .build();
    }

    private AddressResponse mapToAddressResponse(Address address) {
        return AddressResponse.builder()
                .id(address.getId())
                .label(address.getLabel())
                .street(address.getStreet())
                .city(address.getCity())
                .state(address.getState())
                .postalCode(address.getPostalCode())
                .country(address.getCountry())
                .isDefault(address.isDefault())
                .build();
    }
}
