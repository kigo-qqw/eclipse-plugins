package dev.kigo.eclipse.escapes.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.escapes.application.LiteralEscapes;
import dev.kigo.eclipse.escapes.domain.UnicodeEscape;
import dev.kigo.eclipse.escapes.ui.EscapeStartup;

class UnicodeIntegrationTest {
    @Test
    void jdtDistinguishesLiteralsFromCommentsAndQuotedBackslashes() {
        String source = "/* \\u0041 */ // \\u0041\n" + "char c = '\\u1234'; String s = \"\\\\u0041\\u0416\";"
                + "String block = \"\"\"\n\\uD83D\\uDE03\\u0000\n\"\"\";";
        assertEquals(List.of("ሴ", "Ж", "😃"), LiteralEscapes.scan(source).values().stream()
                .map(UnicodeEscape::glyph).toList());
        assertTrue(LiteralEscapes.scan("\"\\uD800\"").isEmpty());
        assertTrue(LiteralEscapes.scan("\"incomplete \\u01").isEmpty());
        var many = LiteralEscapes.scan("String s = \"\\u0041\";\n".repeat(20_001));
        assertEquals(20_001, many.size());
    }

    @Test
    void registeredPluginRepaintsUnicodeAfterUnsavedEditAndPreservesSourceSelection() throws Exception {
        var extension = Arrays.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.startup"))
                .filter(e -> EscapeStartup.class.getName().equals(e.getAttribute("class"))).findFirst().orElseThrow();
        var startup = assertInstanceOf(EscapeStartup.class, extension.createExecutableExtension("class"));
        String source = "\"\\uD83D\\uDE03\"";
        try (var editor = new EscapeViewer(source, startup)) {
            int original = editor.width(1, 13);
            editor.refresh();
            editor.paint();
            int compact = editor.width(1, 13);
            assertTrue(compact < original && compact > 0);
            editor.text.selectAll();
            assertEquals(source, editor.text.getSelectionText());
            editor.text.setSelection(0);
            editor.click(1, 1, 0);
            editor.refresh();
            assertEquals(original, editor.width(1, 13));
            editor.click(8, 1, 0);
            editor.refresh();
            assertEquals(compact, editor.width(1, 13));
            editor.document.replace(1, 12, "\\u0416");
            editor.refresh();
            assertNotNull(editor.text.getStyleRangeAtOffset(1).metrics);
            editor.document.set("\"nothing\"");
            editor.refresh();
            assertNull(editor.text.getStyleRangeAtOffset(1));
        }
    }
}
