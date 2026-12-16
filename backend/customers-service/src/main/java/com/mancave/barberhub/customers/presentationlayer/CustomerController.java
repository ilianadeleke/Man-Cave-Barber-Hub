package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.businesslayer.CustomerRegistrationResult;
import com.mancave.barberhub.customers.businesslayer.CustomerService;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;


@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping("/signup")
    public ResponseEntity<CustomerResponseModel> signUp(@Valid @RequestBody CustomerSignupRequestModel request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.signUp(request));
    }

    @GetMapping("/me")
    public ResponseEntity<CustomerResponseModel> getCurrentCustomer(AuthenticatedUser user) {
        return ResponseEntity.ok(customerService.getCurrentCustomer(user));
    }

    @PostMapping("/me")
    public ResponseEntity<CustomerResponseModel> registerCurrentCustomer(
            AuthenticatedUser user,
            @Valid @RequestBody CustomerRequestModel request) {
        CustomerRegistrationResult result = customerService.registerCurrentCustomer(user, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.customer());
    }

    @PostMapping("/me/verification-email")
    public ResponseEntity<Void> resendVerificationEmail(AuthenticatedUser user) {
        customerService.resendVerificationEmail(user);
        return ResponseEntity.accepted().build();
    }


    @GetMapping
    public ResponseEntity<List<CustomerAdminResponseModel>> getAllCustomers(AuthenticatedUser user) {
        return ResponseEntity.ok(customerService.getAllCustomers(user));
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerAdminResponseModel> getCustomer(AuthenticatedUser user,
                                                                  @PathVariable UUID customerId) {
        return ResponseEntity.ok(customerService.getCustomer(user, customerId));
    }
}
