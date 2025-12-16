package com.deliverytech.delivery_api.repository;

import com.deliverytech.delivery_api.model.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByEmail(String email);

    Boolean existsByEmail(String email);

    Page<Customer> findByActiveTrue(Pageable pageable);

    List<Customer> findByNameContainingIgnoreCase(String name);
}
