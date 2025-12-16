package com.deliverytech.delivery_api.service.impl;

import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.dto.response.CustomerResponseDto;
import com.deliverytech.delivery_api.events.customer.CustomerCreateEvent;
import com.deliverytech.delivery_api.events.customer.CustomerUpdateEvent;
import com.deliverytech.delivery_api.exceptions.ConflictException;
import com.deliverytech.delivery_api.exceptions.ResourceNotFoundException;
import com.deliverytech.delivery_api.mapper.CustomerMapper;
import com.deliverytech.delivery_api.model.Customer;
import com.deliverytech.delivery_api.model.User;
import com.deliverytech.delivery_api.repository.CustomerRepository;
import com.deliverytech.delivery_api.security.SecurityService;
import com.deliverytech.delivery_api.service.CustomerService;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service("customerServiceImpl")
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper mapper;
    private final SecurityService securityService;
    private final ApplicationEventPublisher eventPublisher;

    @Timed("delivery_api.customers.creation.timer")
    @CacheEvict(value = "customers", allEntries = true)
    public CustomerResponseDto create(CustomerRequestDto dto) {
        if (existsByEmail(dto.getEmail())) {
            throw new ConflictException("E-mail já está em uso");
        }

        Customer customerEntity = mapper.toEntity(dto);
        customerEntity.setActive(true);

        String rawPhone = dto.getPhoneNumber();
        if (rawPhone != null) {
            var trimmedPhone = rawPhone.replaceAll("\\D", "");
            customerEntity.setPhoneNumber(trimmedPhone);
        }

        var savedCustomer = customerRepository.save(customerEntity);

        var currentUserOpt = securityService.getCurrentUser();
        String currentUser = "ANONYMOUS";
        if (currentUserOpt.isPresent()) {
            currentUser = currentUserOpt.get().getEmail();
        }
        eventPublisher.publishEvent(new CustomerCreateEvent(this, savedCustomer, currentUser));

        return mapper.toDto(savedCustomer);
    }

    public Customer findById(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "customers", key = "#id")
    public CustomerResponseDto findByIdResponse(String id) {
        Customer customer = findById(UUID.fromString(id));
        return mapper.toDto(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponseDto findByEmail(String email) {
        var customer = customerRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
        return mapper.toDto(customer);
    }

    public Boolean existsByEmail(String email) {
        return customerRepository.existsByEmail(email);
    }

    @Cacheable(value = "customers", key = "'allActive'")
    public Page<CustomerResponseDto> findAllActive(Pageable pageable) {
        Page<Customer> customerPage = customerRepository.findByActiveTrue(pageable);
        return customerPage.map(mapper::toDto);
    }

    @Caching(evict = {
            @CacheEvict(value = "customers", key = "#id"),
            @CacheEvict(value = "customers", key = "'allActive'")
    })
    public CustomerResponseDto updateCustomer(String id, CustomerRequestDto dto) {
        Customer existingCustomer = findById(UUID.fromString(id));

        if (!existingCustomer.getEmail().equals(dto.getEmail())) {

            if (existsByEmail(dto.getEmail())) {
                throw new ConflictException("E-mail já está em uso");
            }

            existingCustomer.setEmail(dto.getEmail());
        }

        existingCustomer.setName(dto.getName());
        existingCustomer.setAddress(dto.getAddress());

        String rawPhone = dto.getPhoneNumber();
        if (rawPhone != null) {
            var trimmedPhone = rawPhone.replaceAll("\\D", "");
            existingCustomer.setPhoneNumber(trimmedPhone);
        }

        var updatedCustomer = customerRepository.save(existingCustomer);

        var currentUserOpt = securityService.getCurrentUser();
        String currentUser = "ANONYMOUS";
        if (currentUserOpt.isPresent()) {
            currentUser = currentUserOpt.get().getEmail();
        }
        eventPublisher.publishEvent(new CustomerUpdateEvent(this, updatedCustomer, currentUser));

        return mapper.toDto(updatedCustomer);
    }

    @Caching(evict = {
            @CacheEvict(value = "customers", key = "#id"),
            @CacheEvict(value = "customers", key = "'allActive'")
    })
    public void softDeleteCustomer(String id) {
        Customer existingCustomer = findById(UUID.fromString(id));
        existingCustomer.setActive(false);

        customerRepository.save(existingCustomer);

        var currentUserOpt = securityService.getCurrentUser();
        String currentUser = "ANONYMOUS";
        if (currentUserOpt.isPresent()) {
            currentUser = currentUserOpt.get().getEmail();
        }
        eventPublisher.publishEvent(new CustomerCreateEvent(this, existingCustomer, currentUser));
    }

    public boolean isOwnerByEmail(String customerId) {
        Optional<String> currentUserEmail = securityService.getCurrentUser().map(User::getEmail);
        if (currentUserEmail.isEmpty()) {
            return false;
        }

        Customer customer = findById(UUID.fromString(customerId));
        return customer.getEmail().equalsIgnoreCase(currentUserEmail.get());
    }
}
