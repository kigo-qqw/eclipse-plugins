package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.ITypeParameter;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jface.text.Document;
import org.eclipse.swt.SWT;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.jdt.JdtAnalysis;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;
import dev.kigo.eclipse.typehints.ui.TypeMining;

class TypeNavigationIntegrationTest {
    @Test
    void navigatesByDeclarationEvenWhenTwoNamesAreIdentical() throws Exception {
        try (var project = new TestJavaProject()) {
            project.create("Left.java", "package example; class Left { static class Item {} }");
            project.create("Right.java", "package example; class Right { static class Item {} }");
            String source = """
                    package example;
                    import java.util.*;
                    class Demo<T> {
                        void run(Map<Left.Item, List<Right.Item[]>> data, List<T> values, List<? extends Number> nums) {
                            var index = data;
                            var result = values.stream()
                                    .toList();
                            var numbers = nums;
                            var n = 1;
                        }
                    }
                    """;
            var file = project.create("Demo.java", source);
            project.build();
            var copy = file.getWorkingCopy(null);
            var editor = new EditorFixture(new Document(source));
            var selected = new ArrayList<IJavaElement>();
            var provider = new TypeHintProvider(() -> JdtAnalysis.forWorkingCopy(copy),
                    handle -> selected.add(JavaCore.create(handle)));
            try {
                var minings = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor())
                        .get(20, TimeUnit.SECONDS);
                assertEquals(5, minings.size());
                var index = assertInstanceOf(TypeMining.class, minings.get(0));
                assertEquals(" : Map<Item, List<Item[]>>", index.getLabel());
                click(index, "Map", 0);
                click(index, "Item", 0);
                click(index, "List", 0);
                try (var canvas = new TypeInlayCanvas(index)) {
                    int second = canvas.x(index.getLabel().lastIndexOf("Item")) + 2;
                    canvas.hover(second, SWT.CTRL);
                    assertTrue(canvas.underlined(second));
                    index.click(1, SWT.CTRL, second, 5);
                }
                var stream = assertInstanceOf(TypeMining.class, minings.get(2));
                assertEquals(" : Stream<T>", stream.getLabel());
                click(stream, "Stream", 0);
                click(stream, "T", 0);
                var numbers = assertInstanceOf(TypeMining.class, minings.get(3));
                assertEquals(" : List<? extends Number>", numbers.getLabel());
                click(numbers, "Number", 0);
                assertNull(minings.get(4).getAction());
                assertEquals(7, selected.size());
                assertTrue(selected.stream().allMatch(IJavaElement::exists));
                assertEquals(List.of("java.util.Map", "example.Left.Item", "java.util.List", "example.Right.Item",
                        "java.util.stream.Stream", "T", "java.lang.Number"),
                        selected.stream().map(element -> element instanceof IType type
                                ? type.getFullyQualifiedName('.') : element.getElementName()).toList());
                var parameter = assertInstanceOf(ITypeParameter.class, selected.get(5));
                assertEquals("Demo", parameter.getParent().getElementName());
                index.click(1, 0, 30 + 4 * 8, 25);
                index.click(1, SWT.CTRL, 30 + index.getLabel().indexOf(',') * 8, 25);
                index.dispose();
                index.click(1, SWT.CTRL, 30 + 4 * 8, 25);
                assertEquals(7, selected.size());
                editor.document.set(source.replace("index", "other"));
                click(stream, "Stream", 0);
                assertEquals(7, selected.size());
            } finally {
                provider.dispose();
                copy.discardWorkingCopy();
            }
        }
    }

    private static void click(TypeMining mining, String token, int occurrence) {
        String label = mining.getLabel();
        int offset = occurrence == 0 ? label.indexOf(token) : label.lastIndexOf(token);
        mining.layout(30, 20, 15, text -> text.length() * 8);
        mining.click(1, SWT.CTRL | SWT.BUTTON1, 30 + offset * 8 + 4, 25);
    }
}
