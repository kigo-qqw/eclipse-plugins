package dev.kigo.eclipse.scopehints.ui;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.codemining.AbstractCodeMiningProvider;
import org.eclipse.jface.text.codemining.ICodeMining;

import dev.kigo.eclipse.editor.DocumentRequest;
import dev.kigo.eclipse.editor.inlay.InlayMining;
import dev.kigo.eclipse.scopehints.jdt.JdtScopes;

public final class ScopeHintProvider extends AbstractCodeMiningProvider {
    @Override
    public CompletableFuture<List<? extends ICodeMining>> provideCodeMinings(
            ITextViewer viewer, IProgressMonitor monitor) {
        var task = DocumentRequest.capture(viewer, monitor);
        if (task == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return task.submit((source, progress) -> JdtScopes.collect(source, progress).stream()
                // Only the last line may have no delimiter to anchor to.
                .map(hint -> new InlayMining(new Position(hint.offset(), hint.offset() == source.length() ? 0 : 1),
                        this, hint.label())).toList())
                .thenApply(minings -> minings);
    }
}
