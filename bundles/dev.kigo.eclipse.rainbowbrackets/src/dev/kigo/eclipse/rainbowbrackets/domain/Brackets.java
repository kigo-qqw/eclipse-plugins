package dev.kigo.eclipse.rainbowbrackets.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Matched brackets, sorted by source offset. Depth is zero-based. */
public final class Brackets {
    public record Mark(int offset, int depth) {}

    private final List<Mark> marks;

    private Brackets(List<Mark> marks) {
        this.marks = marks;
    }

    /** Consume tokens in source order. Reserve each opener's place until we see its mate. */
    public static final class Builder {
        private record Opening(char close, int index, int offset) {}

        private final ArrayDeque<Opening> stack = new ArrayDeque<>();
        private final List<Mark> marks = new ArrayList<>();

        public void accept(char token, int offset) {
            char close = switch (token) {
                case '(' -> ')';
                case '[' -> ']';
                case '{' -> '}';
                default -> 0;
            };
            if (close != 0) {
                stack.push(new Opening(close, marks.size(), offset));
                marks.add(null);
            } else if (!stack.isEmpty() && token == stack.peek().close()) {
                var open = stack.pop();
                marks.set(open.index(), new Mark(open.offset(), stack.size()));
                marks.add(new Mark(offset, stack.size()));
            }
        }

        public Brackets build() {
            return new Brackets(marks.stream().filter(Objects::nonNull).toList());
        }
    }

    public List<Mark> between(int start, int end) {
        return marks.subList(index(start), index(end));
    }

    private int index(int offset) {
        int i = Collections.binarySearch(marks, new Mark(offset, 0), Comparator.comparingInt(Mark::offset));
        return i < 0 ? -i - 1 : i;
    }

    /** Can we reuse the styles JFace retained before and after the edited region? */
    public boolean unchangedOutside(Brackets old, int start, int end, int delta) {
        if (!between(0, start).equals(old.between(0, start))) {
            return false;
        }
        int j = old.index(end - delta);
        for (int i = index(end); i < marks.size(); i++) {
            if (j == old.marks.size()) {
                return false;
            }
            Mark before = old.marks.get(j++);
            Mark after = marks.get(i);
            if (before.offset + delta != after.offset || before.depth != after.depth) {
                return false;
            }
        }
        return j == old.marks.size();
    }
}
