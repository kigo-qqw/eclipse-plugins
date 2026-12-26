package dev.kigo.eclipse.typehints.jdt;

import java.util.List;
import java.util.function.Function;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.Expression;
import org.eclipse.jdt.core.manipulation.SharedASTProviderCore;

import dev.kigo.eclipse.typehints.application.HintAnalysis;
import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.domain.TypeHints;

/** Acquires a Java syntax tree and validates it before resolving bindings. */
public final class JdtAnalysis implements HintAnalysis {
    private final Function<IProgressMonitor, CompilationUnit> load;

    public JdtAnalysis(Function<IProgressMonitor, CompilationUnit> load) {
        this.load = load;
    }

    public static JdtAnalysis forWorkingCopy(ICompilationUnit unit) {
        return new JdtAnalysis(monitor -> SharedASTProviderCore.getAST(unit, SharedASTProviderCore.WAIT_YES, monitor));
    }

    @Override
    public List<TypeHint> collect(String source, IProgressMonitor monitor) {
        var ast = load.apply(monitor);
        if (ast == null || ast.getLength() != source.length() || monitor.isCanceled()) {
            return List.of();
        }
        var hints = new TypeHints(source);
        ast.accept(new JdtHintVisitor(hints, monitor, Expression::resolveTypeBinding));
        return hints.snapshot();
    }
}
