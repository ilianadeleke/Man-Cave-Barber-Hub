package com.mancave.barberhub.appointments.businesslayer.appointments;
 
import com.mancave.barberhub.appointments.businesslayer.notifications.CancellationNotifier;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService.FreeSlot;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicy;
import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicyRepository;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentRequestDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentResponseDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.CustomerAppointmentDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.MyAppointmentsResponseDTO;
import com.mancave.barberhub.appointments.utils.exceptions.ConflictException;
import com.mancave.barberhub.appointments.presentationlayer.slots.SlotDTO;
import com.mancave.barberhub.appointments.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
 
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
 
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
 
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {
 
    private static final UUID HAIRCUT = UUID.randomUUID();
    private static final UUID SAM = UUID.randomUUID();
    private static final LocalDate DAY = LocalDate.of(2099, 1, 5);
    private static final Instant NOW = Instant.parse("2099-01-01T15:00:00Z");
    private static final AppointmentRequestDTO REQUEST =
            new AppointmentRequestDTO(HAIRCUT, SAM, DAY, LocalTime.of(10, 30));
 
    @Mock private SlotService slotService;
    @Mock private AppointmentRepository appointments;
    @Mock private InvoiceRequester invoices;
    @Mock private CancellationNotifier notifier;
    @Mock private ShopPolicyRepository policies;
    private AppointmentService service;
 
    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        lenient().when(policies.findById(ShopPolicy.SINGLETON_ID)).thenReturn(Optional.of(ShopPolicy.defaults(NOW)));
        service = new AppointmentService(slotService, appointments, invoices, clock, new CancellationPolicy(policies, clock),
                notifier);
    }
 
    // NOW is 2099-01-01 10:00 at the shop (America/Toronto, UTC-5).
    private Appointment bookedAt(LocalDate date, LocalTime start) {
        return Appointment.book("auth0|customer", SAM, "Sam Fade", HAIRCUT, "Haircut", new BigDecimal("35.00"), 30,
                date, start, start.plusMinutes(30), NOW);
    }
 
    private Appointment booked(String customerSub) {
        return Appointment.book(customerSub, SAM, "Sam Fade", HAIRCUT, "Haircut", new BigDecimal("35.00"), 30, DAY,
                LocalTime.of(10, 30), LocalTime.of(11, 0), NOW);
    }
 
    @Test
    void book_savesACopyOfTheServiceAndBarberAsTheyAreNow() {
        when(slotService.requireFreeSlot(HAIRCUT, SAM, DAY, LocalTime.of(10, 30), "Bearer t")).thenReturn(new FreeSlot(
                new CatalogService(HAIRCUT, "Haircut", 30, new BigDecimal("35.00")),
                new SlotDTO(SAM, "Sam Fade", LocalTime.of(10, 30), LocalTime.of(11, 0))));
        when(appointments.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
 
        AppointmentResponseDTO response = service.book("auth0|customer", "alex@example.com", REQUEST, "Bearer t");
 
        ArgumentCaptor<Appointment> saved = ArgumentCaptor.forClass(Appointment.class);
        verify(appointments).save(saved.capture());
        Appointment appointment = saved.getValue();
        assertThat(appointment.getCustomerSub()).isEqualTo("auth0|customer");
        assertThat(appointment.getServiceName()).isEqualTo("Haircut");
        assertThat(appointment.getBarberName()).isEqualTo("Sam Fade");
        assertThat(appointment.getPrice()).isEqualByComparingTo("35.00");
        assertThat(appointment.getDurationMinutes()).isEqualTo(30);
        assertThat(appointment.getEndTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(appointment.getCreatedAt()).isEqualTo(NOW);
        assertThat(response.appointmentId()).isEqualTo(appointment.getAppointmentId());
        verify(invoices).request(appointment, "alex@example.com");
    }
 
    @Test
    void book_aTimeTheListDoesNotOffer_savesNothing() {
        when(slotService.requireFreeSlot(any(), any(), any(), any(), any()))
                .thenThrow(new InvalidInputException("error.appointments.slotUnavailable"));
 
        assertThatThrownBy(() -> service.book("auth0|customer", "alex@example.com", REQUEST, "Bearer t"))
                .isInstanceOf(InvalidInputException.class);
        verify(appointments, never()).save(any());
        verify(invoices, never()).request(any(), any());
    }
 
    @Test
    void find_returnsTheCustomersOwnAppointment() {
        Appointment appointment = booked("auth0|customer");
        when(appointments.findByAppointmentIdAndCustomerSub(appointment.getAppointmentId(), "auth0|customer"))
                .thenReturn(Optional.of(appointment));
 
        assertThat(service.find("auth0|customer", appointment.getAppointmentId()).serviceName()).isEqualTo("Haircut");
    }
 
    @Test
    void find_someoneElsesAppointment_isNotFound() {
        UUID id = UUID.randomUUID();
        when(appointments.findByAppointmentIdAndCustomerSub(id, "auth0|other")).thenReturn(Optional.empty());
 
        assertThatThrownBy(() -> service.find("auth0|other", id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.appointments.notFound");
    }
 
    @Test
    void findMine_splitsUpcomingFromHistory() {
        Appointment tomorrow = bookedAt(LocalDate.of(2099, 1, 2), LocalTime.of(14, 0));
        Appointment nextWeek = bookedAt(LocalDate.of(2099, 1, 8), LocalTime.of(9, 0));
        Appointment lastMonth = bookedAt(LocalDate.of(2098, 12, 1), LocalTime.of(9, 0));
        Appointment earlierToday = bookedAt(LocalDate.of(2099, 1, 1), LocalTime.of(9, 30));
        Appointment cancelled = bookedAt(LocalDate.of(2099, 1, 9), LocalTime.of(11, 0));
        cancelled.cancel(NOW);
        when(appointments.findAllByCustomerSubOrderByAppointmentDateAscStartTimeAsc("auth0|customer"))
                .thenReturn(List.of(lastMonth, earlierToday, tomorrow, nextWeek, cancelled));
 
        MyAppointmentsResponseDTO mine = service.findMine("auth0|customer");
 
        assertThat(mine.cancellationNoticeHours()).isEqualTo(24);
        assertThat(mine.upcoming()).extracting(CustomerAppointmentDTO::appointmentId)
                .containsExactly(tomorrow.getAppointmentId(), nextWeek.getAppointmentId());
        assertThat(mine.history()).extracting(CustomerAppointmentDTO::appointmentId)
                .containsExactly(cancelled.getAppointmentId(), earlierToday.getAppointmentId(),
                        lastMonth.getAppointmentId());
    }
 
    @Test
    void findMine_saysWhichVisitsCanStillBeCancelled() {
        Appointment inMoreThan24h = bookedAt(LocalDate.of(2099, 1, 2), LocalTime.of(10, 30));
        Appointment inLessThan24h = bookedAt(LocalDate.of(2099, 1, 2), LocalTime.of(9, 30));
        when(appointments.findAllByCustomerSubOrderByAppointmentDateAscStartTimeAsc("auth0|customer"))
                .thenReturn(List.of(inLessThan24h, inMoreThan24h));
 
        List<CustomerAppointmentDTO> upcoming = service.findMine("auth0|customer").upcoming();
 
        assertThat(upcoming.get(0).cancellable()).isFalse();
        assertThat(upcoming.get(1).cancellable()).isTrue();
        assertThat(upcoming.get(1).cancelDeadline()).isEqualTo(LocalDateTime.of(2099, 1, 1, 10, 30));
    }
 
    @Test
    void cancel_beforeTheDeadline_cancelsAndSendsTheEmails() {
        Appointment appointment = bookedAt(LocalDate.of(2099, 1, 3), LocalTime.of(10, 0));
        Appointment cancelled = bookedAt(LocalDate.of(2099, 1, 3), LocalTime.of(10, 0));
        cancelled.cancel(NOW);
        when(appointments.findByAppointmentIdAndCustomerSub(appointment.getAppointmentId(), "auth0|customer"))
                .thenReturn(Optional.of(appointment), Optional.of(cancelled));
        when(appointments.cancelIfBooked(appointment.getAppointmentId(), "auth0|customer", NOW)).thenReturn(1);
 
        CustomerAppointmentDTO result = service.cancel("auth0|customer", appointment.getAppointmentId(),
                "alex@example.com", Locale.FRENCH);
 
        assertThat(result.status()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(result.cancellable()).isFalse();
        verify(appointments).cancelIfBooked(appointment.getAppointmentId(), "auth0|customer", NOW);
        verify(notifier).appointmentCancelled(cancelled, "alex@example.com", Locale.FRENCH);
    }
 
    @Test
    void cancel_whenAnotherRequestCancelledFirst_isAConflictAndSendsNothing() {
        Appointment appointment = bookedAt(LocalDate.of(2099, 1, 3), LocalTime.of(10, 0));
        when(appointments.findByAppointmentIdAndCustomerSub(appointment.getAppointmentId(), "auth0|customer"))
                .thenReturn(Optional.of(appointment));
        when(appointments.cancelIfBooked(appointment.getAppointmentId(), "auth0|customer", NOW)).thenReturn(0);
 
        assertThatThrownBy(() -> service.cancel("auth0|customer", appointment.getAppointmentId(), null,
                Locale.ENGLISH))
                .isInstanceOf(ConflictException.class)
                .hasMessage("error.appointments.alreadyCancelled");
        verifyNoInteractions(notifier);
    }
 
    @Test
    void cancel_afterTheDeadline_isRefusedAndNothingIsSent() {
        Appointment appointment = bookedAt(LocalDate.of(2099, 1, 1), LocalTime.of(18, 0));
        when(appointments.findByAppointmentIdAndCustomerSub(appointment.getAppointmentId(), "auth0|customer"))
                .thenReturn(Optional.of(appointment));
 
        assertThatThrownBy(() -> service.cancel("auth0|customer", appointment.getAppointmentId(), null,
                Locale.ENGLISH))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("error.appointments.tooLateToCancel");
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        verify(appointments, never()).cancelIfBooked(any(), any(), any());
        verifyNoInteractions(notifier);
    }
 
    @Test
    void cancel_twice_isAConflict() {
        Appointment appointment = bookedAt(LocalDate.of(2099, 1, 3), LocalTime.of(10, 0));
        appointment.cancel(NOW);
        when(appointments.findByAppointmentIdAndCustomerSub(appointment.getAppointmentId(), "auth0|customer"))
                .thenReturn(Optional.of(appointment));
 
        assertThatThrownBy(() -> service.cancel("auth0|customer", appointment.getAppointmentId(), null,
                Locale.ENGLISH))
                .isInstanceOf(ConflictException.class)
                .hasMessage("error.appointments.alreadyCancelled");
        verify(appointments, never()).cancelIfBooked(any(), any(), any());
        verifyNoInteractions(notifier);
    }
 
    @Test
    void cancel_someoneElsesAppointment_isNotFound() {
        UUID id = UUID.randomUUID();
        when(appointments.findByAppointmentIdAndCustomerSub(id, "auth0|other")).thenReturn(Optional.empty());
 
        assertThatThrownBy(() -> service.cancel("auth0|other", id, null, Locale.ENGLISH))
                .isInstanceOf(NotFoundException.class);
        verify(notifier, never()).appointmentCancelled(any(), anyString(), any());
    }
}
 