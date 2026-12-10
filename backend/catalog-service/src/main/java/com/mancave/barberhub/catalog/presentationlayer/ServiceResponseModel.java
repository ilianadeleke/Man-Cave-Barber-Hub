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
        boolean active) {

    public static ServiceResponseModel from(BarberService service) {
        return new ServiceResponseModel(
                service.getServiceId(),
                service.getName(),
                service.getDescription(),
                service.getCategory(),
                service.getDurationMinutes(),
                service.getPrice(),
                service.isActive());
    }
}