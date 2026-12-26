package dev.kigo.eclipse.indentguides.domain;

/** One level is one editor tab stop. A partial level never gets a guide. */
public record Indentation(int levels, boolean blank) {
    public static Indentation of(String line, int tabSize) {
        int columns = 0;
        for (int i = 0; i < line.length(); i++) {
            switch (line.charAt(i)) {
                case ' ' -> columns++;
                case '\t' -> columns += tabSize - columns % tabSize;
                default -> { return new Indentation(columns / tabSize, false); }
            }
        }
        return new Indentation(columns / tabSize, true);
    }
}
