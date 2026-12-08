package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.businesslayer.CustomerRegistrationResult;
import com.mancave.barberhub.customers.businesslayer.CustomerService;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer accounts (MCBH-15). /signup is public. The /me endpoints are the logged-in customer's
 * own profile: the gateway only lets users with the CUSTOMER role reach them, and adds the user's
 * identity as headers (see AuthenticatedUser).
 */
@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    /**
     * Public: the "Create your account" form (email + password). 201 when the account is created,
     * 409 if the email or phone is already used, 422 if a field is invalid or Auth0 refuses the password.
     */
    @PostMapping("/signup")
    public ResponseEntity<CustomerResponseModel> signUp(@Valid @RequestBody CustomerSignupRequestModel request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.signUp(request));
    }

    /** 200 with the profile, or 404 if the customer has not completed their profile yet. */
    @GetMapping("/me")
    public ResponseEntity<CustomerResponseModel> getCurrentCustomer(AuthenticatedUser user) {
        return ResponseEntity.ok(customerService.getCurrentCustomer(user));
    }

    /** 201 when the profile is created, 200 if it already existed, 409 if the email or phone is taken. */
    @PostMapping("/me")
    public ResponseEntity<CustomerResponseModel> registerCurrentCustomer(
            AuthenticatedUser user,
            @Valid @RequestBody CustomerRequestModel request) {
        CustomerRegistrationResult result = customerService.registerCurrentCustomer(user, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.customer());
    }

    /** 202 once Auth0 has accepted the request to send the email again. */
    @PostMapping("/me/verification-email")
    public ResponseEntity<Void> resendVerificationEmail(AuthenticatedUser user) {
        customerService.resendVerificationEmail(user);
        return ResponseEntity.accepted().build();
    }
}
