package dev.kigo.eclipse.scopehints.tests;

import java.lang.reflect.Proxy;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;

final class ViewerStub {
    static ITextViewer of(IDocument document) {
        return (ITextViewer) Proxy.newProxyInstance(ITextViewer.class.getClassLoader(),
                new Class<?>[] { ITextViewer.class }, (proxy, method, args) -> {
                    if ("getDocument".equals(method.getName())) {
                        return document;
                    }
                    throw new AssertionError(method);
                });
    }
}
