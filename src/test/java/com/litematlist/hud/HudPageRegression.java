package com.litematlist.hud;

import java.util.Arrays;

public final class HudPageRegression {
    public static void run() {
        int[] missing = {0, 2, 1, 0, 3};
        HudPage page = HudPage.select(5, 1, 2, i -> missing[i] > 0);
        check(page, 1, 2, 3, 4);
        missing[1] = 0;
        check(HudPage.select(5, 1, 2, i -> missing[i] > 0), 0, 0, 2, 2, 4);
        Arrays.fill(missing, 0);
        check(HudPage.select(5, 1, 2, i -> missing[i] > 0), 0, 0, 0);
        missing[3] = 4;
        check(HudPage.select(5, 0, 2, i -> missing[i] > 0), 0, 0, 1, 3);
        check(HudPage.select(5, 2, 3, i -> true), 1, 3, 5, 3, 4);
        check(HudPage.select(5, -1, 0, i -> true), 0, 0, 5, 0);
    }

    private static void check(HudPage page, int index, int start, int total, int... rows) {
        if (page.index() != index || page.start() != start || page.total() != total || !Arrays.equals(page.rows(), rows)) {
            throw new AssertionError("Unexpected HUD page " + page + " " + Arrays.toString(page.rows()));
        }
    }
}
