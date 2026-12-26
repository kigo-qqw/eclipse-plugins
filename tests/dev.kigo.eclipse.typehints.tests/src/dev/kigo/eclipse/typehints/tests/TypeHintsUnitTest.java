package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.domain.TypeHints;
import dev.kigo.eclipse.typehints.domain.TypeName;

class TypeHintsUnitTest {
    @Test
    void validatesPositionsAndLabels() {
        assertEquals(" : List<T>", new TypeHint(0, "List<T>").label());
        assertThrows(IllegalArgumentException.class, () -> new TypeHint(-1, "T"));
        assertThrows(IllegalArgumentException.class, () -> new TypeHint(1, (TypeName) null));
        assertThrows(IllegalArgumentException.class, () -> new TypeHint(1, "  "));
    }

    @Test
    void suppressesInvalidTypesWithoutReservingTheOffset() {
        var hints = new TypeHints("var a = b;");
        for (String type : new String[] {null, "", " ", "void"}) {
            hints.inferredVariable(5, () -> type == null ? null : new TypeName(type));
        }
        assertEquals(List.of(), hints.snapshot());
        hints.inferredVariable(5, () -> new TypeName("String"));
        assertEquals(List.of(new TypeHint(5, "String")), hints.snapshot());
    }

    @Test
    void skipsResolutionOutsideTheSourceAndInsideChains() {
        var hints = new TypeHints("f()  .g()");
        hints.intermediateCall(3, () -> fail("Inline receiver"));
        for (int offset : new int[] {-1, 10}) {
            hints.intermediateCall(offset, () -> fail("Invalid call"));
            hints.inferredVariable(offset, () -> fail("Invalid name"));
        }
        assertEquals(List.of(), hints.snapshot());
    }

    @Test
    void anchorsAfterTrailingWhitespaceAndBeforeTheLineBreak() {
        for (String newline : List.of("\n", "\r", "\r\n")) {
            var hints = new TypeHints("f() \t " + newline + "   .g()");
            hints.intermediateCall(3, () -> new TypeName("T"));
            assertEquals(List.of(new TypeHint(6, "T")), hints.snapshot());
        }
    }

    @Test
    void keepsIndependentOrderedSnapshotsAndSkipsDuplicateResolution() {
        var hints = new TypeHints("var a = list.stream()\n    .toList();");
        hints.intermediateCall(21, () -> new TypeName("Stream<T>"));
        var first = hints.snapshot();
        hints.inferredVariable(5, () -> new TypeName("List<T>"));
        hints.inferredVariable(5, () -> fail("Duplicate offset"));
        assertEquals(List.of(new TypeHint(21, "Stream<T>")), first);
        assertThrows(UnsupportedOperationException.class, first::clear);
        assertEquals(List.of(new TypeHint(5, "List<T>"), new TypeHint(21, "Stream<T>")), hints.snapshot());
    }
}
