package dev.kigo.eclipse.typehints.jdt;

import java.util.function.Function;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.Expression;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.MethodInvocation;
import org.eclipse.jdt.core.dom.ParenthesizedExpression;
import org.eclipse.jdt.core.dom.SingleVariableDeclaration;
import org.eclipse.jdt.core.dom.SuperMethodInvocation;
import org.eclipse.jdt.core.dom.VariableDeclaration;
import org.eclipse.jdt.core.dom.VariableDeclarationExpression;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;
import org.eclipse.jdt.core.dom.VariableDeclarationStatement;

import dev.kigo.eclipse.typehints.domain.TypeHints;

/** Translates Java syntax into candidate sites. Each traversal owns its collector. */
public final class JdtHintVisitor extends ASTVisitor {
    private final IProgressMonitor monitor;
    private final TypeHints hints;
    private final Function<Expression, ITypeBinding> resolve;

    public JdtHintVisitor(TypeHints hints, IProgressMonitor monitor, Function<Expression, ITypeBinding> resolve) {
        this.hints = hints;
        this.monitor = monitor;
        this.resolve = resolve;
    }

    @Override
    public boolean preVisit2(ASTNode node) {
        if (monitor.isCanceled()) {
            throw new OperationCanceledException();
        }
        return true;
    }

    @Override
    public boolean visit(VariableDeclarationFragment node) {
        boolean inferred = switch (node.getParent()) {
            case VariableDeclarationStatement statement -> statement.getType().isVar();
            case VariableDeclarationExpression expression -> expression.getType().isVar();
            default -> false;
        };
        if (inferred && node.getInitializer() != null) {
            variable(node);
        }
        return true;
    }

    @Override
    public boolean visit(SingleVariableDeclaration node) {
        if (node.getType().isVar()) {
            variable(node);
        }
        return true;
    }

    private void variable(VariableDeclaration node) {
        var name = node.getName();
        hints.inferredVariable(end(name), () -> {
            // JDT may recover an invalid initializer as a declaration of Object.
            var initializer = node.getInitializer();
            if (initializer != null && !JdtTypeNames.isUsable(resolve.apply(initializer))) {
                return null;
            }
            return JdtTypeNames.format(resolve.apply(name));
        });
    }

    @Override
    public boolean visit(MethodInvocation node) {
        methodResult(node);
        return true;
    }

    @Override
    public boolean visit(SuperMethodInvocation node) {
        methodResult(node);
        return true;
    }

    private void methodResult(Expression call) {
        Expression receiver = call;
        while (receiver.getParent() instanceof ParenthesizedExpression parentheses) {
            receiver = parentheses;
        }
        if (receiver.getParent() instanceof MethodInvocation next && next.getExpression() == receiver) {
            hints.intermediateCall(end(receiver), () -> JdtTypeNames.format(resolve.apply(call)));
        }
    }

    private static int end(ASTNode node) {
        return node.getStartPosition() + node.getLength();
    }
}
