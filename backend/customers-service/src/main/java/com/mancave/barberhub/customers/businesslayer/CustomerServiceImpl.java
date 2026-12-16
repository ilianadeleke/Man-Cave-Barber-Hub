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
import com.mancave.barberhub.customers.presentationlayer.CustomerAdminResponseModel;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserAccountRepository userAccountRepository;
    private final CustomerAccountWriter customerAccountWriter;
    private final Auth0ManagementClient auth0ManagementClient;
    private final Clock clock;

    @Override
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
            CustomerAccountWriter.SavedCustomerAccount saved =
                    customerAccountWriter.saveNewCustomer(customer, auth0UserId, email);

            log.info("Customer {} signed up (Auth0 user {})", saved.customer().getCustomerId(), auth0UserId);
            return CustomerResponseModel.from(saved.customer(), saved.account(), false);
        } catch (RuntimeException ex) {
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

        Optional<UserAccount> existingAccount = userAccountRepository.findByAuth0UserId(user.auth0UserId());
        if (existingAccount.isPresent()) {
            UserAccount account = existingAccount.get();
            return new CustomerRegistrationResult(
                    CustomerResponseModel.from(findLinkedCustomer(account), account, user.emailVerified()), false);
        }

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


    @Override
    @Transactional(readOnly = true)
    public List<CustomerAdminResponseModel> getAllCustomers(AuthenticatedUser user) {
        requireAdminRole(user);

        Map<UUID, UserAccount> accounts = userAccountRepository.findAllByRole(UserRoleEnum.CUSTOMER).stream()
                .collect(Collectors.toMap(UserAccount::getLinkedProfileId, Function.identity()));

        return customerRepository.findAll(Sort.by("lastName", "firstName")).stream()
                .map(customer -> CustomerAdminResponseModel.from(customer, accounts.get(customer.getCustomerId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerAdminResponseModel getCustomer(AuthenticatedUser user, UUID customerId) {
        requireAdminRole(user);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new NotFoundException("error.customer.notFound"));
        UserAccount account = userAccountRepository
                .findByLinkedProfileIdAndRole(customerId, UserRoleEnum.CUSTOMER)
                .orElse(null);

        return CustomerAdminResponseModel.from(customer, account);
    }

    private void ensureEmailAndPhoneAreFree(String normalizedEmail, String normalizedPhoneNumber) {
        if (userAccountRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("error.customer.emailTaken", "email");
        }
        if (customerRepository.existsByPhoneNumber(normalizedPhoneNumber)) {
            throw new ConflictException("error.customer.phoneTaken", "phoneNumber");
        }
    }

    private static void requireCustomerRole(AuthenticatedUser user) {
        if (!user.hasRole(UserRoleEnum.CUSTOMER.name())) {
            throw new ForbiddenException("error.forbidden.customerOnly");
        }
    }

    private static void requireAdminRole(AuthenticatedUser user) {
        if (!user.hasRole(UserRoleEnum.ADMIN.name())) {
            throw new ForbiddenException("error.forbidden.adminOnly");
        }
    }

    private Customer findLinkedCustomer(UserAccount account) {
        return customerRepository.findById(account.getLinkedProfileId())
                .orElseThrow(() -> new NotFoundException("error.customer.linkedProfileNotFound"));
    }
}
