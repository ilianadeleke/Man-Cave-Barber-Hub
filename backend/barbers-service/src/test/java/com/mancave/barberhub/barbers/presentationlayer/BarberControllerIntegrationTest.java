
package com.mancave.barberhub.barbers.presentationlayer;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import com.mancave.barberhub.barbers.domainclientlayer.EmployeeDependenciesClient;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import com.mancave.barberhub.barbers.utils.exceptions.ConflictException;
import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithAnonymousUser;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("shop02-local")
@Transactional
@WithMockUser(roles = "ADMIN")
class BarberControllerIntegrationTest {

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private EmployeeDependenciesClient dependencies;

    @BeforeEach
    void mockProvisioning() {
        when(dependencies.provision(any())).thenReturn(new EmployeeDependenciesClient.Result(UUID.randomUUID(), true));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private final String BASE_URL = "/api/v1/barbers";

    private String employeeJson(String email) {

        return """
                {
                    "firstName": "Leo",
                    "lastName": "Tremblay",
                    "email": "%s",
                    "phoneNumber": "5145550100",
                    "role": "BARBER",
                    "barberPercentage": 60,
                    "shopPercentage": 40,
                    "barberStatus": "ACTIVE",
                    "bio": "Experienced barber",
                    "profilePhotoUrl": null,
                    "serviceIds": [
                        "37b8f97a-0000-4000-8000-000000000001"
                    ]
                }
                """.formatted(email);
    }

    @Test
    void shouldCreateBarber() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("leo@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.barberId").isNotEmpty())
                .andExpect(jsonPath("$.invitationRequested").value(true))
                .andExpect(jsonPath("$.firstName").value("Leo"))
                .andExpect(jsonPath("$.lastName").value("Tremblay"))
                .andExpect(jsonPath("$.email").value("leo@example.com"))
                .andExpect(jsonPath("$.barberStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.barberPercentage").value(60))
                .andExpect(jsonPath("$.shopPercentage").value(40));

        entityManager.flush();
    }


    @Test
    @WithAnonymousUser
    void shouldRejectUnauthenticatedEmployeeCreation()
            throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(
                                "unauthenticated@example.com"
                        )))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldPreventCustomerFromAddingEmployee()
            throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(
                                "customer@example.com"
                        )))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "BARBER")
    void shouldPreventBarberFromAddingEmployee()
            throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(
                                "barber@example.com"
                        )))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldPreventCustomerFromReadingPrivateEmployeeData()
            throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isForbidden());
    }


    @Test
    @WithMockUser(roles = "CUSTOMER")
    void activeListDoesNotExposePrivateEmployeeData() throws Exception {
        mockMvc.perform(post(BASE_URL).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(employeeJson("active@example.com")))
                .andExpect(status().isCreated());
        entityManager.flush();
        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstName").value("Leo"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phoneNumber").doesNotExist())
                .andExpect(jsonPath("$[0].barberPercentage").doesNotExist());
    }

    @Test
    void accountConflictDiscardsPendingProfile() throws Exception {
        when(dependencies.provision(any())).thenThrow(new ConflictException("error.employee.emailTaken", "email"));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("already-account@example.com")))
                .andExpect(status().isConflict());
        entityManager.flush();
        mockMvc.perform(get(BASE_URL)).andExpect(jsonPath("$[?(@.email == 'already-account@example.com')]").isEmpty());
    }

    @Test
    void ambiguousFailureKeepsProfileInactiveAndOutOfBookingList() throws Exception {
        when(dependencies.provision(any())).thenThrow(new EmployeeIntegrationException("error.employee.pending"));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("pending@example.com")))
                .andExpect(status().isServiceUnavailable());
        entityManager.flush();
        mockMvc.perform(get(BASE_URL)).andExpect(jsonPath("$[?(@.email == 'pending@example.com' && @.barberStatus == 'INACTIVE')]").isNotEmpty());
        mockMvc.perform(get(BASE_URL + "/active")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void invitationFailureIsReportedWithoutDeletingTheAccount() throws Exception {
        when(dependencies.provision(any())).thenReturn(new EmployeeDependenciesClient.Result(UUID.randomUUID(), false));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("no-invite@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invitationRequested").value(false))
                .andExpect(jsonPath("$.barberStatus").value("ACTIVE"));
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        String request = employeeJson("duplicate@example.com");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        entityManager.flush();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectInvalidEmail() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("invalid-email")))
                .andExpect(status().isUnprocessableEntity());
    }

    // SEC-01: the same format rules as the Angular form, with a message under each field.
    @Test
    void shouldRejectInvalidPhoneAndUnsafePhotoUrl() throws Exception {

        String request = employeeJson("photo@example.com")
                .replace("\"phoneNumber\": \"5145550100\"", "\"phoneNumber\": \"call me\"")
                .replace("\"profilePhotoUrl\": null", "\"profilePhotoUrl\": \"javascript:alert(1)\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber")
                        .value("Enter a valid phone number, for example 514-555-0123."))
                .andExpect(jsonPath("$.fieldErrors.profilePhotoUrl")
                        .value("Enter a web address that starts with https://."));
    }

    @Test
    void shouldRemoveHtmlFromTheNamesBeforeSaving() throws Exception {

        String request = employeeJson("html@example.com")
                .replace("\"Leo\"", "\"<b>Leo</b><img src=x onerror=alert(1)>\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Leo"));
    }

    @Test
    void shouldRejectInvalidCommission() throws Exception {

        String request = employeeJson("commission@example.com")
                .replace("\"shopPercentage\": 40",
                        "\"shopPercentage\": 20");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldRetrieveCreatedBarber() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("booking@example.com")))
                .andExpect(status().isCreated());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.email == 'booking@example.com')]"
                ).isNotEmpty());
    }

    @Test
    @WithAnonymousUser
    void activeList_isPublic_andFiltersByService() throws Exception {
        mockMvc.perform(post(BASE_URL).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(employeeJson("filter@example.com")))
                .andExpect(status().isCreated());
        entityManager.flush();

        mockMvc.perform(get(BASE_URL + "/active").param("serviceId", "37b8f97a-0000-4000-8000-000000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phoneNumber").doesNotExist());

        mockMvc.perform(get(BASE_URL + "/active").param("serviceId", "37b8f97a-0000-4000-8000-000000000099"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get(BASE_URL + "/active").param("serviceId", "not-a-uuid"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void activeList_isSortedByFirstName() throws Exception {
        for (String[] barber : new String[][] {{"Zoe", "zoe@example.com"}, {"Adam", "adam@example.com"}}) {
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(employeeJson(barber[1]).replace("\"Leo\"", "\"" + barber[0] + "\"")))
                    .andExpect(status().isCreated());
        }
        entityManager.flush();

        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstName").value("Adam"))
                .andExpect(jsonPath("$[1].firstName").value("Zoe"));
    }
}
