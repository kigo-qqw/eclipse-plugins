package dev.kigo.eclipse.editor.inlay;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.PreferenceConverter;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

final class InlayPreferences {
    static final ScopedPreferenceStore STORE = new ScopedPreferenceStore(InstanceScope.INSTANCE, "dev.kigo.eclipse.editor");
    private static final String AUTO = "inlay.automatic";
    private static final String FOREGROUND = "inlay.foreground";
    private static final String BACKGROUND = "inlay.background";
    private static final String OPACITY = "inlay.opacity";
    private static final String RADIUS = "inlay.radius";
    private static final String PADDING = "inlay.padding";

    static {
        var defaults = InlayStyle.DEFAULT;
        STORE.setDefault(AUTO, defaults.automatic());
        PreferenceConverter.setDefault(STORE, FOREGROUND, defaults.foreground());
        PreferenceConverter.setDefault(STORE, BACKGROUND, defaults.background());
        STORE.setDefault(OPACITY, defaults.opacity());
        STORE.setDefault(RADIUS, defaults.radius());
        STORE.setDefault(PADDING, defaults.padding());
    }

    private InlayPreferences() {}

    static InlayStyle read() {
        return new InlayStyle(STORE.getBoolean(AUTO), PreferenceConverter.getColor(STORE, FOREGROUND),
                PreferenceConverter.getColor(STORE, BACKGROUND), STORE.getInt(OPACITY),
                STORE.getInt(RADIUS), STORE.getInt(PADDING));
    }

    static void write(InlayStyle style) {
        STORE.setValue(AUTO, style.automatic());
        PreferenceConverter.setValue(STORE, FOREGROUND, style.foreground());
        PreferenceConverter.setValue(STORE, BACKGROUND, style.background());
        STORE.setValue(OPACITY, style.opacity());
        STORE.setValue(RADIUS, style.radius());
        STORE.setValue(PADDING, style.padding());
    }
}
