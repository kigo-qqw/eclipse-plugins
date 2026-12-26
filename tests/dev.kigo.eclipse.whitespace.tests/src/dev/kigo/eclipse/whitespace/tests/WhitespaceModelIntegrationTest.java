package dev.kigo.eclipse.whitespace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationModel;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.whitespace.application.WhitespaceScanner;
import dev.kigo.eclipse.whitespace.application.WhitespaceScanner.Range;
import dev.kigo.eclipse.whitespace.ui.WhitespaceModel;
import dev.kigo.eclipse.whitespace.ui.WhitespaceStartup;

class WhitespaceModelIntegrationTest {
    @Test
    void eclipseRegistersTheStartupAndConfigurableHighlight() throws Exception {
        var registry = Platform.getExtensionRegistry();
        var startup = Arrays.stream(registry.getConfigurationElementsFor("org.eclipse.ui.startup"))
                .filter(e -> WhitespaceStartup.class.getName().equals(e.getAttribute("class")))
                .findFirst().orElseThrow();
        var plugin = assertInstanceOf(WhitespaceStartup.class, startup.createExecutableExtension("class"));
        var style = Arrays.stream(registry.getConfigurationElementsFor("org.eclipse.ui.editors.markerAnnotationSpecification"))
                .filter(e -> WhitespaceModel.TYPE.equals(e.getAttribute("annotationType")))
                .findFirst().orElseThrow();
        assertEquals("true", style.getAttribute("highlightPreferenceValue"));

        var restored = new AnnotationModel();
        var opened = new AnnotationModel();
        var first = new Document("first  ");
        var second = new Document("second\t");
        restored.connect(first);
        opened.connect(second);
        try {
            var window = new EditorWindow(restored);
            plugin.install(window.workbench);
            assertEquals(List.of(new Range(5, 2)), positions(restored));
            window.switchInput(opened);
            assertEquals(List.of(new Range(6, 1)), positions(opened));
            second.replace(7, 0, "x");
            assertTrue(positions(opened).isEmpty());
            assertEquals(List.of(new Range(5, 2)), positions(restored));
            window.windows.windowClosed(window.window);
        } finally {
            opened.disconnect(second);
            restored.disconnect(first);
        }
    }

    @Test
    void attachesOnceAndPreservesOtherAnnotationsAndDocumentContent() throws Exception {
        var document = new Document("a  \r\n\tb\tc\t\n \t");
        var parent = new AnnotationModel();
        parent.connect(document);
        try {
            var foreign = new Annotation("other", false, "diagnostic");
            parent.addAnnotation(foreign, new Position(0, 1));
            String original = document.get();
            WhitespaceModel.attach(parent);
            var child = parent.getAnnotationModel(WhitespaceModel.TYPE);
            WhitespaceModel.attach(parent);
            assertSame(child, parent.getAnnotationModel(WhitespaceModel.TYPE));
            assertEquals(original, document.get());
            assertEquals(List.of(new Range(1, 2), new Range(9, 1), new Range(11, 2)), positions(parent));
            document.replace(3, 0, "X");
            assertEquals(List.of(new Range(10, 1), new Range(12, 2)), positions(parent));
            assertEquals(new Position(0, 1), parent.getPosition(foreign));
            parent.removeAnnotationModel(WhitespaceModel.TYPE);
            document.set("removed  ");
            assertTrue(positions(parent).isEmpty());
            assertFalse(child.getAnnotationIterator().hasNext());
        } finally {
            parent.disconnect(document);
        }
    }

    @Test
    void incrementalEditsMatchAFullScanIncludingSplitAndJoinedLineDelimiters() throws Exception {
        var document = new Document("a  \r\nb\t\r \n \t");
        var model = new WhitespaceModel();
        model.connect(document);
        try {
            var random = new Random(421);
            var inserts = List.of("", "\n", "\r", "\t", " ", "word", " x \r\ny\t", "\u00a0", "\r\n");
            for (int i = 0; i < 1_000; i++) {
                int offset = random.nextInt(document.getLength() + 1);
                int length = random.nextInt(Math.min(5, document.getLength() - offset) + 1);
                document.replace(offset, length, inserts.get(random.nextInt(inserts.size())));
                assertEquals(WhitespaceScanner.scan(document.get(), 0), positions(model), "Edit " + i);
            }
        } finally {
            model.disconnect(document);
        }
    }

    @Test
    void smallEditInALargeDocumentKeepsDistantAnnotations() throws Exception {
        String line = "text\t \n";
        var document = new Document(line.repeat(20_001));
        var model = new WhitespaceModel();
        model.connect(document);
        try {
            var first = model.getAnnotationIterator(0, line.length(), true, true).next();
            document.replace(10_000 * line.length() + 6, 0, "x");
            assertSame(first, model.getAnnotationIterator(0, line.length(), true, true).next());
            assertEquals(20_000, positions(model).size());
        } finally {
            model.disconnect(document);
        }
    }

    private static List<Range> positions(AnnotationModel model) {
        var ranges = new ArrayList<Range>();
        model.getAnnotationIterator().forEachRemaining(annotation -> {
            if (WhitespaceModel.TYPE.equals(annotation.getType())) {
                assertFalse(annotation.isPersistent());
                var pos = model.getPosition(annotation);
                ranges.add(new Range(pos.offset, pos.length));
            }
        });
        ranges.sort(Comparator.comparingInt(Range::offset));
        return ranges;
    }
}
