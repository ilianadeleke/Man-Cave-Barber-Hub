package com.mancave.barberhub.appointments.utils.sanitization;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Keeps a request field exactly as the user sent it: no HTML removal, no trimming.
 * Only for values that are never shown as text and must not change, like a password (it is sent to
 * Auth0 as typed). A field with this annotation needs its own strict validation (e.g. {@code @Pattern}).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface RawInput {
}
