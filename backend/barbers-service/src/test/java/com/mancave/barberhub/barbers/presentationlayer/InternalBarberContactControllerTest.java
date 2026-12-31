package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberContactInfo;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.dataaccesslayer.CommissionRate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "SHOP02_INTERNAL_KEY=test-internal-key")
@AutoConfigureMockMvc
class InternalBarberContactControllerTest {

    private static final String URL = "/internal/barbers/{barberId}/contact";

    @Autowired private MockMvc mvc;
    @Autowired private BarberRepository repository;
    @MockBean private JwtDecoder jwtDecoder;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    private UUID savedBarber() {
        Barber barber = repository.save(new Barber("Leo", "Tremblay",
                new BarberContactInfo("Leo@Example.com", "5145550100"),
                new CommissionRate(new BigDecimal("60"), new BigDecimal("40")),
                BarberStatusEnum.ACTIVE, null, null, Set.of(UUID.randomUUID())));
        return barber.getBarberIdentifier().getBarberId();
    }

    @Test
    void withTheKey_returnsTheBarbersEmail() throws Exception {
        UUID id = savedBarber();

        mvc.perform(get(URL, id).header("X-Shop02-Key", "test-internal-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(id.toString()))
                .andExpect(jsonPath("$.firstName").value("Leo"))
                .andExpect(jsonPath("$.email").value("leo@example.com"));
    }

    @Test
    void withoutTheKey_isForbidden() throws Exception {
        UUID id = savedBarber();

        mvc.perform(get(URL, id)).andExpect(status().isForbidden());
        mvc.perform(get(URL, id).header("X-Shop02-Key", "wrong")).andExpect(status().isForbidden());
    }

    @Test
    void anUnknownBarber_isNotFound() throws Exception {
        mvc.perform(get(URL, UUID.randomUUID()).header("X-Shop02-Key", "test-internal-key"))
                .andExpect(status().isNotFound());
    }
}
