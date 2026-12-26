package dev.kigo.eclipse.typehints.tests;

import static dev.kigo.eclipse.typehints.jdt.JdtTypeNames.format;
import static dev.kigo.eclipse.typehints.tests.TypeBindings.binding;
import static dev.kigo.eclipse.typehints.tests.TypeBindings.named;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.domain.TypeName.Link;

class JdtTypeNamesUnitTest {
    @Test
    void linksOnlyTheBoundIdentifierInsideAWildcardArray() {
        var element = (IJavaElement) Proxy.newProxyInstance(IJavaElement.class.getClassLoader(),
                new Class<?>[] {IJavaElement.class}, (proxy, method, args) -> {
                    if ("getHandleIdentifier".equals(method.getName())) {
                        return "example.Item";
                    }
                    throw new AssertionError(method);
                });
        var item = binding(Map.of("getName", "Item", "getJavaElement", element));
        var array = binding(Map.of("isArray", true, "getElementType", item, "getDimensions", 2));
        var lower = binding(Map.of("isWildcardType", true, "getBound", array));
        var type = format(generic("Map", named("Key"), lower));
        assertEquals("Map<Key, ? super Item[][]>", type.text());
        assertEquals(List.of(new Link(17, 21, "example.Item")), type.links());
    }

    @Test
    void formatsNestedArgumentsAndMultidimensionalArrays() {
        var matrix = binding(Map.of("isArray", true, "getElementType", named("int"), "getDimensions", 2));
        assertEquals("Map<K, List<int[][]>>", format(generic("Map", named("K"), generic("List", matrix))).text());
    }

    @Test
    void restoresTheWildcardOfACaptureAndPreservesBothBoundDirections() {
        assertEquals("?", format(binding(Map.of("isWildcardType", true))).text());
        var upper = binding(Map.of("isWildcardType", true, "getBound", named("Number"), "isUpperbound", true));
        var lower = binding(Map.of("isWildcardType", true, "getBound", named("T")));
        assertEquals("? extends Number", format(binding(Map.of("isCapture", true, "getWildcard", upper))).text());
        assertEquals("List<? super T>", format(generic("List", lower)).text());
    }

    @Test
    void rejectsUnrepresentableTypesAtAnyDepth() {
        assertNull(format(null));
        assertNull(format(named("void")));
        for (String flag : List.of("isRecovered", "isAnonymous", "isNullType")) {
            var invalid = binding(Map.of(flag, true));
            assertNull(format(invalid));
            assertNull(format(generic("List", invalid)));
            assertNull(format(binding(Map.of("isArray", true, "getElementType", invalid))));
            assertNull(format(binding(Map.of("isWildcardType", true, "getBound", invalid))));
        }
    }

    private static ITypeBinding generic(String name, ITypeBinding... arguments) {
        return binding(Map.of("isParameterizedType", true, "getErasure", named(name), "getTypeArguments", arguments));
    }
}
