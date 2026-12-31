package com.mancave.barberhub.appointments.businesslayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.slots.SlotService;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService.FreeSlot;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentRequestDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentResponseDTO;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentService {

    static final String NOT_FOUND = "error.appointments.notFound";

    private final SlotService slotService;
    private final AppointmentRepository appointments;
    private final InvoiceRequester invoices;
    private final Clock clock;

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

    // Another customer's appointment is "not found", so its ID reveals nothing.
    public AppointmentResponseDTO find(String customerSub, UUID appointmentId) {
        return appointments.findByAppointmentIdAndCustomerSub(appointmentId, customerSub)
                .map(AppointmentResponseDTO::from)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }
}
