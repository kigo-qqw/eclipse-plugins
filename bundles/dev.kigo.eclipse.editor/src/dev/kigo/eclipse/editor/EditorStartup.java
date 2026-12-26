package dev.kigo.eclipse.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.ui.texteditor.ITextEditor;

/** One attachment per viewer and extension, including on editor input reuse. */
public abstract class EditorStartup extends WorkbenchStartup {
    private final String key = getClass().getName();

    private record Attachment(IDocument document, DisposeListener listener, Runnable detach) {}

    protected boolean javaOnly() {
        return true;
    }

    protected abstract Runnable attach(ITextViewer viewer);

    @Override
    protected final void connect(ITextEditor editor) {
        if (!(editor.getAdapter(ITextOperationTarget.class) instanceof ITextViewer viewer)) {
            return;
        }
        var widget = viewer.getTextWidget();
        if (widget == null || widget.isDisposed()) {
            return;
        }
        var document = viewer.getDocument();
        boolean enabled = document != null && (!javaOnly() || editor.getEditorInput().getName().endsWith(".java"));
        if (widget.getData(key) instanceof Attachment current) {
            if (enabled && current.document() == document) {
                return;
            }
            widget.removeDisposeListener(current.listener());
            widget.setData(key, null);
            current.detach().run();
        }
        if (enabled) {
            Runnable detach = attach(viewer);
            DisposeListener listener = event -> detach.run();
            widget.addDisposeListener(listener);
            widget.setData(key, new Attachment(document, listener, detach));
        }
    }
}
