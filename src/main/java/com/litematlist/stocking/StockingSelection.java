package com.litematlist.stocking;

import java.util.ArrayList;
import java.util.List;

/** 汇总外框只用于显示和存档，实际统计以子选区并集为准。 */
final class StockingSelection {
    private final List<Bounds> boxes = new ArrayList<>();
    private Bounds envelope;

    record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }

        Bounds enclosing(Bounds other) {
            return new Bounds(
                    Math.min(minX, other.minX),
                    Math.min(minY, other.minY),
                    Math.min(minZ, other.minZ),
                    Math.max(maxX, other.maxX),
                    Math.max(maxY, other.maxY),
                    Math.max(maxZ, other.maxZ));
        }
    }

    void add(int x1, int y1, int z1, int x2, int y2, int z2) {
        Bounds box =
                new Bounds(
                        Math.min(x1, x2),
                        Math.min(y1, y2),
                        Math.min(z1, z2),
                        Math.max(x1, x2),
                        Math.max(y1, y2),
                        Math.max(z1, z2));
        boxes.add(box);
        envelope = envelope == null ? box : envelope.enclosing(box);
    }

    Bounds envelope() {
        return envelope;
    }

    boolean contains(int x, int y, int z) {
        if (envelope == null || !envelope.contains(x, y, z)) return false;
        if (boxes.size() == 1) return true;
        for (Bounds box : boxes) {
            if (box.contains(x, y, z)) return true;
        }
        return false;
    }
}
