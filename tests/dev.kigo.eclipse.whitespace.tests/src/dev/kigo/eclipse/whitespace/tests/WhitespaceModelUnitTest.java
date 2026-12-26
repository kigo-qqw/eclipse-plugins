package dev.kigo.eclipse.whitespace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.Position;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.whitespace.ui.WhitespaceModel;

class WhitespaceModelUnitTest {
    @Test
    void whitespaceBecomesInternalAndTrailingAgain() throws Exception {
        var model = new WhitespaceModel();
        var text = new Document("x\t \ny");
        model.connect(text);
        try {
            assertOnlyRange(model, 1, 2);
            text.replace(3, 0, "a");
            assertFalse(model.getAnnotationIterator().hasNext());
            text.replace(3, 1, "");
            assertOnlyRange(model, 1, 2);
            text.replace(3, 1, "");
            assertFalse(model.getAnnotationIterator().hasNext());
            text.replace(1, 3, " \t");
            assertOnlyRange(model, 1, 2);
        } finally {
            model.disconnect(text);
        }
        text.set(" ");
        assertFalse(model.getAnnotationIterator().hasNext());
    }

    @Test
    void rebuildsAfterAnInvalidatedChangeRange() {
        var model = new WhitespaceModel();
        var text = new Document("z ");
        model.connect(text);
        try {
            var valid = new DocumentEvent(text, 0, 0, "");
            var stale = new DocumentEvent(text, 20, 0, "");
            model.documentAboutToBeChanged(stale);
            model.documentChanged(valid);
            assertOnlyRange(model, 1, 1);
            model.documentAboutToBeChanged(valid);
            model.documentChanged(stale);
            assertOnlyRange(model, 1, 1);
        } finally {
            model.disconnect(text);
        }
    }

    private static void assertOnlyRange(WhitespaceModel model, int offset, int length) {
        var items = model.getAnnotationIterator();
        assertEquals(new Position(offset, length), model.getPosition(items.next()));
        assertFalse(items.hasNext());
    }
}
