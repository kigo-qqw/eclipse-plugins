package dev.kigo.eclipse.rainbowbrackets.ui;

import java.util.function.Supplier;

import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Color;

import dev.kigo.eclipse.rainbowbrackets.domain.Brackets;

public final class BracketPresentation implements ITextPresentationListener, IDocumentListener {
    private static final Color[] LIGHT = {
        new Color(124, 58, 181), new Color(0, 111, 121), new Color(177, 80, 2),
        new Color(28, 91, 190), new Color(174, 42, 99), new Color(55, 116, 35)
    };
    private static final Color[] DARK = {
        new Color(242, 197, 94), new Color(189, 150, 255), new Color(82, 205, 212),
        new Color(243, 145, 174), new Color(122, 181, 255), new Color(157, 212, 115)
    };

    private final Supplier<Color> background;
    private Brackets previous;
    private boolean current;
    private int start = Integer.MAX_VALUE;
    private int end;
    private int delta;

    public BracketPresentation(Supplier<Color> background) {
        this.background = background;
    }

    @Override
    public void documentAboutToBeChanged(DocumentEvent event) {
        current = false;
    }

    @Override
    public void documentChanged(DocumentEvent event) {
        int inserted = event.getText() == null ? 0 : event.getText().length();
        int shift = inserted - event.getLength();
        delta += shift;
        start = Math.min(start, event.getOffset());
        end = Math.max(end + shift, event.getOffset() + inserted);
    }

    /** Return the damage in current document coordinates, including intervening repaint requests. */
    public Region publish(Brackets next, int length) {
        if (next == null) {
            current = false;
            return null;
        }
        boolean local = previous != null && start <= end && next.unchangedOutside(previous, start, end, delta);
        var damage = local ? new Region(start, end - start)
                : new Region(0, length);
        previous = next;
        current = true;
        start = Integer.MAX_VALUE;
        end = delta = 0;
        return damage;
    }

    @Override
    public void applyTextPresentation(TextPresentation presentation) {
        var extent = presentation.getExtent();
        if (extent == null) {
            return;
        }
        int from = extent.getOffset();
        int to = from + extent.getLength();
        if (!current) {
            start = Math.min(start, from);
            end = Math.max(end, to);
            return;
        }
        var marks = previous.between(from, to);
        if (!marks.isEmpty()) {
            Color bg = background.get();
            Color[] palette = (299 * bg.getRed() + 587 * bg.getGreen() + 114 * bg.getBlue()) < 128000 ? DARK : LIGHT;
            var styles = new StyleRange[marks.size()];
            for (int i = 0; i < styles.length; i++) {
                var mark = marks.get(i);
                styles[i] = new StyleRange(mark.offset(), 1, palette[mark.depth() % palette.length], null);
            }
            presentation.mergeStyleRanges(styles);
        }
    }
}
