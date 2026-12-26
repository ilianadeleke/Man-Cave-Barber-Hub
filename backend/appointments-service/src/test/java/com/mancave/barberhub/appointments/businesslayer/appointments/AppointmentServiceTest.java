package com.mancave.barberhub.appointments.businesslayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.slots.SlotService;
import com.mancave.barberhub.appointments.businesslayer.slots.SlotService.FreeSlot;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentRequestDTO;
import com.mancave.barberhub.appointments.presentationlayer.appointments.AppointmentResponseDTO;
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
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
    private AppointmentService service;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(slotService, appointments, invoices, Clock.fixed(NOW, ZoneOffset.UTC));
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
}
