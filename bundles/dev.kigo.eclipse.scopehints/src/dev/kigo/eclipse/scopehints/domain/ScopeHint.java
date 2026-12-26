package dev.kigo.eclipse.scopehints.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** A virtual comment at a UTF-16 line-end offset. */
public record ScopeHint(int offset, String label) {
    public static final int MIN_LINES = 10;
    private static final int MAX_TITLE = 60;
    private static final Pattern SPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    public static Optional<ScopeHint> at(String source, int close, int lines, String title) {
        if (lines < MIN_LINES || title == null || title.isBlank()) {
            return Optional.empty();
        }
        int end = close + 1;
        while (end < source.length()) {
            char ch = source.charAt(end);
            if (ch == '\r' || ch == '\n') {
                break;
            }
            if (!Character.isWhitespace(ch) && !Character.isSpaceChar(ch)) {
                return Optional.empty();
            }
            end++;
        }
        String text = SPACE.matcher(title.strip()).replaceAll(" ");
        if (text.codePointCount(0, text.length()) > MAX_TITLE) {
            text = text.substring(0, text.offsetByCodePoints(0, MAX_TITLE - 1)) + "…";
        }
        return Optional.of(new ScopeHint(end, " // " + text));
    }
}
