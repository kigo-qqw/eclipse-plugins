package dev.kigo.eclipse.escapes.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.eclipse.swt.SWT;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.escapes.ui.EscapeStartup;

class EscapePresentationUnitTest {
    @Test
    void togglesOnlyTheClickedRangeAndIgnoresModifiedClicks() throws Exception {
        String source = "\"\\u0416\\u0416\"";
        try (var editor = new EscapeViewer(source, new EscapeStartup())) {
            int original = editor.width(1, 7);
            editor.refresh();
            editor.paint();
            int compact = editor.width(1, 7);
            assertTrue(compact < original && compact > 0);
            assertEquals(compact, editor.width(7, 13));
            editor.click(1, 3, 0);
            editor.click(1, 1, SWT.CTRL);
            editor.click(0, 1, 0);
            editor.click(13, 1, 0);
            editor.click(7, 1, 0);
            editor.refresh();
            assertEquals(compact, editor.width(1, 7));
            assertEquals(original, editor.width(7, 13));
            assertNotNull(editor.text.getStyleRangeAtOffset(9).background);
            editor.click(11, 1, 0);
            editor.refresh();
            assertEquals(compact, editor.width(7, 13));
            assertEquals(13, editor.text.getCaretOffset());
            assertEquals(source, editor.document.get());
            editor.document.set("\"plain\"");
            editor.refresh();
            assertEquals("\"plain\"", editor.text.getText());
        }
    }
}
