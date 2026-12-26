package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.appointments.AppointmentService;
import com.mancave.barberhub.appointments.utils.security.CurrentCustomer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    // CUST-04a: saves the appointment only when the customer clicks Confirm.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponseDTO book(
            @Valid @RequestBody AppointmentRequestDTO request,
            Authentication authentication,
            @RequestHeader(name = CurrentCustomer.USER_SUB_HEADER, required = false) String userSub,
            @RequestHeader(name = CurrentCustomer.USER_EMAIL_HEADER, required = false) String userEmail,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return appointmentService.book(CurrentCustomer.sub(authentication, userSub),
                CurrentCustomer.email(authentication, userEmail), request, authorization);
    }

    // The confirmation page: only the customer who booked it can read it.
    @GetMapping("/{appointmentId}")
    public AppointmentResponseDTO find(
            @PathVariable UUID appointmentId,
            Authentication authentication,
            @RequestHeader(name = CurrentCustomer.USER_SUB_HEADER, required = false) String userSub) {
        return appointmentService.find(CurrentCustomer.sub(authentication, userSub), appointmentId);
    }
}
