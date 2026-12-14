package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;

import java.util.List;
import java.util.UUID;

public interface CatalogService {

    /** Active services sorted by category then name. A null category means every category. */
    List<ServiceResponseModel> getActiveServices(ServiceCategoryEnum category);

    /** One active service. Throws NotFoundException when it is unknown or inactive. */
    ServiceResponseModel getActiveService(UUID serviceId);

    List<ServiceResponseModel> getAllServices();
    ServiceResponseModel addService(ServiceRequestModel request);
    ServiceResponseModel updateService(UUID serviceId, ServiceRequestModel request);

    void deactivateService(UUID serviceId);
}
