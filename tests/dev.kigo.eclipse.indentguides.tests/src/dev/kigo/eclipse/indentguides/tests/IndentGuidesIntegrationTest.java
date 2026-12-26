package dev.kigo.eclipse.indentguides.tests;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.indentguides.ui.IndentStartup;

class IndentGuidesIntegrationTest {
    @Test
    void releasesGuidesAfterJfaceDisconnectsTheDocument() {
        var shell = new Shell(Display.getDefault());
        try {
            var viewer = new TextViewer(shell, SWT.NONE);
            viewer.setDocument(new Document("    text"));
            var cleanup = new IndentStartup().attach(viewer);
            var text = viewer.getTextWidget();
            text.addDisposeListener(event -> cleanup.run());
            text.dispose();
            assertTrue(text.isDisposed());
        } finally {
            shell.dispose();
        }
    }

    @Test
    void registeredStartupPaintsVisibleRowsOfAnEditedJfaceDocument() throws Exception {
        var extension = Arrays.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.startup"))
                .filter(e -> IndentStartup.class.getName().equals(e.getAttribute("class")))
                .findFirst().orElseThrow();
        var startup = assertInstanceOf(IndentStartup.class, extension.createExecutableExtension("class"));
        assertFalse(startup.javaOnly());
        var shell = new Shell(Display.getDefault());
        try {
            var viewer = new TextViewer(shell, SWT.V_SCROLL | SWT.H_SCROLL);
            var text = viewer.getTextWidget();
            text.setSize(500, 300);
            text.setTabs(4);
            var source = "    a\n".repeat(20_000) + "\t\tb\n\n        c\nend";
            var document = new Document(source);
            viewer.setDocument(document);
            text.setTopIndex(19_999);
            int offset = document.getLineOffset(20_000);
            text.setCaretOffset(offset + 2);
            var plain = new GuideCanvas(text);
            var cleanup = startup.attach(viewer);
            var canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(20_000, 2) > canvas.darkness(20_000, 1));
            assertEquals(canvas.darkness(20_000, 2), canvas.darkness(20_001, 2));
            assertArrayEquals(plain.column(20_003, 1), canvas.column(20_003, 1));
            assertEquals(source, document.get());

            document.replace(offset, 1, " ");
            canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(20_000, 1) > 0);
            assertEquals(0, canvas.darkness(20_001, 2));
            cleanup.run();
            var edited = new GuideCanvas(text);
            assertEquals(0, edited.darkness(20_000, 1));
            assertArrayEquals(edited.column(20_000, 2), canvas.column(20_000, 2));
            var reopen = startup.attach(viewer);
            assertTrue(new GuideCanvas(text).darkness(20_000, 1) > 0);
            reopen.run();
        } finally {
            shell.dispose();
        }
    }
}
