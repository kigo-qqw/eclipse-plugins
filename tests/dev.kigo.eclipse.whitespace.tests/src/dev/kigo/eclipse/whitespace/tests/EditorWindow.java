package dev.kigo.eclipse.whitespace.tests;

import java.lang.reflect.Proxy;
import java.util.function.BiFunction;

import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPartService;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.texteditor.IDocumentProvider;
import org.eclipse.ui.texteditor.ITextEditor;

/** Headless workbench shell with one active editor and one lazy reference. */
final class EditorWindow {
    private IAnnotationModel model;
    IPartListener2 listener;
    IWindowListener windows;
    boolean restoredInactive;
    final IEditorReference active;
    final IWorkbenchWindow window;
    final IWorkbench workbench;

    EditorWindow(IAnnotationModel initial) {
        model = initial;
        var provider = stub(IDocumentProvider.class, (method, args) -> model);
        var editor = stub(ITextEditor.class, (method, args) -> method.equals("getDocumentProvider") ? provider : null);
        active = stub(IEditorReference.class, (method, args) -> editor);
        var inactive = stub(IEditorReference.class, (method, args) -> {
            restoredInactive |= (boolean) args[0];
            return null;
        });
        var page = stub(IWorkbenchPage.class, (method, args) -> new IEditorReference[] {active, inactive});
        var parts = stub(IPartService.class, (method, args) -> {
            if (method.equals("addPartListener")) {
                listener = (IPartListener2) args[0];
            } else if (method.equals("removePartListener") && listener == args[0]) {
                listener = null;
            }
            return null;
        });
        window = stub(IWorkbenchWindow.class, (method, args) ->
                method.equals("getPartService") ? parts : new IWorkbenchPage[] {page});
        workbench = stub(IWorkbench.class, (method, args) -> {
            if (method.equals("addWindowListener")) {
                windows = (IWindowListener) args[0];
                return null;
            }
            return new IWorkbenchWindow[] {window};
        });
    }

    void switchInput(IAnnotationModel next) {
        model = next;
        listener.partInputChanged(active);
    }

    private static <T> T stub(Class<T> type, BiFunction<String, Object[], Object> handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, args) -> handler.apply(method.getName(), args)));
    }
}
