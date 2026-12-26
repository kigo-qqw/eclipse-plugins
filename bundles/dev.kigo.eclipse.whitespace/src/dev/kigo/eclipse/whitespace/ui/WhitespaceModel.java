package dev.kigo.eclipse.whitespace.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;

import dev.kigo.eclipse.whitespace.application.WhitespaceScanner;

/** A transient child model with the same connection lifetime as its editor document. */
public final class WhitespaceModel extends AnnotationModel implements IDocumentListener {
    public static final String TYPE = "dev.kigo.eclipse.whitespace.trailing";
    private Annotation[] obsolete;

    public static void attach(IAnnotationModel parent) {
        if (parent instanceof IAnnotationModelExtension models && models.getAnnotationModel(TYPE) == null) {
            models.addAnnotationModel(TYPE, new WhitespaceModel());
        }
    }

    @Override
    protected void connected() {
        update(fDocument.get(), 0);
        fDocument.addDocumentListener(this);
    }

    @Override
    protected void disconnected() {
        fDocument.removeDocumentListener(this);
        removeAllAnnotations();
        obsolete = null;
    }

    @Override
    public void documentAboutToBeChanged(DocumentEvent event) {
        try {
            var region = affected(event.getOffset(), event.getLength());
            var old = new ArrayList<Annotation>();
            getAnnotationIterator(region.getOffset(), region.getLength(), true, true).forEachRemaining(old::add);
            obsolete = old.toArray(Annotation[]::new);
        } catch (BadLocationException stale) {
            obsolete = null;
        }
    }

    @Override
    public void documentChanged(DocumentEvent event) {
        if (obsolete != null) {
            try {
                int inserted = event.getText() == null ? 0 : event.getText().length();
                var region = affected(event.getOffset(), inserted);
                update(fDocument.get(region.getOffset(), region.getLength()), region.getOffset());
                return;
            } catch (BadLocationException stale) {
                // A rewrite session can invalidate the saved range. Rebuild only our model.
            }
        }
        removeAllAnnotations();
        update(fDocument.get(), 0);
    }

    private Region affected(int offset, int length) throws BadLocationException {
        // Find boundaries in the unchanged prefix and suffix. This also handles a split CRLF.
        int start = offset;
        int end = offset + length;
        while (start > 0 && !delimiter(fDocument.getChar(start - 1))) {
            start--;
        }
        while (end < fDocument.getLength() && !delimiter(fDocument.getChar(end))) {
            end++;
        }
        return new Region(start, end - start);
    }

    private static boolean delimiter(char ch) {
        return ch == '\n' || ch == '\r';
    }

    private void update(String text, int base) {
        var additions = new LinkedHashMap<Annotation, Position>();
        for (var range : WhitespaceScanner.scan(text, base)) {
            additions.put(new Annotation(TYPE, false, "Trailing whitespace"),
                    new Position(range.offset(), range.length()));
        }
        if (!additions.isEmpty() || (obsolete != null && obsolete.length > 0)) {
            replaceAnnotations(obsolete, additions);
        }
        obsolete = null;
    }
}
