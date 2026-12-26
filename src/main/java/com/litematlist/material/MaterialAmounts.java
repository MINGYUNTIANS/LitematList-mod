package com.litematlist.material;

/** 数量持久化为非负 int，计算过程保留足够精度。 */
public final class MaterialAmounts {
    private MaterialAmounts() {}

    public static int add(int left, int right) {
        return (int) Math.min(Integer.MAX_VALUE, (long) left + right);
    }

    /** 编辑框可输入十位数，直接相乘可能超过 long 的范围。 */
    public static long multiply(long left, long right, int limit) {
        try {
            return Math.max(0, Math.min(limit, Math.multiplyExact(left, right)));
        } catch (ArithmeticException overflow) {
            return (left < 0) == (right < 0) ? limit : 0;
        }
    }

    public record Batch(int crafts, long output, int excess) {}

    public static Batch batch(int requested, int perCraft) {
        int yield = Math.max(1, perCraft);
        int crafts = (int) (((long) requested + yield - 1) / yield);
        long output = (long) crafts * yield;
        return new Batch(crafts, output, (int) (output - requested));
    }
}
