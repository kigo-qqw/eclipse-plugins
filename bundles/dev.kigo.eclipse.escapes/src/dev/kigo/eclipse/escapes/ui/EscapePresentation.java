package dev.kigo.eclipse.escapes.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.NavigableMap;
import java.util.Set;

import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension2;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.PaintObjectEvent;
import org.eclipse.swt.custom.PaintObjectListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.GlyphMetrics;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;

import dev.kigo.eclipse.editor.LiveAnalysis;
import dev.kigo.eclipse.escapes.application.LiteralEscapes;
import dev.kigo.eclipse.escapes.domain.UnicodeEscape;

/** Uses the source offsets for selections, copy and edit, even in the compact presentation. */
final class EscapePresentation implements ITextPresentationListener, PaintObjectListener {
    private final ITextViewer viewer;
    private final StyledText text;
    private final Listener click = this::click;
    private final Runnable stop;
    private final Set<UnicodeEscape> expanded = new HashSet<>();
    private NavigableMap<Integer, UnicodeEscape> escapes = Collections.emptyNavigableMap();
    private boolean current;

    EscapePresentation(ITextViewer viewer) {
        this.viewer = viewer;
        text = viewer.getTextWidget();
        text.addPaintObjectListener(this);
        text.addListener(SWT.MouseUp, click);
        ((ITextViewerExtension4) viewer).addTextPresentationListener(this);
        stop = LiveAnalysis.watch(viewer, LiteralEscapes::scan, this::update);
    }

    private void update(NavigableMap<Integer, UnicodeEscape> next) {
        current = next != null;
        if (current) {
            boolean redraw = !escapes.isEmpty() || !next.isEmpty();
            escapes = next;
            expanded.removeIf(e -> !e.equals(next.get(e.start())));
            if (redraw) {
                viewer.invalidateTextPresentation();
            }
        }
    }

    @Override
    public void applyTextPresentation(TextPresentation presentation) {
        var extent = presentation.getExtent();
        if (!current || escapes.isEmpty() || extent == null) {
            return;
        }
        int from = extent.getOffset();
        int to = from + extent.getLength();
        var visible = escapes.subMap(from, to).values();
        if (visible.isEmpty()) {
            return;
        }
        var styles = new ArrayList<StyleRange>();
        var widths = new HashMap<String, Integer>();
        var gc = new GC(text);
        try {
            var font = gc.getFontMetrics();
            var bg = text.getBackground();
            var tint = new Color((bg.getRed() * 5 + 65) / 6, (bg.getGreen() * 5 + 160) / 6,
                    (bg.getBlue() * 5 + 207) / 6);
            for (var escape : visible) {
                if (escape.end() > to) {
                    break;
                }
                int length = escape.end() - escape.start();
                if (expanded.contains(escape)) {
                    styles.add(new StyleRange(escape.start(), length, null, tint));
                } else {
                    // SWT applies metrics per source character. Only the first occupies space.
                    var head = new StyleRange(escape.start(), 1, null, tint);
                    int width = widths.computeIfAbsent(escape.glyph(), glyph -> gc.stringExtent(glyph).x + 2);
                    head.metrics = new GlyphMetrics(font.getAscent(), font.getDescent(), width);
                    var tail = new StyleRange(escape.start() + 1, length - 1, null, tint);
                    tail.metrics = new GlyphMetrics(font.getAscent(), font.getDescent(), 0);
                    styles.add(head);
                    styles.add(tail);
                }
            }
        } finally {
            gc.dispose();
        }
        presentation.mergeStyleRanges(styles.toArray(StyleRange[]::new));
    }

    private int modelOffset(int widgetOffset) {
        return viewer instanceof ITextViewerExtension5 mapping
                ? mapping.widgetOffset2ModelOffset(widgetOffset) : viewer.getVisibleRegion().getOffset() + widgetOffset;
    }

    @Override
    public void paintObject(PaintObjectEvent event) {
        var escape = escapes.get(modelOffset(event.style.start));
        if (escape != null && !expanded.contains(escape)) {
            var previous = event.gc.getForeground();
            event.gc.setForeground(event.style.foreground != null ? event.style.foreground : text.getForeground());
            event.gc.drawString(escape.glyph(), event.x + 1, event.y, true);
            event.gc.setForeground(previous);
        }
    }

    private void click(Event event) {
        if (!current || event.button != 1 || (event.stateMask & SWT.MODIFIER_MASK) != 0
                || text.getSelectionCount() != 0) {
            return;
        }
        int at = text.getOffsetAtPoint(new Point(event.x, event.y));
        if (at < 0) {
            return;
        }
        // getOffsetAtPoint returns the next insertion position on the right half of a glyph.
        if (text.getLocationAtOffset(at).x > event.x) {
            at--;
        }
        int offset = modelOffset(at);
        var entry = escapes.floorEntry(offset);
        if (entry == null || offset >= entry.getValue().end()) {
            return;
        }
        var escape = entry.getValue();
        if (!expanded.add(escape)) {
            expanded.remove(escape);
            // Avoid leaving the caret inside the now invisible escape digits.
            viewer.setSelectedRange(escape.end(), 0);
        }
        ((ITextViewerExtension2) viewer).invalidateTextPresentation(escape.start(), escape.end() - escape.start());
    }

    void dispose() {
        stop.run();
        ((ITextViewerExtension4) viewer).removeTextPresentationListener(this);
        if (!text.isDisposed()) {
            text.removePaintObjectListener(this);
            text.removeListener(SWT.MouseUp, click);
        }
    }
}
