package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.presentationlayer.CustomerAdminResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerRequestModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerSignupRequestModel;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;

import java.util.List;
import java.util.UUID;

public interface CustomerService {

    CustomerResponseModel signUp(CustomerSignupRequestModel request);
    CustomerResponseModel getCurrentCustomer(AuthenticatedUser user);
    CustomerRegistrationResult registerCurrentCustomer(AuthenticatedUser user, CustomerRequestModel request);

    void resendVerificationEmail(AuthenticatedUser user);


    List<CustomerAdminResponseModel> getAllCustomers(AuthenticatedUser user);

    CustomerAdminResponseModel getCustomer(AuthenticatedUser user, UUID customerId);
}
