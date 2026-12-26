package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.codemining.ICodeMining;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.application.HintAnalysis;
import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;

class TypeHintProviderUnitTest {
    private static final String SOURCE = "var x = 1;";
    private static final TypeHint HINT = new TypeHint(5, "int");
    private final EditorFixture editor = new EditorFixture(new Document(SOURCE));
    private final NullProgressMonitor request = new NullProgressMonitor();

    @Test
    void rendersResolvedHintsOnlyAtValidCharacterPositions() throws Exception {
        var provider = new TypeHintProvider(() -> (source, monitor) -> {
            assertEquals(SOURCE, source);
            return List.of(HINT, new TypeHint(source.length(), "invalid"));
        });
        var result = provider.provideCodeMinings(editor.viewer, request).get(5, TimeUnit.SECONDS);
        assertEquals(1, result.size());
        var mining = result.getFirst();
        assertSame(provider, mining.getProvider());
        assertTrue(mining.isResolved());
        assertEquals(" : int", mining.getLabel());
        assertEquals(new Position(5, 1), mining.getPosition());
    }

    @Test
    void ignoresMissingEditorAndDetachedDocument() throws Exception {
        assertTrue(new TypeHintProvider().provideCodeMinings(editor.viewer, request).get().isEmpty());
        editor.document = null;
        assertTrue(run((source, monitor) -> fail("Detached document")).isEmpty());
    }

    @Test
    void discardsResultsAfterSameLengthEditOrDocumentReplacement() throws Exception {
        assertTrue(run((source, monitor) -> {
            editor.document.set("var x = 2;");
            assertTrue(monitor.isCanceled());
            return List.of(HINT);
        }).isEmpty());
        assertTrue(run((source, monitor) -> {
            editor.document = new Document(source);
            return List.of(HINT);
        }).isEmpty());
    }

    @Test
    void handlesCancellationBeforeAndDuringAnalysis() throws Exception {
        request.setCanceled(true);
        assertTrue(run((source, monitor) -> fail("Request already cancelled")).isEmpty());
        request.setCanceled(false);
        assertTrue(run((source, monitor) -> {
            monitor.setCanceled(true);
            return List.of(HINT);
        }).isEmpty());
        assertTrue(run((source, monitor) -> {
            throw new OperationCanceledException();
        }).isEmpty());
    }

    @Test
    void handlesJFaceCancellationWhilePolling() throws Exception {
        var provider = new TypeHintProvider(() -> (source, monitor) -> fail("Cancelled by JFace"));
        var throwingRequest = new NullProgressMonitor() {
            @Override
            public boolean isCanceled() {
                throw new CancellationException();
            }
        };
        assertTrue(provider.provideCodeMinings(editor.viewer, throwingRequest).get(5, TimeUnit.SECONDS).isEmpty());
    }

    private List<? extends ICodeMining> run(HintAnalysis analysis) throws Exception {
        return new TypeHintProvider(() -> analysis).provideCodeMinings(editor.viewer, request).get(5, TimeUnit.SECONDS);
    }
}
