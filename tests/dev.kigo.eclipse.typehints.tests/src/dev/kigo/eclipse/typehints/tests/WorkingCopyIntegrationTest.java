package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jface.text.Document;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;

class WorkingCopyIntegrationTest {
    @Test
    void updatesJFaceMiningsFromUnsavedEditsWithoutChangingTheFile() throws Exception {
        try (var project = new TestJavaProject()) {
            String saved = "package example; class Demo {}";
            var file = project.create("Demo.java", saved);
            var unit = file.getWorkingCopy(null);
            try {
                checkEdits(unit);
            } finally {
                unit.discardWorkingCopy();
            }
            assertEquals(saved, file.getSource());
        }
    }

    private static void checkEdits(ICompilationUnit unit) throws Exception {
        var editor = new EditorFixture(new Document());
        var provider = new TypeHintProvider(() -> JdtAnalysis.forWorkingCopy(unit));
        try {
            String prefix = "package example; class Demo { void run(java.util.List<String> words) { ";
            String suffix = " } }";
            for (String body : List.of(
                    "var x« : int[]» = new int[] {1};",
                    "var x« : long[]» = new long[] {1};",
                    "var x« : List<Integer>» = words.stream().map(String::length)  « : Stream<Integer>»\r\n.toList();",
                    "var x« : List<Integer>» = words.stream().map(String::length).toList();",
                    "int x = 1;")) {
                String annotated = prefix + body + suffix;
                String source = annotated.replaceAll("«[^»]+»", "");
                editor.document.set(source);
                unit.getBuffer().setContents(source);
                unit.makeConsistent(null);

                var minings = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor())
                        .get(20, TimeUnit.SECONDS);
                var rendered = new StringBuilder(source);
                for (var mining : minings.reversed()) {
                    assertTrue(mining.isResolved());
                    assertEquals(1, mining.getPosition().getLength());
                    rendered.insert(mining.getPosition().getOffset(), "«" + mining.getLabel() + "»");
                }
                assertEquals(annotated, rendered.toString());
                assertEquals(source, editor.document.get());
            }
        } finally {
            provider.dispose();
        }
    }
}
