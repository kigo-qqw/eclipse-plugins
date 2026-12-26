package dev.kigo.eclipse.indentguides.ui;

import org.eclipse.swt.custom.CaretListener;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.events.PaintListener;

import dev.kigo.eclipse.indentguides.application.GuideLayout;

/** Paint over the widget's indentation area without touching its content or styles. */
public final class GuidePainter implements PaintListener {
    private final StyledText text;
    private final CaretListener move;
    private final ModifyListener edit;

    public GuidePainter(StyledText text) {
        this.text = text;
        move = event -> text.redraw();
        edit = event -> text.redraw();
        text.addPaintListener(this);
        text.addCaretListener(move);
        text.addModifyListener(edit);
        text.redraw();
    }

    // JFace may already have disconnected the document during widget disposal.
    public void detach() {
        if (text.isDisposed()) return;
        text.removePaintListener(this);
        text.removeCaretListener(move);
        text.removeModifyListener(edit);
    }

    @Override
    public void paintControl(PaintEvent event) {
        var gc = event.gc;
        var foreground = gc.getForeground();
        int alpha = gc.getAlpha();
        int tabs = Math.max(1, text.getTabs());
        int step = gc.stringExtent(" ".repeat(tabs)).x;
        int first = text.getLineIndex(0);
        int last = text.getLineIndex(text.getClientArea().height);
        int caret = text.getLineAtOffset(text.getCaretOffset());
        try {
            gc.setForeground(text.getForeground());
            new GuideLayout(text::getLine, text.getLineCount(), tabs).visit(first, last, caret,
                    (line, levels, active) -> {
                        int offset = text.getOffsetAtLine(line);
                        var origin = text.getLocationAtOffset(offset);
                        int bottom = origin.y + text.getLineHeight(offset) + text.getLineSpacing() - 1;
                        int x = origin.x + 1;
                        for (int level = 1; level <= levels && x < event.x + event.width; level++, x += step) {
                            if (x >= Math.max(event.x, text.getLeftMargin())) {
                                gc.setAlpha(level == active ? 115 : 38);
                                gc.drawLine(x, origin.y, x, bottom);
                            }
                        }
                    });
        } finally {
            gc.setAlpha(alpha);
            gc.setForeground(foreground);
        }
    }
}
