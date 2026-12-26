package dev.kigo.eclipse.typehints.domain;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Supplier;

/** Collects hints for one source revision, resolving types only at visible positions. */
public final class TypeHints {
    private final String source;
    private final SortedMap<Integer, TypeHint> hints = new TreeMap<>();

    public TypeHints(String source) {
        this.source = source;
    }

    public void inferredVariable(int nameEnd, Supplier<TypeName> type) {
        add(nameEnd, type);
    }

    public void intermediateCall(int callEnd, Supplier<TypeName> type) {
        if (callEnd < 0 || callEnd > source.length()) {
            return;
        }
        int lineEnd = callEnd;
        while (lineEnd < source.length()) {
            char ch = source.charAt(lineEnd);
            if (ch == '\r' || ch == '\n') {
                break;
            }
            if (!Character.isWhitespace(ch)) {
                return;
            }
            lineEnd++;
        }
        add(lineEnd, type);
    }

    private void add(int offset, Supplier<TypeName> resolve) {
        if (offset < 0 || offset > source.length() || hints.containsKey(offset)) {
            return;
        }
        TypeName type = resolve.get();
        if (type != null && type.text() != null && !type.text().isBlank() && !"void".equals(type.text())) {
            hints.put(offset, new TypeHint(offset, type));
        }
    }

    public List<TypeHint> snapshot() {
        return List.copyOf(hints.values());
    }
}
