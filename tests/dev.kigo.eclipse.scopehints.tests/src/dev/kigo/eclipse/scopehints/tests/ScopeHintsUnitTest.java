package dev.kigo.eclipse.scopehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.text.Document;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.scopehints.domain.ScopeHint;
import dev.kigo.eclipse.scopehints.jdt.JdtScopes;
import dev.kigo.eclipse.editor.inlay.InlayMining;
import dev.kigo.eclipse.scopehints.ui.ScopeHintProvider;

class ScopeHintsUnitTest {
    @Test
    void enforcesTheInclusiveThresholdAndStopsBeforeTheDelimiter() {
        for (String end : List.of("\nnext", "\r\nnext", "\rnext", "")) {
            String source = "} \t\u2002" + end;
            assertTrue(ScopeHint.at(source, 0, 9, "run()").isEmpty());
            assertEquals(new ScopeHint(4, " // run()"), ScopeHint.at(source, 0, 10, "run()").orElseThrow());
        }
    }

    @Test
    void ignoresCommentsPunctuationAndBlankTitles() {
        for (String text : List.of("} // existing", "} /* comment */", "};", "} else {", "}}")) {
            assertTrue(ScopeHint.at(text, 0, 20, "run()").isEmpty());
        }
        assertTrue(ScopeHint.at("}", 0, 20, "  ").isEmpty());
        assertTrue(ScopeHint.at("}", 0, 20, null).isEmpty());
    }

    @Test
    void normalizesHeadersAndTruncatesOnlyOnCodePointBoundaries() {
        String title = " \tif (a &&\r\n   b)   ";
        assertEquals(" // if (a && b)", ScopeHint.at("}", 0, 10, title).orElseThrow().label());
        String prefix = "A".repeat(58) + "🙂";
        assertEquals(" // " + prefix + "B", ScopeHint.at("}", 0, 10, prefix + "B").orElseThrow().label());
        assertEquals(" // " + prefix + "…", ScopeHint.at("}", 0, 10, prefix + "BC").orElseThrow().label());
    }

    @Test
    void distinguishesOwnersWithoutResolvingNamesOrLoadingAWorkspace() {
        String block = "{" + "\n".repeat(9) + "}\n";
        String source = "class Example {\nExample() " + block + "void run() {\n"
                + "if (ready) " + block + "else " + block
                + "try " + block + "catch (Exception ex) " + block + "finally " + block
                + "synchronized (this) " + block + "switch (state) " + block
                + "for (;;) " + block + "while (ready) " + block + block + "}\n}";
        assertEquals(List.of("Example()", "if (ready)", "else", "try", "catch (Exception ex)", "finally",
                        "synchronized (this)", "switch (state)", "for (;;)", "while (ready)", "run()", "Example"),
                JdtScopes.collect(source, new NullProgressMonitor()).stream()
                        .map(hint -> hint.label().substring(4)).toList());
    }

    @Test
    void providerHandlesAnAbsentDocumentAndAClosingBraceAtEndOfFile() {
        var provider = new ScopeHintProvider();
        try {
            var progress = new NullProgressMonitor();
            assertTrue(provider.provideCodeMinings(ViewerStub.of(null), progress).join().isEmpty());
            String source = "class A {" + "\n".repeat(9) + "}";
            var viewer = ViewerStub.of(new Document(source));
            var mining = provider.provideCodeMinings(viewer, progress).join().getFirst();
            assertTrue(mining instanceof InlayMining);
            assertTrue(mining.isResolved());
            assertEquals(" // A", mining.getLabel());
            assertEquals(source.length(), mining.getPosition().offset);
            assertEquals(0, mining.getPosition().length);
        } finally {
            provider.dispose();
        }
    }
}
