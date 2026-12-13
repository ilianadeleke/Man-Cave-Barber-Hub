package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.businesslayer.CustomerRegistrationResult;
import com.mancave.barberhub.customers.businesslayer.CustomerService;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.FieldValidationException;
import com.mancave.barberhub.customers.utils.exceptions.NotFoundException;
import com.mancave.barberhub.customers.utils.security.AuthenticatedUser;
import com.mancave.barberhub.customers.utils.security.UserHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    private static final String AUTH0_ID = "auth0|6750a1b2c3d4e5f6a7b8c9d0";
    private static final AuthenticatedUser CUSTOMER =
            new AuthenticatedUser(AUTH0_ID, "alex@mail.com", false, Set.of("CUSTOMER"));
    private static final String VALID_BODY = """
            {"firstName":"Alex","lastName":"Tremblay","phoneNumber":"514-604-2040","preferredLanguage":"FR"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerService customerService;

    private final CustomerResponseModel alex = new CustomerResponseModel(
            UUID.randomUUID(), "Alex", "Tremblay", "alex@mail.com", "+15146042040",
            LanguageEnum.FR, LocalDate.of(2026, 12, 4), false);

    private static MockHttpServletRequestBuilder asCustomer(MockHttpServletRequestBuilder request) {
        return request
                .header(UserHeaders.SUB, AUTH0_ID)
                .header(UserHeaders.EMAIL, "alex@mail.com")
                .header(UserHeaders.EMAIL_VERIFIED, "false")
                .header(UserHeaders.ROLES, "CUSTOMER");
    }


    private static final String SIGNUP_BODY = """
            {"firstName":"Alex","lastName":"Martin","email":"alex.martin@email.com",
             "phoneNumber":"514-555-0123","password":"S3cure-pass!","preferredLanguage":"FR"}
            """;

    @Test
    void postSignup_withValidForm_returns201_withoutNeedingALogin() throws Exception {
        when(customerService.signUp(any())).thenReturn(alex);

        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(alex.customerId().toString()))
                .andExpect(jsonPath("$.emailVerified").value(false));

        verify(customerService).signUp(new CustomerSignupRequestModel(
                "Alex", "Martin", "alex.martin@email.com", "514-555-0123", "S3cure-pass!", LanguageEnum.FR));
    }

    @Test
    void postSignup_withShortPassword_returns422WithAPasswordFieldError() throws Exception {
        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY.replace("S3cure-pass!", "short")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Some fields are invalid."))
                .andExpect(jsonPath("$.fieldErrors.password").value("Password must be between 8 and 128 characters."));
        verifyNoInteractions(customerService);
    }

    // SEC-01: names are cleaned of HTML before validation; the password goes to Auth0 exactly as typed.
    @Test
    void postSignup_removesHtmlFromTheNameButKeepsThePasswordAsTyped() throws Exception {
        when(customerService.signUp(any())).thenReturn(alex);

        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY
                                .replace("\"Alex\"", "\" <b>Alex</b><script>alert(1)</script> \"")
                                .replace("S3cure-pass!", " <S3cure>-pass! ")))
                .andExpect(status().isCreated());

        verify(customerService).signUp(new CustomerSignupRequestModel(
                "Alex", "Martin", "alex.martin@email.com", "514-555-0123", " <S3cure>-pass! ", LanguageEnum.FR));
    }

    @Test
    void postSignup_withANameThatIsOnlyAScript_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY.replace("\"Alex\"", "\"<script>alert(1)</script>\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("First name is required."));
        verifyNoInteractions(customerService);
    }

    @Test
    void postSignup_withAnEmailWithoutADomainExtension_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY.replace("alex.martin@email.com", "alex@email")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.email").value("Enter a valid email address."));
        verifyNoInteractions(customerService);
    }

    @Test
    void postSignup_inFrench_returnsTheMessagesInFrench() throws Exception {
        mockMvc.perform(post("/api/v1/customers/signup")
                        .header("Accept-Language", "fr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY.replace("\"Martin\"", "\"\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Certains champs sont invalides."))
                .andExpect(jsonPath("$.fieldErrors.lastName").value("Le nom est obligatoire."));
    }

    @Test
    void postSignup_emailAlreadyUsed_returns409WithATranslatedEmailFieldError() throws Exception {
        when(customerService.signUp(any())).thenThrow(new ConflictException("error.customer.emailTaken", "email"));

        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").value("An account already uses this email address."));
    }

    @Test
    void postSignup_passwordRefusedByAuth0_returns422WithAPasswordFieldError() throws Exception {
        when(customerService.signUp(any()))
                .thenThrow(new FieldValidationException("password", "error.customer.passwordRejected"));

        mockMvc.perform(post("/api/v1/customers/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SIGNUP_BODY))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }


    @Test
    void getMe_withoutXUserSub_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("You must be logged in."));
        verifyNoInteractions(customerService);
    }

    @Test
    void getMe_withProfile_returns200AndTheProfile() throws Exception {
        when(customerService.getCurrentCustomer(CUSTOMER)).thenReturn(alex);

        mockMvc.perform(asCustomer(get("/api/v1/customers/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@mail.com"))
                .andExpect(jsonPath("$.preferredLanguage").value("FR"))
                .andExpect(jsonPath("$.emailVerified").value(false));
    }

    @Test
    void getMe_withoutProfile_returns404() throws Exception {
        when(customerService.getCurrentCustomer(CUSTOMER)).thenThrow(new NotFoundException("error.customer.profileNotFound"));

        mockMvc.perform(asCustomer(get("/api/v1/customers/me")))
                .andExpect(status().isNotFound());
    }


    @Test
    void postMe_newProfile_returns201() throws Exception {
        when(customerService.registerCurrentCustomer(eq(CUSTOMER), any()))
                .thenReturn(new CustomerRegistrationResult(alex, true));

        mockMvc.perform(asCustomer(post("/api/v1/customers/me"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(alex.customerId().toString()));

        verify(customerService).registerCurrentCustomer(CUSTOMER,
                new CustomerRequestModel("Alex", "Tremblay", "514-604-2040", LanguageEnum.FR));
    }

    @Test
    void postMe_existingProfile_returns200() throws Exception {
        when(customerService.registerCurrentCustomer(eq(CUSTOMER), any()))
                .thenReturn(new CustomerRegistrationResult(alex, false));

        mockMvc.perform(asCustomer(post("/api/v1/customers/me"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void postMe_withMissingFields_returns422WithFieldErrors() throws Exception {
        mockMvc.perform(asCustomer(post("/api/v1/customers/me"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"Tremblay","phoneNumber":"abc"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists());
        verifyNoInteractions(customerService);
    }

    @Test
    void postMe_withUnknownLanguage_returns422() throws Exception {
        mockMvc.perform(asCustomer(post("/api/v1/customers/me"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alex","lastName":"Tremblay","phoneNumber":"5146042040","preferredLanguage":"DE"}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void postMe_emailAlreadyUsed_returns409WithEmailFieldError() throws Exception {
        when(customerService.registerCurrentCustomer(eq(CUSTOMER), any()))
                .thenThrow(new ConflictException("error.customer.emailTaken", "email"));

        mockMvc.perform(asCustomer(post("/api/v1/customers/me"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").value("An account already uses this email address."));
    }


    @Test
    void postVerificationEmail_returns202() throws Exception {
        mockMvc.perform(asCustomer(post("/api/v1/customers/me/verification-email")))
                .andExpect(status().isAccepted());

        verify(customerService).resendVerificationEmail(CUSTOMER);
    }
}
