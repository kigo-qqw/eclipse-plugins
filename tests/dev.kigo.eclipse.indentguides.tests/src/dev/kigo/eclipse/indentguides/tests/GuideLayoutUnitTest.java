package dev.kigo.eclipse.indentguides.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.indentguides.application.GuideLayout;
import dev.kigo.eclipse.indentguides.domain.Indentation;

class GuideLayoutUnitTest {
    private record Row(int line, int levels, int active) {}

    @Test
    void tabsAdvanceToTheNextStopAndPartialIndentIsIgnored() {
        assertEquals(new Indentation(1, false), Indentation.of("\tcode", 4));
        assertEquals(new Indentation(1, false), Indentation.of("    code", 4));
        assertEquals(new Indentation(2, false), Indentation.of("        code", 4));
        assertEquals(new Indentation(1, false), Indentation.of("   \t   code", 4));
        assertEquals(new Indentation(3, false), Indentation.of("  \t\tcode", 2));
        assertEquals(new Indentation(0, false), Indentation.of("  code\t", 4));
        assertEquals(new Indentation(1, true), Indentation.of("  \t", 8));
        assertEquals(new Indentation(0, true), Indentation.of("", 4));
    }

    @Test
    void accentSpansOnlyTheEnclosingBlock() {
        var lines = List.of("    first", "        a", "            nested", "        b", "    end", "        other");
        assertEquals(List.of(new Row(0, 1, 0), new Row(1, 2, 2), new Row(2, 3, 2), new Row(3, 2, 2),
                new Row(4, 1, 0), new Row(5, 2, 0)), rows(lines, 0, 5, 3));
        assertEquals(List.of(new Row(0, 1, 1), new Row(1, 2, 1), new Row(2, 3, 1)), rows(lines, 0, 2, 0));
        assertEquals(List.of(new Row(5, 2, 0)), rows(lines, 5, 5, 0));
    }

    @Test
    void bridgesOnlySharedLevelsIncludingWhenViewportStartsOrEndsInABlankRun() {
        var lines = List.of("", "\t\ta", "", "", " ", "\tb", "", "");
        assertEquals(List.of(new Row(1, 2, 1), new Row(2, 1, 1), new Row(3, 1, 1),
                new Row(4, 1, 1), new Row(5, 1, 1)), rows(lines, 0, 7, 3));
        assertEquals(List.of(new Row(3, 1, 1)), rows(lines, 3, 3, 3));
        assertEquals(List.of(new Row(1, 2, 0)), rows(List.of("", "\t\t", ""), 0, 2, 0));
    }

    @Test
    void viewportInALargeFileOnlyReadsDisplayedCode() {
        var calls = new AtomicInteger();
        var layout = new GuideLayout(line -> {
            calls.incrementAndGet();
            return "    code";
        }, 25_000, 4);
        var visible = new ArrayList<Integer>();
        layout.visit(20_000, 20_049, 2, (line, levels, active) -> visible.add(line));
        assertEquals(50, visible.size());
        assertEquals(50, calls.get());
    }

    private List<Row> rows(List<String> lines, int first, int last, int caret) {
        var rows = new ArrayList<Row>();
        new GuideLayout(lines::get, lines.size(), 4).visit(first, last, caret,
                (line, levels, active) -> rows.add(new Row(line, levels, active)));
        return rows;
    }
}
