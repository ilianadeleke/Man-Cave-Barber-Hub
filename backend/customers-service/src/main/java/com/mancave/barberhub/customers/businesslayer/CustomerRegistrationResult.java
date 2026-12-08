package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;

/**
 * Result of registering the logged-in customer.
 *
 * @param created true if the profile was just created (201), false if it already existed (200)
 */
public record CustomerRegistrationResult(CustomerResponseModel customer, boolean created) {
}
