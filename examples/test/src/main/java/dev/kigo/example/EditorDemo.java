package dev.kigo.example;

public class EditorDemo {
    static final String LETTERS = "\u1234 \u0416 \u0416";
    static final String FACE = "\uD83D\uDE03";
    static final char HEART = '\u2665';
    static final String LITERAL = "\\u0416";
    static final String MESSAGE = """
            \u041F\u0440\u0438\u0432\u0435\u0442!
            Brackets in a text block stay plain: ([{}])
            """;

    public static void main(String[] args) {
        var values = new int[] { 1, 2, 3 };
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0) {
                int next = values[(i + 1) % values.length];
                System.out.println(Math.max(values[i], next));

                // No decorations inside a comment: ([{}]) \u0416
                System.out.println(LETTERS);
                System.out.println(FACE);
                System.out.println(HEART);
                System.out.println(MESSAGE);
            }
        }
    }
}
