package dev.kigo.eclipse.editor.inlay;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;

/** Pixel geometry shared by the preference preview and actual JFace code minings. */
public record InlayStyle(boolean automatic, RGB foreground, RGB background, int opacity, int radius, int padding) {
    public static final InlayStyle DEFAULT = new InlayStyle(true, new RGB(60, 75, 96), new RGB(47, 105, 179), 14, 4, 4);
    static final int MAX_RADIUS = 12;
    static final int MAX_PADDING = 16;
    private static final int GAP = 2;

    public InlayStyle {
        opacity = Math.clamp(opacity, 0, 100);
        radius = Math.clamp(radius, 0, MAX_RADIUS);
        padding = Math.clamp(padding, 0, MAX_PADDING);
    }

    public int inset() {
        return GAP + padding;
    }

    private static Color blend(Color base, Color tint, int percent) {
        int rest = 100 - percent;
        return new Color((base.getRed() * rest + tint.getRed() * percent) / 100,
                (base.getGreen() * rest + tint.getGreen() * percent) / 100,
                (base.getBlue() * rest + tint.getBlue() * percent) / 100);
    }

    private Color textColor(Color paper, Color ink, Color fill) {
        if (opacity <= 20) {
            return blend(paper, ink, 70);
        }
        // At high opacity the editor ink itself becomes the background.
        int brightness = 299 * fill.getRed() + 587 * fill.getGreen() + 114 * fill.getBlue();
        return new Color(brightness < 120000 ? new RGB(255, 255, 255) : new RGB(0, 0, 0));
    }

    public Point draw(GC gc, String label, int x, int y, Color paper, Color ink) {
        var size = gc.stringExtent(label);
        size.x += 2 * inset();
        int height = Math.max(1, size.y - 2);
        int diameter = Math.min(2 * radius, height);
        Color oldInk = gc.getForeground();
        Color oldPaper = gc.getBackground();
        int antialias = gc.getAntialias();
        try {
            // Clear the enlarged host glyph, including any trailing whitespace annotation.
            gc.setBackground(paper);
            gc.fillRectangle(x, y, size.x, size.y);
            gc.setAntialias(SWT.ON);
            Color fill = blend(paper, automatic ? ink : new Color(background), opacity);
            gc.setBackground(fill);
            gc.fillRoundRectangle(x + GAP, y + 1, size.x - 2 * GAP, height, diameter, diameter);
            gc.setForeground(automatic ? textColor(paper, ink, fill) : new Color(foreground));
            gc.drawString(label, x + inset(), y, true);
            return size;
        } finally {
            gc.setAntialias(antialias);
            gc.setForeground(oldInk);
            gc.setBackground(oldPaper);
        }
    }
}
