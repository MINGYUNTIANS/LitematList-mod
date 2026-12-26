package com.litematlist.schematic;

/** 在计入材料前验证区域大小和方块索引流，防止截断数据产生部分清单。 */
public final class SchematicBlocks {
    private SchematicBlocks() {}

    public static int volume(int x, int y, int z) {
        if (x <= 0 || y <= 0 || z <= 0) throw new IllegalArgumentException("原理图尺寸无效");
        return Math.multiplyExact(Math.multiplyExact(x, y), z);
    }

    public static int[] decode(byte[] data, int count, int paletteSize) {
        if (count > data.length) throw new IllegalArgumentException("方块数据不足");
        int[] result = new int[count];
        int cursor = 0;
        for (int i = 0; i < count; i++) {
            int index = 0;
            for (int shift = 0; ; shift += 7) {
                if (cursor >= data.length) throw new IllegalArgumentException("方块索引被截断");
                int part = data[cursor++] & 0xff;
                if (shift == 28 && part > 7) throw new IllegalArgumentException("方块索引溢出");
                index |= (part & 127) << shift;
                if (part < 128) break;
            }
            if (index >= paletteSize) throw new IllegalArgumentException("方块索引超出调色板范围");
            result[i] = index;
        }
        if (cursor != data.length) throw new IllegalArgumentException("方块数与原理图尺寸不符");
        return result;
    }

    public static int wordCount(int blocks, int bits) {
        return Math.toIntExact(((long) blocks * bits + 63) / 64);
    }

    public static int unpack(long[] words, int index, int bits) {
        long start = (long) index * bits;
        int word = (int) (start / 64);
        int offset = (int) (start % 64);
        long value = words[word] >>> offset;
        if (offset + bits > 64) value |= words[word + 1] << (64 - offset);
        return (int) (value & ((1L << bits) - 1));
    }
}
