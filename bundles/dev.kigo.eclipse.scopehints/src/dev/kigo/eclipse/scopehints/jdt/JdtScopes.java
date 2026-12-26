package dev.kigo.eclipse.scopehints.jdt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.compiler.ITerminalSymbols;
import org.eclipse.jdt.core.dom.AST;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.ASTParser;
import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.Block;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.IfStatement;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jdt.core.dom.SwitchExpression;
import org.eclipse.jdt.core.dom.SwitchStatement;
import org.eclipse.jdt.core.dom.TryStatement;

import dev.kigo.eclipse.editor.JavaTokens;
import dev.kigo.eclipse.scopehints.domain.ScopeHint;

/** Syntax only: the source snapshot need not be saved or have a resolved build path. */
public final class JdtScopes extends ASTVisitor {
    private final String source;
    private final IProgressMonitor monitor;
    private final Map<Integer, Integer> openings = new HashMap<>();
    private final List<ScopeHint> hints = new ArrayList<>();

    private JdtScopes(String source, IProgressMonitor monitor) {
        this.source = source;
        this.monitor = monitor;
    }

    public static List<ScopeHint> collect(String source, IProgressMonitor monitor) {
        var parser = ASTParser.newParser(AST.getJLSLatest());
        var options = new HashMap<String, String>();
        JavaCore.setComplianceOptions(JavaCore.latestSupportedJavaVersion(), options);
        parser.setCompilerOptions(options);
        parser.setSource(source.toCharArray());
        var tree = (CompilationUnit) parser.createAST(monitor);
        var visitor = new JdtScopes(source, monitor);
        visitor.indexBraces();
        tree.accept(visitor);
        return visitor.hints;
    }

    // Types and switch statements include the header in their AST range. Its annotations,
    // comments or literals may themselves contain braces, so searching for '{' is unsound.
    private void indexBraces() {
        var stack = new ArrayDeque<Integer>();
        JavaTokens.scan(source, (kind, start, end) -> {
            if (kind == ITerminalSymbols.TokenNameLBRACE) {
                stack.push(start);
            } else if (kind == ITerminalSymbols.TokenNameRBRACE && !stack.isEmpty()) {
                openings.put(end - 1, stack.pop());
            }
        });
    }

    @Override
    public void postVisit(ASTNode node) {
        if (!(node instanceof AbstractTypeDeclaration || node instanceof Block
                || node instanceof SwitchStatement || node instanceof SwitchExpression)) {
            return;
        }
        if (monitor.isCanceled()) {
            throw new OperationCanceledException();
        }
        int close = node.getStartPosition() + node.getLength() - 1;
        Integer open = openings.get(close);
        if (open == null || open < node.getStartPosition() || (node.getFlags() & ASTNode.RECOVERED) != 0) {
            return;
        }
        var tree = (CompilationUnit) node.getRoot();
        int lines = tree.getLineNumber(close) - tree.getLineNumber(open) + 1;
        ScopeHint.at(source, close, lines, title(node, open)).ifPresent(hints::add);
    }

    private String title(ASTNode node, int open) {
        if (node instanceof AbstractTypeDeclaration type) {
            return type.getName().getIdentifier();
        }
        ASTNode owner = node instanceof Block ? node.getParent() : node;
        if (owner instanceof MethodDeclaration method) {
            return method.getName().getIdentifier() + "()";
        }
        if (owner instanceof IfStatement branch && node == branch.getElseStatement()) {
            return "else";
        }
        if (owner instanceof TryStatement attempt && node == attempt.getFinally()) {
            return "finally";
        }
        return switch (owner.getNodeType()) {
            case ASTNode.IF_STATEMENT, ASTNode.WHILE_STATEMENT, ASTNode.DO_STATEMENT, ASTNode.FOR_STATEMENT,
                    ASTNode.ENHANCED_FOR_STATEMENT, ASTNode.SWITCH_STATEMENT, ASTNode.SWITCH_EXPRESSION,
                    ASTNode.TRY_STATEMENT, ASTNode.CATCH_CLAUSE, ASTNode.SYNCHRONIZED_STATEMENT ->
                source.substring(owner.getStartPosition(), open);
            default -> null;
        };
    }
}
