package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberContactInfo;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberIdentifier;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import com.mancave.barberhub.barbers.dataaccesslayer.CommissionRate;
import com.mancave.barberhub.barbers.domainclientlayer.EmployeeDependenciesClient;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;
import com.mancave.barberhub.barbers.presentationlayer.DeactivationPreviewDTO;
import com.mancave.barberhub.barbers.utils.exceptions.ConflictException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.barbers.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeManagementService {
    private final BarberRepository repository;
    private final EmployeeDependenciesClient dependencies;
    private final UpcomingAppointmentsLookup upcomingAppointments;

    @Transactional
    public BarberResponseDTO update(UUID id, EmployeeFormDTO form) {
        Barber barber = findForUpdate(id);
        if (!"BARBER".equals(form.role())) {
            throw new InvalidInputException("error.employee.role");
        }
        if (form.barberStatus() != barber.getBarberStatus()) {
            throw new ConflictException("error.employee.statusChange", "barberStatus");
        }
        CommissionRate rate;
        try {
            rate = new CommissionRate(form.barberPercentage(), form.shopPercentage());
        } catch (IllegalArgumentException | ArithmeticException ex) {
            throw new InvalidInputException("error.employee.commission");
        }
        String email = form.email().trim().toLowerCase(Locale.ROOT);
        if (repository.findByContactInfo_EmailIgnoreCase(email)
                .filter(existing -> !existing.getBarberId().equals(id)).isPresent()) {
            throw new ConflictException("error.employee.emailTaken", "email");
        }
        if (form.profilePhotoUrl() != null && !Objects.equals(form.profilePhotoUrl(), barber.getProfilePhotoUrl())) {
            throw new InvalidInputException("error.image.useUpload");
        }
        dependencies.validateServices(form.serviceIds());
        barber.updateProfile(form.firstName(), form.lastName(), new BarberContactInfo(email, form.phoneNumber()),
                rate, form.bio(), barber.getProfilePhotoUrl(), form.serviceIds());
        repository.flush();
        return BarberResponseDTO.from(barber);
    }

    @Transactional(readOnly = true)
    public DeactivationPreviewDTO previewDeactivation(UUID id) {
        Barber barber = repository.findById(new BarberIdentifier(id))
                .orElseThrow(() -> new NotFoundException("error.employee.notFound"));
        return new DeactivationPreviewDTO(barber.isActive() ? upcomingAppointments.countUpcoming(id) : 0);
    }

    @Transactional
    public BarberResponseDTO deactivate(UUID id, boolean confirmUpcoming) {
        Barber barber = findForUpdate(id);
        if (!barber.isActive()) {
            return BarberResponseDTO.from(barber);
        }
        if (upcomingAppointments.countUpcoming(id) > 0 && !confirmUpcoming) {
            throw new ConflictException("error.employee.upcomingAppointments");
        }
        barber.deactivate();
        repository.flush();
        return BarberResponseDTO.from(barber);
    }

    private Barber findForUpdate(UUID id) {
        return repository.findByBarberIdentifier(new BarberIdentifier(id))
                .orElseThrow(() -> new NotFoundException("error.employee.notFound"));
    }
}
