package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.businesslayer.CatalogService;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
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

    @Test
    void getServices_returnsTheActiveServices() throws Exception {
        when(catalogService.getActiveServices(null)).thenReturn(List.of(haircut));

        mockMvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Haircut"))
                .andExpect(jsonPath("$[0].category").value("HAIRCUT"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void getAllServices_alsoReturnsHiddenServices() throws Exception {
        when(catalogService.getAllServices()).thenReturn(List.of(colour, haircut));

        mockMvc.perform(get("/api/v1/services/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Colour treatment"))
                .andExpect(jsonPath("$[0].active").value(false));
    }

    @Test
    void postService_withValidBody_returns201() throws Exception {
        when(catalogService.addService(any())).thenReturn(haircut);

        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serviceId").value(haircut.serviceId().toString()));

        verify(catalogService).addService(new ServiceRequestModel("Haircut and Beard",
                "Full cut plus beard shape-up", ServiceCategoryEnum.PACKAGE, 60, new BigDecimal("50.00"), true));
    }

    @Test
    void postService_withMissingFields_returns422WithAnErrorForEachField() throws Exception {
        mockMvc.perform(post("/api/v1/services")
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

    // SEC-01: text is cleaned before it is validated, so markup never reaches the service.
    @Test
    void postService_removesHtmlFromTheTextBeforeSaving() throws Exception {
        when(catalogService.addService(any())).thenReturn(haircut);

        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY
                                .replace("Haircut and Beard", "<b>Fade</b> & Beard<img src=x onerror=alert(1)>")
                                .replace("Full cut plus beard shape-up", " Full cut <script>alert(1)</script>")))
                .andExpect(status().isCreated());

        verify(catalogService).addService(new ServiceRequestModel("Fade & Beard",
                "Full cut", ServiceCategoryEnum.PACKAGE, 60, new BigDecimal("50.00"), true));
    }

    @Test
    void postService_withANameThatIsOnlyAScript_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("Haircut and Beard", "<script>alert(1)</script>")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.name").value("Service name is required."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_withPriceWithThreeDecimals_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("50.00", "50.005")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_withUnknownCategory_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("PACKAGE", "PROMO")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void postService_inFrench_returnsTheMessagesInFrench() throws Exception {
        mockMvc.perform(post("/api/v1/services")
                        .header("Accept-Language", "fr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("\"Haircut and Beard\"", "\"\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Certains champs sont invalides."))
                .andExpect(jsonPath("$.fieldErrors.name").value("Le nom du service est obligatoire."));
    }

    @Test
    void putService_withValidBody_returns200() throws Exception {
        when(catalogService.updateService(eq(haircut.serviceId()), any())).thenReturn(haircut);

        mockMvc.perform(put("/api/v1/services/{id}", haircut.serviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Haircut"));
    }

    @Test
    void putService_unknownService_returns404() throws Exception {
        UUID unknownId = UUID.randomUUID();
        when(catalogService.updateService(eq(unknownId), any()))
                .thenThrow(new NotFoundException("error.service.notFound"));

        mockMvc.perform(put("/api/v1/services/{id}", unknownId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This service was not found."));
    }

    @Test
    void deleteService_returns204AndDeactivatesTheService() throws Exception {
        mockMvc.perform(delete("/api/v1/services/{id}", haircut.serviceId()))
                .andExpect(status().isNoContent());

        verify(catalogService).deactivateService(haircut.serviceId());
    }

    @Test
    void deleteService_withInvalidId_returns422() throws Exception {
        mockMvc.perform(delete("/api/v1/services/not-a-uuid"))
                .andExpect(status().isUnprocessableEntity());
        verifyNoInteractions(catalogService);
    }

    @Test
    void getServices_includesTheBadgeAndPriceFrom() throws Exception {
        ServiceResponseModel colourFrom = new ServiceResponseModel(UUID.randomUUID(), "Colour treatment",
                "Price set at consultation", ServiceCategoryEnum.COLOUR, 90, new BigDecimal("60.00"), true,
                "New", true);
        when(catalogService.getActiveServices(null)).thenReturn(List.of(colourFrom, haircut));

        mockMvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].badge").value("New"))
                .andExpect(jsonPath("$[0].priceFrom").value(true))
                .andExpect(jsonPath("$[1].badge").isEmpty())
                .andExpect(jsonPath("$[1].priceFrom").value(false));
    }

    @Test
    void addService_withATooLongBadge_returns422WithTheBadgeField() throws Exception {
        String body = """
                {"name":"Haircut","description":"Clipper","category":"HAIRCUT",
                 "durationMinutes":45,"price":35.00,"active":true,"badge":"%s","priceFrom":false}
                """.formatted("x".repeat(21));

        mockMvc.perform(post("/api/v1/services").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.badge").value("Badge must be at most 20 characters."));
        verifyNoInteractions(catalogService);
    }

    @Test
    void getServices_withACategory_passesItOn() throws Exception {
        when(catalogService.getActiveServices(ServiceCategoryEnum.HAIRCUT)).thenReturn(List.of(haircut));

        mockMvc.perform(get("/api/v1/services").param("category", "HAIRCUT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Haircut"));
    }

    @Test
    void getService_returnsTheServiceOr404() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(catalogService.getActiveService(haircut.serviceId())).thenReturn(haircut);
        when(catalogService.getActiveService(unknown)).thenThrow(new NotFoundException("error.service.notFound"));

        mockMvc.perform(get("/api/v1/services/" + haircut.serviceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Haircut"));
        mockMvc.perform(get("/api/v1/services/" + unknown))
                .andExpect(status().isNotFound());
    }
}
