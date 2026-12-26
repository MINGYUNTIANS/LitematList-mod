package com.litematlist.stocking;

import java.util.UUID;
import java.util.function.Function;

final class StockingEntityLookup {
    private StockingEntityLookup() {}

    /** 数字 ID 可能被复用。提供了 UUID 时，回退查询也只在当前维度中进行。 */
    static <T> T resolve(T byId, UUID expected, Iterable<T> loaded, Function<T, UUID> uuid) {
        if (expected == null || byId != null && expected.equals(uuid.apply(byId))) return byId;
        for (T candidate : loaded) {
            if (expected.equals(uuid.apply(candidate))) return candidate;
        }
        return null;
    }
}
