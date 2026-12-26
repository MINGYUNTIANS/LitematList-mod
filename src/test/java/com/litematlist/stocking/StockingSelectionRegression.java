package com.litematlist.stocking;

import java.util.List;
import java.util.UUID;

public final class StockingSelectionRegression {
    public static void run() {
        UUID expected = new UUID(0, 1);
        UUID reused = new UUID(0, 2);
        List<UUID> loaded = List.of(reused, expected);
        if (StockingEntityLookup.resolve(reused, expected, loaded, id -> id) != expected) throw new AssertionError("reused ID");
        if (StockingEntityLookup.resolve(null, expected, loaded, id -> id) != expected) throw new AssertionError("UUID only");
        if (StockingEntityLookup.resolve(reused, expected, List.of(reused), id -> id) != null) throw new AssertionError("unloaded");
        if (StockingEntityLookup.resolve(reused, null, loaded, id -> id) != reused) throw new AssertionError("ID only");
        StockingSelection selection = new StockingSelection();
        if (selection.contains(0, 0, 0)) throw new AssertionError("empty selection");
        selection.add(5, 1, -1, 2, -8, 4);
        selection.add(10, 1, 1, 10, 1, 1);
        selection.add(3, 0, 0, 6, 1, 1);
        if (!selection.contains(5, 1, -1) || !selection.contains(2, -8, 4)) throw new AssertionError("reversed corners");
        if (!selection.contains(10, 1, 1)) throw new AssertionError("single block");
        if (!selection.contains(4, 1, 0) || !selection.contains(6, 1, 1)) throw new AssertionError("overlap");
        if (!selection.envelope().contains(8, 1, 1) || selection.contains(8, 1, 1)) throw new AssertionError("gap");
        if (selection.contains(6, -1, 0) || selection.contains(6, 1, 2)) throw new AssertionError("height and depth");
    }
}
