package dev.kigo.eclipse.indentguides.application;

import java.util.function.IntFunction;

import dev.kigo.eclipse.indentguides.domain.Indentation;

/** Works in displayed line numbers, so folded lines need no special handling. */
public record GuideLayout(IntFunction<String> lineAt, int lineCount, int tabSize) {
    @FunctionalInterface
    public interface Row {
        void draw(int line, int levels, int activeLevel);
    }

    /** Visits only the viewport and adjacent runs of blank lines. Levels start at one. */
    public void visit(int first, int last, int caret, Row target) {
        int[] depths = new int[last - first + 1];
        int blankStart = first;
        for (int line = first; line <= last; line++) {
            var indent = indentation(line);
            depths[line - first] = indent.levels();
            if (!indent.blank()) {
                bridge(depths, first, blankStart, line);
                blankStart = line + 1;
            }
        }
        bridge(depths, first, blankStart, last + 1);

        int start = caret;
        int end = caret;
        if (caret >= first && caret <= last) {
            int active = depths[caret - first];
            while (start > first && depths[start - first - 1] >= active) start--;
            while (end < last && depths[end - first + 1] >= active) end++;
        }
        for (int line = first; line <= last; line++) {
            int levels = depths[line - first];
            if (levels > 0) {
                target.draw(line, levels, start <= line && line <= end ? depths[caret - first] : 0);
            }
        }
    }

    private void bridge(int[] depths, int first, int from, int to) {
        if (from == to) return;
        int shared = Math.min(neighbor(from - 1, -1), neighbor(to, 1));
        for (int i = from; i < to; i++) {
            depths[i - first] = Math.max(depths[i - first], shared);
        }
    }

    private int neighbor(int line, int step) {
        while (line >= 0 && line < lineCount) {
            var indent = indentation(line);
            if (!indent.blank()) return indent.levels();
            line += step;
        }
        return 0;
    }

    private Indentation indentation(int line) {
        return Indentation.of(lineAt.apply(line), tabSize);
    }
}
