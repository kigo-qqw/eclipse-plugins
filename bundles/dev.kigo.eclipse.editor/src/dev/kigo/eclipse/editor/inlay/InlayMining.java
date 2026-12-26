package dev.kigo.eclipse.editor.inlay;

import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.codemining.ICodeMiningProvider;
import org.eclipse.jface.text.codemining.LineContentCodeMining;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;

/** A resolved inline hint. Providers supply labels and optional interactions in text coordinates. */
public class InlayMining extends LineContentCodeMining {
    public InlayMining(Position position, ICodeMiningProvider provider, String label) {
        super(position, provider);
        setLabel(label);
    }

    @Override
    public final boolean isResolved() {
        return true;
    }

    @Override
    public final Point draw(GC gc, StyledText widget, Color color, int x, int y) {
        var context = InlayContext.of(widget);
        var style = context.style();
        int line = widget.getLineIndex(y);
        var paper = widget.getLineBackground(line);
        var font = gc.getFontMetrics();
        int top = baseline(widget, line, x, y) - font.getAscent() - font.getLeading();
        var size = style.draw(gc, getLabel().stripLeading(), x, top,
                paper == null ? widget.getBackground() : paper, widget.getForeground());
        decorate(gc, x + style.inset(), top, size.y, context.hover());
        // JFace measures the mouse region from the original annotation origin.
        size.y = Math.max(1, top + size.y - y);
        return size;
    }

    private static int baseline(StyledText widget, int line, int x, int y) {
        int start = widget.getOffsetAtLine(line);
        int top = widget.getLinePixel(line) + widget.getLineVerticalIndent(line);
        if (widget.getWordWrap() && y >= top + widget.getLineHeight(start)) {
            // A wrapped continuation shares its logical line with the first row.
            int host = widget.getOffsetAtPoint(new Point(x - 1, y));
            if (host < 0) {
                return y + widget.getBaseline();
            }
            int extra = Math.max(0, widget.getLineHeight(host) - widget.getLineHeight());
            return y - extra + widget.getBaseline(host);
        }
        return top + widget.getBaseline(start);
    }

    protected void decorate(GC gc, int textX, int top, int height, Point ctrlPointer) {}
}
