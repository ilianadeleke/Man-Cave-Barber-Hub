package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.presentationlayer.CustomerRequestModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerSignupRequestModel;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;

public interface CustomerService {

    /**
     * Creates a customer account from the "Create your account" form (MCBH-15): the Auth0 user
     * (which sends the verification email), the customer profile and a CUSTOMER account.
     *
     * @throws com.mancave.barberhub.customers.utils.exceptions.ConflictException if the email
     *         (field "email") or the phone number (field "phoneNumber") is already used
     * @throws com.mancave.barberhub.customers.utils.exceptions.FieldValidationException if Auth0
     *         refuses the password (field "password")
     */
    CustomerResponseModel signUp(CustomerSignupRequestModel request);

    /**
     * Returns the logged-in customer's profile.
     *
     * @throws com.mancave.barberhub.customers.utils.exceptions.NotFoundException if the customer
     *         signed up with Google but has not completed their profile yet
     */
    CustomerResponseModel getCurrentCustomer(AuthenticatedUser user);

    /**
     * Creates the customer profile and the CUSTOMER account of the logged-in user, for people
     * who signed up with Google. Calling it again for the same Auth0 user returns the existing profile.
     *
     * @throws com.mancave.barberhub.customers.utils.exceptions.ConflictException if the email
     *         (field "email") or the phone number (field "phoneNumber") is already used
     */
    CustomerRegistrationResult registerCurrentCustomer(AuthenticatedUser user, CustomerRequestModel request);

    /** Asks Auth0 to send the verification email again. */
    void resendVerificationEmail(AuthenticatedUser user);
}
