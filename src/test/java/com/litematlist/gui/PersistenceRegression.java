package com.litematlist.gui;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.litematlist.gui.MaterialDataStore.RawMaterialEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PersistenceRegression {
    private PersistenceRegression() {}

    public static void run() throws IOException {
        testMaterialState();
        testManualIgnores();
        Path directory = Files.createTempDirectory("material-state");
        Path file = directory.resolve("persistence.json");
        try {
            PersistenceFiles.save(file, writer -> writer.write("original"));
            try {
                PersistenceFiles.save(
                        file,
                        writer -> {
                            writer.write("incomplete");
                            throw new IOException("interrupted");
                        });
                throw new AssertionError("Expected an interrupted save");
            } catch (IOException expected) {
                check("original".equals(Files.readString(file)));
            }
            Path backup = PersistenceFiles.backup(file);
            try {
                PersistenceFiles.save(file, writer -> writer.write("updated"));
                check("original".equals(Files.readString(backup)));
                check("updated".equals(Files.readString(file)));
            } finally {
                Files.deleteIfExists(backup);
            }
            check("_".equals(PersistenceFiles.directoryName("..")));
            check("a_b_c".equals(PersistenceFiles.directoryName("a/b\\c")));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void testManualIgnores() {
        String stone = "minecraft:stone";
        String list = "manual:build";
        String other = "manual:build|part";
        String renamed = "manual:renamed";
        MaterialDataStore.setManualIgnored(list, stone, true);
        MaterialDataStore.setManualIgnored(other, stone, true);
        MaterialDataStore.renameListData(list, renamed);
        check(MaterialDataStore.isManualIgnored(renamed, stone));
        check(!MaterialDataStore.isManualIgnored(list, stone));
        MaterialDataStore.clearManualIgnores(list);
        check(MaterialDataStore.isManualIgnored(other, stone));
        MaterialDataStore.setManualIgnored(other, stone, false);
        check(!MaterialDataStore.isManualIgnored(other, stone));
        MaterialDataStore.clearManualIgnores(renamed);
        check(!MaterialDataStore.isManualIgnored(renamed, stone));
    }

    private static void testMaterialState() {
        Gson gson = new Gson();
        JsonObject manual =
                gson.fromJson(
                        "{\"manual:test\":{\"minecraft:stone\":7,\"minecraft:dirt\":4}}",
                        JsonObject.class);
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        MaterialStateJson.readRows(manual, counts, JsonElement::getAsInt);
        check(gson.toJson(counts).equals(gson.toJson(manual)));

        Path path = Path.of("sources", "list.json");
        Map<Path, Set<String>> exact = Map.of(path, Set.of("book#1", "book#2"));
        Map<Path, Set<String>> restored = new HashMap<>();
        MaterialStateJson.readSets(gson.toJsonTree(exact).getAsJsonObject(), restored, Path::of);
        check(exact.equals(restored));

        var row = new RawMaterialEntry("minecraft:stone", 24, List.of("A", "B"));
        var expected = Map.of("project:build", List.of(row));
        Map<String, List<RawMaterialEntry>> decoded = new HashMap<>();
        var raw = MaterialStateJson.writeRawRows(expected);
        MaterialStateJson.readRawRows(raw, decoded);
        check(expected.equals(decoded));
        raw.getAsJsonArray("project:build").get(0).getAsJsonObject().remove("sources");
        MaterialStateJson.readRawRows(raw, decoded);
        check(decoded.get("project:build").get(0).sources().isEmpty());
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Incorrect persisted state");
    }
}
