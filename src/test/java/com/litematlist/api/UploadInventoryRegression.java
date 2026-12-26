package com.litematlist.api;

public final class UploadInventoryRegression {
    public static void run() {
        UploadInventory<String, String> stock = new UploadInventory<>(String::equals);
        stock.add("book", "A", 3);
        stock.add("book", "A", 1);
        stock.add("book", "B", 2);
        stock.add("other", "B", 20);
        if (stock.missing("book", "A", 5) != 1) throw new AssertionError("Exact components lost");
        if (stock.missing("book", "B", 1) != 0) throw new AssertionError("Wrong exact stack consumed");
        if (stock.missing("book", null, 6) != 5) throw new AssertionError("Stock consumed twice");
        if (stock.missing("other", null, 1) != 0) throw new AssertionError("Item types mixed");
        if (stock.missing("empty", null, 7) != 7) throw new AssertionError("Empty stock");
    }
}
