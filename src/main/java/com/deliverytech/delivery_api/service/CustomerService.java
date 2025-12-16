package com.deliverytech.delivery_api.service;

import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.dto.response.CustomerResponseDto;
import com.deliverytech.delivery_api.model.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CustomerService {
    CustomerResponseDto create(CustomerRequestDto dto);
    Customer findById(UUID id);
    CustomerResponseDto findByIdResponse(String id);
    CustomerResponseDto findByEmail(String email);
    Boolean existsByEmail(String email);
    Page<CustomerResponseDto> findAllActive(Pageable pageable);
    CustomerResponseDto updateCustomer(String id, CustomerRequestDto dto);
    void softDeleteCustomer(String id);
}
