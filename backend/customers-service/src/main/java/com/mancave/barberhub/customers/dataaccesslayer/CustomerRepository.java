package com.mancave.barberhub.customers.dataaccesslayer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Pass phone numbers through {@link Customer#normalizePhoneNumber(String)} before calling these methods.
 */
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    boolean existsByPhoneNumber(String phoneNumber);

    /** Used later by Register Walk-in Customer (UC-05) to find a customer by phone. */
    Optional<Customer> findByPhoneNumber(String phoneNumber);
}
