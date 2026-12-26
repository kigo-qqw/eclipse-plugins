package dev.kigo.eclipse.editor.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.text.Position;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Spinner;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.editor.inlay.InlayMining;

class InlayPreferenceIntegrationTest {
    private static PreferencePage registered(String id) throws Exception {
        var config = Arrays.stream(Platform.getExtensionRegistry()
                .getConfigurationElementsFor("org.eclipse.ui.preferencePages"))
                .filter(element -> id.equals(element.getAttribute("id"))).findFirst().orElseThrow();
        return assertInstanceOf(PreferencePage.class, config.createExecutableExtension("class"));
    }

    @Test
    void tallLineAlignsBothKindsOfHintsWithTheTextInsteadOfTheBottomEdge() {
        try (var f = new InlayFixture()) {
            var text = f.widget;
            text.setText("first\nvar keys = index.keySet().stream()\n    .toList();");
            int start = text.getOffsetAtLine(1);
            var large = new Font(f.display, "Monospace", 22, SWT.BOLD);
            try {
                var range = new StyleRange();
                range.start = start;
                range.length = 3;
                range.font = large;
                text.setStyleRange(range);
                text.setLineVerticalIndent(1, 5);
                f.gc.setFont(text.getFont());
                var metrics = f.gc.getFontMetrics();
                int baseline = text.getLinePixel(1) + text.getLineVerticalIndent(1) + text.getBaseline(start);
                int top = baseline - metrics.getAscent() - metrics.getLeading();
                int host = start + 7;
                var bounds = text.getTextBounds(host, host);
                // JFace moves the mining to the bottom of a tall host character.
                int y = bounds.y + Math.max(0, bounds.height - text.getLineHeight());
                assertTrue(y > top);
                for (String label : new String[] { " : List<Key>", " : Stream<Key>", " // inspect()" }) {
                    f.gc.setBackground(text.getBackground());
                    f.gc.fillRectangle(f.image.getBounds());
                    var hint = new InlayMining(new Position(host + 1, 1), null, label);
                    hint.draw(f.gc, text, null, 0, y);
                    var paper = text.getBackground().getRGB();
                    assertEquals(paper, f.pixel(12, top));
                    assertNotEquals(paper, f.pixel(12, top + 1));
                    assertEquals(paper, f.pixel(12, top + f.gc.stringExtent(label).y - 1));
                }
            } finally {
                text.setStyleRanges(new StyleRange[0]);
                large.dispose();
            }
        }
    }

    @Test
    void keepsHintsOnTheirVisualRowWhenCodeWraps() {
        try (var f = new InlayFixture()) {
            var text = f.widget;
            text.setSize(150, 140);
            text.setWordWrap(true);
            text.setText("var keys = index.keySet().stream().toList();");
            f.gc.setFont(text.getFont());
            int host = text.getText().indexOf("stream") + 2;
            var bounds = text.getTextBounds(host, host);
            assertTrue(bounds.y >= text.getLineHeight());
            f.gc.setBackground(text.getBackground());
            f.gc.fillRectangle(f.image.getBounds());
            var hint = new InlayMining(new Position(host + 1, 1), null, " : Stream<Key>");
            int x = bounds.x + bounds.width;
            hint.draw(f.gc, text, null, x, bounds.y);
            var paper = text.getBackground().getRGB();
            assertEquals(paper, f.pixel(x + 12, 4));
            assertNotEquals(paper, f.pixel(x + 12, bounds.y + 4));
        }
    }

    @Test
    void appliesOneStyleToBothLabelsAndRestoresDefaultsInOpenEditors() throws Exception {
        try (var f = new InlayFixture()) {
            f.open(registered("dev.kigo.eclipse.preferences"));
            var page = registered("dev.kigo.eclipse.editor.inlay");
            var body = f.open(page);
            var baseline = f.draw(" : Map<K, V>");
            var scope = f.draw(" // run()");
            var controls = InlayFixture.find(body, Spinner.class);
            var buttons = InlayFixture.find(body, Button.class);
            var defaults = buttons.stream().filter(b -> JFaceResources.getString("defaults").equals(b.getText()))
                    .findFirst().orElseThrow();
            var theme = buttons.getFirst();
            assertTrue(theme.getSelection());
            assertFalse(buttons.get(1).isEnabled());
            try {
                theme.setSelection(false);
                theme.notifyListeners(SWT.Selection, new Event());
                assertTrue(buttons.get(1).isEnabled());
                controls.get(0).setSelection(100);
                controls.get(1).setSelection(0);
                controls.get(2).setSelection(10);
                f.preview(body);
                assertEquals(scope, f.draw(" // run()"));
                assertTrue(page.performOk());
                f.flush();
                assertEquals(scope.x + 12, f.draw(" // run()").x);
                assertEquals(baseline.x + 12, f.draw(" : Map<K, V>").x);
                assertEquals(47, f.pixel(4, baseline.y / 2).red);
                var reopened = f.open(registered("dev.kigo.eclipse.editor.inlay"));
                assertEquals(10, InlayFixture.find(reopened, Spinner.class).getLast().getSelection());
            } finally {
                defaults.notifyListeners(SWT.Selection, new Event());
                assertTrue(page.performOk());
                f.flush();
            }
            assertEquals(baseline, f.draw(" : Map<K, V>"));
            assertEquals(scope, f.draw(" // run()"));
        }
    }
}
