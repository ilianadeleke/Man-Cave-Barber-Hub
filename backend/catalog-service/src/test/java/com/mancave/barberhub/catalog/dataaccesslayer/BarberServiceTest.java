package com.mancave.barberhub.catalog.dataaccesslayer;

import com.mancave.barberhub.catalog.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BarberServiceTest {

    private static BarberService haircut() {
        return BarberService.create("Haircut", "Clipper or scissors, wash included",
                ServiceCategoryEnum.HAIRCUT, 45, new BigDecimal("35.00"), true);
    }

    @Test
    void create_withValidData_trimsTheTextAndKeepsTwoDecimals() {
        BarberService service = BarberService.create("  Haircut ", " Clipper or scissors ",
                ServiceCategoryEnum.HAIRCUT, 45, new BigDecimal("35"), true);

        assertThat(service.getServiceId()).isNotNull();
        assertThat(service.getName()).isEqualTo("Haircut");
        assertThat(service.getDescription()).isEqualTo("Clipper or scissors");
        assertThat(service.getCategory()).isEqualTo(ServiceCategoryEnum.HAIRCUT);
        assertThat(service.getDurationMinutes()).isEqualTo(45);
        assertThat(service.getPrice()).isEqualTo(new BigDecimal("35.00"));
        assertThat(service.isActive()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void create_withBlankName_throws(String name) {
        assertThatThrownBy(() -> BarberService.create(name, "Trim", ServiceCategoryEnum.BEARD, 30,
                new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.name.required");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void create_withBlankDescription_throws(String description) {
        assertThatThrownBy(() -> BarberService.create("Beard cut", description, ServiceCategoryEnum.BEARD, 30,
                new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.description.required");
    }

    @Test
    void create_withNameTooLong_throws() {
        String tooLong = "a".repeat(BarberService.MAX_NAME_LENGTH + 1);

        assertThatThrownBy(() -> BarberService.create(tooLong, "Trim", ServiceCategoryEnum.BEARD, 30,
                new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.name.size");
    }

    @Test
    void create_withoutCategory_throws() {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", null, 30,
                new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.category.required");
    }

    @Test
    void create_withoutDuration_throws() {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD, null,
                new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.durationMinutes.required");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -15})
    void create_withDurationNotPositive_throws(int durationMinutes) {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD,
                durationMinutes, new BigDecimal("30.00"), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.durationMinutes.positive");
    }

    @Test
    void create_withoutPrice_throws() {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD, 30,
                null, true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.price.required");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-5"})
    void create_withPriceNotPositive_throws(String price) {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD, 30,
                new BigDecimal(price), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.price.positive");
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.555", "1000000"})
    void create_withPriceThatDoesNotFit_throws(String price) {
        assertThatThrownBy(() -> BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD, 30,
                new BigDecimal(price), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.price.digits");
    }

    @Test
    void update_changesEveryField() {
        BarberService service = haircut();

        service.update("Haircut and Beard", "Full cut plus beard shape-up", ServiceCategoryEnum.PACKAGE,
                60, new BigDecimal("50.00"), false);

        assertThat(service.getName()).isEqualTo("Haircut and Beard");
        assertThat(service.getDescription()).isEqualTo("Full cut plus beard shape-up");
        assertThat(service.getCategory()).isEqualTo(ServiceCategoryEnum.PACKAGE);
        assertThat(service.getDurationMinutes()).isEqualTo(60);
        assertThat(service.getPrice()).isEqualTo(new BigDecimal("50.00"));
        assertThat(service.isActive()).isFalse();
    }

    @Test
    void update_withInvalidPrice_changesNothing() {
        BarberService service = haircut();

        assertThatThrownBy(() -> service.update("New name", "New text", ServiceCategoryEnum.OTHER, 10,
                BigDecimal.ZERO, false))
                .isInstanceOf(InvalidInputException.class);

        assertThat(service.getName()).isEqualTo("Haircut");
        assertThat(service.isActive()).isTrue();
    }

    @Test
    void deactivate_hidesTheServiceAndKeepsEverythingElse() {
        BarberService service = haircut();

        service.deactivate();

        assertThat(service.isActive()).isFalse();
        assertThat(service.getName()).isEqualTo("Haircut");
        assertThat(service.getPrice()).isEqualTo(new BigDecimal("35.00"));
    }

    @Test
    void updateDisplay_trimsTheBadgeAndKeepsPriceFrom() {
        BarberService service = haircut();

        service.updateDisplay("  Popular ", true);

        assertThat(service.getBadge()).isEqualTo("Popular");
        assertThat(service.isPriceFrom()).isTrue();
    }

    @Test
    void updateDisplay_withABlankBadge_removesIt() {
        BarberService service = haircut();
        service.updateDisplay("Popular", false);

        service.updateDisplay("   ", false);

        assertThat(service.getBadge()).isNull();
    }

    @Test
    void updateDisplay_withATooLongBadge_isRefusedAndChangesNothing() {
        BarberService service = haircut();
        service.updateDisplay("Popular", false);

        assertThatThrownBy(() -> service.updateDisplay("x".repeat(21), true))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.badge.size");
        assertThat(service.getBadge()).isEqualTo("Popular");
        assertThat(service.isPriceFrom()).isFalse();
    }
}
