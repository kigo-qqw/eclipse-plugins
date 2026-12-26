package dev.kigo.eclipse.editor.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.Test;

import dev.kigo.eclipse.editor.EditorStartup;
import dev.kigo.eclipse.editor.JavaTokens;

class EditorSupportUnitTest {
    @Test
    void skipsTriviaAndResumesAfterIncompleteInput() {
        var tokens = new ArrayList<String>();
        String source = "/* [ */ \"unfinished\n  a() // }";
        JavaTokens.scan(source, (kind, from, to) -> tokens.add(source.substring(from, to)));
        assertEquals(List.of("a", "(", ")"), tokens);
    }

    @Test
    void installsOnlyOncePerInputAndDisposesOnReplacementAndClose() {
        var shell = new Shell(Display.getDefault());
        try {
            var viewer = new TextViewer(shell, SWT.NONE);
            viewer.setDocument(new Document());
            var events = new ArrayList<String>();
            class Probe extends EditorStartup {
                @Override
                protected Runnable attach(ITextViewer target) {
                    assertSame(viewer, target);
                    events.add("attach");
                    return () -> events.add("detach");
                }

                void open(String name) {
                    connect(EditorStub.of(viewer, name));
                }
            }
            var probe = new Probe();
            probe.open("notes.txt");
            assertTrue(events.isEmpty());
            probe.open("A.java");
            probe.open("A.java");
            assertEquals(List.of("attach"), events);
            viewer.setDocument(new Document());
            probe.open("B.java");
            probe.open("notes.txt");
            probe.open("C.java");
            shell.dispose();
            assertEquals(List.of("attach", "detach", "attach", "detach", "attach", "detach"), events);
        } finally {
            shell.dispose();
        }
    }
}
