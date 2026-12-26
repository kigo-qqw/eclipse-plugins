package dev.kigo.example;

import java.util.List;
import java.util.Map;

public class TypeHintsDemo {
    public static void main(String[] args) {
        var words = List.of("Eclipse", "Java", "JDT");
        var lengths = words.stream()
                .map(String::length)
                .toList();

        var index = Map.of("words", words);
        var numbers = new int[] {1, 2, 3};
        int count = numbers.length;

        System.out.println(copy(words));
        System.out.println(lengths);
        System.out.println(index);
        System.out.println(count);
    }

    private static <T> List<T> copy(List<T> list) {
        var a = list.stream()
                .toList();

        for (var item : a) {
            System.out.println(item);
        }
        return a;
    }
}
