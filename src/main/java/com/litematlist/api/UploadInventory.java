package com.litematlist.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/** 记录本次快照中尚未分配的库存，不修改游戏内的物品堆。 */
final class UploadInventory<K, S> {
    private static final class Stock<S> {
        final S stack;
        int count;

        Stock(S stack, int count) {
            this.stack = stack;
            this.count = count;
        }
    }

    private final Map<K, List<Stock<S>>> byItem = new HashMap<>();
    private final BiPredicate<S, S> sameComponents;

    UploadInventory(BiPredicate<S, S> sameComponents) {
        this.sameComponents = sameComponents;
    }

    void add(K item, S stack, int count) {
        if (count > 0)
            byItem.computeIfAbsent(item, k -> new ArrayList<>()).add(new Stock<>(stack, count));
    }

    int missing(K item, S exactStack, int total) {
        int remaining = total;
        for (Stock<S> stock : byItem.getOrDefault(item, List.of())) {
            if (stock.count == 0
                    || exactStack != null && !sameComponents.test(stock.stack, exactStack))
                continue;
            int used = Math.min(stock.count, remaining);
            stock.count -= used;
            remaining -= used;
            if (remaining == 0) break;
        }
        return remaining;
    }
}
