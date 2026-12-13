package com.mancave.barberhub.appointments.utils.sanitization;

import org.jsoup.Jsoup;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.text.Normalizer;
import java.util.regex.Pattern;

public final class InputSanitizer {

    // A pass removes one level of markup; text like "&lt;b&gt;" turns into a tag after the first pass.
    private static final int MAX_PASSES = 5;
    private static final Cleaner CLEANER = new Cleaner(Safelist.none());
    private static final Pattern TAG_START = Pattern.compile("<[a-zA-Z/!?]");
    // Control characters other than \n and \t, the bidi embedding/override/isolate characters
    // (used to make text read differently than it is stored), zero-width space and byte-order mark.
    private static final Pattern UNSAFE_CHARACTERS =
            Pattern.compile("[\\p{Cc}&&[^\\n\\t]]|[\\u200B\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]");

    private InputSanitizer() {
    }

    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        String text = Normalizer.normalize(value, Normalizer.Form.NFC)
                .replace("\r\n", "\n")
                .replace('\r', '\n');
        text = UNSAFE_CHARACTERS.matcher(text).replaceAll("");
        return removeHtml(text).strip();
    }

    private static String removeHtml(String text) {
        for (int pass = 0; pass < MAX_PASSES && text.indexOf('<') >= 0; pass++) {
            String plain = CLEANER.clean(Jsoup.parseBodyFragment(text)).body().wholeText();
            if (plain.equals(text)) {
                return text;
            }
            text = plain;
        }
        // Still markup after every pass (deliberately nested): drop the brackets.
        return TAG_START.matcher(text).find() ? text.replace("<", "").replace(">", "") : text;
    }
}
