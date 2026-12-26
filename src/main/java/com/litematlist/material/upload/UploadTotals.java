package com.litematlist.material.upload;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;

/** 先应用来源改量，再按替换后的物品键合并，最后应用项目总量。 */
final class UploadTotals<T> {
    private record Row<T>(T value, int count) {}

    private final Map<String, Row<T>> rows = new LinkedHashMap<>();
    private final BinaryOperator<T> combine;

    UploadTotals(BinaryOperator<T> combine) {
        this.combine = combine;
    }

    void add(String key, T value, int quantity) {
        if (quantity < 0) return;
        rows.merge(
                key,
                new Row<>(value, quantity),
                (old, extra) ->
                        new Row<>(
                                combine.apply(old.value(), extra.value()),
                                (int)
                                        Math.min(
                                                Integer.MAX_VALUE,
                                                (long) old.count() + extra.count())));
    }

    void forEach(Map<String, Integer> projectOverrides, BiConsumer<T, Integer> consumer) {
        rows.forEach(
                (key, row) -> {
                    int total = projectOverrides.getOrDefault(key, row.count());
                    if (total > 0) consumer.accept(row.value(), total);
                });
    }
}
