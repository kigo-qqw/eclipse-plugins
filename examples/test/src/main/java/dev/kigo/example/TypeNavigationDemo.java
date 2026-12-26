package dev.kigo.example;

import java.util.List;
import java.util.Map;

public class TypeNavigationDemo<T> {
    record Key(int id) {}
    record Order(String name) {}

    static class Left {
        record Item(int id) {}
    }

    static class Right {
        record Item(String value) {}
    }

    void inspect(Map<Key, List<Order>> orders, Map<Left.Item, Right.Item> items,
            List<T[]> batches) {
        var index = orders;
        var pairs = items;
        var typed = batches;
        var keys = index.keySet().stream()
                .toList();
        System.out.println(List.of(index, pairs, typed, keys));
    }
}
