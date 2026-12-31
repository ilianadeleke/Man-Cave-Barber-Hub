package com.mancave.barberhub.appointments.presentationlayer.policies;

import com.mancave.barberhub.appointments.businesslayer.appointments.CancellationPolicy;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// CUST-06: Admin > Settings > Cancellations. Under /shop-hours so it shares the gateway route and admin rule.
@RestController
@RequestMapping("/api/v1/shop-hours/cancellation-policy")
@RequiredArgsConstructor
public class CancellationPolicyController {

    private final CancellationPolicy cancellationPolicy;

    @GetMapping
    public CancellationPolicyDTO get() {
        return cancellationPolicy.get();
    }

    @PutMapping
    public CancellationPolicyDTO update(@Valid @RequestBody CancellationPolicyRequestDTO request) {
        return cancellationPolicy.update(request.noticeHours());
    }
}
