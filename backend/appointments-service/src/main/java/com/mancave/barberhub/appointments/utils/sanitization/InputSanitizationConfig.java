package com.mancave.barberhub.appointments.utils.sanitization;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class InputSanitizationConfig implements WebMvcConfigurer {

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (int i = 0; i < converters.size(); i++) {
            if (converters.get(i) instanceof MappingJackson2HttpMessageConverter json) {
                converters.set(i, withSanitizedStrings(json));
            }
        }
    }

    static MappingJackson2HttpMessageConverter withSanitizedStrings(MappingJackson2HttpMessageConverter json) {
        ObjectMapper mapper = json.getObjectMapper().copy().registerModule(sanitizationModule());
        MappingJackson2HttpMessageConverter sanitizing = new MappingJackson2HttpMessageConverter(mapper);
        sanitizing.setSupportedMediaTypes(json.getSupportedMediaTypes());
        return sanitizing;
    }

    static SimpleModule sanitizationModule() {
        return new SimpleModule("InputSanitization").addDeserializer(String.class, new SanitizingStringDeserializer());
    }
}
