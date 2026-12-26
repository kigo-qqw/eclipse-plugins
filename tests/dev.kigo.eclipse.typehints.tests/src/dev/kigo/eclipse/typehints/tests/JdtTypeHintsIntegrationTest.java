package dev.kigo.eclipse.typehints.tests;

import static dev.kigo.eclipse.typehints.tests.JavaSource.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;

class JdtTypeHintsIntegrationTest {
    @Test
    void showsTheVariableAndIntermediateStreamOnly() {
        check("""
                var a« : List<T>» = list.stream()« : Stream<T>»
                        .toList();
                """);
    }

    @Test
    void showsOnlyTheLastReceiverOnEachLine() {
        check("""
                var words« : List<String>» = List.of("Eclipse", "Java", "JDT");
                var lengths« : List<Integer>» = words.stream().map(String::length)« : Stream<Integer>»
                        .toList();
                var sizes« : List<Integer>» = list.stream().map(Object::hashCode).toList();
                var grouped« : Map<String, List<T>>» = Map.of("items", list);
                var array« : int[]» = new int[] {1, 2};
                """);
    }

    @Test
    void placesHintsAfterTrailingWhitespaceBeforeTheLineDelimiter() {
        for (String newline : new String[] {"\n", "\r\n", "\r"}) {
            check("var sizes« : List<Integer>» = list.stream() \t « : Stream<T>»" + newline
                    + "    .map(Object::hashCode)  « : Stream<Integer>»" + newline
                    + "    .toList();");
        }
    }

    @Test
    void suppressesHintsBeforeCommentsAndTrailingDots() {
        check("""
                var a« : List<T>» = list.stream() // comment
                        .toList();
                var b« : List<T>» = list.stream() /* comment */
                        .toList();
                var c« : List<T>» = list.stream().
                        toList();
                """);
    }

    @Test
    void handlesEnhancedForAndParenthesizedReceivers() {
        check("""
                for (var item« : T» : list) {
                    int size = (item.toString())« : String»
                            .length();
                }
                """);
    }

    @Test
    void ignoresExplicitDeclarationsArgumentsCommentsAndUnresolvedCalls() {
        check("""
                List<T> copy = List.copyOf(list.stream().toList());
                String text = "var x = foo().bar()";
                // var y = list.stream().toList();
                var broken = missing();
                """);
    }

    @Test
    void distinguishesInvalidInitializersFromObjectAndHandlesWildcards() {
        check("""
                var bad = null;
                var ok« : Object» = new Object();
                List<? extends Number> numbers = List.of(1);
                var copy« : List<? extends Number>» = numbers;
                """);
    }

    @Test
    void handlesResourcesLoopsAndCallsOnSuper() {
        check("""
                for (var i« : int» = 0; i < 1; i++) {}
                try (var stream« : Stream<T>» = list.stream()) {}
                var n« : int» = super.toString()« : String»
                        .length();
                """);
    }

    @Test
    void handlesLowerBoundsArraysAndAnonymousInitializers() {
        check("""
                List<? super Integer> sink = new ArrayList<Number>();
                var copy« : List<? super Integer>» = sink;
                var matrix« : int[][]» = new int[2][3];
                var anonymous = new Object() {};
                """);
    }

    @Test
    void dropsAnAnalysisCancelledWhileLoadingTheTree() {
        var monitor = new NullProgressMonitor();
        String source = PREFIX + "var n = 1;}}";
        var analysis = new JdtAnalysis(progress -> {
            var tree = parse(source);
            progress.setCanceled(true);
            return tree;
        });
        assertTrue(analysis.collect(source, monitor).isEmpty());
    }

    private static void check(String annotated) {
        String example = PREFIX + annotated + "}}";
        String source = example.replaceAll("«[^»]+»", "");
        String expected = example.replace("«", "").replace("»", "");
        var hints = new JdtAnalysis(progress -> parse(source)).collect(source, new NullProgressMonitor());
        var rendered = new StringBuilder(source);
        for (TypeHint hint : hints.reversed()) {
            rendered.insert(hint.offset(), hint.label());
        }
        assertEquals(expected, rendered.toString());
    }

    private static final String PREFIX = "import java.util.*; class Example<T> { void run(List<T> list) {\n";
}
