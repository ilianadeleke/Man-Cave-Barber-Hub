package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.businesslayer.CatalogService;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.utils.exceptions.ForbiddenException;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import com.mancave.barberhub.catalog.utils.security.AuthenticatedUser;
import com.mancave.barberhub.catalog.utils.security.UserHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServiceController.class)
class ServiceControllerTest {

    private static final AuthenticatedUser ADMIN =
            new AuthenticatedUser("auth0|admin", "owner@mail.com", true, Set.of("ADMIN"));
    private static final String VALID_BODY = """
            {"name":"Haircut and Beard","description":"Full cut plus beard shape-up","category":"PACKAGE",
             "durationMinutes":60,"price":50.00,"active":true}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CatalogService catalogService;

    private final ServiceResponseModel haircut = new ServiceResponseModel(UUID.randomUUID(), "Haircut",
            "Clipper or scissors, wash included", ServiceCategoryEnum.HAIRCUT, 45, new BigDecimal("35.00"), true);
    private final ServiceResponseModel colour = new ServiceResponseModel(UUID.randomUUID(), "Colour treatment",
            "Price set at consultation", ServiceCategoryEnum.COLOUR, 90, new BigDecimal("60.00"), false);

    private static MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
        return request
                .header(UserHeaders.SUB, "auth0|admin")
                .header(UserHeaders.EMAIL, "owner@mail.com")
                .header(UserHeaders.EMAIL_VERIFIED, "true")
                .header(UserHeaders.ROLES, "ADMIN");
    }

    @Test
    void getServices_withoutLogin_returnsTheActiveServices() throws Exception {
        when(catalogService.getActiveServices()).thenReturn(List.of(haircut));

        mockMvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Haircut"))
                .andExpect(jsonPath("$[0].category").value("HAIRCUT"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void getAllServices_asAdmin_alsoReturnsHiddenServices() throws Exception {
        when(catalogService.getAllServices(ADMIN)).thenReturn(List.of(colour, haircut));

        mockMvc.perform(asAdmin(get("/api/v1/services/all")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Colour treatment"))
                .andExpect(jsonPath("$[0].active").value(false));
    }

    @Test
    void getAllServices_withoutXUserSub_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/services/all"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("You must be logged in."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void getAllServices_notAdmin_returns403() throws Exception {
        when(catalogService.getAllServices(any())).thenThrow(new ForbiddenException("error.forbidden.adminOnly"));

        mockMvc.perform(get("/api/v1/services/all")
                        .header(UserHeaders.SUB, "auth0|customer")
                        .header(UserHeaders.ROLES, "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the administrator can manage services."));
    }

    @Test
    void postService_withValidBody_returns201() throws Exception {
        when(catalogService.addService(eq(ADMIN), any())).thenReturn(haircut);

        mockMvc.perform(asAdmin(post("/api/v1/services"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serviceId").value(haircut.serviceId().toString()));

        verify(catalogService).addService(ADMIN, new ServiceRequestModel("Haircut and Beard",
                "Full cut plus beard shape-up", ServiceCategoryEnum.PACKAGE, 60, new BigDecimal("50.00"), true));
    }

    @Test
    void postService_withMissingFields_returns422WithAnErrorForEachField() throws Exception {
        mockMvc.perform(asAdmin(post("/api/v1/services"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","description":" ","price":0,"active":true}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Some fields are invalid."))
                .andExpect(jsonPath("$.fieldErrors.name").value("Service name is required."))
                .andExpect(jsonPath("$.fieldErrors.description").value("Description is required."))
                .andExpect(jsonPath("$.fieldErrors.category").value("Category is required."))
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").value("Duration is required."))
                .andExpect(jsonPath("$.fieldErrors.price").value("Price must be more than $0."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_withPriceWithThreeDecimals_returns422() throws Exception {
        mockMvc.perform(asAdmin(post("/api/v1/services"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("50.00", "50.005")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_withUnknownCategory_returns422() throws Exception {
        mockMvc.perform(asAdmin(post("/api/v1/services"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("PACKAGE", "PROMO")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_inFrench_returnsTheMessagesInFrench() throws Exception {
        mockMvc.perform(asAdmin(post("/api/v1/services"))
                        .header("Accept-Language", "fr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("\"Haircut and Beard\"", "\"\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Certains champs sont invalides."))
                .andExpect(jsonPath("$.fieldErrors.name").value("Le nom du service est obligatoire."));
    }

    @Test
    void putService_withValidBody_returns200() throws Exception {
        when(catalogService.updateService(eq(ADMIN), eq(haircut.serviceId()), any())).thenReturn(haircut);

        mockMvc.perform(asAdmin(put("/api/v1/services/{id}", haircut.serviceId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Haircut"));
    }

    @Test
    void putService_unknownService_returns404() throws Exception {
        UUID unknownId = UUID.randomUUID();
        when(catalogService.updateService(eq(ADMIN), eq(unknownId), any()))
                .thenThrow(new NotFoundException("error.service.notFound"));

        mockMvc.perform(asAdmin(put("/api/v1/services/{id}", unknownId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This service was not found."));
    }

    @Test
    void deleteService_returns204AndDeactivatesTheService() throws Exception {
        mockMvc.perform(asAdmin(delete("/api/v1/services/{id}", haircut.serviceId())))
                .andExpect(status().isNoContent());

        verify(catalogService).deactivateService(ADMIN, haircut.serviceId());
    }

    @Test
    void deleteService_withInvalidId_returns422() throws Exception {
        mockMvc.perform(asAdmin(delete("/api/v1/services/not-a-uuid")))
                .andExpect(status().isUnprocessableEntity());
        verifyNoInteractions(catalogService);
    }
}