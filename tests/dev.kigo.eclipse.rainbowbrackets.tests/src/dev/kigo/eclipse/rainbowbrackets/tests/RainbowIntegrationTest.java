package dev.kigo.eclipse.rainbowbrackets.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.rainbowbrackets.application.JavaBrackets;
import dev.kigo.eclipse.rainbowbrackets.domain.Brackets.Mark;
import dev.kigo.eclipse.rainbowbrackets.ui.BracketPresentation;
import dev.kigo.eclipse.rainbowbrackets.ui.RainbowStartup;

class RainbowIntegrationTest {
    @Test
    void skipsCommentsLiteralsTextBlocksAndTypeArguments() {
        String source = "List<T> xs; // ([])\n/* {} */ String s = \"()[]\"; char c = '{';\n"
                + "String text = \"\"\"\n{[(\n\"\"\";\ncall(array[index + (1)])";
        int start = source.indexOf("(array");
        var index = JavaBrackets.scan(source);
        assertEquals(List.of(new Mark(start, 0), new Mark(start + 6, 1), new Mark(start + 15, 2),
                new Mark(start + 17, 2), new Mark(start + 18, 1), new Mark(start + 19, 0)),
                index.between(0, source.length()));
        assertTrue(JavaBrackets.scan("call(array[").between(0, 11).isEmpty());
    }

    @Test
    void reusesColorsOutsideADamagedLineInALargeFile() throws Exception {
        String line = "f(a[0]);\n";
        var document = new Document(line.repeat(20_001));
        var colors = new BracketPresentation(() -> fail("No painting requested"));
        document.addDocumentListener(colors);
        var brackets = JavaBrackets.scan(document.get());
        assertEquals(80_004, brackets.between(0, document.getLength()).size());
        colors.publish(brackets, document.getLength());
        int offset = 10_000 * line.length();
        document.replace(offset + 4, 1, "123");
        colors.applyTextPresentation(new TextPresentation(new Region(offset, line.length() + 2), 1));
        assertEquals(new Region(offset, line.length() + 2),
                colors.publish(JavaBrackets.scan(document.get()), document.getLength()));
        document.replace(offset + 1, 1, " ");
        assertEquals(new Region(0, document.getLength()),
                colors.publish(JavaBrackets.scan(document.get()), document.getLength()));
    }

    @Test
    void registeredStartupRecolorsAnUnsavedEditorAndDetachesCleanly() throws Exception {
        var extension = Arrays.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.startup"))
                .filter(e -> RainbowStartup.class.getName().equals(e.getAttribute("class"))).findFirst().orElseThrow();
        var plugin = assertInstanceOf(RainbowStartup.class, extension.createExecutableExtension("class"));
        Display display = Display.getDefault();
        var shell = new Shell(display);
        try {
            var viewer = new TextViewer(shell, SWT.MULTI);
            var document = new Document("f(a[0])");
            viewer.setDocument(document);
            var invalidations = new ArrayList<Region>();
            viewer.addTextListener(e -> {
                if (e.getDocumentEvent() == null) {
                    invalidations.add(new Region(e.getOffset(), e.getLength()));
                }
            });
            var stop = plugin.attach(viewer);
            awaitRefresh(display, invalidations);
            var painted = paint(viewer);
            assertEquals(4, painted.size());
            var outer = painted.get(0).foreground;
            assertNotNull(outer);
            assertEquals(outer, painted.get(3).foreground);
            assertNotEquals(outer, painted.get(1).foreground);
            assertEquals("f(a[0])", document.get());
            document.replace(0, 0, "{");
            document.replace(document.getLength(), 0, "}");
            assertTrue(paint(viewer).isEmpty());
            awaitRefresh(display, invalidations);
            var updated = paint(viewer);
            assertEquals(6, updated.size());
            assertEquals(outer, updated.get(0).foreground);
            assertEquals(painted.get(1).foreground, updated.get(1).foreground);
            stop.run();
            assertTrue(paint(viewer).isEmpty());
            Runnable detach = plugin.attach(viewer);
            awaitRefresh(display, invalidations);
            assertEquals(6, paint(viewer).size());
            detach.run();
        } finally {
            shell.dispose();
        }
    }

    private static void awaitRefresh(Display display, List<Region> invalidations) throws InterruptedException {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (invalidations.isEmpty() && System.nanoTime() < deadline) {
            if (!display.readAndDispatch()) {
                Thread.sleep(5);
            }
        }
        assertFalse(invalidations.isEmpty(), "Timed out waiting for the background scanner");
        invalidations.clear();
    }

    private static List<StyleRange> paint(TextViewer viewer) {
        var presentation = new TextPresentation(new Region(0, viewer.getDocument().getLength()), 1);
        viewer.changeTextPresentation(presentation, false);
        var styles = new ArrayList<StyleRange>();
        presentation.getAllStyleRangeIterator().forEachRemaining(styles::add);
        return styles;
    }
}
