package com.mancave.barberhub.customers.utils.security;

import com.mancave.barberhub.customers.utils.exceptions.UnauthorizedException;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fills controller parameters of type {@link AuthenticatedUser} from the gateway's headers.
 * Returns 401 if the request has no user (it did not go through the gateway, or nobody is logged in).
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AuthenticatedUser.class.equals(parameter.getParameterType());
    }

    @Override
    public AuthenticatedUser resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                             NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String sub = webRequest.getHeader(UserHeaders.SUB);
        if (sub == null || sub.isBlank()) {
            throw new UnauthorizedException("You must be logged in");
        }

        String email = webRequest.getHeader(UserHeaders.EMAIL);
        boolean emailVerified = Boolean.parseBoolean(webRequest.getHeader(UserHeaders.EMAIL_VERIFIED));

        return new AuthenticatedUser(sub.trim(), email, emailVerified, parseRoles(webRequest.getHeader(UserHeaders.ROLES)));
    }

    private static Set<String> parseRoles(String header) {
        if (header == null || header.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(header.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(role -> role.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
