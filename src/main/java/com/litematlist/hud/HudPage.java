package com.litematlist.hud;

import java.util.Arrays;
import java.util.function.IntPredicate;

/** 视图单独筛选和分页，保留已备齐行以便库存减少时恢复。 */
record HudPage(int index, int start, int total, int[] rows) {
    static HudPage select(int size, int requestedPage, int maxLines, IntPredicate visible) {
        int lines = Math.max(1, maxLines);
        int[] indices = new int[size];
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (visible.test(i)) indices[count++] = i;
        }
        int lastPage = count == 0 ? 0 : (count - 1) / lines;
        int page = Math.max(0, Math.min(requestedPage, lastPage));
        int start = page * lines;
        int end = start + Math.min(lines, count - start);
        return new HudPage(page, start, count, Arrays.copyOfRange(indices, start, end));
    }
}
