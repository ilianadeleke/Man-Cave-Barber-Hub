package com.mancave.barberhub.appointments.utils.sanitization;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class InputSanitizerTest {

    @ParameterizedTest
    @ValueSource(strings = {"Fade & Beard", "O'Brien", "Robert'); DROP TABLE customers;--", "5 < 10 & 3 > 2",
            "50% off \"today\"", "Café Montréal — ça", "&lt;b&gt; typed as text"})
    void keepsTextThatHasNoTagsAsTyped(String text) {
        assertThat(InputSanitizer.clean(text)).isEqualTo(text);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "<b>Alex</b>|Alex",
            "<script>alert(1)</script>Alex|Alex",
            "<img src=x onerror=alert(1)>Alex|Alex",
            "Alex<img src=x onerror=alert(1)//|Alex",
            "<a href=\"javascript:alert(1)\">click</a>|click",
            "<iframe src=//evil.example></iframe>ok|ok",
            "<style>body{display:none}</style>Hi|Hi",
            "Al<!-- note -->ex|Alex",
            "<i>Café</i> Montréal|Café Montréal"
    })
    void removesHtmlAndKeepsTheText(String input, String expected) {
        assertThat(InputSanitizer.clean(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<svg onload=alert(1)>", "<b></b>", "<scr<script>ipt>alert(1)</script>",
            "<b>&lt;script&gt;alert(1)&lt;/script&gt;</b>",
            "<textarea><script>alert(1)</script></textarea>",
            "<noscript><p title=\"</noscript><img src=x onerror=alert(1)>\">"})
    void leavesNoMarkupBehind(String attack) {
        String cleaned = InputSanitizer.clean(attack);

        assertThat(cleaned).doesNotContainPattern("<[a-zA-Z/!?]").doesNotContain("onerror").doesNotContain("onload");
    }

    @Test
    void removesSpacesAroundTheTextButKeepsTheOnesInside() {
        assertThat(InputSanitizer.clean("  a  <i>b</i>   c \t")).isEqualTo("a  b   c");
    }

    @Test
    void keepsNewLinesAndMakesThemAllTheSame() {
        assertThat(InputSanitizer.clean("Line 1\r\nLine 2\rLine 3\n\n<b>Line</b> 4"))
                .isEqualTo("Line 1\nLine 2\nLine 3\n\nLine 4");
    }

    @Test
    void removesControlAndDirectionCharacters() {
        assertThat(InputSanitizer.clean("Al\u0000ex\u0007")).isEqualTo("Alex");
        assertThat(InputSanitizer.clean("invoice‮fdp.exe")).isEqualTo("invoicefdp.exe");
        assertThat(InputSanitizer.clean("﻿Alex​")).isEqualTo("Alex");
    }

    @Test
    void keepsEmojiSequences() {
        String family = "👨‍👩‍👧";
        assertThat(InputSanitizer.clean(family)).isEqualTo(family);
    }

    @Test
    void storesAccentsInOneForm() {
        assertThat(InputSanitizer.clean("René")).isEqualTo("René");
    }

    @Test
    void leavesNullAlone() {
        assertThat(InputSanitizer.clean(null)).isNull();
    }
}
