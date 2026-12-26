package dev.kigo.eclipse.escapes.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.escapes.domain.UnicodeEscape;

class UnicodeEscapeUnitTest {
    private List<UnicodeEscape> parse(String text) {
        var escapes = new ArrayList<UnicodeEscape>();
        UnicodeEscape.collect(text, 0, text.length(), escapes::add);
        return escapes;
    }

    @Test
    void preservesRawOffsetsAndCombinesOnlyAdjacentSurrogates() {
        assertEquals(List.of(new UnicodeEscape(2, 8, "ሴ"), new UnicodeEscape(8, 16, "Ж"),
                new UnicodeEscape(16, 28, "😃")), parse("ab\\u1234\\uuu0416\\uD83D\\ude03"));
        assertEquals(List.of(new UnicodeEscape(2, 8, "A")), parse("\\\\\\u0041"));
        assertEquals(List.of(new UnicodeEscape(6, 12, "A")), parse("\\uD800\\u0041"));
    }

    @Test
    void keepsInvisibleInvalidAndQuotedFormsReadable() {
        for (String text : List.of("\\n", "\\\\u0416", "\\x1234", "\\u0000", "\\u202E", "\\u0301", "\\u00A0",
                "\\uD800", "\\uDE00", "\\uD801 \\uDE00", "\\u12", "\\u000Z", "\\u１２３４", "\\uuuuu")) {
            assertEquals(List.of(), parse(text), text);
        }
    }

    @Test
    void scansLargeTextBlocks() {
        var escapes = parse("x\\u0416\n".repeat(20_001));
        assertEquals(20_001, escapes.size());
        assertEquals(new UnicodeEscape(160001, 160007, "Ж"), escapes.getLast());
    }
}
