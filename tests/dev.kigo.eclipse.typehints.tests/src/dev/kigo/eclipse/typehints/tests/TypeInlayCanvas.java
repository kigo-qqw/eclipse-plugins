package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;

import dev.kigo.eclipse.editor.inlay.InlayStyle;
import dev.kigo.eclipse.typehints.ui.TypeMining;

/** Exercises hit testing with the actual SWT font and the renderer used by both providers. */
final class TypeInlayCanvas implements AutoCloseable {
    private final Shell shell = new Shell(Display.getDefault());
    private final StyledText widget = new StyledText(shell, SWT.NONE);
    private final Image image = new Image(shell.getDisplay(), 700, 50);
    private final GC gc = new GC(image);
    private final TypeMining mining;
    private final Point size;

    TypeInlayCanvas(TypeMining mining) {
        this.mining = mining;
        widget.setSize(700, 50);
        widget.setBackground(shell.getDisplay().getSystemColor(SWT.COLOR_WHITE));
        gc.setForeground(shell.getDisplay().getSystemColor(SWT.COLOR_BLACK));
        size = mining.draw(gc, widget, null, 0, 0);
        assertEquals(gc.stringExtent(mining.getLabel().stripLeading()).x + 2 * InlayStyle.DEFAULT.inset(), size.x);
    }

    int x(int labelOffset) {
        return InlayStyle.DEFAULT.inset() + gc.stringExtent(mining.getLabel().substring(0, labelOffset).stripLeading()).x;
    }

    void hover(int x, int modifiers) {
        var event = new Event();
        event.x = x;
        event.y = size.y / 2;
        event.stateMask = modifiers;
        widget.notifyListeners(SWT.MouseMove, event);
        mining.draw(gc, widget, null, 0, 0);
    }

    boolean underlined(int x) {
        var pixels = image.getImageData();
        return pixels.palette.getRGB(pixels.getPixel(x, size.y - 1)).red < 200;
    }

    @Override
    public void close() {
        gc.dispose();
        image.dispose();
        shell.dispose();
    }
}
