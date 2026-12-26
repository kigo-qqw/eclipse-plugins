package dev.kigo.eclipse.whitespace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.whitespace.application.WhitespaceScanner;
import dev.kigo.eclipse.whitespace.application.WhitespaceScanner.Range;

class WhitespaceScannerUnitTest {
    @Test
    void ignoresIndentationInternalSpacesEmptyLinesAndDelimiters() {
        for (String text : List.of("", "\n\r\n\r", "    a b", "\tx\t y\r\n\tlong name;")) {
            assertEquals(List.of(), WhitespaceScanner.scan(text, 0));
        }
    }

    @Test
    void keepsOneRangePerLineWithUtf16OffsetsInTheOriginalDocument() {
        String text = "😀 \t\r\n\t \rword  \nend\t";
        assertEquals(List.of(new Range(102, 2), new Range(106, 2), new Range(113, 2), new Range(119, 1)),
                WhitespaceScanner.scan(text, 100));
    }

    @Test
    void includesNonBreakingAndUnicodeSpacesButStopsAtNonWhitespace() {
        String run = " \t\f\u000B\u0085\u00A0\u2002\u2007\u202F\u3000";
        assertEquals(List.of(new Range(2, run.length())), WhitespaceScanner.scan("a\u200B" + run, 0));
        assertEquals(List.of(new Range(0, run.length())), WhitespaceScanner.scan(run, 0));
    }

    @Test
    void scansLargeFilesWithoutLosingTheFirstOrLastCharacter() {
        String line = "\tvalue \t\r\n";
        var ranges = WhitespaceScanner.scan(line.repeat(25_000), 0);
        assertEquals(25_000, ranges.size());
        for (int i = 0; i < ranges.size(); i++) {
            assertEquals(new Range(i * line.length() + 6, 2), ranges.get(i));
        }
    }
}
