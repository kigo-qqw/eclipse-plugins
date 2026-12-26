package dev.kigo.eclipse.editor;

import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.ITextViewer;

/** One asynchronous analysis, bound to the document and revision that requested it. */
public final class DocumentRequest extends NullProgressMonitor {
    private final ITextViewer viewer;
    private final IDocument document;
    private final IDocumentExtension4 revision;
    private final long stamp;
    private final IProgressMonitor request;

    private DocumentRequest(ITextViewer viewer, IDocument document, IDocumentExtension4 revision,
            IProgressMonitor request) {
        this.viewer = viewer;
        this.document = document;
        this.revision = revision;
        this.stamp = revision.getModificationStamp();
        this.request = request;
    }

    public static DocumentRequest capture(ITextViewer viewer, IProgressMonitor request) {
        var document = viewer.getDocument();
        return document instanceof IDocumentExtension4 revision
                ? new DocumentRequest(viewer, document, revision, request) : null;
    }

    public <T> CompletableFuture<List<T>> submit(BiFunction<String, IProgressMonitor, List<T>> analysis) {
        String source = document.get();
        return CompletableFuture.supplyAsync(() -> compute(analysis, source));
    }

    public boolean isCurrent() {
        return stamp == revision.getModificationStamp() && document == viewer.getDocument();
    }

    @Override
    public boolean isCanceled() {
        // JFace can throw on cancellation, while JDT polls the monitor.
        try {
            return super.isCanceled() || request.isCanceled() || stamp != revision.getModificationStamp();
        } catch (CancellationException canceled) {
            return true;
        }
    }

    private <T> List<T> compute(BiFunction<String, IProgressMonitor, List<T>> analysis, String source) {
        try {
            if (isCanceled()) {
                return List.of();
            }
            var result = analysis.apply(source, this);
            if (isCanceled() || document != viewer.getDocument()) {
                return List.of();
            }
            return result;
        } catch (OperationCanceledException | CancellationException canceled) {
            return List.of();
        }
    }
}
