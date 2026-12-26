package dev.kigo.eclipse.indentguides.tests;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.widgets.Event;

final class GuideCanvas {
    private final StyledText text;
    private final ImageData pixels;
    private final int step;

    /** Render the complete widget paint event, including its registered guide listener. */
    GuideCanvas(StyledText text) {
        this.text = text;
        var area = text.getClientArea();
        var image = new Image(text.getDisplay(), area);
        var gc = new GC(image);
        try {
            gc.setFont(text.getFont());
            gc.setAntialias(SWT.OFF);
            gc.setBackground(text.getDisplay().getSystemColor(SWT.COLOR_WHITE));
            gc.fillRectangle(area);
            text.setBackground(gc.getBackground());
            text.setForeground(text.getDisplay().getSystemColor(SWT.COLOR_BLACK));
            step = gc.stringExtent(" ".repeat(text.getTabs())).x;
            var event = new Event();
            event.gc = gc;
            event.width = area.width;
            event.height = area.height;
            text.notifyListeners(SWT.Paint, event);
            pixels = image.getImageData();
        } finally {
            gc.dispose();
            image.dispose();
        }
    }

    int darkness(int line, int level) {
        var samples = column(line, level);
        return 255 - pixels.palette.getRGB(samples[samples.length / 2]).red;
    }

    /** The next guide position can fall inside a glyph. Compare the whole column with plain SWT output. */
    int[] column(int line, int level) {
        int offset = text.getOffsetAtLine(line);
        var origin = text.getLocationAtOffset(offset);
        int x = origin.x + 1 + (level - 1) * step;
        int top = Math.max(0, origin.y);
        int bottom = Math.min(pixels.height, origin.y + text.getLineHeight(offset));
        if (top >= bottom) throw new AssertionError("Line " + line + " is outside the viewport");
        var result = new int[bottom - top];
        for (int y = 0; y < result.length; y++) {
            result[y] = pixels.getPixel(x, top + y);
        }
        return result;
    }
}
