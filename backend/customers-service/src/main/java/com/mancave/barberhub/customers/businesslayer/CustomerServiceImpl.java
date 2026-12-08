package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.CustomerRepository;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import com.mancave.barberhub.customers.dataaccesslayer.UserRoleEnum;
import com.mancave.barberhub.customers.domainclientlayer.Auth0ManagementClient;
import com.mancave.barberhub.customers.domainclientlayer.Auth0NewUser;
import com.mancave.barberhub.customers.presentationlayer.CustomerRequestModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerSignupRequestModel;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ForbiddenException;
import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.customers.utils.exceptions.NotFoundException;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserAccountRepository userAccountRepository;
    private final Auth0ManagementClient auth0ManagementClient;
    private final Clock clock;

    @Override
    @Transactional
    public CustomerResponseModel signUp(CustomerSignupRequestModel request) {
        String email = UserAccount.normalizeEmail(request.email());
        String phoneNumber = Customer.normalizePhoneNumber(request.phoneNumber());
        LanguageEnum language = request.preferredLanguage() != null ? request.preferredLanguage() : LanguageEnum.DEFAULT;

        // Check our own data first, so nothing is created in Auth0 for a request we will refuse.
        ensureEmailAndPhoneAreFree(email, phoneNumber);
        Customer customer = Customer.register(request.firstName(), request.lastName(), phoneNumber,
                language, LocalDate.now(clock));

        String auth0UserId = auth0ManagementClient.createUser(new Auth0NewUser(
                email, request.password(), customer.getFirstName(), customer.getLastName(), language));

        try {
            Customer savedCustomer = customerRepository.saveAndFlush(customer);
            // The role is always CUSTOMER here (acceptance criterion: new accounts get the Customer role).
            UserAccount account = userAccountRepository.saveAndFlush(
                    UserAccount.createCustomerAccount(auth0UserId, email, savedCustomer.getCustomerId()));

            log.info("Customer {} signed up (Auth0 user {})", savedCustomer.getCustomerId(), auth0UserId);
            // A new email/password account is never verified yet: Auth0 has just sent the email.
            return CustomerResponseModel.from(savedCustomer, account, false);
        } catch (RuntimeException ex) {
            // Undo the Auth0 user, otherwise this email could never sign up again.
            auth0ManagementClient.deleteUser(auth0UserId);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponseModel getCurrentCustomer(AuthenticatedUser user) {
        requireCustomerRole(user);

        UserAccount account = userAccountRepository.findByAuth0UserId(user.auth0UserId())
                .orElseThrow(() -> new NotFoundException("error.customer.profileNotFound"));

        return CustomerResponseModel.from(findLinkedCustomer(account), account, user.emailVerified());
    }

    @Override
    @Transactional
    public CustomerRegistrationResult registerCurrentCustomer(AuthenticatedUser user, CustomerRequestModel request) {
        requireCustomerRole(user);

        // Same Auth0 user again (double click, page refresh): return what already exists.
        Optional<UserAccount> existingAccount = userAccountRepository.findByAuth0UserId(user.auth0UserId());
        if (existingAccount.isPresent()) {
            UserAccount account = existingAccount.get();
            return new CustomerRegistrationResult(
                    CustomerResponseModel.from(findLinkedCustomer(account), account, user.emailVerified()), false);
        }

        // The email comes from the token, never from the request body.
        if (user.email() == null || user.email().isBlank()) {
            throw new InvalidInputException("error.customer.emailMissing");
        }
        String email = UserAccount.normalizeEmail(user.email());
        String phoneNumber = Customer.normalizePhoneNumber(request.phoneNumber());

        // A different Auth0 user with the same email: the customer signed up with email/password
        // and is now using Google (or the other way around). Auth0 sees two users, we must not.
        ensureEmailAndPhoneAreFree(email, phoneNumber);

        Customer customer = customerRepository.save(Customer.register(
                request.firstName(),
                request.lastName(),
                phoneNumber,
                request.preferredLanguage(),
                LocalDate.now(clock)));

        UserAccount account = userAccountRepository.save(
                UserAccount.createCustomerAccount(user.auth0UserId(), email, customer.getCustomerId()));

        log.info("Registered customer {} for Auth0 user {}", customer.getCustomerId(), user.auth0UserId());
        return new CustomerRegistrationResult(CustomerResponseModel.from(customer, account, user.emailVerified()), true);
    }

    @Override
    public void resendVerificationEmail(AuthenticatedUser user) {
        requireCustomerRole(user);

        if (user.emailVerified()) {
            throw new ConflictException("error.customer.emailAlreadyVerified");
        }
        auth0ManagementClient.sendVerificationEmail(user.auth0UserId());
    }

    private void ensureEmailAndPhoneAreFree(String normalizedEmail, String normalizedPhoneNumber) {
        if (userAccountRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("error.customer.emailTaken", "email");
        }
        if (customerRepository.existsByPhoneNumber(normalizedPhoneNumber)) {
            throw new ConflictException("error.customer.phoneTaken", "phoneNumber");
        }
    }

    // The gateway already checks the role; this keeps the service safe if it is ever called directly.
    private static void requireCustomerRole(AuthenticatedUser user) {
        if (!user.hasRole(UserRoleEnum.CUSTOMER.name())) {
            throw new ForbiddenException("error.forbidden.customerOnly");
        }
    }

    private Customer findLinkedCustomer(UserAccount account) {
        return customerRepository.findById(account.getLinkedProfileId())
                .orElseThrow(() -> new NotFoundException("error.customer.linkedProfileNotFound"));
    }
}
