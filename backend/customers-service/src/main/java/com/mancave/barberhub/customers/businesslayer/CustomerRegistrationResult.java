package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;


public record CustomerRegistrationResult(CustomerResponseModel customer, boolean created) {
}
