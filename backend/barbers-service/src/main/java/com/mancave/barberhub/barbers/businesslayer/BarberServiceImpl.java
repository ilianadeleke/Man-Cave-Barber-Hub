
package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.businesslayer.availability.DefaultWorkingWeek;
import com.mancave.barberhub.barbers.dataaccesslayer.*;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDayRepository;
import com.mancave.barberhub.barbers.presentationlayer.ActiveBarberDTO;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;
import com.mancave.barberhub.barbers.utils.exceptions.DuplicateBarberException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;

import jakarta.validation.Validator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BarberServiceImpl implements BarberService {

    private final BarberRepository barberRepository;
    private final Validator validator;
    private final WorkingDayRepository workingDayRepository;

    @Override
    @Transactional
    public Barber addBarber(EmployeeFormDTO employeeForm) {

        validateEmployee(employeeForm);
        if (employeeForm.profilePhotoUrl() != null) {
            throw new InvalidInputException("error.image.useUpload");
        }

        String normalizedEmail = employeeForm.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        checkDuplicate(normalizedEmail);

        BarberContactInfo contactInfo =
                new BarberContactInfo(
                        normalizedEmail,
                        employeeForm.phoneNumber()
                );

        CommissionRate commissionRate =
                new CommissionRate(
                        employeeForm.barberPercentage(),
                        employeeForm.shopPercentage()
                );

        Barber barber = new Barber(
                employeeForm.firstName(),
                employeeForm.lastName(),
                contactInfo,
                commissionRate,
                employeeForm.barberStatus(),
                employeeForm.bio(),
                null,
                employeeForm.serviceIds()
        );

        Barber saved = barberRepository.save(barber);
        workingDayRepository.saveAll(DefaultWorkingWeek.forBarber(saved.getBarberId()));
        return saved;
    }

    @Override
    @Transactional
    public BarberResponseDTO createBarber(
            EmployeeFormDTO employeeForm
    ) {

        Barber barber = addBarber(employeeForm);

        return BarberResponseDTO.from(barber);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BarberResponseDTO> getAllBarbers() {

        return barberRepository.findAll()
                .stream()
                .map(BarberResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActiveBarberDTO> getActiveBarbers(UUID serviceId) {
        List<Barber> barbers = serviceId == null
                ? barberRepository.findAllByBarberStatusOrderByFirstNameAscLastNameAsc(BarberStatusEnum.ACTIVE)
                : barberRepository.findAllByBarberStatusAndServiceIdsContainingOrderByFirstNameAscLastNameAsc(
                        BarberStatusEnum.ACTIVE, serviceId);
        return barbers.stream().map(ActiveBarberDTO::from).toList();
    }

    private void validateEmployee(EmployeeFormDTO employeeForm) {

        if (employeeForm == null) {
            throw new InvalidInputException(
                    "error.validation.invalidFields"
            );
        }

        var violations = validator.validate(employeeForm);

        if (!violations.isEmpty()) {

            String message = violations.stream()
                    .map(violation ->
                            violation.getPropertyPath()
                                    + ": "
                                    + violation.getMessage()
                    )
                    .sorted()
                    .collect(Collectors.joining("; "));

            throw new InvalidInputException(message);
        }

        if (!"BARBER".equals(employeeForm.role())) {
            throw new InvalidInputException(
                    "error.employee.role"
            );
        }

        try {

            new CommissionRate(
                    employeeForm.barberPercentage(),
                    employeeForm.shopPercentage()
            );

        } catch (IllegalArgumentException | ArithmeticException exception) {

            throw new InvalidInputException(
                    "error.employee.commission"
            );
        }
    }

    private void checkDuplicate(String email) {

        if (barberRepository
                .existsByContactInfo_EmailIgnoreCase(email)) {

            throw new DuplicateBarberException(
                    "error.employee.emailTaken"
            );
        }

    }
}
