package com.mancave.barberhub.appointments.presentationlayer.slots;

import com.mancave.barberhub.appointments.businesslayer.slots.SlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class SlotController {

    private final SlotService slotService;

    // Without barberId ("No preference"), every barber who offers the service is included.
    @GetMapping("/slots")
    public SlotsResponseDTO getFreeSlots(
            @RequestParam UUID serviceId,
            @RequestParam(required = false) UUID barberId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return slotService.findFreeSlots(serviceId, barberId, date, authorization);
    }

    // CUST-04: the booking page loads a week at a time, for every barber who offers the service.
    @GetMapping("/slots/week")
    public WeekSlotsResponseDTO getWeek(
            @RequestParam UUID serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return slotService.findWeek(serviceId, from, authorization);
    }
}
