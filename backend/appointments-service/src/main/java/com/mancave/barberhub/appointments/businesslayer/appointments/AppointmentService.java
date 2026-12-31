package com.mancave.barberhub.appointments.businesslayer.appointments;
 
import com.mancave.barberhub.appointments.businesslayer.notifications.CancellationNotifier;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService.FreeSlot;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentRequestDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentResponseDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.CustomerAppointmentDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.MyAppointmentsResponseDTO;
import com.mancave.barberhub.appointments.utils.exceptions.ConflictException;
import com.mancave.barberhub.appointments.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
 
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
 
@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentService {
 
    static final String NOT_FOUND = "error.appointments.notFound";
    static final String ALREADY_CANCELLED = "error.appointments.alreadyCancelled";
    static final String TOO_LATE_TO_CANCEL = "error.appointments.tooLateToCancel";
 
    private final SlotService slotService;
    private final AppointmentRepository appointments;
    private final InvoiceRequester invoices;
    private final Clock clock;
    private final CancellationPolicy cancellationPolicy;
    private final CancellationNotifier cancellationNotifier;
 
 
    // The time must be one the slot list offers (barber's hours, break, time off, 30-minute grid).
    // Refusing a time another customer just booked is CUST-04b (MCBH-73).
    public AppointmentResponseDTO book(String customerSub, String customerEmail, AppointmentRequestDTO request,
                                       String authorization) {
        FreeSlot free = slotService.requireFreeSlot(request.serviceId(), request.barberId(), request.date(),
                request.startTime(), authorization);
 
        Appointment saved = appointments.save(Appointment.book(customerSub, free.slot().barberId(),
                free.slot().barberName(), free.service().serviceId(), free.service().name(), free.service().price(),
                free.service().durationMinutes(), request.date(), free.slot().startTime(), free.slot().endTime(),
                clock.instant()));
        log.info("Appointment {} booked with barber {} on {}", saved.getAppointmentId(), saved.getBarberId(),
                saved.getAppointmentDate());
        invoices.request(saved, customerEmail);
        return AppointmentResponseDTO.from(saved);
    }
 
    public AppointmentResponseDTO find(String customerSub, UUID appointmentId) {
        return AppointmentResponseDTO.from(findOwn(customerSub, appointmentId));
    }
 
    public MyAppointmentsResponseDTO findMine(String customerSub) {
        LocalDateTime now = CancellationPolicy.now(clock);
        CancellationPolicy.Rules rules = cancellationPolicy.current();
        List<Appointment> mine = appointments.findAllByCustomerSubOrderByAppointmentDateAscStartTimeAsc(customerSub);
 
        List<CustomerAppointmentDTO> upcoming = mine.stream()
                .filter(a -> isUpcoming(a, now))
                .map(a -> toCustomerDTO(a, now, rules))
                .toList();
        List<CustomerAppointmentDTO> history = mine.stream()
                .filter(a -> !isUpcoming(a, now))
                .sorted(Comparator.comparing(Appointment::startsAt).reversed())
                .map(a -> toCustomerDTO(a, now, rules))
                .toList();
        return new MyAppointmentsResponseDTO(rules.noticeHours(), upcoming, history);
    }
 
    public CustomerAppointmentDTO cancel(String customerSub, UUID appointmentId, String customerEmail,
                                         Locale locale) {
        Appointment appointment = findOwn(customerSub, appointmentId);
        if (appointment.isCancelled()) {
            throw new ConflictException(ALREADY_CANCELLED);
        }
        LocalDateTime now = CancellationPolicy.now(clock);
        CancellationPolicy.Rules rules = cancellationPolicy.current();
        if (!rules.canCancel(appointment, now)) {
            throw new InvalidInputException(TOO_LATE_TO_CANCEL);
        }
 
        if (appointments.cancelIfBooked(appointmentId, customerSub, clock.instant()) == 0) {
            throw new ConflictException(ALREADY_CANCELLED);
        }
        Appointment saved = findOwn(customerSub, appointmentId);
        log.info("Appointment {} with barber {} cancelled by its customer", saved.getAppointmentId(),
                saved.getBarberId());
 
        cancellationNotifier.appointmentCancelled(saved, customerEmail, locale);
        return toCustomerDTO(saved, now, rules);
    }
 
    private Appointment findOwn(String customerSub, UUID appointmentId) {
        return appointments.findByAppointmentIdAndCustomerSub(appointmentId, customerSub)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }
 
    private static boolean isUpcoming(Appointment appointment, LocalDateTime now) {
        return !appointment.isCancelled() && appointment.startsAt().isAfter(now);
    }
 
    private static CustomerAppointmentDTO toCustomerDTO(Appointment a, LocalDateTime now,
                                                        CancellationPolicy.Rules rules) {
        return new CustomerAppointmentDTO(a.getAppointmentId(), a.getServiceName(), a.getBarberId(),
                a.getBarberName(), a.getAppointmentDate(), a.getStartTime(), a.getEndTime(), a.getDurationMinutes(),
                a.getPrice(), a.getStatus(), rules.canCancel(a, now), rules.deadline(a));
    }
}
 