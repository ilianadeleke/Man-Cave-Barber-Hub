package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.*;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EmployeeProfileWriter {
    private final BarberRepository repository;

    @Transactional
    public BarberResponseDTO finish(UUID id, BarberStatusEnum status) {
        Barber barber = repository.findById(new BarberIdentifier(id)).orElseThrow();
        if (status == BarberStatusEnum.ACTIVE) barber.activate();
        return BarberResponseDTO.from(barber);
    }

    @Transactional
    public void discard(UUID id) {
        repository.deleteById(new BarberIdentifier(id));
    }
}
