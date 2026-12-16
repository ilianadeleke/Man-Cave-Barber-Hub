package com.mancave.barberhub.barbers.presentationlayer.availability;

import com.mancave.barberhub.barbers.businesslayer.availability.AvailabilityService;
import com.mancave.barberhub.barbers.config.SecurityConfig;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import com.mancave.barberhub.barbers.utils.exceptions.ForbiddenException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/barbers")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping("/{barberId}/availability")
    public AvailabilityResponseDTO getAvailability(@PathVariable UUID barberId, Authentication authentication,
                                                   @AuthenticationPrincipal Jwt jwt) {
        boolean admin = hasRole(authentication, "ROLE_ADMIN");
        if (!admin && !hasRole(authentication, "ROLE_CUSTOMER") && !barberId.equals(me(jwt))) {
            throw new ForbiddenException("error.availability.otherBarber");
        }
        AvailabilityResponseDTO availability = availabilityService.getAvailability(barberId);
        return admin ? availability : availability.withoutReasons();
    }

    @GetMapping("/me/availability")
    public AvailabilityResponseDTO getMyAvailability(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getAvailability(me(jwt));
    }

    @PutMapping("/me/availability")
    public AvailabilityResponseDTO updateMyWeeklyHours(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WeeklyHoursRequestDTO request
    ) {
        return availabilityService.updateWeeklyHours(me(jwt), request);
    }

    @PutMapping("/{barberId}/availability")
    public AvailabilityResponseDTO updateWeeklyHours(
            @PathVariable UUID barberId,
            @Valid @RequestBody WeeklyHoursRequestDTO request
    ) {
        return availabilityService.updateWeeklyHours(barberId, request);
    }

    @PostMapping("/me/availability/check")
    public ConflictCheckResponseDTO checkMyWeeklyHours(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WeeklyHoursRequestDTO request
    ) {
        return availabilityService.checkWeeklyHours(me(jwt), request);
    }

    @PostMapping("/me/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffResponseDTO addMyTimeOff(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TimeOffRequestDTO request
    ) {
        return availabilityService.addTimeOff(me(jwt), request);
    }

    @PostMapping("/me/time-off/check")
    public ConflictCheckResponseDTO checkMyTimeOff(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TimeOffRequestDTO request
    ) {
        return availabilityService.checkTimeOff(me(jwt), request);
    }

    @DeleteMapping("/me/time-off/{timeOffId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMyTimeOff(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID timeOffId) {
        availabilityService.removeTimeOff(me(jwt), timeOffId);
    }

    @PostMapping("/{barberId}/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffResponseDTO addTimeOff(
            @PathVariable UUID barberId,
            @Valid @RequestBody TimeOffRequestDTO request
    ) {
        return availabilityService.addTimeOff(barberId, request);
    }

    @DeleteMapping("/{barberId}/time-off/{timeOffId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeTimeOff(@PathVariable UUID barberId, @PathVariable UUID timeOffId) {
        availabilityService.removeTimeOff(barberId, timeOffId);
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private UUID me(Jwt jwt) {
        return availabilityService.findBarberIdByEmail(jwt.getClaimAsString(SecurityConfig.EMAIL_CLAIM));
    }
}
