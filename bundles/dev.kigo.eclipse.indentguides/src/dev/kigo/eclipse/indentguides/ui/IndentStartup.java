package dev.kigo.eclipse.indentguides.ui;

import org.eclipse.jface.text.ITextViewer;

import dev.kigo.eclipse.editor.EditorStartup;

public final class IndentStartup extends EditorStartup {
    @Override
    public boolean javaOnly() {
        return false;
    }

    @Override
    public Runnable attach(ITextViewer viewer) {
        return new GuidePainter(viewer.getTextWidget())::detach;
    }
}
