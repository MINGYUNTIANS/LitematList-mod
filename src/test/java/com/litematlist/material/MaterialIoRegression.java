package com.litematlist.material;

import com.google.gson.Gson;
import com.litematlist.schematic.SchematicBlocks;
import com.google.gson.JsonElement;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public final class MaterialIoRegression {
    private MaterialIoRegression() {}

    public static void run() {
        try {
            roundTrip();
            otherFormats();
        } catch (IOException error) {
            throw new AssertionError(error);
        }
        quantities();
        blocks();
    }

    private static void roundTrip() throws IOException {
        Path path = Files.createTempFile("material-io", ".tmp");
        String id = "minecraft:stone[custom_name=\"a,b|c\"]";
        String name = "Build \"A\"\\B";
        List<MaterialListExporter.Row> input = List.of(
                new MaterialListExporter.Row(id, id, 13, 0, 13),
                new MaterialListExporter.Row("minecraft:dirt", "minecraft:dirt", 9, 5, 4));
        List<MaterialTable.Row> expected = List.of(new MaterialTable.Row(id, 13, 0),
                new MaterialTable.Row("minecraft:dirt", 9, 5));
        try {
            MaterialListExporter.writeJson(path, name, "Title", input);
            equal(new MaterialTable(name, expected), json(Files.readString(path)));
            MaterialListExporter.writeCsv(path, input);
            try (BufferedReader reader = Files.newBufferedReader(path)) {
                equal(new MaterialTable("a.b", expected), MaterialTable.readCsv(reader, "a.b.csv"));
            }
            MaterialListExporter.writeTxt(path, "Materials for '" + name + "'", input);
            try (BufferedReader reader = Files.newBufferedReader(path)) {
                equal(new MaterialTable(name, expected), MaterialTable.readTxt(reader, "input.txt"));
            }
        } finally {
            Files.deleteIfExists(path);
        }
    }

    private static MaterialTable json(String text) {
        return MaterialJson.read(new Gson().fromJson(text, JsonElement.class), "input.json");
    }

    private static void otherFormats() throws IOException {
        String csv = "\uFEFFItem,Name,Count,Recipe\r\nstone,123,4,99\r\ndirt,\"x\r\ny\",7,\"1,2\"";
        String txt = "| Item | Count | Recipe |\n| stone | 4 | 99 |\n| dirt | 7 | crafting |";
        List<MaterialTable.Row> expected = List.of(new MaterialTable.Row("stone", 4, 0),
                new MaterialTable.Row("dirt", 7, 0));
        equal(expected, MaterialTable.readCsv(new BufferedReader(new StringReader(csv)), "raw.csv").rows());
        equal(expected, MaterialTable.readTxt(new BufferedReader(new StringReader(txt)), "raw.txt").rows());
        equal(expected, json("""
                {"Items":[{"Item":"stone","Count":4},{"Item":"dirt","Count":7}]}
                """).rows());
        equal(expected, json("""
                {"items":[null,{"id":"stone","count":"4"},{"id":"bad","count":4294967297},{"id":"dirt","count":7}]}
                """).rows());
        equal(expected, json("""
                [{"RawItem":"stone","TotalEstimate":4},{"Results":[{"ResultItem":"dirt","ResultTotal":7}]}]
                """).rows());
        equal(List.of(new MaterialTable.Row("stone", 3, 3)), json("""
                [{"Item":"stone","Missing":3}]
                """).rows());
    }

    private static void quantities() {
        equal(new MaterialAmounts.Batch(4, 16, 0), MaterialAmounts.batch(16, 4));
        equal(new MaterialAmounts.Batch(4_194_305, 16_777_220, 3), MaterialAmounts.batch(16_777_217, 4));
        equal(new MaterialAmounts.Batch(536_870_912, 2_147_483_648L, 1), MaterialAmounts.batch(Integer.MAX_VALUE, 4));
        equal(Integer.MAX_VALUE, MaterialAmounts.add(Integer.MAX_VALUE, 1));
        equal(999_999_999L, MaterialAmounts.multiply(9_999_999_999L, 9_999_999_999L, 999_999_999));
        equal(0L, MaterialAmounts.multiply(-2, 9, 999));
        equal(63L, MaterialAmounts.multiply(7, 9, 999));
    }

    private static void blocks() {
        equal(24, SchematicBlocks.volume(3, 2, 4));
        invalid(() -> SchematicBlocks.volume(65536, 65536, 1));
        invalid(() -> SchematicBlocks.volume(1, Integer.MIN_VALUE, 1));
        int[] decoded = SchematicBlocks.decode(new byte[]{0, 127, (byte) 128, 1}, 3, 129);
        equal("[0, 127, 128]", Arrays.toString(decoded));
        invalid(() -> SchematicBlocks.decode(new byte[]{(byte) 128}, 1, 2));
        invalid(() -> SchematicBlocks.decode(new byte[]{-1, -1, -1, -1, 8}, 1, 2));
        invalid(() -> SchematicBlocks.decode(new byte[]{2}, 1, 2));
        invalid(() -> SchematicBlocks.decode(new byte[]{0}, Integer.MAX_VALUE, 2));
        equal(167_772_160, SchematicBlocks.wordCount(Integer.MAX_VALUE, 5));
        equal(29, SchematicBlocks.unpack(new long[]{13L << 60, 1}, 12, 5));
    }

    private static void invalid(Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException | ArithmeticException expected) {
            return;
        }
        throw new AssertionError("Invalid schematic accepted");
    }

    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
}
