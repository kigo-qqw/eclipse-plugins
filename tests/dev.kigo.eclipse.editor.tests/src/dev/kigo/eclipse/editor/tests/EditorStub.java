package dev.kigo.eclipse.editor.tests;

import java.lang.reflect.Proxy;

import org.eclipse.jface.text.ITextViewer;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.texteditor.ITextEditor;

final class EditorStub {
    static ITextEditor of(ITextViewer viewer, String name) {
        var input = Proxy.newProxyInstance(IEditorInput.class.getClassLoader(), new Class<?>[] { IEditorInput.class },
                (p, method, args) -> "getName".equals(method.getName()) ? name : null);
        return (ITextEditor) Proxy.newProxyInstance(ITextEditor.class.getClassLoader(),
                new Class<?>[] { ITextEditor.class }, (p, method, args) -> switch (method.getName()) {
                    case "getAdapter" -> viewer;
                    case "getEditorInput" -> input;
                    default -> null;
                });
    }
}
