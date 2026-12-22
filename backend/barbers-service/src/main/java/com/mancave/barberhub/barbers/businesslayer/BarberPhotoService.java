package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberIdentifier;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import com.mancave.barberhub.barbers.domainclientlayer.media.SupabaseImageStorage;
import com.mancave.barberhub.barbers.domainclientlayer.media.ValidatedImage;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import com.mancave.barberhub.barbers.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BarberPhotoService {
    private static final String RESOURCE = "barbers";

    private final BarberRepository repository;
    private final SupabaseImageStorage storage;

    @Transactional
    public BarberResponseDTO upload(UUID id, MultipartFile file) {
        ValidatedImage image = ValidatedImage.from(file);
        Barber barber = findForUpdate(id);
        String oldUrl = barber.getProfilePhotoUrl();
        String key = storage.newKey(RESOURCE, id, image);
        registerCleanup(id, oldUrl, key);
        storage.upload(key, image);
        barber.changePhoto(storage.publicUrl(key));
        repository.flush();
        return BarberResponseDTO.from(barber);
    }

    @Transactional
    public BarberResponseDTO remove(UUID id) {
        Barber barber = findForUpdate(id);
        registerCleanup(id, barber.getProfilePhotoUrl(), null);
        barber.changePhoto(null);
        repository.flush();
        return BarberResponseDTO.from(barber);
    }

    private Barber findForUpdate(UUID id) {
        return repository.findByBarberIdentifier(new BarberIdentifier(id))
                .orElseThrow(() -> new NotFoundException("error.employee.notFound"));
    }

    /** New objects are removed on rollback; old objects only after their replacement is committed. */
    private void registerCleanup(UUID id, String oldUrl, String newKey) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    storage.ownedKey(oldUrl, RESOURCE, id).ifPresent(BarberPhotoService.this::tryDelete);
                } else if (status == STATUS_ROLLED_BACK && newKey != null) {
                    tryDelete(newKey);
                }
            }
        });
    }

    private void tryDelete(String key) {
        try {
            storage.delete(key);
        } catch (EmployeeIntegrationException ex) {
            // The database is already committed/rolled back; retain an audit trail for orphan cleanup.
            log.warn("Unable to clean up storage object {}", key);
        }
    }
}
