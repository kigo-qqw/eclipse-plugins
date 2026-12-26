package dev.kigo.eclipse.rainbowbrackets.application;

import dev.kigo.eclipse.editor.JavaTokens;
import dev.kigo.eclipse.rainbowbrackets.domain.Brackets;

public final class JavaBrackets {
    private JavaBrackets() {}

    public static Brackets scan(String source) {
        var builder = new Brackets.Builder();
        JavaTokens.scan(source, (kind, start, end) -> {
            // Only literal punctuation. Never inspect the interior of a Java token.
            if (end == start + 1) {
                builder.accept(source.charAt(start), start);
            }
        });
        return builder.build();
    }
}
