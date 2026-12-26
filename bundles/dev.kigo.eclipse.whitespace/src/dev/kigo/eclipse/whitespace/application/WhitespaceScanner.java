package dev.kigo.eclipse.whitespace.application;

import java.util.ArrayList;
import java.util.List;

import dev.kigo.eclipse.whitespace.domain.TrailingWhitespace;

/** Scans a block of complete lines, preserving UTF-16 offsets in the original document. */
public final class WhitespaceScanner {
    public record Range(int offset, int length) {}

    private WhitespaceScanner() {}

    public static List<Range> scan(String text, int baseOffset) {
        var ranges = new ArrayList<Range>();
        int start = 0;
        for (int end = 0; end <= text.length(); end++) {
            if (end < text.length() && text.charAt(end) != '\r' && text.charAt(end) != '\n') {
                continue;
            }
            int first = TrailingWhitespace.start(text, start, end);
            if (first < end) {
                ranges.add(new Range(baseOffset + first, end - first));
            }
            start = end + 1;
        }
        return ranges;
    }
}
