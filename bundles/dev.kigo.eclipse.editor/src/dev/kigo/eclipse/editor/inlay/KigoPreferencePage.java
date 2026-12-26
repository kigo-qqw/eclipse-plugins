package dev.kigo.eclipse.editor.inlay;

import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Link;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.preferences.IWorkbenchPreferenceContainer;

public final class KigoPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {
    @Override
    public void init(IWorkbench workbench) {
        noDefaultAndApplyButton();
    }

    @Override
    protected Control createContents(Composite parent) {
        var link = new Link(parent, SWT.NONE);
        link.setText("Customize <a>Inlay Hints</a> for Kigo editor plug-ins.");
        link.addListener(SWT.Selection, e ->
                ((IWorkbenchPreferenceContainer) getContainer()).openPage("dev.kigo.eclipse.editor.inlay", null));
        return link;
    }
}
