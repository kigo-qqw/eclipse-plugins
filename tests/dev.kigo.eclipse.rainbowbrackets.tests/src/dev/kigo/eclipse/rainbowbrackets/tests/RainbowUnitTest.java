package dev.kigo.eclipse.rainbowbrackets.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension2;
import org.eclipse.jface.text.ITextViewerExtension4;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Color;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.rainbowbrackets.domain.Brackets;
import dev.kigo.eclipse.rainbowbrackets.domain.Brackets.Mark;
import dev.kigo.eclipse.rainbowbrackets.ui.BracketPresentation;
import dev.kigo.eclipse.rainbowbrackets.ui.RainbowStartup;

class RainbowUnitTest {
    private static Brackets parse(String tokens) {
        var builder = new Brackets.Builder();
        for (int i = 0; i < tokens.length(); i++) {
            builder.accept(tokens.charAt(i), i);
        }
        return builder.build();
    }

    @Test
    void matchesKindsNestingSiblingsAndPartialCode() {
        var brackets = parse("]a{()[]}<>()(");
        assertEquals(List.of(new Mark(2, 0), new Mark(3, 1), new Mark(4, 1), new Mark(5, 1), new Mark(6, 1),
                new Mark(7, 0), new Mark(10, 0), new Mark(11, 0)), brackets.between(0, 13));
        assertEquals(List.of(new Mark(6, 1), new Mark(7, 0)), brackets.between(6, 10));
        assertEquals(List.of(new Mark(0, 0), new Mark(2, 0)), parse("(])").between(0, 3));
        assertTrue(parse("(]").between(0, 2).isEmpty());
    }

    @Test
    void usesAnIterativeStackEvenForDeeplyNestedCode() {
        int depth = 20_001;
        var index = parse("(".repeat(depth) + ")".repeat(depth));
        assertEquals(List.of(new Mark(depth - 1, depth - 1), new Mark(depth, depth - 1)),
                index.between(depth - 1, depth + 1));
    }

    @Test
    void detectsChangesBeyondEditIncludingPairsThatAppearOrDisappear() {
        assertTrue(parse("{word}").unchangedOutside(parse("{x}"), 1, 5, 3));
        assertFalse(parse("()").unchangedOutside(parse(" )"), 0, 1, 0));
        assertFalse(parse("()").unchangedOutside(parse("( "), 1, 2, 0));
        assertFalse(parse(" )").unchangedOutside(parse("()"), 0, 1, 0));
        assertFalse(parse("{[]").unchangedOutside(parse(" []"), 0, 1, 0));
    }

    @Test
    void colorsWrapWithDepthAndPreserveBackgroundAndDiagnostics() {
        var bg = new Color(252, 252, 252);
        var colors = new BracketPresentation(() -> bg);
        var nested = parse("((((((()))))))");
        assertEquals(new Region(0, 14), colors.publish(nested, 14));
        var text = new TextPresentation();
        text.addStyleRange(new StyleRange(0, 14, null, bg));
        text.getFirstStyleRange().underline = true;
        colors.applyTextPresentation(text);
        var styles = new ArrayList<StyleRange>();
        text.getAllStyleRangeIterator().forEachRemaining(styles::add);
        assertEquals(14, styles.size());
        for (int i = 0; i < 7; i++) {
            assertEquals(styles.get(i).foreground, styles.get(13 - i).foreground);
            assertEquals(bg, styles.get(i).background);
            assertTrue(styles.get(i).underline);
        }
        assertEquals(6, styles.stream().map(s -> s.foreground).distinct().count());
        assertEquals(styles.get(0).foreground, styles.get(6).foreground);
        var dark = new BracketPresentation(() -> new Color(10, 10, 10));
        dark.publish(nested, 14);
        var small = new TextPresentation(new Region(6, 1), 1);
        dark.applyTextPresentation(small);
        assertNotEquals(styles.get(6).foreground, small.getFirstStyleRange().foreground);
        assertEquals(6, small.getFirstStyleRange().start);
        assertEquals(1, small.getFirstStyleRange().length);
        dark.applyTextPresentation(new TextPresentation());
    }

    @Test
    void accumulatesDamageAcrossUnsavedEditsAndSkipsObsoleteStyles() throws Exception {
        var document = new Document("{answer()}");
        var colors = new BracketPresentation(() -> fail("Must not use stale colors"));
        document.addDocumentListener(colors);
        colors.publish(parse(document.get()), document.getLength());
        document.replace(1, 2, "ab");
        assertNull(colors.publish(null, document.getLength()));
        colors.applyTextPresentation(new TextPresentation(new Region(1, 8), 1));
        document.replace(3, 1, "");
        assertEquals(new Region(1, 7), colors.publish(parse(document.get()), document.getLength()));
        document.replace(0, 1, "");
        assertEquals(new Region(0, 8), colors.publish(parse(document.get()), document.getLength()));
    }

    @Test
    void subscribesInvalidatesAndDisconnectsWithOneViewer() {
        var document = new Document("[]");
        var calls = new ArrayList<String>();
        var viewer = (ITextViewer) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { ITextViewer.class, ITextViewerExtension2.class, ITextViewerExtension4.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getDocument")) {
                        return document;
                    }
                    calls.add(method.getName());
                    return null;
                });
        var plugin = new RainbowStartup((v, publish) -> {
            assertSame(viewer, v);
            publish.accept(parse(document.get()));
            publish.accept(null);
            return () -> calls.add("stop");
        });
        plugin.attach(viewer).run();
        assertEquals(List.of("addTextPresentationListener", "invalidateTextPresentation",
                "stop", "removeTextPresentationListener"), calls);
    }
}
