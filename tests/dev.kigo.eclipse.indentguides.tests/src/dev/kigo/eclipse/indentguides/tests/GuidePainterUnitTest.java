package dev.kigo.eclipse.indentguides.tests;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
            text.setText("    outer\n\t\tinner\n\n        other\nend");
            text.setCaretOffset(text.getOffsetAtLine(1));
            var plain = new GuideCanvas(text);
            var painter = new GuidePainter(text);
            var canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(0, 1) > 0);
            assertArrayEquals(plain.column(0, 2), canvas.column(0, 2));
            assertTrue(canvas.darkness(1, 2) > canvas.darkness(1, 1));
            assertEquals(canvas.darkness(1, 2), canvas.darkness(2, 2));
            assertArrayEquals(plain.column(4, 1), canvas.column(4, 1));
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

    @Test
    void leavesTheTextColumnIntactOnANonWhiteLine() {
        var shell = new Shell(Display.getDefault());
        try {
            var text = new StyledText(shell, SWT.NONE);
            text.setSize(300, 100);
            text.setTabs(4);
            text.setText(" \tb");
            text.setLineBackground(0, 1, text.getDisplay().getSystemColor(SWT.COLOR_GRAY));
            var plain = new GuideCanvas(text);
            assertTrue(plain.darkness(0, 2) > 0);

            var painter = new GuidePainter(text);
            var canvas = new GuideCanvas(text);
            assertTrue(canvas.darkness(0, 1) > plain.darkness(0, 1));
            assertArrayEquals(plain.column(0, 2), canvas.column(0, 2));
            painter.detach();
        } finally {
            shell.dispose();
        }
    }
}
