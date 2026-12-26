package dev.kigo.eclipse.rainbowbrackets.ui;

import java.util.function.Consumer;

import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension2;
import org.eclipse.jface.text.ITextViewerExtension4;

import dev.kigo.eclipse.editor.EditorStartup;
import dev.kigo.eclipse.editor.LiveAnalysis;
import dev.kigo.eclipse.rainbowbrackets.application.JavaBrackets;
import dev.kigo.eclipse.rainbowbrackets.domain.Brackets;

public final class RainbowStartup extends EditorStartup {
    @FunctionalInterface
    public interface Analysis {
        Runnable watch(ITextViewer viewer, Consumer<Brackets> publish);
    }

    private final Analysis analysis;

    public RainbowStartup() {
        this((viewer, publish) -> LiveAnalysis.watch(viewer, JavaBrackets::scan, publish));
    }

    public RainbowStartup(Analysis analysis) {
        this.analysis = analysis;
    }

    @Override
    public Runnable attach(ITextViewer viewer) {
        if (!(viewer instanceof ITextViewerExtension4 presentation && viewer instanceof ITextViewerExtension2 refresh)) {
            return () -> {};
        }
        var document = viewer.getDocument();
        var colors = new BracketPresentation(() -> viewer.getTextWidget().getBackground());
        presentation.addTextPresentationListener(colors);
        document.addDocumentListener(colors);
        Runnable stop = analysis.watch(viewer, result -> {
            var damage = colors.publish(result, document.getLength());
            if (damage != null && damage.getLength() > 0) {
                refresh.invalidateTextPresentation(damage.getOffset(), damage.getLength());
            }
        });
        return () -> {
            stop.run();
            document.removeDocumentListener(colors);
            presentation.removeTextPresentationListener(colors);
        };
    }
}
