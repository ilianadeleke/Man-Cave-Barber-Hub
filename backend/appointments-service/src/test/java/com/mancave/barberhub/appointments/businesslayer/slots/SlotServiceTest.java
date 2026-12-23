package com.mancave.barberhub.appointments.businesslayer.slots;

import com.mancave.barberhub.appointments.businesslayer.slots.SlotService.FreeSlot;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopClosedDateRepository;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopHours;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopHoursRepository;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Availability;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.TimeOff;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.WorkingDay;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.presentationlayer.slots.DaySlotsDTO;
import com.mancave.barberhub.appointments.presentationlayer.slots.SlotDTO;
import com.mancave.barberhub.appointments.presentationlayer.slots.SlotsResponseDTO;
import com.mancave.barberhub.appointments.presentationlayer.slots.WeekSlotsResponseDTO;
import com.mancave.barberhub.appointments.presentationlayer.slots.WorkingHoursDTO;
import com.mancave.barberhub.appointments.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SlotServiceTest {

    private static final UUID HAIRCUT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final Barber SAM = new Barber(UUID.fromString("22222222-2222-4222-8222-222222222222"), "Sam", "Fade");
    private static final Barber LEA = new Barber(UUID.fromString("33333333-3333-4333-8333-333333333333"), "Léa", "Curl");
    private static final BigDecimal PRICE = new BigDecimal("35.00");
    // 2027-01-04 is a Monday.
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);
    private static final ZonedDateTime MONDAY_EARLY = MONDAY.atTime(8, 0).atZone(SlotService.SHOP_ZONE);

    @Mock private ShopHoursRepository shopHours;
    @Mock private ShopClosedDateRepository closedDates;
    @Mock private CatalogClient catalog;
    @Mock private BarbersClient barbers;
    @Mock private BookedSlotsProvider bookedSlots;

    @BeforeEach
    void setUp() {
        when(catalog.getService(HAIRCUT)).thenReturn(new CatalogService(HAIRCUT, "Haircut", 30, PRICE));
        when(barbers.getActiveBarbers(HAIRCUT)).thenReturn(List.of(SAM, LEA));
        when(closedDates.existsById(any())).thenReturn(false);
        when(shopHours.findById(1)).thenReturn(Optional.of(new ShopHours(1, time("10:00"), time("19:00"), false)));
        when(shopHours.findById(7)).thenReturn(Optional.of(new ShopHours(7, null, null, true)));
        when(bookedSlots.bookedTimes(any(), any())).thenReturn(List.of());
    }

    private SlotService service(ZonedDateTime now) {
        return new SlotService(shopHours, closedDates, catalog, barbers, bookedSlots,
                Clock.fixed(now.toInstant(), SlotService.SHOP_ZONE));
    }

    private SlotsResponseDTO slots(UUID barberId, LocalDate date) {
        return service(MONDAY_EARLY).findFreeSlots(HAIRCUT, barberId, date, "Bearer customer-token");
    }

    private static LocalTime time(String value) {
        return LocalTime.parse(value);
    }

    private static WorkingDay monday(String start, String end) {
        return new WorkingDay(1, true, time(start), time(end), null, null);
    }

    private void availability(Barber barber, WorkingDay day, TimeOff... timeOff) {
        when(barbers.getAvailability(eq(barber.barberId()), any()))
                .thenReturn(new Availability(barber.barberId(), List.of(day), List.of(timeOff)));
    }

    private static List<String> starts(List<SlotDTO> slots) {
        return slots.stream().map(slot -> slot.startTime().toString()).toList();
    }

    private static List<String> starts(SlotsResponseDTO response) {
        return starts(response.slots());
    }

    @Test
    void slotsLastAsLongAsTheServiceAndStartEveryHalfHourInsideTheBarbersHours() {
        availability(SAM, monday("10:00", "12:00"));

        SlotsResponseDTO response = slots(SAM.barberId(), MONDAY);

        assertThat(starts(response)).containsExactly("10:00", "10:30", "11:00", "11:30");
        assertThat(response.slots()).allSatisfy(slot -> {
            assertThat(slot.endTime()).isEqualTo(slot.startTime().plusMinutes(30));
            assertThat(slot.barberId()).isEqualTo(SAM.barberId());
            assertThat(slot.barberName()).isEqualTo("Sam Fade");
        });
        assertThat(response.date()).isEqualTo(MONDAY);
        assertThat(response.serviceName()).isEqualTo("Haircut");
        assertThat(response.durationMinutes()).isEqualTo(30);
        assertThat(response.price()).isEqualByComparingTo("35.00");
    }

    @Test
    void aLongerServiceGetsLongerSlotsThatStillEndBeforeTheBarberLeaves() {
        when(catalog.getService(HAIRCUT)).thenReturn(new CatalogService(HAIRCUT, "Haircut and beard", 60, PRICE));
        availability(SAM, monday("10:00", "12:00"));

        SlotsResponseDTO response = slots(SAM.barberId(), MONDAY);

        assertThat(starts(response)).containsExactly("10:00", "10:30", "11:00");
        assertThat(response.slots().getLast().endTime()).isEqualTo(time("12:00"));
    }

    @Test
    void theBarbersHoursAreCutToTheShopsOpeningHours() {
        availability(SAM, monday("08:00", "11:15"));

        assertThat(starts(slots(SAM.barberId(), MONDAY))).containsExactly("10:00", "10:30");
    }

    @Test
    void theBarbersBreakIsSkipped() {
        availability(SAM, new WorkingDay(1, true, time("10:00"), time("13:00"), time("11:00"), time("12:00")));

        assertThat(starts(slots(SAM.barberId(), MONDAY))).containsExactly("10:00", "10:30", "12:00", "12:30");
    }

    @Test
    void aDayTheShopIsClosedHasNoSlots() {
        availability(SAM, new WorkingDay(7, true, time("10:00"), time("15:00"), null, null));

        assertThat(slots(SAM.barberId(), MONDAY.plusDays(6)).slots()).isEmpty();
        verify(barbers, never()).getAvailability(any(), any());
    }

    @Test
    void aClosedDateHasNoSlots() {
        when(closedDates.existsById(MONDAY)).thenReturn(true);
        availability(SAM, monday("10:00", "12:00"));

        assertThat(slots(SAM.barberId(), MONDAY).slots()).isEmpty();
    }

    @Test
    void aDayTheBarberDoesNotWorkHasNoSlots() {
        availability(SAM, new WorkingDay(1, false, null, null, null, null));

        assertThat(slots(SAM.barberId(), MONDAY).slots()).isEmpty();
    }

    @Test
    void fullDayTimeOffOverSeveralDaysRemovesTheWholeDay() {
        availability(SAM, monday("10:00", "12:00"),
                new TimeOff(MONDAY.minusDays(2), MONDAY.plusDays(2), true, null, null));

        assertThat(slots(SAM.barberId(), MONDAY).slots()).isEmpty();
    }

    @Test
    void partOfADayOffRemovesOnlyTheSlotsThatOverlapIt() {
        availability(SAM, monday("10:00", "12:00"),
                new TimeOff(MONDAY, MONDAY, false, time("10:30"), time("11:00")),
                new TimeOff(MONDAY.plusDays(1), MONDAY.plusDays(1), true, null, null));

        assertThat(starts(slots(SAM.barberId(), MONDAY))).containsExactly("10:00", "11:00", "11:30");
    }

    @Test
    void slotsThatAlreadyStartedTodayAreNotReturned() {
        availability(SAM, monday("10:00", "12:00"));
        ZonedDateTime tenTwenty = MONDAY.atTime(10, 20).atZone(SlotService.SHOP_ZONE);

        SlotsResponseDTO response = service(tenTwenty).findFreeSlots(HAIRCUT, SAM.barberId(), MONDAY, null);

        assertThat(starts(response)).containsExactly("10:30", "11:00", "11:30");
    }

    @Test
    void aSlotStartingThisMinuteIsAlreadyGone() {
        availability(SAM, monday("10:00", "11:30"));
        ZonedDateTime tenThirty = MONDAY.atTime(10, 30).atZone(SlotService.SHOP_ZONE);

        SlotsResponseDTO response = service(tenThirty).findFreeSlots(HAIRCUT, SAM.barberId(), MONDAY, null);

        assertThat(starts(response)).containsExactly("11:00");
    }

    @Test
    void aPastDateHasNoSlots() {
        availability(SAM, new WorkingDay(5, true, time("10:00"), time("12:00"), null, null));

        assertThat(slots(SAM.barberId(), MONDAY.minusDays(3)).slots()).isEmpty();
        verify(barbers, never()).getAvailability(any(), any());
    }

    @Test
    void noPreferenceReturnsEveryBarbersSlotsSortedByTimeWithTheirNames() {
        availability(SAM, monday("10:00", "11:00"));
        availability(LEA, monday("10:30", "11:30"));

        SlotsResponseDTO response = slots(null, MONDAY);

        assertThat(response.slots())
                .extracting(slot -> slot.startTime().toString(), SlotDTO::barberName)
                .containsExactly(
                        tuple("10:00", "Sam Fade"),
                        tuple("10:30", "Léa Curl"),
                        tuple("10:30", "Sam Fade"),
                        tuple("11:00", "Léa Curl"));
    }

    @Test
    void aChosenBarberOnlyGetsTheirOwnSlots() {
        availability(SAM, monday("10:00", "11:00"));
        availability(LEA, monday("10:00", "10:30"));

        SlotsResponseDTO response = slots(LEA.barberId(), MONDAY);

        assertThat(response.slots()).extracting(SlotDTO::barberName).containsOnly("Léa Curl");
        verify(barbers, never()).getAvailability(eq(SAM.barberId()), any());
    }

    @Test
    void aBarberWhoDoesNotOfferTheServiceIsNotFound() {
        UUID other = UUID.randomUUID();

        assertThatThrownBy(() -> slots(other, MONDAY))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.slots.barberNotFound");
    }

    @Test
    void bookedTimesAreNotFree() {
        availability(SAM, monday("10:00", "11:00"));
        when(bookedSlots.bookedTimes(SAM.barberId(), MONDAY))
                .thenReturn(List.of(new TimeRange(time("10:00"), time("10:30"))));

        assertThat(starts(slots(SAM.barberId(), MONDAY))).containsExactly("10:30");
    }

    @Test
    void theCustomersTokenIsPassedToBarbersService() {
        availability(SAM, monday("10:00", "11:00"));

        slots(SAM.barberId(), MONDAY);

        verify(barbers).getAvailability(SAM.barberId(), "Bearer customer-token");
    }

    // --- Week (CUST-04) ---

    @Test
    void aWeekHasSevenDaysWithEachBarbersHoursAndSlots() {
        availability(SAM, monday("10:00", "11:00"));
        availability(LEA, monday("10:30", "11:30"));

        // From Sunday (already past) to Saturday; only Monday is open in this test.
        WeekSlotsResponseDTO week = service(MONDAY_EARLY).findWeek(HAIRCUT, MONDAY.minusDays(1), "Bearer t");

        assertThat(week.days()).extracting(DaySlotsDTO::date)
                .containsExactlyElementsOf(MONDAY.minusDays(1).datesUntil(MONDAY.plusDays(6)).toList());
        assertThat(week.stepMinutes()).isEqualTo(30);
        assertThat(week.price()).isEqualByComparingTo("35.00");
        assertThat(week.durationMinutes()).isEqualTo(30);

        DaySlotsDTO monday = week.days().get(1);
        assertThat(monday.workingHours()).containsExactly(
                new WorkingHoursDTO(SAM.barberId(), time("10:00"), time("11:00")),
                new WorkingHoursDTO(LEA.barberId(), time("10:30"), time("11:30")));
        assertThat(monday.slots()).extracting(slot -> slot.startTime().toString(), SlotDTO::barberName)
                .containsExactly(tuple("10:00", "Sam Fade"), tuple("10:30", "Léa Curl"),
                        tuple("10:30", "Sam Fade"), tuple("11:00", "Léa Curl"));

        assertThat(week.days().getFirst().workingHours()).isEmpty(); // past
        assertThat(week.days().get(2).workingHours()).isEmpty(); // closed in this test
    }

    @Test
    void aWeekReadsEachBarbersAvailabilityOnce() {
        availability(SAM, monday("10:00", "11:00"));
        availability(LEA, monday("10:00", "11:00"));
        when(shopHours.findById(2)).thenReturn(Optional.of(new ShopHours(2, time("10:00"), time("19:00"), false)));

        service(MONDAY_EARLY).findWeek(HAIRCUT, MONDAY, null);

        verify(barbers, times(1)).getAvailability(eq(SAM.barberId()), any());
        verify(barbers, times(1)).getAvailability(eq(LEA.barberId()), any());
    }

    @Test
    void aWeekWhenTheShopIsClosedEveryDayAsksNoBarberForTheirHours() {
        when(closedDates.existsById(any())).thenReturn(true);

        WeekSlotsResponseDTO week = service(MONDAY_EARLY).findWeek(HAIRCUT, MONDAY, null);

        assertThat(week.days()).allSatisfy(day -> assertThat(day.slots()).isEmpty());
        verify(barbers, never()).getAvailability(any(), any());
    }

    @Test
    void aBarberOnAFullDayOffIsNotWorkingThatDay() {
        availability(SAM, monday("10:00", "11:00"), new TimeOff(MONDAY, MONDAY, true, null, null));
        availability(LEA, monday("10:00", "11:00"));

        DaySlotsDTO monday = service(MONDAY_EARLY).findWeek(HAIRCUT, MONDAY, null).days().getFirst();

        assertThat(monday.workingHours()).extracting(WorkingHoursDTO::barberId).containsExactly(LEA.barberId());
        assertThat(monday.slots()).extracting(SlotDTO::barberName).containsOnly("Léa Curl");
    }

    // --- Check at booking time (CUST-04) ---

    @Test
    void requireFreeSlot_givesTheServiceAndTheSlot() {
        availability(SAM, monday("10:00", "11:00"));

        FreeSlot free = service(MONDAY_EARLY).requireFreeSlot(HAIRCUT, SAM.barberId(), MONDAY, time("10:30"), null);

        assertThat(free.service().price()).isEqualByComparingTo("35.00");
        assertThat(free.slot()).isEqualTo(new SlotDTO(SAM.barberId(), "Sam Fade", time("10:30"), time("11:00")));
    }

    @Test
    void requireFreeSlot_aTimeTheListDoesNotOfferIsRefused() {
        availability(SAM, monday("10:00", "11:00"));
        when(bookedSlots.bookedTimes(SAM.barberId(), MONDAY))
                .thenReturn(List.of(new TimeRange(time("10:00"), time("10:30"))));

        for (String start : new String[]{"10:00", "10:15", "18:00"}) {
            assertThatThrownBy(() -> service(MONDAY_EARLY)
                    .requireFreeSlot(HAIRCUT, SAM.barberId(), MONDAY, time(start), null))
                    .isInstanceOf(InvalidInputException.class)
                    .hasMessage("error.appointments.slotUnavailable");
        }
    }

    @Test
    void requireFreeSlot_aBarberWhoDoesNotOfferTheServiceIsNotFound() {
        assertThatThrownBy(() -> service(MONDAY_EARLY)
                .requireFreeSlot(HAIRCUT, UUID.randomUUID(), MONDAY, time("10:00"), null))
                .isInstanceOf(NotFoundException.class);
    }
}
