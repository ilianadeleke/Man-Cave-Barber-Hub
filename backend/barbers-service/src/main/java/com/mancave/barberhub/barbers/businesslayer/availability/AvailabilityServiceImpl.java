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
import com.mancave.barberhub.barbers.presentationlayer.availability.ConflictCheckResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WeeklyHoursRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WorkingDayDTO;
import com.mancave.barberhub.barbers.utils.exceptions.AvailabilityValidationException;
import com.mancave.barberhub.barbers.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");

    private final BarberRepository barberRepository;
    private final WorkingDayRepository workingDayRepository;
    private final TimeOffRepository timeOffRepository;
    private final ShopHoursClient shopHoursClient;
    private final AppointmentConflictChecker conflictChecker;
    private final TransactionTemplate transactionTemplate;
    private final EmployeeDependenciesClient employeeDependenciesClient;

    @Override
    @Transactional(readOnly = true)
    public UUID findBarberIdByAuth0UserId(String auth0UserId) {
        if (auth0UserId == null || auth0UserId.isBlank()) {
            throw new NotFoundException("error.availability.profileNotFound");
        }
        return employeeDependenciesClient.findLinkedBarberId(auth0UserId)
                .flatMap(id -> barberRepository.findById(new BarberIdentifier(id)))
                .filter(Barber::isActive)
                .map(Barber::getBarberId)
                .orElseThrow(() -> new NotFoundException("error.availability.profileNotFound"));
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityResponseDTO getAvailability(UUID barberId) {
        requireBarber(barberId);
        return toResponse(barberId);
    }

    @Override
    public AvailabilityResponseDTO updateWeeklyHours(UUID barberId, WeeklyHoursRequestDTO request) {
        requireBarber(barberId);
        validateWeek(request.days());
        return transactionTemplate.execute(status -> {
            workingDayRepository.deleteAllForBarber(barberId);
            workingDayRepository.saveAll(request.days().stream()
                    .filter(day -> Boolean.TRUE.equals(day.working()))
                    .map(day -> new WorkingDay(barberId, day.dayOfWeek(), day.startTime(), day.endTime(),
                            day.breakStart(), day.breakEnd()))
                    .toList());
            return toResponse(barberId);
        });
    }

    @Override
    public ConflictCheckResponseDTO checkWeeklyHours(UUID barberId, WeeklyHoursRequestDTO request) {
        requireBarber(barberId);
        return new ConflictCheckResponseDTO(
                conflictChecker.countAppointmentsOutsideWeeklyHours(barberId, request.days()));
    }

    @Override
    @Transactional
    public TimeOffResponseDTO addTimeOff(UUID barberId, TimeOffRequestDTO request) {
        requireBarber(barberId);
        validateTimeOff(request);
        boolean fullDay = Boolean.TRUE.equals(request.fullDay());
        TimeOff timeOff = new TimeOff(
                barberId,
                request.startDate(),
                request.endDate(),
                fullDay ? null : request.startTime(),
                fullDay ? null : request.endTime(),
                request.reason() == null || request.reason().isBlank() ? null : request.reason().trim());
        return TimeOffResponseDTO.from(timeOffRepository.save(timeOff));
    }

    @Override
    public ConflictCheckResponseDTO checkTimeOff(UUID barberId, TimeOffRequestDTO request) {
        requireBarber(barberId);
        return new ConflictCheckResponseDTO(conflictChecker.countAppointmentsDuringTimeOff(barberId, request));
    }

    @Override
    @Transactional
    public void removeTimeOff(UUID barberId, UUID timeOffId) {
        TimeOff timeOff = timeOffRepository.findByTimeOffIdAndBarberId(timeOffId, barberId)
                .orElseThrow(() -> new NotFoundException("error.timeOff.notFound"));
        timeOffRepository.delete(timeOff);
    }

    private void requireBarber(UUID barberId) {
        if (!barberRepository.existsById(new BarberIdentifier(barberId))) {
            throw new NotFoundException("error.availability.barberNotFound");
        }
    }

    private AvailabilityResponseDTO toResponse(UUID barberId) {
        Map<Integer, WorkingDay> stored = workingDayRepository.findAllByBarberId(barberId).stream()
                .collect(Collectors.toMap(WorkingDay::getDayOfWeek, Function.identity()));
        List<WorkingDayDTO> week = IntStream.rangeClosed(1, 7)
                .mapToObj(day -> stored.containsKey(day)
                        ? WorkingDayDTO.from(stored.get(day))
                        : WorkingDayDTO.dayOff(day))
                .toList();
        List<TimeOffResponseDTO> timeOff = timeOffRepository
                .findAllByBarberIdAndEndDateGreaterThanEqualOrderByStartDate(barberId, today()).stream()
                .map(TimeOffResponseDTO::from)
                .toList();
        return new AvailabilityResponseDTO(barberId, week, timeOff);
    }

    private void validateWeek(List<WorkingDayDTO> days) {
        long distinctDays = days.stream().map(WorkingDayDTO::dayOfWeek).distinct().count();
        if (distinctDays != 7) {
            throw new AvailabilityValidationException("error.availability.days");
        }
        Map<Integer, ShopDay> shop = shopHoursClient.getWeeklyHours().stream()
                .collect(Collectors.toMap(ShopDay::dayOfWeek, Function.identity(), (first, second) -> first));
        days.stream()
                .filter(day -> Boolean.TRUE.equals(day.working()))
                .forEach(day -> validateDay(day, shop.get(day.dayOfWeek())));
    }

    private void validateDay(WorkingDayDTO day, ShopDay shopDay) {
        String name = dayName(day.dayOfWeek());
        LocalTime start = day.startTime();
        LocalTime end = day.endTime();
        if (start == null || end == null || !end.isAfter(start)) {
            throw new AvailabilityValidationException("error.availability.timeRange", name);
        }
        if (shopDay == null || shopDay.closed() || shopDay.openTime() == null || shopDay.closeTime() == null) {
            throw new AvailabilityValidationException("error.availability.shopClosed", name);
        }
        if (start.isBefore(shopDay.openTime()) || end.isAfter(shopDay.closeTime())) {
            throw new AvailabilityValidationException("error.availability.outsideShopHours",
                    name, shopDay.openTime().toString(), shopDay.closeTime().toString());
        }
        validateBreak(day, name);
    }

    private static void validateBreak(WorkingDayDTO day, String name) {
        LocalTime breakStart = day.breakStart();
        LocalTime breakEnd = day.breakEnd();
        if (breakStart == null && breakEnd == null) {
            return;
        }
        if (breakStart == null || breakEnd == null || !breakEnd.isAfter(breakStart)
                || breakStart.isBefore(day.startTime()) || breakEnd.isAfter(day.endTime())) {
            throw new AvailabilityValidationException("error.availability.break", name);
        }
    }

    private static void validateTimeOff(TimeOffRequestDTO request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new AvailabilityValidationException("error.timeOff.dateRange");
        }
        if (request.startDate().isBefore(today())) {
            throw new AvailabilityValidationException("error.timeOff.past");
        }
        if (Boolean.TRUE.equals(request.fullDay())) {
            return;
        }
        LocalTime start = request.startTime();
        LocalTime end = request.endTime();
        if (start == null || end == null || !end.isAfter(start) || !request.startDate().equals(request.endDate())) {
            throw new AvailabilityValidationException("error.timeOff.hours");
        }
    }

    private static String dayName(int dayOfWeek) {
        return DayOfWeek.of(dayOfWeek).getDisplayName(TextStyle.FULL, LocaleContextHolder.getLocale());
    }

    private static LocalDate today() {
        return LocalDate.now(SHOP_ZONE);
    }
}
