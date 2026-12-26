package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.Document;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;

class CodeMiningIntegrationTest {
    @Test
    void eclipseCanInstantiateTheProviderBeforeAnEditorIsAttached() throws Exception {
        var elements = Platform.getExtensionRegistry().getConfigurationElementsFor(
                "org.eclipse.ui.workbench.texteditor.codeMiningProviders");
        var extension = Arrays.stream(elements)
                .filter(element -> "dev.kigo.eclipse.typehints.java".equals(element.getAttribute("id")))
                .findFirst().orElseThrow();
        var provider = assertInstanceOf(TypeHintProvider.class, extension.createExecutableExtension("class"));
        try {
            var editor = new EditorFixture(new Document("class Demo {}"));
            assertTrue(provider.provideCodeMinings(editor.viewer, new NullProgressMonitor())
                    .get(5, TimeUnit.SECONDS).isEmpty());
        } finally {
            provider.dispose();
        }
    }

    @Test
    void dropsARealParseIfTheDocumentChangesBeforePublication() throws Exception {
        String original = "class Example { void run() { var n = 1; } }";
        String changed = original.replace("1;", "2;");
        var editor = new EditorFixture(new Document(original));
        var provider = new TypeHintProvider(() -> new JdtAnalysis(monitor -> {
            var tree = JavaSource.parse(original);
            editor.document.set(changed);
            return tree;
        }));
        try {
            var result = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor());
            assertTrue(result.get(10, TimeUnit.SECONDS).isEmpty());
            assertEquals(changed, editor.document.get());
        } finally {
            provider.dispose();
        }
    }
}
