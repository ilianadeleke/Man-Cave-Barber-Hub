package com.mancave.barberhub.appointments.domainclientlayer;

import com.mancave.barberhub.appointments.utils.exceptions.RequestIdLoggingFilter;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;

// Sends the current request ID along, so one booking can be followed across the services' logs.
final class RequestIds {

    private RequestIds() {
    }

    static void forward(HttpHeaders headers) {
        String requestId = MDC.get(RequestIdLoggingFilter.REQUEST_ID_KEY);
        if (requestId != null) {
            headers.set(RequestIdLoggingFilter.REQUEST_ID_HEADER, requestId);
        }
    }
}
