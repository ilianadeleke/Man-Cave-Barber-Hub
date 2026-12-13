package com.mancave.barberhub.appointments.utils.sanitization;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InputSanitizationConfigTest {

    record Signup(String firstName, @RawInput String password, List<String> tags, Map<String, String> notes,
                  Integer visits) {
    }

    private final MappingJackson2HttpMessageConverter original = new MappingJackson2HttpMessageConverter();
    private final ObjectMapper mapper = InputSanitizationConfig.withSanitizedStrings(original).getObjectMapper();

    @Test
    void cleansEveryStringOfARequestBody() throws Exception {
        Signup signup = mapper.readValue("""
                {"firstName":" <b>Alex</b> ","tags":["<i>fade</i>"," beard "],
                 "notes":{"first":"<script>alert(1)</script>Short on the sides"},"visits":3}
                """, Signup.class);

        assertThat(signup.firstName()).isEqualTo("Alex");
        assertThat(signup.tags()).containsExactly("fade", "beard");
        assertThat(signup.notes()).containsEntry("first", "Short on the sides");
        assertThat(signup.visits()).isEqualTo(3);
    }

    @Test
    void keepsARawInputFieldAsSent() throws Exception {
        Signup signup = mapper.readValue("{\"password\":\" <S3cure>pass \"}", Signup.class);

        assertThat(signup.password()).isEqualTo(" <S3cure>pass ");
    }

    @Test
    void keepsNullsAndTurnsAScriptOnlyValueIntoBlank() throws Exception {
        Signup signup = mapper.readValue("{\"firstName\":\"<script>alert(1)</script>\",\"tags\":null}", Signup.class);

        assertThat(signup.firstName()).isEmpty();
        assertThat(signup.tags()).isNull();
    }

    @Test
    void replacesOnlyTheJsonConverterOfTheControllers() throws Exception {
        StringHttpMessageConverter text = new StringHttpMessageConverter();
        List<HttpMessageConverter<?>> converters = new ArrayList<>();
        converters.add(text);
        converters.add(original);

        new InputSanitizationConfig().extendMessageConverters(converters);

        assertThat(converters.get(0)).isSameAs(text);
        assertThat(converters.get(1)).isNotSameAs(original).isInstanceOf(MappingJackson2HttpMessageConverter.class);
        // The original converter, shared with the HTTP clients, still reads strings as they are.
        assertThat(original.getObjectMapper().readValue("\"<b>Alex</b>\"", String.class)).isEqualTo("<b>Alex</b>");
    }
}
