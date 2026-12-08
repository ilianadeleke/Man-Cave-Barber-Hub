package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;

import java.time.LocalDate;
import java.util.UUID;

/**
 * The logged-in customer's profile.
 *
 * @param emailVerified taken from the current token: the frontend uses it to show the
 *                      "verify your email" banner and to block booking until it is true
 */
public record CustomerResponseModel(
        UUID customerId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        LanguageEnum preferredLanguage,
        LocalDate registeredOn,
        boolean emailVerified) {

    public static CustomerResponseModel from(Customer customer, UserAccount account, boolean emailVerified) {
        return new CustomerResponseModel(
                customer.getCustomerId(),
                customer.getFirstName(),
                customer.getLastName(),
                account.getEmail(),
                customer.getPhoneNumber(),
                customer.getPreferredLanguage(),
                customer.getRegisteredOn(),
                emailVerified);
    }
}
