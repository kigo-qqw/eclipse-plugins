package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dev.kigo.eclipse.typehints.domain.TypeHint;
import dev.kigo.eclipse.typehints.domain.TypeHints;
import dev.kigo.eclipse.typehints.domain.TypeName;

class TypeHintsStressUnitTest {
    @Test
    @Timeout(30)
    void sortsAndDeduplicatesFiftyThousandHintsWithoutResolvingHiddenCalls() {
        int chains = 25_000;
        String line = "var x = list.stream().distinct() \t\r\n";
        String block = line + "    .toList();\r\n";
        var hints = new TypeHints(block.repeat(chains));
        for (int i = chains - 1; i >= 0; i--) {
            int start = i * block.length();
            hints.intermediateCall(start + line.indexOf(".distinct"), () -> fail("Inline call"));
            hints.intermediateCall(start + line.indexOf(" \t"), () -> new TypeName("Stream<T>"));
            hints.inferredVariable(start + 5, () -> new TypeName("List<T>"));
            hints.inferredVariable(start + 5, () -> fail("Duplicate offset"));
        }
        var result = hints.snapshot();
        assertEquals(2 * chains, result.size());
        for (int i = 0; i < chains; i++) {
            int start = i * block.length();
            assertEquals(new TypeHint(start + 5, "List<T>"), result.get(2 * i));
            assertEquals(new TypeHint(start + line.length() - 2, "Stream<T>"), result.get(2 * i + 1));
        }
    }
}
