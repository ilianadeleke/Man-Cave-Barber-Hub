package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.dataaccesslayer.BarberService;
import com.mancave.barberhub.catalog.dataaccesslayer.BarberServiceRepository;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;
import com.mancave.barberhub.catalog.utils.exceptions.ForbiddenException;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import com.mancave.barberhub.catalog.utils.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {

    private static final AuthenticatedUser ADMIN =
            new AuthenticatedUser("auth0|admin", "owner@mail.com", true, Set.of("ADMIN"));
    private static final AuthenticatedUser CUSTOMER =
            new AuthenticatedUser("auth0|customer", "alex@mail.com", true, Set.of("CUSTOMER"));
    private static final AuthenticatedUser BARBER =
            new AuthenticatedUser("auth0|barber", "sam@mail.com", true, Set.of("BARBER"));

    private static final ServiceRequestModel REQUEST = new ServiceRequestModel("Haircut and Beard",
            "Full cut plus beard shape-up", ServiceCategoryEnum.PACKAGE, 60, new BigDecimal("50.00"), true);

    @Mock
    private BarberServiceRepository barberServiceRepository;

    @InjectMocks
    private CatalogServiceImpl catalogService;

    private static BarberService haircut(boolean active) {
        return BarberService.create("Haircut", "Clipper or scissors, wash included",
                ServiceCategoryEnum.HAIRCUT, 45, new BigDecimal("35.00"), active);
    }

    @Test
    void getActiveServices_returnsTheActiveServicesWithoutNeedingALogin() {
        when(barberServiceRepository.findAllByActiveTrueOrderByNameAsc()).thenReturn(List.of(haircut(true)));

        List<ServiceResponseModel> services = catalogService.getActiveServices();

        assertThat(services).extracting(ServiceResponseModel::name).containsExactly("Haircut");
        verify(barberServiceRepository, never()).findAllByOrderByNameAsc();
    }

    @Test
    void getAllServices_asAdmin_includesHiddenServices() {
        when(barberServiceRepository.findAllByOrderByNameAsc()).thenReturn(List.of(haircut(true), haircut(false)));

        List<ServiceResponseModel> services = catalogService.getAllServices(ADMIN);

        assertThat(services).extracting(ServiceResponseModel::active).containsExactly(true, false);
    }

    @Test
    void getAllServices_asCustomer_isForbidden() {
        assertThatThrownBy(() -> catalogService.getAllServices(CUSTOMER))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("error.forbidden.adminOnly");
        verifyNoInteractions(barberServiceRepository);
    }

    @Test
    void addService_asAdmin_savesANewService() {
        when(barberServiceRepository.save(any(BarberService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServiceResponseModel body = catalogService.addService(ADMIN, REQUEST);

        ArgumentCaptor<BarberService> saved = ArgumentCaptor.forClass(BarberService.class);
        verify(barberServiceRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Haircut and Beard");
        assertThat(saved.getValue().getDescription()).isEqualTo("Full cut plus beard shape-up");
        assertThat(saved.getValue().getCategory()).isEqualTo(ServiceCategoryEnum.PACKAGE);
        assertThat(saved.getValue().getDurationMinutes()).isEqualTo(60);
        assertThat(saved.getValue().getPrice()).isEqualTo(new BigDecimal("50.00"));
        assertThat(saved.getValue().isActive()).isTrue();
        assertThat(body.serviceId()).isEqualTo(saved.getValue().getServiceId());
    }

    @Test
    void addService_asCustomer_isForbiddenAndSavesNothing() {
        assertThatThrownBy(() -> catalogService.addService(CUSTOMER, REQUEST))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(barberServiceRepository);
    }

    @Test
    void updateService_asAdmin_changesEveryField() {
        BarberService existing = haircut(true);
        when(barberServiceRepository.findById(existing.getServiceId())).thenReturn(Optional.of(existing));
        when(barberServiceRepository.save(existing)).thenReturn(existing);

        ServiceResponseModel body = catalogService.updateService(ADMIN, existing.getServiceId(), REQUEST);

        assertThat(body.serviceId()).isEqualTo(existing.getServiceId());
        assertThat(body.name()).isEqualTo("Haircut and Beard");
        assertThat(body.description()).isEqualTo("Full cut plus beard shape-up");
        assertThat(body.category()).isEqualTo(ServiceCategoryEnum.PACKAGE);
        assertThat(body.durationMinutes()).isEqualTo(60);
        assertThat(body.price()).isEqualTo(new BigDecimal("50.00"));
    }

    @Test
    void updateService_unknownService_throwsNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(barberServiceRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.updateService(ADMIN, unknownId, REQUEST))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.service.notFound");
        verify(barberServiceRepository, never()).save(any());
    }

    @Test
    void updateService_asBarber_isForbidden() {
        assertThatThrownBy(() -> catalogService.updateService(BARBER, UUID.randomUUID(), REQUEST))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(barberServiceRepository);
    }

    @Test
    void deactivateService_asAdmin_hidesTheServiceWithoutDeletingIt() {
        BarberService existing = haircut(true);
        when(barberServiceRepository.findById(existing.getServiceId())).thenReturn(Optional.of(existing));

        catalogService.deactivateService(ADMIN, existing.getServiceId());

        assertThat(existing.isActive()).isFalse();
        verify(barberServiceRepository).save(existing);
        verify(barberServiceRepository, never()).delete(any());
        verify(barberServiceRepository, never()).deleteById(any());
    }

    @Test
    void deactivateService_unknownService_throwsNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(barberServiceRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.deactivateService(ADMIN, unknownId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deactivateService_asCustomer_isForbidden() {
        assertThatThrownBy(() -> catalogService.deactivateService(CUSTOMER, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(barberServiceRepository);
    }
}