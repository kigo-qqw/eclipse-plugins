package dev.kigo.eclipse.escapes.domain;

import java.util.function.Consumer;

/** A displayable code point and the half-open UTF-16 range that produced it. */
public record UnicodeEscape(int start, int end, String glyph) {
    public static void collect(String source, int start, int end, Consumer<UnicodeEscape> sink) {
        for (int i = start; i < end;) {
            if (source.charAt(i) != '\\') {
                i++;
                continue;
            }
            int next = escapeEnd(source, i, end);
            if (next < 0) {
                i += 2; // Includes a quoted backslash.
                continue;
            }
            char first = hex(source, next);
            int point = first;
            if (Character.isHighSurrogate(first)) {
                int second = escapeEnd(source, next, end);
                if (second > 0 && Character.isLowSurrogate(hex(source, second))) {
                    point = Character.toCodePoint(first, hex(source, second));
                    next = second;
                }
            }
            if (visible(point)) {
                sink.accept(new UnicodeEscape(i, next, Character.toString(point)));
            }
            i = next;
        }
    }

    private static int escapeEnd(String source, int offset, int limit) {
        if (offset + 6 > limit || source.charAt(offset) != '\\' || source.charAt(offset + 1) != 'u') {
            return -1;
        }
        int digits = offset + 2;
        while (digits < limit && source.charAt(digits) == 'u') {
            digits++;
        }
        for (int i = digits; i < digits + 4; i++) {
            if (i >= limit || source.charAt(i) > 127 || Character.digit(source.charAt(i), 16) < 0) {
                return -1;
            }
        }
        return digits + 4;
    }

    private static char hex(String source, int end) {
        return (char) Integer.parseInt(source, end - 4, end, 16);
    }

    private static boolean visible(int point) {
        return switch (Character.getType(point)) {
            case Character.CONTROL, Character.FORMAT, Character.SURROGATE, Character.UNASSIGNED,
                 Character.PRIVATE_USE, Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR,
                 Character.PARAGRAPH_SEPARATOR, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK,
                 Character.COMBINING_SPACING_MARK -> false;
            default -> true;
        };
    }
}
