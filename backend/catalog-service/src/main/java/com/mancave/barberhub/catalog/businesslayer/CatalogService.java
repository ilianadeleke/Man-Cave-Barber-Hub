package com.mancave.barberhub.catalog.businesslayer;

import com.mancave.barberhub.catalog.presentationlayer.ServiceRequestModel;
import com.mancave.barberhub.catalog.presentationlayer.ServiceResponseModel;
import com.mancave.barberhub.catalog.utils.security.AuthenticatedUser;

import java.util.List;
import java.util.UUID;

public interface CatalogService {

    List<ServiceResponseModel> getActiveServices();
    List<ServiceResponseModel> getAllServices(AuthenticatedUser user);
    ServiceResponseModel addService(AuthenticatedUser user, ServiceRequestModel request);
    ServiceResponseModel updateService(AuthenticatedUser user, UUID serviceId, ServiceRequestModel request);

    void deactivateService(AuthenticatedUser user, UUID serviceId);
}