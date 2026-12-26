package dev.kigo.eclipse.editor.inlay;

import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Event;

/** One set of listeners per editor, regardless of the number of providers and hints. */
final class InlayContext {
    private static final String KEY = InlayContext.class.getName();
    private final StyledText widget;
    private InlayStyle style = InlayPreferences.read();
    private Point hover;

    static InlayContext of(StyledText widget) {
        if (widget.getData(KEY) instanceof InlayContext context) {
            return context;
        }
        var context = new InlayContext(widget);
        widget.setData(KEY, context);
        return context;
    }

    private InlayContext(StyledText widget) {
        this.widget = widget;
        var display = widget.getDisplay();
        IPropertyChangeListener changed = event -> display.asyncExec(() -> {
            if (!widget.isDisposed()) {
                style = InlayPreferences.read();
                widget.redraw();
            }
        });
        InlayPreferences.STORE.addPropertyChangeListener(changed);
        widget.addDisposeListener(event -> InlayPreferences.STORE.removePropertyChangeListener(changed));
        for (int type : new int[] { SWT.KeyDown, SWT.KeyUp, SWT.MouseMove, SWT.MouseExit, SWT.FocusOut }) {
            widget.addListener(type, this::track);
        }
    }

    private void track(Event event) {
        Point next = switch (event.type) {
            case SWT.MouseMove -> (event.stateMask & SWT.MODIFIER_MASK) == SWT.CTRL
                    ? new Point(event.x, event.y) : null;
            case SWT.KeyDown, SWT.KeyUp -> {
                int keys = event.stateMask & SWT.MODIFIER_MASK;
                int key = event.keyCode & SWT.MODIFIER_MASK;
                keys = event.type == SWT.KeyDown ? keys | key : keys & ~key;
                yield keys == SWT.CTRL ? widget.toControl(widget.getDisplay().getCursorLocation()) : null;
            }
            default -> null;
        };
        if (hover != null || next != null) {
            redraw(hover);
            hover = next;
            redraw(next);
        }
    }

    private void redraw(Point point) {
        if (point != null) {
            int height = widget.getLineHeight();
            widget.redraw(0, point.y - height, widget.getClientArea().width, 2 * height, false);
        }
    }

    InlayStyle style() {
        return style;
    }

    Point hover() {
        return hover;
    }
}
