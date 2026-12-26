package dev.kigo.eclipse.editor;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

import org.eclipse.core.runtime.ILog;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.widgets.Display;

/** Coalesces editor changes on the UI thread, scans immutable snapshots off it. */
public final class LiveAnalysis<T> implements IDocumentListener {
    private final ITextViewer viewer;
    private final IDocument document;
    private final Display display;
    private final Function<String, T> scan;
    private final Consumer<T> publish;
    private final Runnable refresh = this::refresh;
    private long revision;

    private LiveAnalysis(ITextViewer viewer, Function<String, T> scan, Consumer<T> publish) {
        this.viewer = viewer;
        this.document = viewer.getDocument();
        this.display = viewer.getTextWidget().getDisplay();
        this.scan = scan;
        this.publish = publish;
    }

    /** The consumer receives null before an edit and the latest result after the scan. */
    public static <T> Runnable watch(ITextViewer viewer, Function<String, T> scan, Consumer<T> publish) {
        var analysis = new LiveAnalysis<>(viewer, scan, publish);
        analysis.document.addDocumentListener(analysis);
        analysis.refresh();
        return analysis::dispose;
    }

    @Override
    public void documentAboutToBeChanged(DocumentEvent event) {
        revision++;
        publish.accept(null);
    }

    @Override
    public void documentChanged(DocumentEvent event) {
        display.timerExec(60, refresh);
    }

    private void refresh() {
        long version = revision;
        String snapshot = document.get();
        CompletableFuture.supplyAsync(() -> scan.apply(snapshot)).whenComplete((result, error) -> {
            if (error != null) {
                ILog.of(LiveAnalysis.class).error("Editor analysis failed", error);
            } else if (!display.isDisposed()) {
                display.asyncExec(() -> {
                    if (revision == version && viewer.getDocument() == document) {
                        publish.accept(result);
                    }
                });
            }
        });
    }

    private void dispose() {
        revision++;
        document.removeDocumentListener(this);
        display.timerExec(-1, refresh);
    }
}
