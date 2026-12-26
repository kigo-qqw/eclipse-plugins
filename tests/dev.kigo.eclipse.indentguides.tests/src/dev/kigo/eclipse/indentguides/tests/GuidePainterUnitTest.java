package dev.kigo.eclipse.indentguides.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.indentguides.ui.GuidePainter;

class GuidePainterUnitTest {
    @Test
    void detachDoesNotRequestPaintDuringDisposal() {
        var shell = new Shell(Display.getDefault());
        try {
            var text = new StyledText(shell, SWT.NONE) {
                int redraws;

                @Override
                public void redraw() {
                    redraws++;
                    super.redraw();
                }
            };
            var painter = new GuidePainter(text);
            int before = text.redraws;
            painter.detach();
            assertEquals(before, text.redraws);
        } finally {
            shell.dispose();
        }
    }

    @Test
    void drawsOnlyInIndentationAndReleasesListenersOnDetach() {
        var shell = new Shell(Display.getDefault());
        try {
            var text = new StyledText(shell, SWT.NONE);
            text.setSize(500, 300);
            text.setLeftMargin(7);
            text.setTabs(4);
            var painter = new GuidePainter(text);
            text.setText("    outer\n\t\tinner\n\n        other\nend");
            text.setCaretOffset(text.getOffsetAtLine(1));
            var canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(0, 1) > 0);
            assertEquals(0, canvas.darkness(0, 2));
            assertTrue(canvas.darkness(1, 2) > canvas.darkness(1, 1));
            assertEquals(canvas.darkness(1, 2), canvas.darkness(2, 2));
            assertEquals(0, canvas.darkness(4, 1));
            text.setCaretOffset(0);
            canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(1, 2) < canvas.darkness(1, 1));
            painter.detach();
            assertEquals(0, new GuideCanvas(text).darkness(1, 1));
            text.dispose();
            painter.detach();
        } finally {
            shell.dispose();
        }
    }
}
