package com.mancave.barberhub.apigateway.logging;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;

import java.util.Map;

@Component
public class GatewayErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> attributes = super.getErrorAttributes(request, options);
        Object requestId = request.exchange().getAttribute(RequestIds.REQUEST_ID_ATTRIBUTE);
        if (requestId instanceof String id) {
            attributes.put("requestId", id);
            request.exchange().getResponse().getHeaders().set(RequestIds.REQUEST_ID_HEADER, id);
        }
        return attributes;
    }
}
