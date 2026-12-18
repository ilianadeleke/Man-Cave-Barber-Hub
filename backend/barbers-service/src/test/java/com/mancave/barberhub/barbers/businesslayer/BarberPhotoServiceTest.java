package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.*;
import com.mancave.barberhub.barbers.domainclientlayer.media.SupabaseImageStorage;
import com.mancave.barberhub.barbers.domainclientlayer.media.ValidatedImageTest;
import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import com.mancave.barberhub.barbers.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BarberPhotoServiceTest {
    private static final String OLD_LINK = "https://example.com/old.png";
    private static final String NEW_LINK = "https://example.com/new.png";
    private final BarberRepository repository = mock(BarberRepository.class);
    private final SupabaseImageStorage storage = mock(SupabaseImageStorage.class);
    private final BarberPhotoService service = new BarberPhotoService(repository, storage);
    private final Barber barber = new Barber("Leo", "Tremblay",
            new BarberContactInfo("leo@example.com", "5145550100"),
            new CommissionRate(new BigDecimal("60"), new BigDecimal("40")),
            BarberStatusEnum.ACTIVE, null, OLD_LINK, Set.of(UUID.randomUUID()));

    @BeforeEach
    void setup() {
        when(repository.findByBarberIdentifier(any())).thenReturn(Optional.of(barber));
        when(storage.newKey(eq("barbers"), eq(barber.getBarberId()), any())).thenReturn("new-object");
        when(storage.publicUrl("new-object")).thenReturn(NEW_LINK);
        when(storage.ownedKey(OLD_LINK, "barbers", barber.getBarberId())).thenReturn(Optional.of("old-object"));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void cleanup() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private void complete(int status) {
        TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCompletion(status));
    }

    @Test
    void uploadsNewPhotoAndDeletesOldOnlyAfterCommit() throws Exception {
        var updated = service.upload(barber.getBarberId(), ValidatedImageTest.png());
        assertThat(updated.profilePhotoUrl()).isEqualTo(NEW_LINK);
        assertThat(updated.barberStatus()).isEqualTo(BarberStatusEnum.ACTIVE);
        verify(repository).flush();
        verify(storage, never()).delete(anyString());
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(storage).delete("old-object");
    }

    @Test
    void removesPhotoWithoutChangingEmployeeStatus() {
        var updated = service.remove(barber.getBarberId());
        assertThat(updated.profilePhotoUrl()).isNull();
        assertThat(updated.barberStatus()).isEqualTo(BarberStatusEnum.ACTIVE);
        verify(storage, never()).delete(anyString());
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(storage).delete("old-object");
    }

    @Test
    void cleansNewObjectOnRollbackButKeepsOldObject() throws Exception {
        service.upload(barber.getBarberId(), ValidatedImageTest.png());
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(storage).delete("new-object");
        verify(storage, never()).delete("old-object");
    }

    @Test
    void storageFailureDoesNotChangeDatabaseLink() throws Exception {
        doThrow(new EmployeeIntegrationException("error.image.unavailable")).when(storage).upload(anyString(), any());
        var file = ValidatedImageTest.png();
        assertThatThrownBy(() -> service.upload(barber.getBarberId(), file))
                .isInstanceOf(EmployeeIntegrationException.class);
        assertThat(barber.getProfilePhotoUrl()).isEqualTo(OLD_LINK);
        verify(repository, never()).flush();
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(storage).delete("new-object");
    }

    @Test
    void cleanupFailureDoesNotUndoCompletedProfileUpdate() {
        doThrow(new EmployeeIntegrationException("error.image.unavailable")).when(storage).delete("old-object");
        assertThat(service.remove(barber.getBarberId()).profilePhotoUrl()).isNull();
        assertThatCode(() -> complete(TransactionSynchronization.STATUS_COMMITTED)).doesNotThrowAnyException();
    }

    @Test
    void unknownBarberCannotUploadOrRemove() throws Exception {
        when(repository.findByBarberIdentifier(any())).thenReturn(Optional.empty());
        var file = ValidatedImageTest.png();
        assertThatThrownBy(() -> service.upload(barber.getBarberId(), file)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.remove(barber.getBarberId())).isInstanceOf(NotFoundException.class);
        verify(storage, never()).upload(anyString(), any());
    }
}
