package dev.kigo.eclipse.typehints.domain;

import java.util.List;

/** Short display name and its navigable identifiers, in UTF-16 offsets within the name. */
public record TypeName(String text, List<Link> links) {
    public record Link(int start, int end, String target) {}

    public TypeName {
        links = List.copyOf(links);
        int previousEnd = 0;
        for (Link link : links) {
            if (link.start < previousEnd || link.end <= link.start || link.end > text.length()
                    || link.target == null || link.target.isBlank()) {
                throw new IllegalArgumentException("Invalid type link");
            }
            previousEnd = link.end;
        }
    }

    public TypeName(String text) {
        this(text, List.of());
    }
}
