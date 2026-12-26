package dev.kigo.eclipse.editor.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.eclipse.jface.text.Position;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Spinner;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.editor.inlay.InlayMining;
import dev.kigo.eclipse.editor.inlay.InlayPreferencePage;
import dev.kigo.eclipse.editor.inlay.InlayStyle;
import dev.kigo.eclipse.editor.inlay.KigoPreferencePage;

class InlayStyleUnitTest {
    private static final RGB WHITE = new RGB(255, 255, 255);
    private static final RGB BLACK = new RGB(0, 0, 0);

    @Test
    void smallerHintUsesTheCodeBaselineForTextAndDecoration() {
        try (var f = new InlayFixture()) {
            var codeFont = new Font(f.display, "Monospace", 18, SWT.NORMAL);
            try {
                f.widget.setFont(codeFont);
                var metrics = f.gc.getFontMetrics();
                int expected = f.widget.getBaseline(0) - metrics.getAscent() - metrics.getLeading();
                assertTrue(expected > 0);
                var hint = new InlayMining(new Position(1, 1), null, " : List<Key>") {
                    @Override
                    protected void decorate(GC gc, int x, int top, int height, Point hover) {
                        assertEquals(expected, top);
                        assertEquals(gc.stringExtent(": List<Key>").y, height);
                    }
                };
                var size = hint.draw(f.gc, f.widget, null, 0, 0);
                assertEquals(expected + f.gc.stringExtent(": List<Key>").y, size.y);
            } finally {
                f.widget.setFont(null);
                codeFont.dispose();
            }
        }
    }

    @Test
    void clampsInvalidPreferencesAndKeepsTheFontHeight() {
        var style = new InlayStyle(false, BLACK, WHITE, -1, 100, 25);
        assertEquals(0, style.opacity());
        assertEquals(12, style.radius());
        assertEquals(18, style.inset());
        try (var f = new InlayFixture()) {
            var gc = f.gc;
            gc.setAntialias(SWT.OFF);
            gc.setForeground(new Color(70, 50, 25));
            gc.setBackground(new Color(255, 130, 130));
            Color before = gc.getForeground();
            Color host = gc.getBackground();
            String label = ": List<String>";
            Point extent = gc.stringExtent(label);
            var size = style.draw(gc, label, 0, 0, new Color(WHITE), new Color(BLACK));
            assertEquals(new Point(extent.x + 36, extent.y), size);
            assertEquals(before, gc.getForeground());
            assertEquals(host, gc.getBackground());
            assertEquals(SWT.OFF, gc.getAntialias());
            assertEquals(WHITE, f.pixel(0, 5));
            assertEquals(WHITE, f.pixel(8, 5));
        }
    }

    @Test
    void drawsRoundedCornersAndAVisibleGapOnBothThemes() {
        try (var f = new InlayFixture()) {
            for (var paper : new RGB[] { BLACK, WHITE }) {
                var ink = paper.equals(WHITE) ? BLACK : WHITE;
                var style = new InlayStyle(true, BLACK, WHITE, 100, 6, 8);
                var size = style.draw(f.gc, "value", 0, 0, new Color(paper), new Color(ink));
                assertEquals(paper, f.pixel(2, 1));
                assertEquals(ink, f.pixel(5, size.y / 2));
                assertEquals(paper, f.pixel(10, size.y - 1));
            }
        }
    }

    @Test
    void previewIsIndependentOfTheAppliedStyleAndUsesOneTrackerPerWidget() {
        try (var f = new InlayFixture()) {
            var page = new InlayPreferencePage();
            f.open(new KigoPreferencePage());
            var body = f.open(page);
            var check = InlayFixture.find(body, Button.class).getFirst();
            check.setSelection(false);
            check.notifyListeners(SWT.Selection, new Event());
            InlayFixture.find(body, Spinner.class).getLast().setSelection(15);
            f.preview(body);
            assertTrue(page.performCancel());
            var before = f.widget.getListeners(SWT.MouseMove).length;
            Point size = f.draw(" : T");
            assertEquals(f.gc.stringExtent(": T").x + 2 * InlayStyle.DEFAULT.inset(), size.x);
            var event = new Event();
            event.keyCode = SWT.CTRL;
            f.widget.notifyListeners(SWT.KeyDown, event);
            event.stateMask = SWT.CTRL;
            f.widget.notifyListeners(SWT.MouseMove, event);
            f.widget.notifyListeners(SWT.KeyUp, event);
            f.widget.notifyListeners(SWT.MouseExit, event);
            f.draw(" // run()");
            assertEquals(before + 1, f.widget.getListeners(SWT.MouseMove).length);
        }
    }
}
