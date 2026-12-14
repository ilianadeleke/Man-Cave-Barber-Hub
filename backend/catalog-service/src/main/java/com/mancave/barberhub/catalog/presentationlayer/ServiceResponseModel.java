package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.dataaccesslayer.BarberService;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;

import java.math.BigDecimal;
import java.util.UUID;

public record ServiceResponseModel(
        UUID serviceId,
        String name,
        String description,
        ServiceCategoryEnum category,
        int durationMinutes,
        BigDecimal price,
        boolean active,
        String badge,
        boolean priceFrom) {

    public ServiceResponseModel(UUID serviceId, String name, String description, ServiceCategoryEnum category,
                                int durationMinutes, BigDecimal price, boolean active) {
        this(serviceId, name, description, category, durationMinutes, price, active, null, false);
    }

    public static ServiceResponseModel from(BarberService service) {
        return new ServiceResponseModel(
                service.getServiceId(),
                service.getName(),
                service.getDescription(),
                service.getCategory(),
                service.getDurationMinutes(),
                service.getPrice(),
                service.isActive(),
                service.getBadge(),
                service.isPriceFrom());
    }
}
