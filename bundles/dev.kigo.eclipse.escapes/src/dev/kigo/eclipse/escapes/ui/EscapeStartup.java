package dev.kigo.eclipse.escapes.ui;

import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension2;
import org.eclipse.jface.text.ITextViewerExtension4;

import dev.kigo.eclipse.editor.EditorStartup;

public final class EscapeStartup extends EditorStartup {
    @Override
    public Runnable attach(ITextViewer viewer) {
        if (!(viewer instanceof ITextViewerExtension2 && viewer instanceof ITextViewerExtension4)) {
            return () -> {};
        }
        return new EscapePresentation(viewer)::dispose;
    }
}
