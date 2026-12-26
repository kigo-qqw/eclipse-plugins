package dev.kigo.eclipse.whitespace.tests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.eclipse.jface.text.source.AnnotationModel;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.whitespace.ui.WhitespaceModel;
import dev.kigo.eclipse.whitespace.ui.WhitespaceStartup;

class WhitespaceStartupUnitTest {
    @Test
    void observesExistingAndNewWindowsWithoutLoadingInactiveEditors() {
        var startup = new WhitespaceStartup();
        var existing = new EditorWindow(null);
        startup.install(existing.workbench);
        assertSame(startup, existing.windows);
        assertSame(startup, existing.listener);
        assertFalse(existing.restoredInactive);

        var model = new AnnotationModel();
        var next = new EditorWindow(model);
        existing.windows.windowOpened(next.window);
        assertInstanceOf(WhitespaceModel.class, model.getAnnotationModel(WhitespaceModel.TYPE));
        assertFalse(next.restoredInactive);
        existing.windows.windowClosed(next.window);
        assertNull(next.listener);
        assertSame(startup, existing.listener);
    }

    @Test
    void repeatedEditorEventsShareOneModel() {
        var window = new EditorWindow(null);
        new WhitespaceStartup().install(window.workbench);
        var model = new AnnotationModel();
        window.switchInput(model);
        var attached = assertInstanceOf(WhitespaceModel.class, model.getAnnotationModel(WhitespaceModel.TYPE));
        window.listener.partVisible(window.active);
        assertSame(attached, model.getAnnotationModel(WhitespaceModel.TYPE));
    }
}
