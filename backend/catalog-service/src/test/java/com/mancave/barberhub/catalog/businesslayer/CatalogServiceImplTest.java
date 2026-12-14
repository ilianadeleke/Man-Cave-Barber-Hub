package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.dataaccesslayer.BarberService;
import com.mancave.barberhub.catalog.dataaccesslayer.BarberServiceRepository;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {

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
    void getActiveServices_returnsOnlyTheActiveServices() {
        when(barberServiceRepository.findAllByActiveTrueOrderByNameAsc()).thenReturn(List.of(haircut(true)));

        List<ServiceResponseModel> services = catalogService.getActiveServices(null);

        assertThat(services).extracting(ServiceResponseModel::name).containsExactly("Haircut");
        verify(barberServiceRepository, never()).findAllByOrderByNameAsc();
    }

    @Test
    void getAllServices_includesHiddenServices() {
        when(barberServiceRepository.findAllByOrderByNameAsc()).thenReturn(List.of(haircut(true), haircut(false)));

        List<ServiceResponseModel> services = catalogService.getAllServices();

        assertThat(services).extracting(ServiceResponseModel::active).containsExactly(true, false);
    }

    @Test
    void addService_savesANewService() {
        when(barberServiceRepository.save(any(BarberService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServiceResponseModel body = catalogService.addService(REQUEST);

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
    void updateService_changesEveryField() {
        BarberService existing = haircut(true);
        when(barberServiceRepository.findById(existing.getServiceId())).thenReturn(Optional.of(existing));
        when(barberServiceRepository.save(existing)).thenReturn(existing);

        ServiceResponseModel body = catalogService.updateService(existing.getServiceId(), REQUEST);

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

        assertThatThrownBy(() -> catalogService.updateService(unknownId, REQUEST))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.service.notFound");
        verify(barberServiceRepository, never()).save(any());
    }

    @Test
    void deactivateService_hidesTheServiceWithoutDeletingIt() {
        BarberService existing = haircut(true);
        when(barberServiceRepository.findById(existing.getServiceId())).thenReturn(Optional.of(existing));

        catalogService.deactivateService(existing.getServiceId());

        assertThat(existing.isActive()).isFalse();
        verify(barberServiceRepository).save(existing);
        verify(barberServiceRepository, never()).delete(any());
        verify(barberServiceRepository, never()).deleteById(any());
    }

    @Test
    void deactivateService_unknownService_throwsNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(barberServiceRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.deactivateService(unknownId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void addService_withDisplayOptions_savesTheBadgeAndPriceFrom() {
        ServiceRequestModel request = new ServiceRequestModel("Colour treatment", "Price set at consultation",
                ServiceCategoryEnum.COLOUR, 90, new BigDecimal("60.00"), true, "New", true);
        when(barberServiceRepository.save(any(BarberService.class))).thenAnswer(call -> call.getArgument(0));

        ServiceResponseModel response = catalogService.addService(request);

        assertThat(response.badge()).isEqualTo("New");
        assertThat(response.priceFrom()).isTrue();
    }

    @Test
    void getActiveServices_sortsByCategoryThenNameAndFiltersByCategory() {
        BarberService beard = BarberService.create("Beard cut", "Trim", ServiceCategoryEnum.BEARD, 30,
                new BigDecimal("30.00"), true);
        BarberService senior = BarberService.create("Senior cut", "65 and over", ServiceCategoryEnum.HAIRCUT, 30,
                new BigDecimal("25.00"), true);
        when(barberServiceRepository.findAllByActiveTrueOrderByNameAsc())
                .thenReturn(List.of(beard, haircut(true), senior));

        assertThat(catalogService.getActiveServices(null)).extracting(ServiceResponseModel::name)
                .containsExactly("Haircut", "Senior cut", "Beard cut");
        assertThat(catalogService.getActiveServices(ServiceCategoryEnum.BEARD)).extracting(ServiceResponseModel::name)
                .containsExactly("Beard cut");
    }

    @Test
    void getActiveService_whenTheServiceIsInactive_throwsNotFound() {
        BarberService hidden = haircut(false);
        when(barberServiceRepository.findById(hidden.getServiceId())).thenReturn(Optional.of(hidden));

        assertThatThrownBy(() -> catalogService.getActiveService(hidden.getServiceId()))
                .isInstanceOf(NotFoundException.class);
    }
}
