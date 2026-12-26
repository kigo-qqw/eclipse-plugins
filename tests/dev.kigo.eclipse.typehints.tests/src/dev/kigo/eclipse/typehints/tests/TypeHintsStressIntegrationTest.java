package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.resources.IWorkspaceRunnable;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jface.text.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;

@Timeout(value = 3, unit = TimeUnit.MINUTES)
class TypeHintsStressIntegrationTest {
    private static final int FILES = 128;

    @Test
    void recomputesTwentyThousandInferredTypesAfterSameLengthEdits() throws Exception {
        var original = largeFile("int");
        var edited = largeFile("long");
        assertTrue(original.source.lines().count() >= 20_000);
        assertEquals(original.source.length(), edited.source.length());
        try (var project = new TestJavaProject()) {
            var file = project.create(original.name, original.source);
            project.build();
            var copy = file.getWorkingCopy(null);
            var editor = new EditorFixture(new Document(original.source));
            var provider = new TypeHintProvider(() -> JdtAnalysis.forWorkingCopy(copy));
            try {
                check(provider, editor, original);
                for (var revision : List.of(edited, original)) {
                    editor.document.set(revision.source);
                    copy.getBuffer().setContents(revision.source);
                    copy.makeConsistent(null);
                    check(provider, editor, revision);
                }
            } finally {
                provider.dispose();
                copy.discardWorkingCopy();
            }
            assertEquals(original.source, file.getSource());
        }
    }

    @Test
    void rejectsACompletedLargeAnalysisAfterABurstOfEditsEvenIfTextIsRestored() throws Exception {
        var sample = largeFile("int");
        var editor = new EditorFixture(new Document(sample.source));
        var ready = new CompletableFuture<Integer>();
        var publish = new CompletableFuture<Void>();
        // Stop between computing and publishing so the test never depends on scheduler timing.
        var provider = new TypeHintProvider(() -> (source, monitor) -> {
            var analysis = new JdtAnalysis(progress -> JavaSource.parse(source));
            var hints = analysis.collect(source, monitor);
            ready.complete(hints.size());
            publish.orTimeout(90, TimeUnit.SECONDS).join();
            return hints;
        });
        try {
            var pending = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor());
            try {
                CompletableFuture.anyOf(ready, pending).get(90, TimeUnit.SECONDS);
                assertEquals(sample.hints.size(), ready.getNow(-1));
                int offset = sample.source.indexOf("int  seed");
                for (int i = 0; i < 50; i++) {
                    editor.document.replace(offset, 4, "long");
                    editor.document.replace(offset, 4, "int ");
                }
                assertEquals(sample.source, editor.document.get());
            } finally {
                publish.complete(null);
            }
            assertTrue(pending.get(90, TimeUnit.SECONDS).isEmpty());
        } finally {
            provider.dispose();
        }
    }

    @Test
    void resolvesCrossFileCallsInEveryFileOfALargeProject() throws Exception {
        try (var project = new TestJavaProject()) {
            var sources = new ArrayList<Sample>();
            var files = new ArrayList<ICompilationUnit>();
            // Publish all mutually dependent sources in a single workspace change.
            ResourcesPlugin.getWorkspace().run((IWorkspaceRunnable) monitor -> {
                for (int i = 0; i < FILES; i++) {
                    int next = (i + 1) % FILES;
                    var sample = generate(i, next, 1, 160, seedType(i), seedType(next));
                    sources.add(sample);
                    files.add(project.create(sample.name, sample.source));
                }
            }, null);
            assertTrue(sources.stream().mapToLong(s -> s.source.lines().count()).sum() >= 20_000);
            project.build();
            for (int i = 0; i < files.size(); i++) {
                var copy = files.get(i).getWorkingCopy(null);
                var provider = new TypeHintProvider(() -> JdtAnalysis.forWorkingCopy(copy));
                try {
                    var sample = sources.get(i);
                    check(provider, new EditorFixture(new Document(sample.source)), sample);
                } finally {
                    provider.dispose();
                    copy.discardWorkingCopy();
                }
            }
        }
    }

    private record Expected(int offset, String label) {}
    private record Sample(String name, String source, List<Expected> hints) {}

    private static Sample largeFile(String type) {
        return generate(0, 0, 200, 100, type, type);
    }

    private static String seedType(int id) {
        return id % 2 == 0 ? "long" : "int";
    }

    private static Sample generate(int id, int dependency, int methods, int variables,
            String seedType, String resultType) {
        String name = "Part" + id;
        var source = new StringBuilder("package example;\nclass " + name + " {\n");
        var hints = new ArrayList<Expected>();
        // Keep the declaration width constant when switching between int and long.
        source.append("    static %-4s seed() { return 1; }\n".formatted(seedType));
        for (int method = 0; method < methods; method++) {
            source.append("    long sum").append(method).append("(java.util.List<String> values) {\n");
            source.append("        var lengths");
            hints.add(new Expected(source.length(), " : List<Integer>"));
            source.append(" = values.stream().map(String::length)  ");
            hints.add(new Expected(source.length(), " : Stream<Integer>"));
            source.append("\n                .toList();\n");
            for (int i = 0; i < variables; i++) {
                source.append("        var v").append(i);
                hints.add(new Expected(source.length(), " : " + resultType));
                if (i == 0) {
                    source.append(" = Part").append(dependency).append(".seed() + lengths.size();\n");
                } else {
                    source.append(" = v").append(i - 1).append(" + 1;\n");
                }
            }
            source.append("        return v").append(variables - 1).append(";\n    }\n");
        }
        source.append("}\n");
        return new Sample(name + ".java", source.toString(), hints);
    }

    private static void check(TypeHintProvider provider, EditorFixture editor, Sample sample) throws Exception {
        var actual = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor())
                .get(90, TimeUnit.SECONDS);
        assertEquals(sample.hints.size(), actual.size(), sample.name);
        for (int i = 0; i < actual.size(); i++) {
            var expected = sample.hints.get(i);
            var mining = actual.get(i);
            assertEquals(expected.offset, mining.getPosition().getOffset(), sample.name);
            assertEquals(expected.label, mining.getLabel(), () -> sample.name + " at " + expected.offset);
            assertTrue(mining.isResolved());
        }
        assertEquals(sample.source, editor.document.get());
    }
}
