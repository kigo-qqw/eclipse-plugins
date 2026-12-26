package dev.kigo.eclipse.typehints.ui;

import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.codemining.ICodeMiningProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;

import dev.kigo.eclipse.editor.inlay.InlayMining;
import dev.kigo.eclipse.typehints.domain.TypeHint;

/** Maps a click in widget coordinates to the declaration under that part of the rendered label. */
public final class TypeMining extends InlayMining {
    private final TypeHint hint;
    private final Consumer<String> open;
    private int[] edges;
    private int top;
    private int bottom;

    public TypeMining(TypeHint hint, ICodeMiningProvider provider, Consumer<String> open) {
        // JFace treats zero-length positions inside a document as deleted.
        super(new Position(hint.offset(), 1), provider, hint.label());
        this.hint = hint;
        this.open = open;
    }

    @Override
    protected void decorate(GC gc, int textX, int y, int height, Point ctrlPointer) {
        if (hint.type().links().isEmpty()) {
            return;
        }
        layout(textX, y, height, prefix -> gc.stringExtent(prefix.stripLeading()).x);
        if (ctrlPointer != null) {
            int index = linkAt(ctrlPointer.x, ctrlPointer.y);
            if (index >= 0) {
                gc.drawLine(edges[index * 2], bottom - 1, edges[index * 2 + 1] - 1, bottom - 1);
            }
        }
    }

    /** Measure with the current annotation font, including the prefix and all separators. */
    public void layout(int x, int y, int height, ToIntFunction<String> width) {
        top = y;
        bottom = y + height;
        var links = hint.type().links();
        if (edges == null) {
            edges = new int[2 * links.size()];
        }
        int i = 0;
        for (var link : links) {
            edges[i++] = x + width.applyAsInt(getLabel().substring(0, TypeHint.PREFIX.length() + link.start()));
            edges[i++] = x + width.applyAsInt(getLabel().substring(0, TypeHint.PREFIX.length() + link.end()));
        }
    }

    @Override
    public Consumer<MouseEvent> getAction() {
        return hint.type().links().isEmpty() ? null : event -> click(event.button, event.stateMask, event.x, event.y);
    }

    public void click(int button, int stateMask, int x, int y) {
        if (button == 1 && (stateMask & SWT.MODIFIER_MASK) == SWT.CTRL) {
            int index = linkAt(x, y);
            if (index >= 0) {
                open.accept(hint.type().links().get(index).target());
            }
        }
    }

    private int linkAt(int x, int y) {
        if (edges != null && y >= top && y < bottom) {
            for (int i = 0; i < edges.length; i += 2) {
                if (edges[i] <= x && x < edges[i + 1]) {
                    return i / 2;
                }
            }
        }
        return -1;
    }

    @Override
    public void dispose() {
        edges = null;
        super.dispose();
    }
}
