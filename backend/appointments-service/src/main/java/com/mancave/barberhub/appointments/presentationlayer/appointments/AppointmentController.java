package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.appointments.AppointmentService;
import com.mancave.barberhub.appointments.utils.security.CurrentCustomer;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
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

import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final String emailClaim;

    public AppointmentController(AppointmentService appointmentService,
                                 @Value("${app.security.email-claim:https://mancave-barberhub/email}")
                                 String emailClaim) {
        this.appointmentService = appointmentService;
        this.emailClaim = emailClaim;
    }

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
                CurrentCustomer.email(authentication, userEmail, emailClaim), request, authorization);
    }

    // CUST-06: the customer's own upcoming visits and history. Declared before /{appointmentId}.
    @GetMapping("/mine")
    public MyAppointmentsResponseDTO findMine(
            Authentication authentication,
            @RequestHeader(name = CurrentCustomer.USER_SUB_HEADER, required = false) String userSub) {
        return appointmentService.findMine(CurrentCustomer.sub(authentication, userSub));
    }

    // The confirmation page: only the customer who booked it can read it.
    @GetMapping("/{appointmentId}")
    public AppointmentResponseDTO find(
            @PathVariable UUID appointmentId,
            Authentication authentication,
            @RequestHeader(name = CurrentCustomer.USER_SUB_HEADER, required = false) String userSub) {
        return appointmentService.find(CurrentCustomer.sub(authentication, userSub), appointmentId);
    }

    // CUST-06: the customer cancels their own appointment, up to the shop's deadline.
    @PostMapping("/{appointmentId}/cancel")
    public CustomerAppointmentDTO cancel(
            @PathVariable UUID appointmentId,
            Authentication authentication,
            @RequestHeader(name = CurrentCustomer.USER_SUB_HEADER, required = false) String userSub,
            @RequestHeader(name = CurrentCustomer.USER_EMAIL_HEADER, required = false) String userEmail,
            Locale locale) {
        return appointmentService.cancel(CurrentCustomer.sub(authentication, userSub), appointmentId,
                CurrentCustomer.email(authentication, userEmail, emailClaim), locale);
    }
}
