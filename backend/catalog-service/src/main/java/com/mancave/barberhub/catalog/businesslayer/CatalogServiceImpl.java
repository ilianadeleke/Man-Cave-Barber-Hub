package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.dataaccesslayer.BarberService;
import com.mancave.barberhub.catalog.dataaccesslayer.BarberServiceRepository;
import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;
import com.mancave.barberhub.catalog.utils.exceptions.ForbiddenException;
import com.mancave.barberhub.catalog.utils.exceptions.NotFoundException;
import com.mancave.barberhub.catalog.utils.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    static final String ADMIN_ROLE = "ADMIN";

    private final BarberServiceRepository barberServiceRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponseModel> getActiveServices() {
        return barberServiceRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(ServiceResponseModel::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponseModel> getAllServices(AuthenticatedUser user) {
        requireAdminRole(user);
        return barberServiceRepository.findAllByOrderByNameAsc().stream()
                .map(ServiceResponseModel::from)
                .toList();
    }

    @Override
    @Transactional
    public ServiceResponseModel addService(AuthenticatedUser user, ServiceRequestModel request) {
        requireAdminRole(user);

        BarberService service = barberServiceRepository.save(BarberService.create(
                request.name(),
                request.description(),
                request.category(),
                request.durationMinutes(),
                request.price(),
                request.active()));

        log.info("Admin {} added service {}", user.auth0UserId(), service.getServiceId());
        return ServiceResponseModel.from(service);
    }

    @Override
    @Transactional
    public ServiceResponseModel updateService(AuthenticatedUser user, UUID serviceId, ServiceRequestModel request) {
        requireAdminRole(user);

        BarberService service = findService(serviceId);
        service.update(
                request.name(),
                request.description(),
                request.category(),
                request.durationMinutes(),
                request.price(),
                request.active());

        BarberService saved = barberServiceRepository.save(service);
        log.info("Admin {} updated service {}", user.auth0UserId(), serviceId);
        return ServiceResponseModel.from(saved);
    }

    @Override
    @Transactional
    public void deactivateService(AuthenticatedUser user, UUID serviceId) {
        requireAdminRole(user);

        BarberService service = findService(serviceId);
        service.deactivate();
        barberServiceRepository.save(service);
        log.info("Admin {} deactivated service {}", user.auth0UserId(), serviceId);
    }

    private BarberService findService(UUID serviceId) {
        return barberServiceRepository.findById(serviceId)
                .orElseThrow(() -> new NotFoundException("error.service.notFound"));
    }

    private static void requireAdminRole(AuthenticatedUser user) {
        if (!user.hasRole(ADMIN_ROLE)) {
            throw new ForbiddenException("error.forbidden.adminOnly");
        }
    }
}