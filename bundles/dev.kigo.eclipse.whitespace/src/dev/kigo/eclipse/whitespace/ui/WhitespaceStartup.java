package dev.kigo.eclipse.whitespace.ui;

import org.eclipse.ui.texteditor.ITextEditor;

import dev.kigo.eclipse.editor.WorkbenchStartup;

public final class WhitespaceStartup extends WorkbenchStartup {
    @Override
    protected void connect(ITextEditor editor) {
        var provider = editor.getDocumentProvider();
        if (provider != null) {
            WhitespaceModel.attach(provider.getAnnotationModel(editor.getEditorInput()));
        }
    }
}
