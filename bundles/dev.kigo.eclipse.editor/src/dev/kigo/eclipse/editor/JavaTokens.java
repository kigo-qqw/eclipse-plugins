package dev.kigo.eclipse.editor;

import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.ToolFactory;
import org.eclipse.jdt.core.compiler.ITerminalSymbols;
import org.eclipse.jdt.core.compiler.InvalidInputException;

/** Non-trivia JDT tokens with UTF-16 ranges in the original (untranslated) Java source. */
public final class JavaTokens {
    private JavaTokens() {}

    @FunctionalInterface
    public interface Visitor {
        void token(int kind, int start, int endExclusive);
    }

    public static void scan(String source, Visitor visitor) {
        var scanner = ToolFactory.createScanner(false, false, false, JavaCore.VERSION_21);
        scanner.setSource(source.toCharArray());
        int next = 0;
        while (next < source.length()) {
            try {
                int kind = scanner.getNextToken();
                if (kind == ITerminalSymbols.TokenNameEOF) {
                    return;
                }
                next = scanner.getCurrentTokenEndPosition() + 1;
                visitor.token(kind, scanner.getCurrentTokenStartPosition(), next);
            } catch (InvalidInputException incomplete) {
                // Incomplete literals are common while typing. Always make forward progress.
                next = Math.max(next + 1, scanner.getCurrentTokenEndPosition() + 1);
                scanner.resetTo(next, source.length() - 1);
            }
        }
    }
}
