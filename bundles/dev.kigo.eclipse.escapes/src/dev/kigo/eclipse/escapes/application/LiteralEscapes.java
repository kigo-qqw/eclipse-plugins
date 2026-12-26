package dev.kigo.eclipse.escapes.application;

import java.util.NavigableMap;
import java.util.TreeMap;

import org.eclipse.jdt.core.compiler.ITerminalSymbols;

import dev.kigo.eclipse.editor.JavaTokens;
import dev.kigo.eclipse.escapes.domain.UnicodeEscape;

public final class LiteralEscapes {
    private LiteralEscapes() {}

    public static NavigableMap<Integer, UnicodeEscape> scan(String source) {
        var escapes = new TreeMap<Integer, UnicodeEscape>();
        if (source.contains("\\u")) {
            JavaTokens.scan(source, (kind, start, end) -> {
                if (kind == ITerminalSymbols.TokenNameStringLiteral || kind == ITerminalSymbols.TokenNameTextBlock
                        || kind == ITerminalSymbols.TokenNameCharacterLiteral) {
                    UnicodeEscape.collect(source, start, end, escape -> escapes.put(escape.start(), escape));
                }
            });
        }
        return escapes;
    }
}
