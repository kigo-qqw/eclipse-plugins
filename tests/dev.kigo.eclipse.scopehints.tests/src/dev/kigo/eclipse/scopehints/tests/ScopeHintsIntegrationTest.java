package dev.kigo.eclipse.scopehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.codemining.ICodeMining;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dev.kigo.eclipse.editor.inlay.InlayMining;
import dev.kigo.eclipse.scopehints.ui.ScopeHintProvider;

class ScopeHintsIntegrationTest {
    private ScopeHintProvider provider;
    private final Document document = new Document();

    @BeforeEach
    void open() throws Exception {
        var extensions = Platform.getExtensionRegistry().getConfigurationElementsFor(
                "org.eclipse.ui.workbench.texteditor.codeMiningProviders");
        var extension = Arrays.stream(extensions)
                .filter(e -> "dev.kigo.eclipse.scopehints.java".equals(e.getAttribute("id")))
                .findFirst().orElseThrow();
        provider = assertInstanceOf(ScopeHintProvider.class, extension.createExecutableExtension("class"));
    }

    @AfterEach
    void close() {
        if (provider != null) {
            provider.dispose();
        }
    }

    @Test
    void adjustsToUnsavedCommentsAndChangesInLength() throws Exception {
        for (String newline : List.of("\r\n", "\n", "\r")) {
            String prefix = "class Sample {" + newline + "void process() {" + newline.repeat(9) + "}  \t";
            String source = prefix + newline + "}";
            document.set(source);
            assertEquals(prefix + " // process()" + newline + "} // Sample", render());
            assertEquals(source, document.get());
            document.replace(prefix.length(), 0, "// mine");
            assertEquals(prefix + "// mine" + newline + "} // Sample", render());
            document.replace(prefix.length(), 7, "");
            document.replace(prefix.indexOf("() {") + 4, newline.length(), "");
            assertEquals(document.get() + " // Sample", render());
        }
    }

    @Test
    void identifiesTheOpeningBraceAndIgnoresTextBlocksAndUnfinishedMethods() throws Exception {
        String header = "record R(@A({1, 2}) int x) /* { " + "\n".repeat(12) + " */ ";
        document.set(header + "{ }");
        assertTrue(minings().isEmpty());
        document.set(header + "{" + "\n".repeat(9) + "}");
        assertInstanceOf(InlayMining.class, minings().getFirst());
        assertEquals(document.get() + " // R", render());
        document.set("class Demo { void run() { String s = \"\"\"\nif (test) {" + "\n".repeat(10)
                + "}\n\"\"\";\n");
        assertTrue(minings().isEmpty());
    }

    @Test
    void rendersNestedScopesInSourceOrder() throws Exception {
        String block = "{" + "\n".repeat(9) + "}";
        String source = "class C {\nC() {\nif (ok) " + block + " else " + block
                + "\nfor (var x : xs) " + block + "\ntry " + block + " finally " + block + "\n}\n}\n";
        document.set(source);
        assertEquals(List.of(" // else", " // for (var x : xs)", " // finally", " // C()", " // C"),
                minings().stream().map(ICodeMining::getLabel).toList());
    }

    @Test
    @Timeout(60)
    void processesTwoThousandLongMethodsAndAnEqualLengthEdit() throws Exception {
        var source = new StringBuilder("class Large {\n");
        for (int i = 0; i < 2_000; i++) {
            source.append("void run").append(i).append("() {").append("\n".repeat(9)).append("}\n");
        }
        document.set(source.append("}\n").toString());
        assertTrue(document.getNumberOfLines() > 20_000);
        var hints = minings();
        assertEquals(2_001, hints.size());
        for (int i = 0; i < 2_000; i++) {
            var mining = hints.get(i);
            assertEquals(" // run" + i + "()", mining.getLabel());
            assertEquals(document.getLineOffset(10 + i * 10) + 1, mining.getPosition().offset);
        }
        document.replace(source.indexOf("run1000"), 3, "new");
        assertEquals(" // new1000()", minings().get(1_000).getLabel());
    }

    private List<? extends ICodeMining> minings() throws Exception {
        return provider.provideCodeMinings(ViewerStub.of(document), new NullProgressMonitor())
                .get(25, TimeUnit.SECONDS);
    }

    private String render() throws Exception {
        var text = new StringBuilder(document.get());
        for (var hint : minings().reversed()) {
            assertTrue(hint.isResolved());
            text.insert(hint.getPosition().offset, hint.getLabel());
        }
        return text.toString();
    }
}
