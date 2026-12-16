package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.businesslayer.BarberAccountProvisioningService;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class InternalBarberAccountControllerTest {
    private final BarberAccountProvisioningService service = mock(BarberAccountProvisioningService.class);
    private final UUID barberId = UUID.randomUUID();
    private final InternalBarberAccountController.Request request = new InternalBarberAccountController.Request(
            barberId, "employee@example.com", "Test", "Barber", LanguageEnum.EN);

    @Test
    void resolvesOnlyWithInternalKeyAndExistingLink() {
        var controller = new InternalBarberAccountController(service, "test-key");
        var lookup = new InternalBarberAccountController.ProfileLookup("auth0|employee");
        assertEquals(403, controller.resolve(null, lookup).getStatusCode().value());
        assertEquals(403, controller.resolve("wrong", lookup).getStatusCode().value());
        assertEquals(503, new InternalBarberAccountController(service, "")
                .resolve("", lookup).getStatusCode().value());
        verifyNoInteractions(service);
        when(service.findLinkedBarberId("auth0|employee")).thenReturn(Optional.of(barberId));
        var response = controller.resolve("test-key", lookup);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(new InternalBarberAccountController.ProfileLink(barberId), response.getBody());
        when(service.findLinkedBarberId("auth0|employee")).thenReturn(Optional.empty());
        assertEquals(404, controller.resolve("test-key", lookup).getStatusCode().value());
    }

    @Test
    void refusesMissingOrIncorrectKey() {
        var controller = new InternalBarberAccountController(service, "test-key");
        assertEquals(403, controller.provision(null, request).getStatusCode().value());
        assertEquals(403, controller.provision("wrong", request).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void failsClosedWhenNotConfigured() {
        assertEquals(503, new InternalBarberAccountController(service, "").provision("", request).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void provisionsOnlyWithValidInternalKey() {
        var result = new BarberAccountProvisioningService.Result(UUID.randomUUID(), true);
        when(service.provision(barberId, "employee@example.com", "Test", "Barber", LanguageEnum.EN)).thenReturn(result);
        var response = new InternalBarberAccountController(service, "test-key").provision("test-key", request);
        assertEquals(201, response.getStatusCode().value());
        assertEquals(result, response.getBody());
    }
}
