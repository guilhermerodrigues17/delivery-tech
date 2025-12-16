package com.deliverytech.delivery_api.mapper;

import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.dto.response.CustomerResponseDto;
import com.deliverytech.delivery_api.model.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerResponseDto toDto(Customer customer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "orders", ignore = true)
    Customer toEntity(CustomerRequestDto dto);
}
