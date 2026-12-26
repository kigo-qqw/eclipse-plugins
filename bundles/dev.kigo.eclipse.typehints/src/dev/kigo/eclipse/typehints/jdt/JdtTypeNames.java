package dev.kigo.eclipse.typehints.jdt;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.dom.ITypeBinding;

import dev.kigo.eclipse.typehints.domain.TypeName;

/** Formats names and records declaration handles without retaining the AST in the editor. */
public final class JdtTypeNames {
    private final StringBuilder text = new StringBuilder();
    private final List<TypeName.Link> links = new ArrayList<>();

    private JdtTypeNames() {}

    static boolean isUsable(ITypeBinding type) {
        return type != null && !type.isRecovered() && !type.isNullType() && !type.isAnonymous()
                && !"void".equals(type.getName());
    }

    public static TypeName format(ITypeBinding type) {
        var formatter = new JdtTypeNames();
        return formatter.append(type) ? new TypeName(formatter.text.toString(), formatter.links) : null;
    }

    private boolean append(ITypeBinding type) {
        if (!isUsable(type)) {
            return false;
        }
        if (type.isCapture()) {
            return append(type.getWildcard());
        }
        if (type.isArray()) {
            if (!append(type.getElementType())) {
                return false;
            }
            text.append("[]".repeat(type.getDimensions()));
            return true;
        }
        if (type.isWildcardType()) {
            text.append('?');
            var bound = type.getBound();
            if (bound == null) {
                return true;
            }
            text.append(type.isUpperbound() ? " extends " : " super ");
            return append(bound);
        }
        if (!type.isParameterizedType()) {
            identifier(type);
            return true;
        }
        identifier(type.getErasure());
        text.append('<');
        var arguments = type.getTypeArguments();
        for (int i = 0; i < arguments.length; i++) {
            if (i > 0) {
                text.append(", ");
            }
            if (!append(arguments[i])) {
                return false;
            }
        }
        text.append('>');
        return true;
    }

    private void identifier(ITypeBinding type) {
        int start = text.length();
        text.append(type.getName());
        var element = type.isPrimitive() ? null : type.getJavaElement();
        if (element != null && start < text.length()) {
            links.add(new TypeName.Link(start, text.length(), element.getHandleIdentifier()));
        }
    }
}
