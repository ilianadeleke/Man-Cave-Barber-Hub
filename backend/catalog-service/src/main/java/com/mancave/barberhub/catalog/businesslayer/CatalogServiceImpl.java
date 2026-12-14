package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.dataaccesslayer.BarberService;
import com.mancave.barberhub.catalog.dataaccesslayer.BarberServiceRepository;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final BarberServiceRepository barberServiceRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponseModel> getActiveServices(ServiceCategoryEnum category) {
        // The repository sorts by name; a stable sort by category keeps that order inside each category.
        return barberServiceRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .filter(service -> category == null || service.getCategory() == category)
                .sorted(Comparator.comparing(BarberService::getCategory))
                .map(ServiceResponseModel::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponseModel getActiveService(UUID serviceId) {
        return barberServiceRepository.findById(serviceId)
                .filter(BarberService::isActive)
                .map(ServiceResponseModel::from)
                .orElseThrow(() -> new NotFoundException("error.service.notFound"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponseModel> getAllServices() {
        return barberServiceRepository.findAllByOrderByNameAsc().stream()
                .map(ServiceResponseModel::from)
                .toList();
    }

    @Override
    @Transactional
    public ServiceResponseModel addService(ServiceRequestModel request) {
        BarberService created = BarberService.create(
                request.name(),
                request.description(),
                request.category(),
                request.durationMinutes(),
                request.price(),
                request.active());
        created.updateDisplay(request.badge(), request.isPriceFrom());
        BarberService service = barberServiceRepository.save(created);

        log.info("Added service {}", service.getServiceId());
        return ServiceResponseModel.from(service);
    }

    @Override
    @Transactional
    public ServiceResponseModel updateService(UUID serviceId, ServiceRequestModel request) {
        BarberService service = findService(serviceId);
        service.update(
                request.name(),
                request.description(),
                request.category(),
                request.durationMinutes(),
                request.price(),
                request.active());
        service.updateDisplay(request.badge(), request.isPriceFrom());

        BarberService saved = barberServiceRepository.save(service);
        log.info("Updated service {}", serviceId);
        return ServiceResponseModel.from(saved);
    }

    @Override
    @Transactional
    public void deactivateService(UUID serviceId) {
        BarberService service = findService(serviceId);
        service.deactivate();
        barberServiceRepository.save(service);
        log.info("Deactivated service {}", serviceId);
    }

    private BarberService findService(UUID serviceId) {
        return barberServiceRepository.findById(serviceId)
                .orElseThrow(() -> new NotFoundException("error.service.notFound"));
    }
}
