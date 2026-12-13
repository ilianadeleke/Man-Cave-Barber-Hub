package com.mancave.barberhub.appointments.utils.sanitization;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;

import java.io.IOException;

/**
 * Reads every JSON string of a request body through {@link InputSanitizer#clean}, including strings
 * in lists and maps. A field marked {@link RawInput} is read as sent.
 */
public class SanitizingStringDeserializer extends StdScalarDeserializer<String> implements ContextualDeserializer {

    private static final SanitizingStringDeserializer RAW = new SanitizingStringDeserializer(true);

    private final boolean raw;

    public SanitizingStringDeserializer() {
        this(false);
    }

    private SanitizingStringDeserializer(boolean raw) {
        super(String.class);
        this.raw = raw;
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = StringDeserializer.instance.deserialize(parser, context);
        return raw ? value : InputSanitizer.clean(value);
    }

    @Override
    public JsonDeserializer<?> createContextual(DeserializationContext context, BeanProperty property) {
        boolean rawInput = property != null && property.getAnnotation(RawInput.class) != null;
        return rawInput ? RAW : this;
    }
}
