package dev.kigo.eclipse.typehints.domain;

/** A type displayed at a UTF-16 insertion point, without changing the source. */
public record TypeHint(int offset, TypeName type) {
    public static final String PREFIX = " : ";

    public TypeHint {
        if (offset < 0 || type == null || type.text() == null || type.text().isBlank()) {
            throw new IllegalArgumentException("Expected an insertion point and a type");
        }
    }

    public TypeHint(int offset, String text) {
        this(offset, new TypeName(text));
    }

    public String label() {
        return PREFIX + type.text();
    }
}
