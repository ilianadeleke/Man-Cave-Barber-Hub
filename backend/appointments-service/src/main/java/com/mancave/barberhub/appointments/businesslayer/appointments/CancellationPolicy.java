package com.mancave.barberhub.appointments.businesslayer.appointments;

import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicy;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicyRepository;
import com.mancave.barberhub.appointments.presentationlayer.policies.CancellationPolicyDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;


@Slf4j
@Service
@RequiredArgsConstructor
public class CancellationPolicy {

    static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");

    private final ShopPolicyRepository policies;
    private final Clock clock;

    static LocalDateTime now(Clock clock) {
        return LocalDateTime.now(clock.withZone(SHOP_ZONE));
    }

    @Transactional(readOnly = true)
    public Rules current() {
        return new Rules(stored().getCancellationNoticeHours());
    }

    @Transactional(readOnly = true)
    public CancellationPolicyDTO get() {
        return CancellationPolicyDTO.from(stored());
    }

    @Transactional
    public CancellationPolicyDTO update(int noticeHours) {
        ShopPolicy policy = policies.findById(ShopPolicy.SINGLETON_ID)
                .orElseGet(() -> ShopPolicy.defaults(clock.instant()));
        policy.changeCancellationNotice(noticeHours, clock.instant());
        ShopPolicy saved = policies.save(policy);
        log.info("Cancellation notice set to {} hours", noticeHours);
        return CancellationPolicyDTO.from(saved);
    }

    private ShopPolicy stored() {
        return policies.findById(ShopPolicy.SINGLETON_ID).orElseGet(() -> ShopPolicy.defaults(clock.instant()));
    }

    public record Rules(int noticeHours) {
        public LocalDateTime deadline(Appointment appointment) {
            return appointment.startsAt()
                    .atZone(SHOP_ZONE)
                    .minusHours(noticeHours)
                    .withZoneSameInstant(SHOP_ZONE)
                    .toLocalDateTime();
        }

        public boolean canCancel(Appointment appointment, LocalDateTime now) {
            return !appointment.isCancelled() && now.isBefore(deadline(appointment));
        }
    }
}
