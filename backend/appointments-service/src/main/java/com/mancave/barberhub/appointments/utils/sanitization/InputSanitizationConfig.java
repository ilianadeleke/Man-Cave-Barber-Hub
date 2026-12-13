package com.mancave.barberhub.appointments.utils.sanitization;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Cleans every string of a JSON request body with {@link InputSanitizer} (SEC-01), before {@code @Valid}
 * runs: {@code "<b>Alex</b>"} arrives in the controller as {@code "Alex"}, and a name that was only a
 * script arrives blank, so {@code @NotBlank} refuses it with a 422.
 * <p>
 * Only the JSON reader of this service's controllers is changed. The HTTP clients (Auth0, other services)
 * keep Spring's own converter, so the answers they read are not touched.
 * <p>
 * Query parameters, path variables and headers are not cleaned (a header can hold a key that must stay
 * exact). They are not saved as text: give them a type (UUID, LocalDate, an enum) and constraints.
 */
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
