package com.litematlist.recipe;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/** 只跟踪当前配方链。兄弟分支可以分别消耗和分解同一种材料。 */
public final class RecipePath {
    private final Set<String> active = new HashSet<>();

    public <T> T trace(String id, Supplier<T> cycle, Supplier<T> expand) {
        if (!active.add(id)) return cycle.get();
        try {
            return expand.get();
        } finally {
            active.remove(id);
        }
    }
}
