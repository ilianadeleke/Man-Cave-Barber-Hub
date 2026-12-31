package com.mancave.barberhub.appointments.businesslayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.appointments.CancellationPolicy.Rules;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicy;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicyRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CancellationPolicyTest {

    private static final LocalDateTime START = LocalDateTime.of(2099, 3, 10, 14, 0);
    private static final Instant NOW = Instant.parse("2099-01-01T15:00:00Z");

    private final ShopPolicyRepository repository = mock(ShopPolicyRepository.class);
    private final CancellationPolicy policy = new CancellationPolicy(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    private static Appointment appointment() {
        return Appointment.book("auth0|customer", UUID.randomUUID(), "Sam Fade", UUID.randomUUID(), "Haircut",
                new BigDecimal("35.00"), 30, START.toLocalDate(), START.toLocalTime(), LocalTime.of(14, 30),
                Instant.parse("2099-03-01T12:00:00Z"));
    }

    @Test
    void theDeadlineIsTheNoticeBeforeTheStart() {
        assertThat(new Rules(24).deadline(appointment())).isEqualTo(START.minusHours(24));
        assertThat(new Rules(0).deadline(appointment())).isEqualTo(START);
    }

    @Test
    void canCancel_untilJustBeforeTheDeadline() {
        Rules rules = new Rules(24);

        assertThat(rules.canCancel(appointment(), START.minusHours(24).minusMinutes(1))).isTrue();
        assertThat(rules.canCancel(appointment(), START.minusHours(24))).isFalse();
        assertThat(rules.canCancel(appointment(), START.plusHours(1))).isFalse();
    }

    @Test
    void aCancelledAppointmentCanNotBeCancelledAgain() {
        Appointment appointment = appointment();
        appointment.cancel(Instant.parse("2099-03-02T12:00:00Z"));

        assertThat(new Rules(24).canCancel(appointment, START.minusDays(5))).isFalse();
    }

    @Test
    void current_readsTheAdminsSetting_orTheDefault() {
        ShopPolicy stored = ShopPolicy.defaults(NOW);
        stored.changeCancellationNotice(48, NOW);
        when(repository.findById(ShopPolicy.SINGLETON_ID)).thenReturn(Optional.of(stored));
        assertThat(policy.current().noticeHours()).isEqualTo(48);
        assertThat(policy.get().noticeHours()).isEqualTo(48);

        when(repository.findById(ShopPolicy.SINGLETON_ID)).thenReturn(Optional.empty());
        assertThat(policy.current().noticeHours()).isEqualTo(24);
    }

    @Test
    void update_savesTheNewNotice() {
        when(repository.findById(ShopPolicy.SINGLETON_ID)).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(policy.update(72).noticeHours()).isEqualTo(72);
        assertThat(policy.update(0).updatedAt()).isEqualTo(NOW);
    }

    @Test
    void theNoticeMustBeBetweenZeroAndOneWeek() {
        ShopPolicy stored = ShopPolicy.defaults(NOW);

        assertThatThrownBy(() -> stored.changeCancellationNotice(-1, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> stored.changeCancellationNotice(169, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nowIsTheShopsLocalTime() {
        Clock utc = Clock.fixed(NOW, ZoneOffset.UTC);

        assertThat(CancellationPolicy.now(utc)).isEqualTo(LocalDateTime.of(2099, 1, 1, 10, 0));
    }
}
