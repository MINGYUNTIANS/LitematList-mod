package com.litematlist.client;

public final class RefreshRegression {
    private RefreshRegression() {}

    public static void run() {
        StableValue<String> layer = new StableValue<>(10);
        check(!layer.changed(null, 0));
        check(!layer.changed("A", 1));
        check(!layer.changed("B", 9));
        check(!layer.changed("B", 11));
        check(layer.changed("B", 19));
        check(!layer.changed("B", 20));
        check(!layer.changed(null, 21));
        check(!layer.changed("B", 29));
        check(!layer.changed(null, 31));
        check(layer.changed(null, 41));
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Unexpected refresh during layer change");
    }
}
