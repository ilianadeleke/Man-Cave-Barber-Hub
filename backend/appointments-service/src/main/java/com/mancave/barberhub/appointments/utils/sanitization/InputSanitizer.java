package com.mancave.barberhub.appointments.utils.sanitization;

import org.jsoup.Jsoup;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Cleans text a user typed before it is validated and saved (SEC-01), so it can't carry a script
 * into a page, an e-mail or an invoice PDF:
 * <ul>
 *   <li>HTML is removed and its text kept: {@code <b>Alex</b>} becomes {@code Alex};
 *       {@code <script>…</script>}, {@code <style>} and comments are removed with their content.</li>
 *   <li>Control characters (except new lines and tabs) and invisible direction-changing characters
 *       are removed. Windows new lines become {@code \n}.</li>
 *   <li>Accents are stored in one form (Unicode NFC), so "é" typed two ways is the same text.</li>
 *   <li>Spaces at the start and end are removed.</li>
 * </ul>
 * Text without {@code <} keeps its {@code &}, quotes and apostrophes as typed ("Fade & Beard", "O'Brien").
 * Apostrophes and quotes are safe in SQL because every query uses bound parameters (JPA), never string
 * concatenation; see docs/form-validation.md.
 */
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
