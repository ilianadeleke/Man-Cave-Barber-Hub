
package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.*;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDayRepository;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;
import com.mancave.barberhub.barbers.utils.exceptions.DuplicateBarberException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;


@ExtendWith(MockitoExtension.class)
class BarberServiceImplTest {

    @Mock
    private BarberRepository barberRepository;

    @Mock
    private WorkingDayRepository workingDayRepository;

    private BarberServiceImpl barberService;

    private ValidatorFactory validatorFactory;

    private final UUID serviceId = UUID.randomUUID();

    @BeforeEach
    void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        barberService = new BarberServiceImpl(
                barberRepository,
                validatorFactory.getValidator(),
                workingDayRepository
        );
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    private EmployeeFormDTO createEmployeeForm(
            String firstName,
            String email,
            String barberPercentage,
            String shopPercentage,
            String role,
            Set<UUID> services
    ) {

        return new EmployeeFormDTO(
                firstName,
                "Tremblay",
                email,
                "5145550100",
                role,
                new BigDecimal(barberPercentage),
                new BigDecimal(shopPercentage),
                BarberStatusEnum.ACTIVE,
                "Experienced barber",
                null,
                services
        );
    }

    private EmployeeFormDTO validEmployeeForm() {

        return createEmployeeForm(
                "Leo",
                "leo@example.com",
                "60",
                "40",
                "BARBER",
                Set.of(serviceId)
        );
    }

    @Test
    void shouldAddBarberSuccessfully() {

        when(barberRepository.save(any(Barber.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        Barber result =
                barberService.addBarber(validEmployeeForm());

        assertNotNull(result);
        assertNotNull(result.getBarberId());

        assertEquals("Leo", result.getFirstName());
        assertEquals("Tremblay", result.getLastName());

        assertEquals(
                "leo@example.com",
                result.getContactInfo().getEmail()
        );

        assertEquals(
                BarberStatusEnum.ACTIVE,
                result.getBarberStatus()
        );

        assertEquals(
                new BigDecimal("60.00"),
                result.getCommissionRate()
                        .getBarberPercentage()
        );

        assertTrue(
                result.getServiceIds().contains(serviceId)
        );

        verify(barberRepository, times(1))
                .save(any(Barber.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void aNewBarberStartsWithTheShopsUsualWeek() {
        when(barberRepository.save(any(Barber.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Barber result = barberService.addBarber(validEmployeeForm());

        ArgumentCaptor<List<WorkingDay>> week = ArgumentCaptor.forClass(List.class);
        verify(workingDayRepository).saveAll(week.capture());
        assertThat(week.getValue())
                .hasSize(6)
                .allSatisfy(day -> assertThat(day.getBarberId()).isEqualTo(result.getBarberId()));
    }

    @Test
    void shouldRejectDuplicateEmail() {

        when(barberRepository
                .existsByContactInfo_EmailIgnoreCase(
                        "leo@example.com"
                ))
                .thenReturn(true);

        assertThrows(
                DuplicateBarberException.class,
                () -> barberService.addBarber(
                        validEmployeeForm()
                )
        );

        verify(barberRepository, never())
                .save(any(Barber.class));
    }

    @Test
    void shouldRejectInvalidEmail() {

        EmployeeFormDTO form = createEmployeeForm(
                "Leo",
                "invalid-email",
                "60",
                "40",
                "BARBER",
                Set.of(serviceId)
        );

        assertThrows(
                InvalidInputException.class,
                () -> barberService.addBarber(form)
        );

        verifyNoInteractions(barberRepository);
    }

    @Test
    void shouldRejectBlankFirstName() {

        EmployeeFormDTO form = createEmployeeForm(
                "",
                "leo@example.com",
                "60",
                "40",
                "BARBER",
                Set.of(serviceId)
        );

        assertThrows(
                InvalidInputException.class,
                () -> barberService.addBarber(form)
        );

        verifyNoInteractions(barberRepository);
    }

    @Test
    void shouldRejectInvalidCommissionTotal() {

        EmployeeFormDTO form = createEmployeeForm(
                "Leo",
                "leo@example.com",
                "60",
                "30",
                "BARBER",
                Set.of(serviceId)
        );

        assertThrows(
                InvalidInputException.class,
                () -> barberService.addBarber(form)
        );

        verifyNoInteractions(barberRepository);
    }

    @Test
    void shouldRejectEmptyServices() {

        EmployeeFormDTO form = createEmployeeForm(
                "Leo",
                "leo@example.com",
                "60",
                "40",
                "BARBER",
                Set.of()
        );

        assertThrows(
                InvalidInputException.class,
                () -> barberService.addBarber(form)
        );

        verifyNoInteractions(barberRepository);
    }

    @Test
    void shouldRejectUnsupportedEmployeeRole() {

        EmployeeFormDTO form = createEmployeeForm(
                "Leo",
                "leo@example.com",
                "60",
                "40",
                "CUSTOMER",
                Set.of(serviceId)
        );

        assertThrows(
                InvalidInputException.class,
                () -> barberService.addBarber(form)
        );

        verifyNoInteractions(barberRepository);
    }

    @Test
    void shouldNormalizeEmailBeforeSaving() {

        EmployeeFormDTO form = createEmployeeForm(
                "Leo",
                "LEO@EXAMPLE.COM",
                "60",
                "40",
                "BARBER",
                Set.of(serviceId)
        );

        when(barberRepository.save(any(Barber.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        Barber result = barberService.addBarber(form);

        assertEquals(
                "leo@example.com",
                result.getContactInfo().getEmail()
        );

        verify(barberRepository)
                .existsByContactInfo_EmailIgnoreCase(
                        "leo@example.com"
                );
    }

    @Test
    void activeBarbers_withService_usesTheFilteredQuery() {
        UUID haircut = UUID.randomUUID();
        when(barberRepository.findAllByBarberStatusAndServiceIdsContainingOrderByFirstNameAscLastNameAsc(BarberStatusEnum.ACTIVE, haircut))
                .thenReturn(List.of(activeBarber()));

        assertThat(barberService.getActiveBarbers(haircut)).hasSize(1);
        verify(barberRepository, never()).findAllByBarberStatusOrderByFirstNameAscLastNameAsc(any());
    }

    @Test
    void activeBarbers_withoutService_returnsAllActive() {
        when(barberRepository.findAllByBarberStatusOrderByFirstNameAscLastNameAsc(BarberStatusEnum.ACTIVE)).thenReturn(List.of(activeBarber()));
        assertThat(barberService.getActiveBarbers(null)).hasSize(1);
    }
    private Barber activeBarber() {
        return new Barber(
                "Leo",
                "Martin",
                new BarberContactInfo("leo@example.com", "514-555-0100"),
                new CommissionRate(new BigDecimal("60"), new BigDecimal("40")),
                BarberStatusEnum.ACTIVE,
                "Fades and beard trims",
                null,
                Set.of(serviceId)
        );
    }

}
