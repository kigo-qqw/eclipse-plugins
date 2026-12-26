package dev.kigo.eclipse.typehints.ui;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.codemining.AbstractCodeMiningProvider;
import org.eclipse.jface.text.codemining.ICodeMining;
import org.eclipse.ui.texteditor.ITextEditor;

import dev.kigo.eclipse.editor.DocumentRequest;
import dev.kigo.eclipse.typehints.application.HintAnalysis;
import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;

public final class TypeHintProvider extends AbstractCodeMiningProvider {
    private final Supplier<HintAnalysis> analysisForInput;
    private final Consumer<String> open;

    public TypeHintProvider() {
        this.analysisForInput = this::editorAnalysis;
        this.open = TypeHintProvider::openDeclaration;
    }

    public TypeHintProvider(Supplier<HintAnalysis> analysis) {
        this(analysis, TypeHintProvider::openDeclaration);
    }

    public TypeHintProvider(Supplier<HintAnalysis> analysis, Consumer<String> open) {
        this.analysisForInput = analysis;
        this.open = open;
    }

    private HintAnalysis editorAnalysis() {
        var editor = getAdapter(ITextEditor.class);
        if (editor == null
                || !(JavaUI.getEditorInputTypeRoot(editor.getEditorInput()) instanceof ICompilationUnit unit)) {
            return null;
        }
        return JdtAnalysis.forWorkingCopy(unit);
    }

    @Override
    public CompletableFuture<List<? extends ICodeMining>> provideCodeMinings(
            ITextViewer viewer, IProgressMonitor request) {
        var task = DocumentRequest.capture(viewer, request);
        var analysis = analysisForInput.get();
        if (task == null || analysis == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        Consumer<String> navigate = target -> {
            if (task.isCurrent()) {
                open.accept(target);
            }
        };
        // Each inline type hint uses a one-character anchor, including during incomplete edits.
        return task.submit((source, monitor) -> analysis.collect(source, monitor).stream()
                .filter(hint -> hint.offset() < source.length())
                .map(hint -> new TypeMining(hint, this, navigate)).toList())
                .thenApply(minings -> minings);
    }

    private static void openDeclaration(String handle) {
        var element = JavaCore.create(handle);
        if (element != null && element.exists()) {
            try {
                JavaUI.openInEditor(element);
            } catch (CoreException error) {
                ILog.of(TypeHintProvider.class).error("Cannot open " + element.getElementName(), error);
            }
        }
    }
}
