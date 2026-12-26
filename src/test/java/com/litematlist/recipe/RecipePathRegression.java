package com.litematlist.recipe;

public final class RecipePathRegression {
    private RecipePathRegression() {}

    public static void run() {
        RecipePath path = new RecipePath();
        int total = path.trace("table", () -> 0, () ->
                path.trace("planks", () -> 0, () -> 2)
                        + path.trace("sticks", () -> 0, () -> path.trace("planks", () -> 0, () -> 3)));
        if (total != 5) throw new AssertionError("Sibling branches must both expand planks");

        int cycle = path.trace("ingot", () -> -1, () ->
                path.trace("block", () -> -2, () -> path.trace("ingot", () -> 9, () -> 0)));
        if (cycle != 9) throw new AssertionError("A repeated ancestor must stop expansion");

        try {
            path.trace("bad", () -> 0, () -> { throw new IllegalStateException(); });
            throw new AssertionError("Expected failed recipe lookup");
        } catch (IllegalStateException expected) {
            if (!path.trace("bad", () -> false, () -> true)) {
                throw new AssertionError("Failure left a stale recipe in the current path");
            }
        }
    }
}
