package dev.kigo.eclipse.typehints.tests;

import java.lang.reflect.Proxy;
import java.util.Map;

import org.eclipse.jdt.core.dom.ITypeBinding;

/** Minimal binding fixtures, independent of the Java compiler and the project classpath. */
final class TypeBindings {
    private TypeBindings() {}

    static ITypeBinding named(String name) {
        return binding(Map.of("getName", name));
    }

    static ITypeBinding binding(Map<String, Object> properties) {
        return (ITypeBinding) Proxy.newProxyInstance(ITypeBinding.class.getClassLoader(),
                new Class<?>[] {ITypeBinding.class}, (proxy, method, args) -> {
                    String name = method.getName();
                    if (properties.containsKey(name)) {
                        return properties.get(name);
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (name.equals("getName")) {
                        return "";
                    }
                    if (name.equals("getJavaElement") || name.equals("getBound")) {
                        return null;
                    }
                    throw new AssertionError(method);
                });
    }
}
