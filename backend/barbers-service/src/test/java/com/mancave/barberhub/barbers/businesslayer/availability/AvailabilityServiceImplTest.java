package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberIdentifier;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.TimeOff;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.TimeOffRepository;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDayRepository;
import com.mancave.barberhub.barbers.domainclientlayer.EmployeeDependenciesClient;
import com.mancave.barberhub.barbers.domainclientlayer.ShopHoursClient;
import com.mancave.barberhub.barbers.domainclientlayer.ShopHoursClient.ShopDay;
import com.mancave.barberhub.barbers.presentationlayer.availability.AvailabilityResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WeeklyHoursRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WorkingDayDTO;
import com.mancave.barberhub.barbers.utils.exceptions.AvailabilityValidationException;
import com.mancave.barberhub.barbers.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplTest {

    private static final UUID BARBER_ID = UUID.fromString("00000000-0000-4000-8000-000000000010");
    private static final LocalTime TEN = LocalTime.of(10, 0);
    private static final LocalTime SEVEN_PM = LocalTime.of(19, 0);

    @Mock
    private BarberRepository barberRepository;

    @Mock
    private WorkingDayRepository workingDayRepository;

    @Mock
    private TimeOffRepository timeOffRepository;

    @Mock
    private ShopHoursClient shopHoursClient;

    @Mock
    private AppointmentConflictChecker conflictChecker;

    @Mock
    private EmployeeDependenciesClient employeeDependenciesClient;

    private AvailabilityServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AvailabilityServiceImpl(barberRepository, workingDayRepository, timeOffRepository,
                shopHoursClient, conflictChecker, new TransactionTemplate(mock(PlatformTransactionManager.class)),
                employeeDependenciesClient);
        LocaleContextHolder.setLocale(Locale.ENGLISH);
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    private static List<ShopDay> shopWeek() {
        List<ShopDay> week = new ArrayList<>();
        IntStream.rangeClosed(1, 5).forEach(day -> week.add(new ShopDay(day, TEN, SEVEN_PM, false)));
        week.add(new ShopDay(6, TEN, LocalTime.of(18, 0), false));
        week.add(new ShopDay(7, null, null, true));
        return week;
    }

    private static WorkingDayDTO working(int day, LocalTime start, LocalTime end) {
        return new WorkingDayDTO(day, true, start, end, null, null);
    }

    private static List<WorkingDayDTO> weekWith(WorkingDayDTO changed) {
        List<WorkingDayDTO> days = new ArrayList<>();
        for (int day = 1; day <= 7; day++) {
            days.add(day == changed.dayOfWeek() ? changed : WorkingDayDTO.dayOff(day));
        }
        return days;
    }

    private void barberExists() {
        when(barberRepository.existsById(new BarberIdentifier(BARBER_ID))).thenReturn(true);
    }

    private void barberMissing() {
        when(barberRepository.existsById(new BarberIdentifier(BARBER_ID))).thenReturn(false);
    }

    private static LocalDate today() {
        return LocalDate.now(AvailabilityServiceImpl.SHOP_ZONE);
    }

    @Test
    void findBarberIdByAuth0UserId_returnsTheLinkedBarber() {
        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco")).thenReturn(Optional.of(BARBER_ID));
        Barber barber = mock(Barber.class);
        when(barber.isActive()).thenReturn(true);
        when(barber.getBarberId()).thenReturn(BARBER_ID);
        when(barberRepository.findById(new BarberIdentifier(BARBER_ID))).thenReturn(Optional.of(barber));
        assertThat(service.findBarberIdByAuth0UserId("auth0|marco")).isEqualTo(BARBER_ID);
    }

    @Test
    void findBarberIdByAuth0UserId_withoutProfile_isNotFound() {
        when(employeeDependenciesClient.findLinkedBarberId("auth0|unknown")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findBarberIdByAuth0UserId("auth0|unknown"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.availability.profileNotFound");
        verifyNoInteractions(barberRepository);
    }

    @Test
    void findBarberIdByAuth0UserId_missingLinkedBarber_isNotFound() {
        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco")).thenReturn(Optional.of(BARBER_ID));
        when(barberRepository.findById(new BarberIdentifier(BARBER_ID))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findBarberIdByAuth0UserId("auth0|marco"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findBarberIdByAuth0UserId_inactiveLinkedBarber_isNotFound() {
        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco")).thenReturn(Optional.of(BARBER_ID));
        Barber barber = mock(Barber.class);
        when(barber.isActive()).thenReturn(false);
        when(barberRepository.findById(new BarberIdentifier(BARBER_ID))).thenReturn(Optional.of(barber));
        assertThatThrownBy(() -> service.findBarberIdByAuth0UserId("auth0|marco"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.availability.profileNotFound");
    }

    @Test
    void findBarberIdByAuth0UserId_withoutSubject_isNotFound() {
        assertThatThrownBy(() -> service.findBarberIdByAuth0UserId(null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.findBarberIdByAuth0UserId("  ")).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(barberRepository, employeeDependenciesClient);
    }

    @Test
    void getAvailability_returnsSevenDaysAndUpcomingTimeOff() {
        barberExists();
        when(workingDayRepository.findAllByBarberId(BARBER_ID))
                .thenReturn(List.of(new WorkingDay(BARBER_ID, 2, TEN, SEVEN_PM, LocalTime.of(13, 0),
                        LocalTime.of(13, 30))));
        TimeOff timeOff = new TimeOff(BARBER_ID, today().plusDays(3), today().plusDays(3), null, null, "Dentist");
        when(timeOffRepository.findAllByBarberIdAndEndDateGreaterThanEqualOrderByStartDate(BARBER_ID, today()))
                .thenReturn(List.of(timeOff));

        AvailabilityResponseDTO response = service.getAvailability(BARBER_ID);

        assertThat(response.barberId()).isEqualTo(BARBER_ID);
        assertThat(response.weeklyHours()).hasSize(7);
        assertThat(response.weeklyHours().get(0).working()).isFalse();
        assertThat(response.weeklyHours().get(1))
                .isEqualTo(new WorkingDayDTO(2, true, TEN, SEVEN_PM, LocalTime.of(13, 0), LocalTime.of(13, 30)));
        assertThat(response.timeOff()).singleElement().satisfies(item -> {
            assertThat(item.fullDay()).isTrue();
            assertThat(item.reason()).isEqualTo("Dentist");
        });
    }

    @Test
    void getAvailability_unknownBarber_isNotFound() {
        barberMissing();

        assertThatThrownBy(() -> service.getAvailability(BARBER_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.availability.barberNotFound");
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateWeeklyHours_replacesTheWeekWithWorkingDaysOnly() {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(shopWeek());
        List<WorkingDayDTO> days = new ArrayList<>(weekWith(
                new WorkingDayDTO(1, true, TEN, SEVEN_PM, LocalTime.of(13, 0), LocalTime.of(13, 30))));
        days.set(2, new WorkingDayDTO(3, false, LocalTime.of(5, 0), LocalTime.of(4, 0), null, null));

        service.updateWeeklyHours(BARBER_ID, new WeeklyHoursRequestDTO(days));

        ArgumentCaptor<List<WorkingDay>> saved = ArgumentCaptor.forClass(List.class);
        verify(workingDayRepository).deleteAllForBarber(BARBER_ID);
        verify(workingDayRepository).saveAll(saved.capture());
        assertThat(saved.getValue()).singleElement().satisfies(day -> {
            assertThat(day.getDayOfWeek()).isEqualTo(1);
            assertThat(day.getBreakStart()).isEqualTo(LocalTime.of(13, 0));
        });
    }

    @Test
    void updateWeeklyHours_acceptsHoursEqualToShopHours() {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(shopWeek());

        service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(6, TEN, LocalTime.of(18, 0)))));

        verify(workingDayRepository).deleteAllForBarber(BARBER_ID);
    }

    @Test
    void updateWeeklyHours_unknownBarber_isNotFound() {
        barberMissing();

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(1, TEN, SEVEN_PM)))))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(shopHoursClient);
    }

    @Test
    void updateWeeklyHours_withARepeatedDay_isRejected() {
        barberExists();
        List<WorkingDayDTO> days = new ArrayList<>(weekWith(working(1, TEN, SEVEN_PM)));
        days.set(6, WorkingDayDTO.dayOff(1));

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID, new WeeklyHoursRequestDTO(days)))
                .isInstanceOf(AvailabilityValidationException.class)
                .hasMessage("error.availability.days");
        verifyNoInteractions(shopHoursClient);
    }

    static Stream<Arguments> invalidDays() {
        return Stream.of(
                Arguments.of(working(1, null, SEVEN_PM), "error.availability.timeRange",
                        new Object[]{"Monday"}),
                Arguments.of(working(1, TEN, null), "error.availability.timeRange", new Object[]{"Monday"}),
                Arguments.of(working(1, SEVEN_PM, TEN), "error.availability.timeRange", new Object[]{"Monday"}),
                Arguments.of(working(1, TEN, TEN), "error.availability.timeRange", new Object[]{"Monday"}),
                Arguments.of(working(7, TEN, LocalTime.of(15, 0)), "error.availability.shopClosed",
                        new Object[]{"Sunday"}),
                Arguments.of(working(6, TEN, SEVEN_PM), "error.availability.outsideShopHours",
                        new Object[]{"Saturday", "10:00", "18:00"}),
                Arguments.of(working(1, LocalTime.of(9, 0), SEVEN_PM), "error.availability.outsideShopHours",
                        new Object[]{"Monday", "10:00", "19:00"}),
                Arguments.of(new WorkingDayDTO(1, true, TEN, SEVEN_PM, LocalTime.of(13, 0), null),
                        "error.availability.break", new Object[]{"Monday"}),
                Arguments.of(new WorkingDayDTO(1, true, TEN, SEVEN_PM, null, LocalTime.of(13, 0)),
                        "error.availability.break", new Object[]{"Monday"}),
                Arguments.of(new WorkingDayDTO(1, true, TEN, SEVEN_PM, LocalTime.of(14, 0), LocalTime.of(13, 0)),
                        "error.availability.break", new Object[]{"Monday"}),
                Arguments.of(new WorkingDayDTO(1, true, TEN, SEVEN_PM, LocalTime.of(9, 0), LocalTime.of(10, 30)),
                        "error.availability.break", new Object[]{"Monday"}),
                Arguments.of(new WorkingDayDTO(1, true, TEN, SEVEN_PM, LocalTime.of(18, 30), LocalTime.of(19, 30)),
                        "error.availability.break", new Object[]{"Monday"})
        );
    }

    @ParameterizedTest
    @MethodSource("invalidDays")
    void updateWeeklyHours_invalidDay_isRejectedWithAClearMessage(WorkingDayDTO day, String key, Object[] args) {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(shopWeek());

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID, new WeeklyHoursRequestDTO(weekWith(day))))
                .isInstanceOfSatisfying(AvailabilityValidationException.class, ex -> {
                    assertThat(ex.getMessage()).isEqualTo(key);
                    assertThat(ex.getArguments()).containsExactly(args);
                });
        verify(workingDayRepository, never()).deleteAllForBarber(any());
    }

    @Test
    void updateWeeklyHours_dayMissingFromShopHours_isTreatedAsClosed() {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(List.of(new ShopDay(2, TEN, SEVEN_PM, false)));

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(1, TEN, SEVEN_PM)))))
                .hasMessage("error.availability.shopClosed");
    }

    @Test
    void updateWeeklyHours_shopDayWithoutTimes_isTreatedAsClosed() {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(List.of(new ShopDay(1, TEN, null, false)));

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(1, TEN, SEVEN_PM)))))
                .hasMessage("error.availability.shopClosed");
    }

    @Test
    void updateWeeklyHours_shopDayWithoutOpeningTime_isTreatedAsClosed() {
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(List.of(new ShopDay(1, null, SEVEN_PM, false)));

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(1, TEN, SEVEN_PM)))))
                .hasMessage("error.availability.shopClosed");
    }

    @Test
    void updateWeeklyHours_namesTheDayInTheUsersLanguage() {
        LocaleContextHolder.setLocale(Locale.FRENCH);
        barberExists();
        when(shopHoursClient.getWeeklyHours()).thenReturn(shopWeek());

        assertThatThrownBy(() -> service.updateWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(6, TEN, SEVEN_PM)))))
                .isInstanceOfSatisfying(AvailabilityValidationException.class,
                        ex -> assertThat(ex.getArguments()[0]).isEqualTo("samedi"));
    }

    @Test
    void checkWeeklyHours_returnsTheCheckerCount() {
        barberExists();
        List<WorkingDayDTO> days = weekWith(working(1, TEN, SEVEN_PM));
        when(conflictChecker.countAppointmentsOutsideWeeklyHours(BARBER_ID, days)).thenReturn(2);

        assertThat(service.checkWeeklyHours(BARBER_ID, new WeeklyHoursRequestDTO(days)).affectedAppointments())
                .isEqualTo(2);
    }

    @Test
    void checkWeeklyHours_unknownBarber_isNotFound() {
        barberMissing();

        assertThatThrownBy(() -> service.checkWeeklyHours(BARBER_ID,
                new WeeklyHoursRequestDTO(weekWith(working(1, TEN, SEVEN_PM)))))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(conflictChecker);
    }

    @Test
    void addTimeOff_fullDay_dropsHoursAndTrimsTheReason() {
        barberExists();
        when(timeOffRepository.save(any(TimeOff.class))).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDate start = today().plusDays(10);

        TimeOffResponseDTO response = service.addTimeOff(BARBER_ID, new TimeOffRequestDTO(start,
                start.plusDays(2), true, TEN, SEVEN_PM, "  Holidays  "));

        assertThat(response.timeOffId()).isNotNull();
        assertThat(response.fullDay()).isTrue();
        assertThat(response.startTime()).isNull();
        assertThat(response.endTime()).isNull();
        assertThat(response.reason()).isEqualTo("Holidays");
        assertThat(response.endDate()).isEqualTo(start.plusDays(2));
    }

    @Test
    void addTimeOff_withHoursOnOneDay_keepsTheHours() {
        barberExists();
        when(timeOffRepository.save(any(TimeOff.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TimeOffResponseDTO response = service.addTimeOff(BARBER_ID, new TimeOffRequestDTO(today(), today(),
                false, LocalTime.of(14, 0), LocalTime.of(16, 0), "   "));

        assertThat(response.fullDay()).isFalse();
        assertThat(response.startTime()).isEqualTo(LocalTime.of(14, 0));
        assertThat(response.reason()).isNull();
    }

    @Test
    void addTimeOff_withoutReason_storesNoReason() {
        barberExists();
        when(timeOffRepository.save(any(TimeOff.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TimeOffResponseDTO response = service.addTimeOff(BARBER_ID,
                new TimeOffRequestDTO(today(), today(), true, null, null, null));

        assertThat(response.reason()).isNull();
    }

    static Stream<Arguments> invalidTimeOff() {
        LocalDate day = LocalDate.now(AvailabilityServiceImpl.SHOP_ZONE).plusDays(5);
        return Stream.of(
                Arguments.of(new TimeOffRequestDTO(day, day.minusDays(1), true, null, null, null),
                        "error.timeOff.dateRange"),
                Arguments.of(new TimeOffRequestDTO(day.minusDays(30), day, true, null, null, null),
                        "error.timeOff.past"),
                Arguments.of(new TimeOffRequestDTO(day, day, false, null, SEVEN_PM, null), "error.timeOff.hours"),
                Arguments.of(new TimeOffRequestDTO(day, day, false, TEN, null, null), "error.timeOff.hours"),
                Arguments.of(new TimeOffRequestDTO(day, day, false, SEVEN_PM, TEN, null), "error.timeOff.hours"),
                Arguments.of(new TimeOffRequestDTO(day, day.plusDays(1), false, TEN, SEVEN_PM, null),
                        "error.timeOff.hours")
        );
    }

    @ParameterizedTest
    @MethodSource("invalidTimeOff")
    void addTimeOff_invalidRequest_isRejected(TimeOffRequestDTO request, String key) {
        barberExists();

        assertThatThrownBy(() -> service.addTimeOff(BARBER_ID, request))
                .isInstanceOf(AvailabilityValidationException.class)
                .hasMessage(key);
        verify(timeOffRepository, never()).save(any());
    }

    @Test
    void addTimeOff_unknownBarber_isNotFound() {
        barberMissing();

        assertThatThrownBy(() -> service.addTimeOff(BARBER_ID,
                new TimeOffRequestDTO(today(), today(), true, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void checkTimeOff_returnsTheCheckerCount() {
        barberExists();
        TimeOffRequestDTO request = new TimeOffRequestDTO(today(), today(), true, null, null, null);
        when(conflictChecker.countAppointmentsDuringTimeOff(BARBER_ID, request)).thenReturn(0);

        assertThat(service.checkTimeOff(BARBER_ID, request).affectedAppointments()).isZero();
    }

    @Test
    void checkTimeOff_unknownBarber_isNotFound() {
        barberMissing();

        assertThatThrownBy(() -> service.checkTimeOff(BARBER_ID,
                new TimeOffRequestDTO(today(), today(), true, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void removeTimeOff_deletesTheBarbersOwnEntry() {
        TimeOff timeOff = new TimeOff(BARBER_ID, today(), today(), null, null, null);
        when(timeOffRepository.findByTimeOffIdAndBarberId(timeOff.getTimeOffId(), BARBER_ID))
                .thenReturn(Optional.of(timeOff));

        service.removeTimeOff(BARBER_ID, timeOff.getTimeOffId());

        verify(timeOffRepository).delete(timeOff);
    }

    @Test
    void removeTimeOff_ofAnotherBarber_isNotFound() {
        UUID timeOffId = UUID.randomUUID();
        when(timeOffRepository.findByTimeOffIdAndBarberId(timeOffId, BARBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeTimeOff(BARBER_ID, timeOffId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.timeOff.notFound");
        verify(timeOffRepository, never()).delete(any());
    }

    @Test
    void noAppointmentConflictChecker_alwaysReportsNone() {
        NoAppointmentConflictChecker checker = new NoAppointmentConflictChecker();

        assertThat(checker.countAppointmentsOutsideWeeklyHours(BARBER_ID, List.of())).isZero();
        assertThat(checker.countAppointmentsDuringTimeOff(BARBER_ID,
                new TimeOffRequestDTO(today(), today(), true, null, null, null))).isZero();
    }
}
