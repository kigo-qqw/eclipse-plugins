package dev.kigo.eclipse.typehints.tests;

import static dev.kigo.eclipse.typehints.tests.TypeBindings.named;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import java.util.function.Function;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jdt.core.dom.AST;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.Expression;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.domain.TypeHints;
import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;
import dev.kigo.eclipse.typehints.jdt.JdtHintVisitor;

class JdtVisitorUnitTest {
    private final AST ast = AST.newAST(AST.getJLSLatest(), false);

    @Test
    void usesTheDeclaredTypeAfterCheckingTheInitializer() {
        var variable = fragment();
        var statement = ast.newVariableDeclarationStatement(variable);
        statement.setType(ast.newSimpleType(ast.newSimpleName("var")));
        var hints = visit(statement, "var x = a;", expr -> expr == variable.getName() ? named("T") : named("U"));
        assertEquals(List.of(new TypeHint(5, "T")), hints);
        assertEquals(List.of(), visit(statement, "var x = a;", expr -> null));
    }

    @Test
    void skipsFieldsExplicitDeclarationsAndIncompleteInitializers() {
        var field = ast.newFieldDeclaration(fragment());
        var local = ast.newVariableDeclarationStatement(fragment());
        var incomplete = fragment();
        incomplete.setInitializer(null);
        var declaration = ast.newVariableDeclarationExpression(incomplete);
        declaration.setType(ast.newSimpleType(ast.newSimpleName("var")));
        for (ASTNode node : List.of(field, local, declaration)) {
            assertEquals(List.of(), visit(node, "int x = a;", expr -> fail("Unexpected resolution")));
        }
    }

    @Test
    void acceptsLoopVariablesAndResourceDeclarations() {
        var loop = ast.newSingleVariableDeclaration();
        loop.setName(ast.newSimpleName("x"));
        loop.getName().setSourceRange(4, 1);
        loop.setType(ast.newSimpleType(ast.newSimpleName("var")));
        var resource = ast.newVariableDeclarationExpression(fragment());
        resource.setType(ast.newSimpleType(ast.newSimpleName("var")));
        for (ASTNode node : List.of(loop, resource)) {
            assertEquals(List.of(new TypeHint(5, "T")), visit(node, "var x", expr -> named("T")));
        }
    }

    @Test
    void resolvesTheCallButAnchorsAfterTheParentheses() {
        var call = ast.newSuperMethodInvocation();
        var parens = ast.newParenthesizedExpression();
        parens.setExpression(call);
        parens.setSourceRange(0, 11);
        var next = ast.newMethodInvocation();
        next.setExpression(parens);
        var hints = visit(next, "(super.f()) \n.g()", expr -> expr == call ? named("T") : fail("Wrong receiver"));
        assertEquals(List.of(new TypeHint(12, "T")), hints);
    }

    @Test
    void ignoresMissingAndStaleTreesAndChecksCancellationAfterLoading() {
        var monitor = new NullProgressMonitor();
        var tree = ast.newCompilationUnit();
        tree.setSourceRange(0, 3);
        assertEquals(List.of(), new JdtAnalysis(progress -> null).collect("abc", monitor));
        var analysis = new JdtAnalysis(progress -> tree);
        assertEquals(List.of(), analysis.collect("abcd", monitor));
        assertEquals(List.of(), analysis.collect("abc", monitor));
        monitor.setCanceled(true);
        assertEquals(List.of(), analysis.collect("abc", monitor));
    }

    @Test
    void stopsBeforeVisitingACancelledRoot() {
        var monitor = new NullProgressMonitor();
        monitor.setCanceled(true);
        var visitor = new JdtHintVisitor(new TypeHints(""), monitor, expr -> fail("Cancelled"));
        assertThrows(OperationCanceledException.class, () -> ast.newCompilationUnit().accept(visitor));
    }

    private VariableDeclarationFragment fragment() {
        var variable = ast.newVariableDeclarationFragment();
        variable.setName(ast.newSimpleName("x"));
        variable.getName().setSourceRange(4, 1);
        variable.setInitializer(ast.newSimpleName("a"));
        return variable;
    }

    private List<TypeHint> visit(ASTNode root, String source, Function<Expression, ITypeBinding> resolve) {
        var hints = new TypeHints(source);
        root.accept(new JdtHintVisitor(hints, new NullProgressMonitor(), resolve));
        return hints.snapshot();
    }
}
