package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.CustomerRepository;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import com.mancave.barberhub.customers.dataaccesslayer.UserRoleEnum;
import com.mancave.barberhub.customers.domainclientlayer.Auth0ManagementClient;
import com.mancave.barberhub.customers.domainclientlayer.Auth0NewUser;
import com.mancave.barberhub.customers.presentationlayer.CustomerAdminResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerRequestModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerResponseModel;
import com.mancave.barberhub.customers.presentationlayer.CustomerSignupRequestModel;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ForbiddenException;
import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.customers.utils.exceptions.NotFoundException;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    private static final String AUTH0_ID = "auth0|6750a1b2c3d4e5f6a7b8c9d0";
    // 22:30 in Toronto on Dec 4 is already Dec 5 in UTC: the registration date must be the shop's date.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-05T03:30:00Z"), ZoneId.of("America/Toronto"));

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private Auth0ManagementClient auth0ManagementClient;

    private CustomerServiceImpl customerService;

    private final AuthenticatedUser customer =
            new AuthenticatedUser(AUTH0_ID, "Alex@Mail.com", false, Set.of("CUSTOMER"));
    private final CustomerRequestModel request =
            new CustomerRequestModel("Alex", "Tremblay", "514-604-2040", LanguageEnum.FR);

    @BeforeEach
    void setUp() {
        // The real writer, over the mocked repositories: the tests also check what it saves.
        CustomerAccountWriter writer = new CustomerAccountWriter(customerRepository, userAccountRepository);
        customerService = new CustomerServiceImpl(
                customerRepository, userAccountRepository, writer, auth0ManagementClient, CLOCK);
    }


    private final CustomerSignupRequestModel signupRequest = new CustomerSignupRequestModel(
            "Alex", "Martin", " Alex.Martin@Email.com ", "514-555-0123", "S3cure-pass!", LanguageEnum.FR);

    @Test
    void signUp_newCustomer_createsTheAuth0UserThenSavesTheProfileAndACustomerAccount() {
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15145550123")).thenReturn(false);
        when(auth0ManagementClient.createUser(any(Auth0NewUser.class))).thenReturn("auth0|new-user");
        when(customerRepository.saveAndFlush(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponseModel body = customerService.signUp(signupRequest);

        ArgumentCaptor<Auth0NewUser> auth0User = ArgumentCaptor.forClass(Auth0NewUser.class);
        verify(auth0ManagementClient).createUser(auth0User.capture());
        assertThat(auth0User.getValue().email()).isEqualTo("alex.martin@email.com");
        assertThat(auth0User.getValue().password()).isEqualTo("S3cure-pass!");
        assertThat(auth0User.getValue().language()).isEqualTo(LanguageEnum.FR);

        ArgumentCaptor<UserAccount> savedAccount = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).saveAndFlush(savedAccount.capture());
        assertThat(savedAccount.getValue().getRole()).isEqualTo(UserRoleEnum.CUSTOMER);
        assertThat(savedAccount.getValue().getAuth0UserId()).isEqualTo("auth0|new-user");
        assertThat(savedAccount.getValue().getLinkedProfileId()).isEqualTo(body.customerId());

        assertThat(body.email()).isEqualTo("alex.martin@email.com");
        assertThat(body.phoneNumber()).isEqualTo("+15145550123");
        assertThat(body.registeredOn()).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(body.emailVerified()).isFalse();
        verify(auth0ManagementClient, never()).deleteUser(anyString());
    }

    @Test
    void signUp_withoutLanguage_defaultsToEnglish() {
        CustomerSignupRequestModel noLanguage = new CustomerSignupRequestModel(
                "Alex", "Martin", "alex.martin@email.com", "514-555-0123", "S3cure-pass!", null);
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15145550123")).thenReturn(false);
        when(auth0ManagementClient.createUser(any(Auth0NewUser.class))).thenReturn("auth0|new-user");
        when(customerRepository.saveAndFlush(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponseModel body = customerService.signUp(noLanguage);

        ArgumentCaptor<Auth0NewUser> auth0User = ArgumentCaptor.forClass(Auth0NewUser.class);
        verify(auth0ManagementClient).createUser(auth0User.capture());
        assertThat(auth0User.getValue().language()).isEqualTo(LanguageEnum.EN);
        assertThat(body.preferredLanguage()).isEqualTo(LanguageEnum.EN);
    }

    @Test
    void signUp_emailAlreadyUsed_throwsConflictOnEmail_withoutCreatingAnAuth0User() {
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(true);

        assertThatThrownBy(() -> customerService.signUp(signupRequest))
                .isInstanceOf(ConflictException.class)
                .extracting("field").isEqualTo("email");
        verify(auth0ManagementClient, never()).createUser(any());
    }

    @Test
    void signUp_phoneAlreadyUsed_throwsConflictOnPhoneNumber_withoutCreatingAnAuth0User() {
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15145550123")).thenReturn(true);

        assertThatThrownBy(() -> customerService.signUp(signupRequest))
                .isInstanceOf(ConflictException.class)
                .extracting("field").isEqualTo("phoneNumber");
        verify(auth0ManagementClient, never()).createUser(any());
    }

    @Test
    void signUp_auth0RefusesTheUser_savesNothing() {
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15145550123")).thenReturn(false);
        when(auth0ManagementClient.createUser(any(Auth0NewUser.class)))
                .thenThrow(new ConflictException("error.customer.emailTaken", "email"));

        assertThatThrownBy(() -> customerService.signUp(signupRequest))
                .isInstanceOf(ConflictException.class);
        verify(customerRepository, never()).saveAndFlush(any());
        verify(userAccountRepository, never()).saveAndFlush(any());
    }

    @Test
    void signUp_savingFails_deletesTheAuth0UserSoTheEmailCanBeUsedAgain() {
        when(userAccountRepository.existsByEmail("alex.martin@email.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15145550123")).thenReturn(false);
        when(auth0ManagementClient.createUser(any(Auth0NewUser.class))).thenReturn("auth0|new-user");
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenThrow(new DataIntegrityViolationException("uq_customers_phone_number"));

        assertThatThrownBy(() -> customerService.signUp(signupRequest))
                .isInstanceOf(DataIntegrityViolationException.class);
        verify(auth0ManagementClient).deleteUser("auth0|new-user");
    }


    @Test
    void register_newCustomer_createsTheProfileAndACustomerAccount() {
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.empty());
        when(userAccountRepository.existsByEmail("alex@mail.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15146042040")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRegistrationResult result = customerService.registerCurrentCustomer(customer, request);

        ArgumentCaptor<Customer> savedCustomer = ArgumentCaptor.forClass(Customer.class);
        ArgumentCaptor<UserAccount> savedAccount = ArgumentCaptor.forClass(UserAccount.class);
        verify(customerRepository).save(savedCustomer.capture());
        verify(userAccountRepository).save(savedAccount.capture());

        assertThat(result.created()).isTrue();
        assertThat(savedCustomer.getValue().getRegisteredOn()).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(savedAccount.getValue().getRole()).isEqualTo(UserRoleEnum.CUSTOMER);
        assertThat(savedAccount.getValue().getAuth0UserId()).isEqualTo(AUTH0_ID);
        assertThat(savedAccount.getValue().getLinkedProfileId()).isEqualTo(savedCustomer.getValue().getCustomerId());

        CustomerResponseModel body = result.customer();
        assertThat(body.email()).isEqualTo("alex@mail.com");
        assertThat(body.firstName()).isEqualTo("Alex");
        assertThat(body.phoneNumber()).isEqualTo("+15146042040");
        assertThat(body.preferredLanguage()).isEqualTo(LanguageEnum.FR);
        assertThat(body.emailVerified()).isFalse();
    }

    @Test
    void register_sameAuth0UserAgain_returnsTheExistingProfileWithoutCreatingAnything() {
        Customer existingCustomer = Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, LocalDate.of(2026, 12, 1));
        UserAccount existingAccount = UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", existingCustomer.getCustomerId());
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.of(existingAccount));
        when(customerRepository.findById(existingCustomer.getCustomerId())).thenReturn(Optional.of(existingCustomer));

        CustomerRegistrationResult result = customerService.registerCurrentCustomer(customer, request);

        assertThat(result.created()).isFalse();
        assertThat(result.customer().customerId()).isEqualTo(existingCustomer.getCustomerId());
        verify(customerRepository, never()).save(any());
        verify(userAccountRepository, never()).save(any());
    }

    @Test
    void register_emailAlreadyUsedByAnotherLogin_throwsConflictOnEmail() {
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.empty());
        when(userAccountRepository.existsByEmail("alex@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> customerService.registerCurrentCustomer(customer, request))
                .isInstanceOf(ConflictException.class)
                .extracting("field").isEqualTo("email");
        verify(customerRepository, never()).save(any());
    }

    @Test
    void register_phoneAlreadyUsed_throwsConflictOnPhoneNumber() {
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.empty());
        when(userAccountRepository.existsByEmail("alex@mail.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+15146042040")).thenReturn(true);

        assertThatThrownBy(() -> customerService.registerCurrentCustomer(customer, request))
                .isInstanceOf(ConflictException.class)
                .extracting("field").isEqualTo("phoneNumber");
        verify(customerRepository, never()).save(any());
    }

    @Test
    void register_tokenWithoutEmail_throwsInvalidInput() {
        AuthenticatedUser noEmail = new AuthenticatedUser(AUTH0_ID, null, false, Set.of("CUSTOMER"));
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.registerCurrentCustomer(noEmail, request))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void register_userWithoutCustomerRole_throwsForbidden() {
        AuthenticatedUser barber = new AuthenticatedUser("auth0|barber", "marco@mail.com", true, Set.of("BARBER"));

        assertThatThrownBy(() -> customerService.registerCurrentCustomer(barber, request))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(userAccountRepository, customerRepository);
    }


    @Test
    void getCurrentCustomer_withProfile_returnsIt() {
        Customer existingCustomer = Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, LocalDate.of(2026, 12, 1));
        UserAccount existingAccount = UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", existingCustomer.getCustomerId());
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.of(existingAccount));
        when(customerRepository.findById(existingCustomer.getCustomerId())).thenReturn(Optional.of(existingCustomer));
        AuthenticatedUser verified = new AuthenticatedUser(AUTH0_ID, "alex@mail.com", true, Set.of("CUSTOMER"));

        CustomerResponseModel body = customerService.getCurrentCustomer(verified);

        assertThat(body.customerId()).isEqualTo(existingCustomer.getCustomerId());
        assertThat(body.email()).isEqualTo("alex@mail.com");
        assertThat(body.emailVerified()).isTrue();
    }

    @Test
    void getCurrentCustomer_withoutProfile_throwsNotFound() {
        when(userAccountRepository.findByAuth0UserId(AUTH0_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCurrentCustomer(customer))
                .isInstanceOf(NotFoundException.class);
    }


    @Test
    void resendVerificationEmail_unverifiedCustomer_asksAuth0() {
        customerService.resendVerificationEmail(customer);

        verify(auth0ManagementClient).sendVerificationEmail(AUTH0_ID);
    }

    @Test
    void resendVerificationEmail_alreadyVerified_throwsConflictAndDoesNotCallAuth0() {
        AuthenticatedUser verified = new AuthenticatedUser(AUTH0_ID, "alex@mail.com", true, Set.of("CUSTOMER"));

        assertThatThrownBy(() -> customerService.resendVerificationEmail(verified))
                .isInstanceOf(ConflictException.class);
        verify(auth0ManagementClient, never()).sendVerificationEmail(anyString());
    }


    private final AuthenticatedUser admin =
            new AuthenticatedUser("auth0|owner", "owner@mail.com", true, Set.of("ADMIN"));

    private static Customer alex() {
        return Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.FR, LocalDate.of(2026, 12, 4));
    }

    @Test
    void getAllCustomers_asAdmin_returnsEveryCustomerSortedByName_withTheirEmail() {
        Customer alex = alex();
        Customer sam = Customer.register("Sam", "Roy", "514-555-0123", LanguageEnum.EN, LocalDate.of(2026, 12, 5));
        when(userAccountRepository.findAllByRole(UserRoleEnum.CUSTOMER))
                .thenReturn(List.of(UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", alex.getCustomerId())));
        when(customerRepository.findAll(Sort.by("lastName", "firstName"))).thenReturn(List.of(sam, alex));

        List<CustomerAdminResponseModel> customers = customerService.getAllCustomers(admin);

        assertThat(customers).extracting(CustomerAdminResponseModel::customerId)
                .containsExactly(sam.getCustomerId(), alex.getCustomerId());
        assertThat(customers).extracting(CustomerAdminResponseModel::email)
                .containsExactly(null, "alex@mail.com");
    }

    @Test
    void getAllCustomers_asCustomer_isForbidden() {
        assertThatThrownBy(() -> customerService.getAllCustomers(customer))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("error.forbidden.adminOnly");
        verifyNoInteractions(customerRepository, userAccountRepository);
    }

    @Test
    void getCustomer_asAdmin_returnsThatCustomer() {
        Customer alex = alex();
        when(customerRepository.findById(alex.getCustomerId())).thenReturn(Optional.of(alex));
        when(userAccountRepository.findByLinkedProfileIdAndRole(alex.getCustomerId(), UserRoleEnum.CUSTOMER))
                .thenReturn(Optional.of(UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", alex.getCustomerId())));

        CustomerAdminResponseModel body = customerService.getCustomer(admin, alex.getCustomerId());

        assertThat(body.customerId()).isEqualTo(alex.getCustomerId());
        assertThat(body.email()).isEqualTo("alex@mail.com");
        assertThat(body.phoneNumber()).isEqualTo("+15146042040");
        assertThat(body.preferredLanguage()).isEqualTo(LanguageEnum.FR);
    }

    @Test
    void getCustomer_unknownId_throwsNotFound() {
        UUID unknown = UUID.randomUUID();
        when(customerRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomer(admin, unknown))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.customer.notFound");
    }

    @Test
    void getCustomer_asCustomer_isForbiddenWhateverTheId() {
        assertThatThrownBy(() -> customerService.getCustomer(customer, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("error.forbidden.adminOnly");
        verifyNoInteractions(customerRepository, userAccountRepository);
    }
}
