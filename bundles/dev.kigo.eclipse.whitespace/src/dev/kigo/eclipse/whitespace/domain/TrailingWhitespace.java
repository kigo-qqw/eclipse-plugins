package dev.kigo.eclipse.whitespace.domain;

/** Finds the trailing run in one logical line without its line delimiter. */
public final class TrailingWhitespace {
    private TrailingWhitespace() {}

    public static int start(CharSequence text, int lineStart, int lineEnd) {
        int start = lineEnd;
        while (start > lineStart) {
            char ch = text.charAt(start - 1);
            if (!Character.isWhitespace(ch) && !Character.isSpaceChar(ch) && ch != '\u0085') {
                break;
            }
            start--;
        }
        return start;
    }
}
