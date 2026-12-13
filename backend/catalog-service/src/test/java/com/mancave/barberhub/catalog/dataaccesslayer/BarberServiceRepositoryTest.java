package com.mancave.barberhub.catalog.dataaccesslayer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BarberServiceRepositoryTest {

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @BeforeEach
    void setUp() {
        barberServiceRepository.deleteAll();
    }

    private BarberService save(String name, boolean active) {
        return barberServiceRepository.saveAndFlush(BarberService.create(name, "Description of " + name,
                ServiceCategoryEnum.HAIRCUT, 30, new BigDecimal("25.00"), active));
    }

    @Test
    void save_thenFindById_returnsTheSameService() {
        BarberService saved = barberServiceRepository.saveAndFlush(BarberService.create("Curls",
                "Curl definition and styling", ServiceCategoryEnum.OTHER, 120, new BigDecimal("120.00"), true));

        BarberService found = barberServiceRepository.findById(saved.getServiceId()).orElseThrow();

        assertThat(found.getName()).isEqualTo("Curls");
        assertThat(found.getDescription()).isEqualTo("Curl definition and styling");
        assertThat(found.getCategory()).isEqualTo(ServiceCategoryEnum.OTHER);
        assertThat(found.getDurationMinutes()).isEqualTo(120);
        assertThat(found.getPrice()).isEqualByComparingTo("120.00");
        assertThat(found.isActive()).isTrue();
    }

    @Test
    void findAllByActiveTrueOrderByNameAsc_returnsOnlyActiveServicesSortedByName() {
        save("Senior cut", true);
        save("Colour treatment", false);
        save("Kids cut", true);

        assertThat(barberServiceRepository.findAllByActiveTrueOrderByNameAsc())
                .extracting(BarberService::getName)
                .containsExactly("Kids cut", "Senior cut");
    }

    @Test
    void findAllByOrderByNameAsc_alsoReturnsHiddenServices() {
        save("Senior cut", true);
        save("Colour treatment", false);

        assertThat(barberServiceRepository.findAllByOrderByNameAsc())
                .extracting(BarberService::getName)
                .containsExactly("Colour treatment", "Senior cut");
    }

<<<<<<< HEAD
    // SEC-01: JPA sends values as bound parameters, never inside the SQL text, so SQL typed in a field
    // is saved as plain text and runs nothing.
    @Test
    void save_withSqlInTheName_storesItAsTextAndRunsNothing() {
        String attack = "Fade'); DROP TABLE barber_services; --";
        save("Haircut", true);

        BarberService saved = save(attack, true);

        assertThat(barberServiceRepository.findById(saved.getServiceId()).orElseThrow().getName()).isEqualTo(attack);
        assertThat(barberServiceRepository.count()).isEqualTo(2);
    }

=======
>>>>>>> b379da8e5bad62a0ed3134a4acaa095e4db085d7
    @Test
    void deactivate_keepsTheServiceInTheDatabase() {
        BarberService service = save("Haircut", true);

        service.deactivate();
        barberServiceRepository.saveAndFlush(service);

        BarberService found = barberServiceRepository.findById(service.getServiceId()).orElseThrow();
        assertThat(found.isActive()).isFalse();
        assertThat(barberServiceRepository.count()).isEqualTo(1);
    }
}