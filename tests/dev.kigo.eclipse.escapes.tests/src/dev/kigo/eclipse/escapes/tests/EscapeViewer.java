package dev.kigo.eclipse.escapes.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;

import dev.kigo.eclipse.escapes.ui.EscapeStartup;

/** Stand-in for the editor reconciler. The source stays in a real JFace document. */
final class EscapeViewer implements AutoCloseable {
    private final Display display = Display.getDefault();
    private final Shell shell = new Shell(display);
    private final TextViewer viewer = new TextViewer(shell, SWT.MULTI);
    private final Runnable detach;
    final StyledText text = viewer.getTextWidget();
    final Document document;
    private boolean invalidated;

    EscapeViewer(String source, EscapeStartup startup) {
        text.setSize(800, 140);
        document = new Document(source);
        viewer.setDocument(document);
        viewer.addTextListener(event -> {
            if (event.getDocumentEvent() == null) {
                invalidated = true;
            }
        });
        detach = startup.attach(viewer);
    }

    void refresh() throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!invalidated && System.nanoTime() < end) {
            if (!display.readAndDispatch()) {
                Thread.sleep(5);
            }
        }
        assertTrue(invalidated, "Expected a new presentation");
        invalidated = false;
        viewer.changeTextPresentation(new TextPresentation(new Region(0, document.getLength()), 1), false);
    }

    void paint() {
        var image = new Image(display, text.getClientArea());
        var gc = new GC(image);
        try {
            var event = new Event();
            event.gc = gc;
            event.width = image.getBounds().width;
            event.height = image.getBounds().height;
            text.notifyListeners(SWT.Paint, event);
        } finally {
            gc.dispose();
            image.dispose();
        }
    }

    int width(int start, int end) {
        return text.getLocationAtOffset(end).x - text.getLocationAtOffset(start).x;
    }

    void click(int offset, int button, int modifiers) {
        var point = text.getLocationAtOffset(offset);
        var event = new Event();
        event.button = button;
        event.stateMask = modifiers;
        event.x = point.x + 1;
        event.y = point.y + 2;
        text.notifyListeners(SWT.MouseUp, event);
    }

    @Override
    public void close() {
        detach.run();
        shell.dispose();
    }
}
