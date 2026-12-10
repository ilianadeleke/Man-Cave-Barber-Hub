package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.domainclientlayer.EmployeeDependenciesClient;
import com.mancave.barberhub.barbers.presentationlayer.*;
import com.mancave.barberhub.barbers.utils.exceptions.ConflictException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** External operations are deliberately outside the profile writer's transactions. */
@Service
@RequiredArgsConstructor
public class EmployeeCreationService {
    private final BarberService barbers;
    private final EmployeeProfileWriter writer;
    private final EmployeeDependenciesClient dependencies;

    public BarberResponseDTO create(EmployeeFormDTO form) {
        dependencies.validateServices(form.serviceIds());
        // Persist inactive until the identity account is known to exist. Never advertise a partial account.
        var pending = new EmployeeFormDTO(form.firstName(), form.lastName(), form.email(), form.phoneNumber(),
                form.role(), form.barberPercentage(), form.shopPercentage(), BarberStatusEnum.INACTIVE,
                form.bio(), form.profilePhotoUrl(), form.serviceIds());
        BarberResponseDTO profile = barbers.createBarber(pending);
        EmployeeDependenciesClient.Result account;
        try {
            account = dependencies.provision(profile);
        } catch (ConflictException | InvalidInputException rejected) {
            writer.discard(profile.barberId());
            throw rejected;
        }
        // Ambiguous transport failures intentionally retain an inactive profile for reconciliation.
        return writer.finish(profile.barberId(), form.barberStatus()).withInvitation(account.invitationRequested());
    }
}
