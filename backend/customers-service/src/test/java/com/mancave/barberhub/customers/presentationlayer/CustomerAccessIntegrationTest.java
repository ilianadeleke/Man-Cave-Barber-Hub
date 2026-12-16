package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.CustomerRepository;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import com.mancave.barberhub.customers.utils.security.UserHeaders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerAccessIntegrationTest {

    private static final String BASE_URL = "/api/v1/customers";
    private static final String ALEX_SUB = "auth0|alex";
    private static final String SAM_SUB = "auth0|sam";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    private Customer alex;
    private Customer sam;

    @BeforeEach
    void setUp() {
        alex = saveCustomer("Alex", "Tremblay", "514-604-2040", ALEX_SUB, "alex@mail.com");
        sam = saveCustomer("Sam", "Roy", "514-555-0123", SAM_SUB, "sam@mail.com");
    }

    private Customer saveCustomer(String firstName, String lastName, String phone, String sub, String email) {
        Customer customer = customerRepository.saveAndFlush(
                Customer.register(firstName, lastName, phone, LanguageEnum.EN, LocalDate.of(2026, 12, 1)));
        userAccountRepository.saveAndFlush(UserAccount.createCustomerAccount(sub, email, customer.getCustomerId()));
        return customer;
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String sub, String role) {
        return request
                .header(UserHeaders.SUB, sub)
                .header(UserHeaders.EMAIL, sub.substring(sub.indexOf('|') + 1) + "@mail.com")
                .header(UserHeaders.EMAIL_VERIFIED, "true")
                .header(UserHeaders.ROLES, role);
    }

    private static MockHttpServletRequestBuilder asAlex(MockHttpServletRequestBuilder request) {
        return as(request, ALEX_SUB, "CUSTOMER");
    }

    private static MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
        return as(request, "auth0|owner", "ADMIN");
    }

    @Test
    void customer_seesOnlyOwnProfile_evenWithAnotherCustomerIdInTheQuery() throws Exception {
        mockMvc.perform(asAlex(get(BASE_URL + "/me").param("customerId", sam.getCustomerId().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(alex.getCustomerId().toString()))
                .andExpect(jsonPath("$.email").value("alex@mail.com"));
    }

    @Test
    void customer_cannotReadAnotherCustomerByChangingTheIdInTheUrl() throws Exception {
        mockMvc.perform(asAlex(get(BASE_URL + "/" + sam.getCustomerId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the admin can do this."))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void customer_cannotReadAnUnknownIdEither_soIdsCannotBeGuessed() throws Exception {
        mockMvc.perform(asAlex(get(BASE_URL + "/" + UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    @Test
    void customer_cannotListCustomers() throws Exception {
        mockMvc.perform(asAlex(get(BASE_URL)))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerIdInTheBody_doesNotChangeAnotherCustomer() throws Exception {
        String body = """
                {"customerId":"%s","firstName":"Hacked","lastName":"Name","phoneNumber":"514-555-9999","preferredLanguage":"FR"}
                """.formatted(sam.getCustomerId());

        mockMvc.perform(asAlex(post(BASE_URL + "/me")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(alex.getCustomerId().toString()))
                .andExpect(jsonPath("$.firstName").value("Alex"));

        Customer samAfter = customerRepository.findById(sam.getCustomerId()).orElseThrow();
        assertThat(samAfter.getFirstName()).isEqualTo("Sam");
        assertThat(samAfter.getPhoneNumber()).isEqualTo("+15145550123");
    }

    @Test
    void barber_cannotReadCustomers() throws Exception {
        mockMvc.perform(as(get(BASE_URL + "/" + alex.getCustomerId()), "auth0|marco", "BARBER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(get(BASE_URL + "/me"), "auth0|marco", "BARBER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_listsEveryCustomer() throws Exception {
        mockMvc.perform(asAdmin(get(BASE_URL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email").value(hasItems("alex@mail.com", "sam@mail.com")));
    }

    @Test
    void admin_readsAnyCustomerById() throws Exception {
        mockMvc.perform(asAdmin(get(BASE_URL + "/" + sam.getCustomerId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(sam.getCustomerId().toString()))
                .andExpect(jsonPath("$.email").value("sam@mail.com"))
                .andExpect(jsonPath("$.phoneNumber").value("+15145550123"));
    }

    @Test
    void admin_unknownCustomer_isNotFoundInFrench() throws Exception {
        mockMvc.perform(asAdmin(get(BASE_URL + "/" + UUID.randomUUID())).header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ce client n'existe pas."));
    }

    @Test
    void noIdentity_isUnauthorized() throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + alex.getCustomerId()))
                .andExpect(status().isUnauthorized());
    }
}
