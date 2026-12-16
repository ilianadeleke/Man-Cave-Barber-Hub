package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;

import java.time.LocalDate;
import java.util.UUID;

public record CustomerAdminResponseModel(
        UUID customerId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        LanguageEnum preferredLanguage,
        LocalDate registeredOn) {

    public static CustomerAdminResponseModel from(Customer customer, UserAccount account) {
        return new CustomerAdminResponseModel(
                customer.getCustomerId(),
                customer.getFirstName(),
                customer.getLastName(),
                account == null ? null : account.getEmail(),
                customer.getPhoneNumber(),
                customer.getPreferredLanguage(),
                customer.getRegisteredOn());
    }
}
