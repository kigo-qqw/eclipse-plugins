package dev.kigo.eclipse.typehints.tests;

import java.lang.reflect.Proxy;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;

/** Only the viewer is substituted. No SWT display is required. */
final class EditorFixture {
    volatile IDocument document;
    final ITextViewer viewer = (ITextViewer) Proxy.newProxyInstance(ITextViewer.class.getClassLoader(),
            new Class<?>[] {ITextViewer.class}, (proxy, method, args) -> {
                if ("getDocument".equals(method.getName())) {
                    return document;
                }
                throw new AssertionError(method);
            });

    EditorFixture(IDocument document) {
        this.document = document;
    }
}
