package dev.kigo.eclipse.editor.inlay;

import java.io.IOException;

import org.eclipse.jface.preference.ColorSelector;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

public final class InlayPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {
    private Button automatic;
    private ColorSelector foreground;
    private ColorSelector background;
    private Spinner opacity;
    private Spinner radius;
    private Spinner padding;
    private Canvas preview;

    @Override
    public void init(IWorkbench workbench) {
        setDescription("Shared appearance for Java Type Hints and Scope End Hints.");
    }

    @Override
    protected Control createContents(Composite parent) {
        var panel = new Composite(parent, SWT.NONE);
        panel.setLayout(new GridLayout(2, false));
        automatic = new Button(panel, SWT.CHECK);
        automatic.setText("Use editor colors");
        automatic.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
        automatic.addListener(SWT.Selection, event -> update());
        foreground = color(panel, "Text color");
        background = color(panel, "Background color");
        opacity = spinner(panel, "Background opacity (%)", 100);
        radius = spinner(panel, "Corner radius (px)", InlayStyle.MAX_RADIUS);
        padding = spinner(panel, "Horizontal padding (px)", InlayStyle.MAX_PADDING);

        new Label(panel, SWT.NONE).setText("Preview");
        preview = new Canvas(panel, SWT.BORDER | SWT.DOUBLE_BUFFERED);
        var data = new GridData(SWT.FILL, SWT.TOP, true, false, 2, 1);
        data.heightHint = convertHeightInCharsToPixels(4);
        preview.setLayoutData(data);
        preview.addPaintListener(event -> {
            var gc = event.gc;
            var style = selection();
            int h = preview.getClientArea().height;
            int line = gc.getFontMetrics().getHeight();
            int y = (h / 2 - line) / 2;
            gc.drawString("var items", 10, y, true);
            int x = 10 + gc.stringExtent("var items").x;
            style.draw(gc, ": List<String>", x, y, preview.getBackground(), preview.getForeground());
            gc.drawString("}", 10, y + h / 2, true);
            style.draw(gc, "// process()", 10 + gc.stringExtent("}").x, y + h / 2,
                    preview.getBackground(), preview.getForeground());
        });
        load(InlayPreferences.read());
        return panel;
    }

    private ColorSelector color(Composite parent, String title) {
        new Label(parent, SWT.NONE).setText(title);
        var selector = new ColorSelector(parent);
        selector.addListener(event -> update());
        return selector;
    }

    private Spinner spinner(Composite parent, String title, int max) {
        new Label(parent, SWT.NONE).setText(title);
        var spinner = new Spinner(parent, SWT.BORDER);
        spinner.setMaximum(max);
        spinner.addListener(SWT.Modify, event -> update());
        return spinner;
    }

    private void update() {
        foreground.setEnabled(!automatic.getSelection());
        background.setEnabled(!automatic.getSelection());
        preview.redraw();
    }

    private InlayStyle selection() {
        return new InlayStyle(automatic.getSelection(), foreground.getColorValue(), background.getColorValue(),
                opacity.getSelection(), radius.getSelection(), padding.getSelection());
    }

    private void load(InlayStyle style) {
        automatic.setSelection(style.automatic());
        foreground.setColorValue(style.foreground());
        background.setColorValue(style.background());
        opacity.setSelection(style.opacity());
        radius.setSelection(style.radius());
        padding.setSelection(style.padding());
        update();
    }

    @Override
    protected void performDefaults() {
        load(InlayStyle.DEFAULT);
    }

    @Override
    public boolean performOk() {
        InlayPreferences.write(selection());
        try {
            InlayPreferences.STORE.save();
            return true;
        } catch (IOException error) {
            setErrorMessage(error.getMessage());
            return false;
        }
    }
}
