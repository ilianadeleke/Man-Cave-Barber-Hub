package com.mancave.barberhub.appointments.businesslayer.slots;

import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopClosedDateRepository;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopHoursRepository;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Availability;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.TimeOff;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.WorkingDay;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.presentationlayer.slots.SlotDTO;
import com.mancave.barberhub.appointments.presentationlayer.slots.SlotsResponseDTO;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// CUST-03. Not @Transactional on purpose: no database connection is held during the HTTP calls.
@Service
@RequiredArgsConstructor
public class SlotService {

    static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");
    // Slots start every 15 minutes (10:00, 10:15…) and last as long as the service.
    static final int STEP_MINUTES = 15;

    private final ShopHoursRepository shopHours;
    private final ShopClosedDateRepository closedDates;
    private final CatalogClient catalog;
    private final BarbersClient barbers;
    private final BookedSlotsProvider bookedSlots;
    private final Clock clock;

    public SlotsResponseDTO findFreeSlots(UUID serviceId, UUID barberId, LocalDate date, String authorization) {
        CatalogService service = catalog.getService(serviceId);
        List<Barber> candidates = candidates(serviceId, barberId);

        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(SHOP_ZONE);
        Optional<TimeRange> shopDay = date.isBefore(now.toLocalDate()) ? Optional.empty() : shopDay(date);
        if (shopDay.isEmpty()) {
            return response(date, service, List.of());
        }

        // On today, a slot that has already started can't be booked.
        int earliestStart = date.equals(now.toLocalDate()) ? TimeRange.minuteOf(now.toLocalTime()) + 1 : 0;
        List<SlotDTO> slots = candidates.stream()
                .flatMap(barber -> slotsFor(barber, date, shopDay.get(), service.durationMinutes(),
                        earliestStart, authorization).stream())
                .sorted(Comparator.comparing(SlotDTO::startTime).thenComparing(SlotDTO::barberName))
                .toList();
        return response(date, service, slots);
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

    private Optional<TimeRange> shopDay(LocalDate date) {
        if (closedDates.existsById(date)) {
            return Optional.empty();
        }
        return shopHours.findById(date.getDayOfWeek().getValue())
                .filter(day -> !day.isClosed() && day.getOpenTime() != null && day.getCloseTime() != null)
                .map(day -> new TimeRange(day.getOpenTime(), day.getCloseTime()));
    }

    private List<SlotDTO> slotsFor(Barber barber, LocalDate date, TimeRange shopDay, int duration,
                                   int earliestStart, String authorization) {
        Availability availability = barbers.getAvailability(barber.barberId(), authorization);
        Optional<WorkingDay> workingDay = availability.weeklyHours().stream()
                .filter(day -> day.dayOfWeek() == date.getDayOfWeek().getValue() && day.working())
                .filter(day -> day.startTime() != null && day.endTime() != null)
                .findFirst();
        List<TimeOff> timeOff = availability.timeOffOrEmpty().stream().filter(off -> off.covers(date)).toList();
        if (workingDay.isEmpty() || timeOff.stream().anyMatch(TimeOff::fullDay)) {
            return List.of();
        }

        WorkingDay day = workingDay.get();
        // The barber's hours are kept inside the shop's, in case the shop hours changed since.
        int open = Math.max(TimeRange.minuteOf(day.startTime()), TimeRange.minuteOf(shopDay.start()));
        int close = Math.min(TimeRange.minuteOf(day.endTime()), TimeRange.minuteOf(shopDay.end()));

        List<TimeRange> blocked = new ArrayList<>(bookedSlots.bookedTimes(barber.barberId(), date));
        if (day.breakStart() != null && day.breakEnd() != null) {
            blocked.add(new TimeRange(day.breakStart(), day.breakEnd()));
        }
        timeOff.stream()
                .filter(off -> off.startTime() != null && off.endTime() != null)
                .forEach(off -> blocked.add(new TimeRange(off.startTime(), off.endTime())));

        List<SlotDTO> slots = new ArrayList<>();
        int first = Math.max(open, earliestStart);
        int alignedFirst = (first + STEP_MINUTES - 1) / STEP_MINUTES * STEP_MINUTES;
        for (int minute = alignedFirst; minute + duration <= close; minute += STEP_MINUTES) {
            int start = minute;
            int end = minute + duration;
            if (blocked.stream().noneMatch(range -> range.overlaps(start, end))) {
                slots.add(new SlotDTO(barber.barberId(), barber.fullName(), toTime(start), toTime(end)));
            }
        }
        return slots;
    }

    private static LocalTime toTime(int minuteOfDay) {
        return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60);
    }

    private static SlotsResponseDTO response(LocalDate date, CatalogService service, List<SlotDTO> slots) {
        return new SlotsResponseDTO(date, service.serviceId(), service.name(), service.durationMinutes(), slots);
    }
}
