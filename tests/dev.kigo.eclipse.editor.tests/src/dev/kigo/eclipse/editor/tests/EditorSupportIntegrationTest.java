package dev.kigo.eclipse.editor.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.texteditor.ITextEditor;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.editor.EditorStartup;
import dev.kigo.eclipse.editor.LiveAnalysis;

class EditorSupportIntegrationTest {
    @Test
    void publishesOnlyTheCurrentSnapshotAndDisconnectsWithTheViewer() throws Exception {
        var display = Display.getDefault();
        var shell = new Shell(display);
        var release = new CountDownLatch(1);
        try {
            var viewer = new TextViewer(shell, SWT.NONE);
            var doc = new Document("old");
            viewer.setDocument(doc);
            var results = new ArrayList<String>();
            var started = new CountDownLatch(1);
            class LiveEditor extends EditorStartup {
                @Override
                protected Runnable attach(ITextViewer target) {
                    return LiveAnalysis.watch(target, source -> {
                        if ("old".equals(source)) {
                            started.countDown();
                            try {
                                release.await(5, TimeUnit.SECONDS);
                            } catch (InterruptedException interrupted) {
                                throw new AssertionError(interrupted);
                            }
                        }
                        return source;
                    }, result -> {
                        assertSame(display, Display.getCurrent());
                        if (result != null) {
                            results.add(result);
                        }
                    });
                }

                void open(ITextEditor editor) {
                    connect(editor);
                }
            }
            var editor = EditorStub.of(viewer, "Sample.java");
            var startup = new LiveEditor();
            startup.open(editor);
            startup.open(editor);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            doc.set("one");
            doc.set("new");
            release.countDown();
            waitFor(display, () -> results.contains("new"));
            assertEquals(List.of("new"), results);
            var second = new Document("other");
            viewer.setDocument(second);
            startup.open(editor);
            waitFor(display, () -> results.contains("other"));
            shell.dispose();
            second.set("closed");
            assertEquals(List.of("new", "other"), results);
        } finally {
            release.countDown();
            shell.dispose();
        }
    }

    private static void waitFor(Display display, BooleanSupplier done) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!done.getAsBoolean() && System.nanoTime() < end) {
            if (!display.readAndDispatch()) {
                Thread.sleep(5);
            }
        }
        assertTrue(done.getAsBoolean());
    }
}
