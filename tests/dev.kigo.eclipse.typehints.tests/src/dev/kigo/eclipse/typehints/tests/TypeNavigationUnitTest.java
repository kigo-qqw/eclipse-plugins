package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.text.Document;
import org.eclipse.swt.SWT;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.domain.TypeName;
import dev.kigo.eclipse.typehints.domain.TypeName.Link;
import dev.kigo.eclipse.typehints.ui.TypeHintProvider;
import dev.kigo.eclipse.typehints.ui.TypeMining;

class TypeNavigationUnitTest {
    private static final TypeHint HINT = new TypeHint(5, new TypeName("W<I, I[]>",
            List.of(new Link(0, 1, "outer"), new Link(2, 3, "left"), new Link(5, 6, "right"))));
    private final List<String> opened = new ArrayList<>();
    private final TypeMining mining = new TypeMining(HINT, new TypeHintProvider(), opened::add);

    @Test
    void controlHoverAndClickShareTheSamePaddedIdentifierBounds() {
        try (var canvas = new TypeInlayCanvas(mining)) {
            int left = canvas.x(mining.getLabel().indexOf('I')) + 1;
            int right = canvas.x(mining.getLabel().lastIndexOf('I')) + 1;
            canvas.hover(left, SWT.CTRL);
            assertEquals(true, canvas.underlined(left));
            assertEquals(false, canvas.underlined(right));
            canvas.hover(right, SWT.CTRL);
            assertEquals(false, canvas.underlined(left));
            assertEquals(true, canvas.underlined(right));
            canvas.hover(right, 0);
            assertEquals(false, canvas.underlined(right));
            canvas.hover(2, SWT.CTRL);
            mining.click(1, SWT.CTRL, 2, 4);
            mining.click(1, SWT.CTRL, right, 4);
            assertEquals(List.of("right"), opened);
        }
    }

    @Test
    void hitsOnlyIdentifiersWithVariableWidthGlyphsAndAfterScrolling() {
        assertNotNull(mining.getAction());
        mining.click(1, SWT.CTRL, 12, 4);
        mining.layout(10, 4, 12, text -> text.chars().map(c -> c == 'W' ? 8 : 2).sum());
        // Prefix is 6 pixels. W occupies [16,24), followed by '<', I, comma, space, and I.
        for (int x = 9; x < 42; x++) {
            mining.click(1, SWT.CTRL | SWT.BUTTON1, x, 4);
        }
        assertEquals(List.of("outer", "outer", "outer", "outer", "outer", "outer", "outer", "outer",
                "left", "left", "right", "right"), opened);
        opened.clear();
        mining.layout(-3, 10, 10, String::length);
        mining.click(1, SWT.CTRL, 5, 19);
        mining.click(1, SWT.CTRL, 5, 20);
        mining.click(1, SWT.CTRL, 5, 9);
        mining.dispose();
        mining.click(1, SWT.CTRL, 5, 15);
        assertEquals(List.of("right"), opened);
    }

    @Test
    void requiresCtrlAndLeftButtonAndIgnoresPunctuation() {
        mining.layout(0, 0, 10, String::length);
        mining.click(1, 0, 3, 2);
        mining.click(1, SWT.SHIFT, 3, 2);
        mining.click(2, SWT.CTRL, 3, 2);
        mining.click(3, SWT.CTRL, 3, 2);
        mining.click(1, SWT.CTRL, 6, 2);
        assertEquals(List.of(), opened);
        assertNull(new TypeMining(new TypeHint(1, "int"), new TypeHintProvider(), opened::add).getAction());
    }

    @Test
    void ignoresOldLinksAfterSwitchingDocuments() throws Exception {
        var editor = new EditorFixture(new Document("var x = a;"));
        var provider = new TypeHintProvider(() -> (source, monitor) -> List.of(HINT), opened::add);
        var result = provider.provideCodeMinings(editor.viewer, new NullProgressMonitor()).get(5, TimeUnit.SECONDS);
        var link = (TypeMining) result.getFirst();
        link.layout(0, 0, 10, String::length);
        link.click(1, SWT.CTRL, 3, 5);
        editor.document = new Document("var x = a;");
        link.click(1, SWT.CTRL, 3, 5);
        assertEquals(List.of("outer"), opened);
    }

    @Test
    void rejectsOutOfBoundsAndOverlappingLinks() {
        assertThrows(IllegalArgumentException.class, () -> new TypeName("T", List.of(new Link(0, 2, "T"))));
        assertThrows(IllegalArgumentException.class, () -> new TypeName("T",
                List.of(new Link(0, 1, "a"), new Link(0, 1, "b"))));
    }
}
