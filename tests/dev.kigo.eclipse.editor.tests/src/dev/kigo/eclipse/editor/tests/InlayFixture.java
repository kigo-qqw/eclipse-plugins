package dev.kigo.eclipse.editor.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.jface.text.Position;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPreferencePage;

import dev.kigo.eclipse.editor.inlay.InlayMining;

final class InlayFixture implements AutoCloseable {
    final Display display = Display.getDefault();
    final Shell shell = new Shell(display);
    final StyledText widget = new StyledText(shell, SWT.NONE);
    final Image image = new Image(display, 500, 140);
    final GC gc = new GC(image);

    InlayFixture() {
        widget.setSize(500, 140);
        widget.setText("var items = list;");
        widget.setForeground(display.getSystemColor(SWT.COLOR_BLACK));
        widget.setBackground(display.getSystemColor(SWT.COLOR_WHITE));
    }

    Point draw(String label) {
        var hint = new InlayMining(new Position(1, 1), null, label);
        assertTrue(hint.isResolved());
        return hint.draw(gc, widget, null, 0, 0);
    }

    RGB pixel(int x, int y) {
        var data = image.getImageData();
        return data.palette.getRGB(data.getPixel(x, y));
    }

    static <T extends Control> List<T> find(Composite parent, Class<T> type) {
        var result = new ArrayList<T>();
        for (Control control : parent.getChildren()) {
            if (type.isInstance(control)) {
                result.add(type.cast(control));
            } else if (control instanceof Composite child) {
                result.addAll(find(child, type));
            }
        }
        return result;
    }

    Composite open(PreferencePage page) {
        ((IWorkbenchPreferencePage) page).init(null);
        page.createControl(shell);
        return (Composite) page.getControl();
    }

    void preview(Composite page) {
        var canvas = find(page, Canvas.class).getFirst();
        canvas.setSize(500, 130);
        var event = new Event();
        event.gc = gc;
        canvas.notifyListeners(SWT.Paint, event);
    }

    void flush() {
        while (display.readAndDispatch()) {
            // Deliver preference updates to already open editors.
        }
    }

    @Override
    public void close() {
        shell.dispose();
        gc.dispose();
        image.dispose();
    }
}
