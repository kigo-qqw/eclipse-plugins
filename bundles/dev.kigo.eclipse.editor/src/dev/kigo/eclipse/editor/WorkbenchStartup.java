package dev.kigo.eclipse.editor;

import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.texteditor.ITextEditor;

/** Observes restored editors and editors opened in any subsequent workbench window. */
public abstract class WorkbenchStartup implements IStartup, IWindowListener, IPartListener2 {
    @Override
    public void earlyStartup() {
        var workbench = PlatformUI.getWorkbench();
        workbench.getDisplay().asyncExec(() -> install(workbench));
    }

    public void install(IWorkbench workbench) {
        workbench.addWindowListener(this);
        for (var window : workbench.getWorkbenchWindows()) {
            windowOpened(window);
        }
    }

    @Override
    public void windowOpened(IWorkbenchWindow window) {
        window.getPartService().addPartListener(this);
        for (var page : window.getPages()) {
            for (var ref : page.getEditorReferences()) {
                partVisible(ref);
            }
        }
    }

    @Override
    public void windowClosed(IWorkbenchWindow window) {
        window.getPartService().removePartListener(this);
    }

    @Override
    public void partVisible(IWorkbenchPartReference part) {
        if (part instanceof IEditorReference ref && ref.getEditor(false) instanceof ITextEditor editor) {
            connect(editor);
        }
    }

    @Override
    public void partInputChanged(IWorkbenchPartReference part) {
        partVisible(part);
    }

    @Override
    public void windowActivated(IWorkbenchWindow window) {}

    @Override
    public void windowDeactivated(IWorkbenchWindow window) {}

    protected abstract void connect(ITextEditor editor);
}
