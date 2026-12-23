package com.mancave.barberhub.appointments.businesslayer.slots;

import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopClosedDateRepository;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopHoursRepository;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Availability;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// CUST-03 / CUST-04. Not @Transactional on purpose: no database connection is held during the HTTP calls.
@Service
@RequiredArgsConstructor
public class SlotService {

    static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");
    // Slots start every 30 minutes (10:00, 10:30…) and last as long as the service.
    public static final int STEP_MINUTES = 30;
    static final int DAYS_IN_WEEK = 7;

    private final ShopHoursRepository shopHours;
    private final ShopClosedDateRepository closedDates;
    private final CatalogClient catalog;
    private final BarbersClient barbers;
    private final BookedSlotsProvider bookedSlots;
    private final Clock clock;

    public record FreeSlot(CatalogService service, SlotDTO slot) { }

    public SlotsResponseDTO findFreeSlots(UUID serviceId, UUID barberId, LocalDate date, String authorization) {
        CatalogService service = catalog.getService(serviceId);
        List<SlotDTO> slots = freeSlots(service, candidates(serviceId, barberId), date, authorization);
        return new SlotsResponseDTO(date, service.serviceId(), service.name(), service.durationMinutes(),
                service.price(), slots);
    }

    // Seven days from `from`, with every barber who offers the service. The page filters by barber itself,
    // so changing barber needs no new request; each barber's availability is read once for the whole week.
    public WeekSlotsResponseDTO findWeek(UUID serviceId, LocalDate from, String authorization) {
        CatalogService service = catalog.getService(serviceId);
        List<Barber> offering = barbers.getActiveBarbers(serviceId);
        ZonedDateTime now = now();

        Map<LocalDate, TimeRange> shopDays = new LinkedHashMap<>();
        from.datesUntil(from.plusDays(DAYS_IN_WEEK))
                .forEach(date -> shopDay(date, now).ifPresent(window -> shopDays.put(date, window)));

        Map<UUID, Availability> availabilities = new LinkedHashMap<>();
        if (!shopDays.isEmpty()) {
            offering.forEach(barber -> availabilities.put(barber.barberId(),
                    barbers.getAvailability(barber.barberId(), authorization)));
        }

        List<DaySlotsDTO> days = from.datesUntil(from.plusDays(DAYS_IN_WEEK))
                .map(date -> day(date, shopDays.get(date), offering, availabilities, service, now))
                .toList();
        return new WeekSlotsResponseDTO(service.serviceId(), service.name(), service.durationMinutes(),
                service.price(), STEP_MINUTES, days);
    }

    // Booking checks the time again with the same rules as the list the customer saw.
    public FreeSlot requireFreeSlot(UUID serviceId, UUID barberId, LocalDate date, LocalTime startTime,
                                    String authorization) {
        CatalogService service = catalog.getService(serviceId);
        return freeSlots(service, candidates(serviceId, barberId), date, authorization).stream()
                .filter(slot -> slot.startTime().equals(startTime))
                .findFirst()
                .map(slot -> new FreeSlot(service, slot))
                .orElseThrow(() -> new InvalidInputException("error.appointments.slotUnavailable"));
    }

    private List<SlotDTO> freeSlots(CatalogService service, List<Barber> candidates, LocalDate date,
                                    String authorization) {
        ZonedDateTime now = now();
        Optional<TimeRange> shopDay = shopDay(date, now);
        if (shopDay.isEmpty()) {
            return List.of();
        }
        List<SlotDTO> slots = new ArrayList<>();
        for (Barber barber : candidates) {
            Availability availability = barbers.getAvailability(barber.barberId(), authorization);
            workingWindow(availability, date, shopDay.get()).ifPresent(window ->
                    slots.addAll(slotsFor(barber, availability, date, window, service.durationMinutes(), now)));
        }
        return sorted(slots);
    }

    private DaySlotsDTO day(LocalDate date, TimeRange shopDay, List<Barber> offering,
                            Map<UUID, Availability> availabilities, CatalogService service, ZonedDateTime now) {
        if (shopDay == null) {
            return new DaySlotsDTO(date, List.of(), List.of());
        }
        List<WorkingHoursDTO> workingHours = new ArrayList<>();
        List<SlotDTO> slots = new ArrayList<>();
        for (Barber barber : offering) {
            Availability availability = availabilities.get(barber.barberId());
            workingWindow(availability, date, shopDay).ifPresent(window -> {
                workingHours.add(new WorkingHoursDTO(barber.barberId(), window.start(), window.end()));
                slots.addAll(slotsFor(barber, availability, date, window, service.durationMinutes(), now));
            });
        }
        return new DaySlotsDTO(date, workingHours, sorted(slots));
    }

    // With a barberId: that barber, if they offer the service. Without ("No preference"): all of them.
    private List<Barber> candidates(UUID serviceId, UUID barberId) {
        List<Barber> offering = barbers.getActiveBarbers(serviceId);
        if (barberId == null) {
            return offering;
        }
        return offering.stream()
                .filter(barber -> barberId.equals(barber.barberId()))
                .findFirst()
                .map(List::of)
                .orElseThrow(() -> new NotFoundException("error.slots.barberNotFound"));
    }

    // Empty for past dates, closed weekdays and closed dates.
    private Optional<TimeRange> shopDay(LocalDate date, ZonedDateTime now) {
        if (date.isBefore(now.toLocalDate()) || closedDates.existsById(date)) {
            return Optional.empty();
        }
        return shopHours.findById(date.getDayOfWeek().getValue())
                .filter(day -> !day.isClosed() && day.getOpenTime() != null && day.getCloseTime() != null)
                .map(day -> new TimeRange(day.getOpenTime(), day.getCloseTime()));
    }

    // The barber's hours that day, kept inside the shop's in case the shop hours changed since.
    private static Optional<TimeRange> workingWindow(Availability availability, LocalDate date, TimeRange shopDay) {
        Optional<WorkingDay> workingDay = availability.weeklyHours().stream()
                .filter(day -> day.dayOfWeek() == date.getDayOfWeek().getValue() && day.working())
                .filter(day -> day.startTime() != null && day.endTime() != null)
                .findFirst();
        boolean dayOff = availability.timeOffOrEmpty().stream().anyMatch(off -> off.covers(date) && off.fullDay());
        if (workingDay.isEmpty() || dayOff) {
            return Optional.empty();
        }
        int open = Math.max(TimeRange.minuteOf(workingDay.get().startTime()), TimeRange.minuteOf(shopDay.start()));
        int close = Math.min(TimeRange.minuteOf(workingDay.get().endTime()), TimeRange.minuteOf(shopDay.end()));
        return open < close ? Optional.of(new TimeRange(toTime(open), toTime(close))) : Optional.empty();
    }

    private List<SlotDTO> slotsFor(Barber barber, Availability availability, LocalDate date, TimeRange window,
                                   int duration, ZonedDateTime now) {
        List<TimeRange> blocked = new ArrayList<>(bookedSlots.bookedTimes(barber.barberId(), date));
        availability.weeklyHours().stream()
                .filter(day -> day.dayOfWeek() == date.getDayOfWeek().getValue())
                .filter(day -> day.breakStart() != null && day.breakEnd() != null)
                .findFirst()
                .ifPresent(day -> blocked.add(new TimeRange(day.breakStart(), day.breakEnd())));
        availability.timeOffOrEmpty().stream()
                .filter(off -> off.covers(date) && off.startTime() != null && off.endTime() != null)
                .forEach(off -> blocked.add(new TimeRange(off.startTime(), off.endTime())));

        // On today, a slot that has already started can't be booked.
        int earliestStart = date.equals(now.toLocalDate()) ? TimeRange.minuteOf(now.toLocalTime()) + 1 : 0;
        int first = Math.max(TimeRange.minuteOf(window.start()), earliestStart);
        int alignedFirst = (first + STEP_MINUTES - 1) / STEP_MINUTES * STEP_MINUTES;
        int close = TimeRange.minuteOf(window.end());

        List<SlotDTO> slots = new ArrayList<>();
        for (int minute = alignedFirst; minute + duration <= close; minute += STEP_MINUTES) {
            int start = minute;
            int end = minute + duration;
            if (blocked.stream().noneMatch(range -> range.overlaps(start, end))) {
                slots.add(new SlotDTO(barber.barberId(), barber.fullName(), toTime(start), toTime(end)));
            }
        }
        return slots;
    }

    private static List<SlotDTO> sorted(List<SlotDTO> slots) {
        return slots.stream()
                .sorted(Comparator.comparing(SlotDTO::startTime).thenComparing(SlotDTO::barberName))
                .toList();
    }

    private ZonedDateTime now() {
        return ZonedDateTime.now(clock).withZoneSameInstant(SHOP_ZONE);
    }

    private static LocalTime toTime(int minuteOfDay) {
        return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60);
    }
}
