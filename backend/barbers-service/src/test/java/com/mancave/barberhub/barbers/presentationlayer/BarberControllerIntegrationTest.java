
package com.mancave.barberhub.barbers.presentationlayer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mancave.barberhub.barbers.domainclientlayer.media.SupabaseImageStorage;
import com.mancave.barberhub.barbers.domainclientlayer.media.ValidatedImageTest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doThrow;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import org.springframework.boot.test.mock.mockito.SpyBean;
import com.mancave.barberhub.barbers.businesslayer.UpcomingAppointmentsLookup;
import static org.mockito.Mockito.doReturn;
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

    @MockBean
    private SupabaseImageStorage storage;

    @SpyBean
    private UpcomingAppointmentsLookup upcomingAppointments;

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

    private String createForUpdate(String email) throws Exception {
        String response = mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(email)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        entityManager.flush();
        entityManager.clear();
        return new ObjectMapper().readTree(response).get("barberId").asText();
    }

    @Test
    void updatePersistsProfileCommissionAndServicesWithoutProvisioningAgain() throws Exception {
        String id = createForUpdate("edit@example.com");
        String updated = employeeJson("EDIT@example.com")
                .replace("Leo", "Alex").replace("Tremblay", "Roy")
                .replace("5145550100", "5145550101")
                .replace("60,", "65,").replace("40,", "35,")
                .replace("Experienced barber", "New specialty")
                .replace("000000000001", "000000000002");
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(id))
                .andExpect(jsonPath("$.firstName").value("Alex"))
                .andExpect(jsonPath("$.lastName").value("Roy"))
                .andExpect(jsonPath("$.email").value("edit@example.com"))
                .andExpect(jsonPath("$.phoneNumber").value("5145550101"))
                .andExpect(jsonPath("$.barberPercentage").value(65))
                .andExpect(jsonPath("$.shopPercentage").value(35))
                .andExpect(jsonPath("$.bio").value("New specialty"))
                .andExpect(jsonPath("$.serviceIds[0]").value("37b8f97a-0000-4000-8000-000000000002"));
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')].firstName").value(org.hamcrest.Matchers.hasItem("Alex")));
        verify(dependencies, times(1)).provision(any());
    }

    @Test
    void updateAllowsChangingContactEmailButRejectsAnotherBarbersEmail() throws Exception {
        String id = createForUpdate("original@example.com");
        createForUpdate("taken@example.com");
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("TAKEN@example.com")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void updateChangesContactEmailWithoutCreatingAccount() throws Exception {
        String id = createForUpdate("contact@example.com");
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("newcontact@example.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("newcontact@example.com"));
        verify(dependencies, times(1)).provision(any());
    }

    @Test
    void updateRejectsMissingEmployee() throws Exception {
        mockMvc.perform(put(BASE_URL + "/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("missing@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateRejectsInvalidCommissionRoleStatusAndContact() throws Exception {
        String id = createForUpdate("invalid-edit@example.com");
        String body = employeeJson("invalid-edit@example.com");
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("40,", "20,"))).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("BARBER", "ADMIN"))).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("ACTIVE", "INACTIVE"))).andExpect(status().isConflict());
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("5145550100", "invalid"))).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void updateRejectsUnavailableCatalogService() throws Exception {
        String id = createForUpdate("catalog-edit@example.com");
        doThrow(new InvalidInputException("error.employee.services")).when(dependencies).validateServices(any());
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("catalog-edit@example.com")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void updateRequiresAdmin() throws Exception {
        String path = BASE_URL + "/" + UUID.randomUUID();
        String body = employeeJson("auth-edit@example.com");
        mockMvc.perform(put(path).with(anonymous()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            mockMvc.perform(put(path).with(user("test").roles(role)).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void deactivationPreservesProfileAndRemovesOnlyThatBarberFromActiveList() throws Exception {
        String id = createForUpdate("deactivate@example.com");
        String other = createForUpdate("still-active@example.com");
        String path = BASE_URL + "/" + id;
        mockMvc.perform(get(path + "/deactivation-preview"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.upcomingAppointments").value(0));
        mockMvc.perform(delete(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(id))
                .andExpect(jsonPath("$.barberStatus").value("INACTIVE"))
                .andExpect(jsonPath("$.email").value("deactivate@example.com"))
                .andExpect(jsonPath("$.barberPercentage").value(60))
                .andExpect(jsonPath("$.serviceIds[0]").value("37b8f97a-0000-4000-8000-000000000001"));
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get(BASE_URL))
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')].barberStatus")
                        .value(org.hamcrest.Matchers.hasItem("INACTIVE")));
        mockMvc.perform(get(BASE_URL + "/active").with(user("customer").roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')]").isEmpty())
                .andExpect(jsonPath("$[?(@.barberId == '" + other + "')]").isNotEmpty());
        mockMvc.perform(get(BASE_URL + "/active").with(anonymous())
                        .param("serviceId", "37b8f97a-0000-4000-8000-000000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')]").isEmpty())
                .andExpect(jsonPath("$[?(@.barberId == '" + other + "')]").isNotEmpty())
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phoneNumber").doesNotExist());
        verify(dependencies, times(2)).provision(any());
    }

    @Test
    void upcomingAppointmentsRequireExplicitConfirmation() throws Exception {
        String id = createForUpdate("upcoming@example.com");
        String path = BASE_URL + "/" + id;
        doReturn(2).when(upcomingAppointments).countUpcoming(UUID.fromString(id));
        mockMvc.perform(get(path + "/deactivation-preview"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.upcomingAppointments").value(2));
        mockMvc.perform(delete(path)).andExpect(status().isConflict());
        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')]").isNotEmpty());
        mockMvc.perform(delete(path).param("confirmUpcoming", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.barberStatus").value("INACTIVE"));
    }

    @Test
    void deactivationIsIdempotentAndEditingCannotReactivate() throws Exception {
        String id = createForUpdate("inactive@example.com");
        String path = BASE_URL + "/" + id;
        mockMvc.perform(delete(path)).andExpect(status().isOk());
        mockMvc.perform(delete(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.barberStatus").value("INACTIVE"));
        mockMvc.perform(get(path + "/deactivation-preview"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.upcomingAppointments").value(0));
        mockMvc.perform(put(path).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("inactive@example.com")))
                .andExpect(status().isConflict());
    }

    @Test
    void deactivationAndPreviewRejectMissingEmployee() throws Exception {
        String path = BASE_URL + "/" + UUID.randomUUID();
        mockMvc.perform(get(path + "/deactivation-preview")).andExpect(status().isNotFound());
        mockMvc.perform(delete(path)).andExpect(status().isNotFound());
    }

    @Test
    void deactivationAndPreviewRequireAdmin() throws Exception {
        String path = BASE_URL + "/" + UUID.randomUUID();
        mockMvc.perform(get(path + "/deactivation-preview").with(anonymous())).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(path).with(anonymous())).andExpect(status().isUnauthorized());
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            mockMvc.perform(get(path + "/deactivation-preview").with(user("test").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(path).with(user("test").roles(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    void adminCanUploadReplaceAndRemovePhotoWithoutAffectingBarber() throws Exception {
        String created = mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("upload@example.com")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = new ObjectMapper().readTree(created).get("barberId").asText();
        String path = BASE_URL + "/" + id + "/photo";
        when(storage.newKey(org.mockito.ArgumentMatchers.eq("barbers"),
                org.mockito.ArgumentMatchers.eq(UUID.fromString(id)), any())).thenReturn("first", "second");
        when(storage.publicUrl("first")).thenReturn("https://example.com/first.png");
        when(storage.publicUrl("second")).thenReturn("https://example.com/second.png");

        mockMvc.perform(multipart(HttpMethod.PUT, path).file(ValidatedImageTest.png()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profilePhotoUrl").value("https://example.com/first.png"));
        // An ordinary edit must preserve the photo, even when the JSON still includes null.
        mockMvc.perform(put(BASE_URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("upload@example.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profilePhotoUrl").value("https://example.com/first.png"));
        mockMvc.perform(multipart(HttpMethod.PUT, path).file(ValidatedImageTest.png()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profilePhotoUrl").value("https://example.com/second.png"));
        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.barberId == '" + id + "')].profilePhotoUrl")
                        .value(org.hamcrest.Matchers.hasItem("https://example.com/second.png")));
        mockMvc.perform(delete(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhotoUrl").isEmpty())
                .andExpect(jsonPath("$.barberStatus").value("ACTIVE"));
    }

    @Test
    void photoEndpointsRejectAnonymousAndNonAdminUsers() throws Exception {
        String path = BASE_URL + "/" + UUID.randomUUID() + "/photo";
        mockMvc.perform(multipart(HttpMethod.PUT, path).file(ValidatedImageTest.png()).with(anonymous()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(path).with(anonymous())).andExpect(status().isUnauthorized());
        for (String role : new String[]{"BARBER", "CUSTOMER"}) {
            mockMvc.perform(multipart(HttpMethod.PUT, path).file(ValidatedImageTest.png()).with(user("test").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(path).with(user("test").roles(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    void invalidPhotoReturnsValidationErrorBeforeStorageIsCalled() throws Exception {
        String path = BASE_URL + "/" + UUID.randomUUID() + "/photo";
        mockMvc.perform(multipart(HttpMethod.PUT, path)
                        .file(new MockMultipartFile("file", "fake.png", "image/png", new byte[]{1})))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(multipart(HttpMethod.PUT, path)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void cannotBypassUploadValidationBySubmittingAnExternalPhotoUrl() throws Exception {
        String request = employeeJson("external@example.com")
                .replace("\"profilePhotoUrl\": null", "\"profilePhotoUrl\": \"https://example.com/photo.png\"");
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isUnprocessableEntity());
    }

}
