package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.presentationlayer.CustomerRequestModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerSignupRequestModel;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;

public interface CustomerService {

    CustomerResponseModel signUp(CustomerSignupRequestModel request);
    CustomerResponseModel getCurrentCustomer(AuthenticatedUser user);
    CustomerRegistrationResult registerCurrentCustomer(AuthenticatedUser user, CustomerRequestModel request);

    void resendVerificationEmail(AuthenticatedUser user);
}
