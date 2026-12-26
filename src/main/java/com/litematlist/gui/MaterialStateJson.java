package com.litematlist.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.litematlist.gui.MaterialDataStore.RawMaterialEntry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

final class MaterialStateJson {
    private MaterialStateJson() {}

    static <V> void readRows(
            JsonObject lists, Map<String, Map<String, V>> target, Function<JsonElement, V> decode) {
        if (lists == null) return;
        for (var list : lists.entrySet()) {
            // 手动材料按添加顺序展示。
            Map<String, V> rows = new LinkedHashMap<>();
            for (var row : list.getValue().getAsJsonObject().entrySet()) {
                rows.put(row.getKey(), decode.apply(row.getValue()));
            }
            target.put(list.getKey(), rows);
        }
    }

    static <K> void readSets(JsonObject data, Map<K, Set<String>> target, Function<String, K> key) {
        if (data == null) return;
        for (var entry : data.entrySet()) {
            Set<String> values =
                    target.computeIfAbsent(key.apply(entry.getKey()), k -> new HashSet<>());
            for (JsonElement element : entry.getValue().getAsJsonArray()) {
                values.add(element.getAsString());
            }
        }
    }

    // 旧版游戏自带的 Gson 不支持直接反序列化 record。
    static void readRawRows(JsonObject data, Map<String, List<RawMaterialEntry>> target) {
        if (data == null) return;
        for (var entry : data.entrySet()) {
            List<RawMaterialEntry> rows = new ArrayList<>();
            for (JsonElement element : entry.getValue().getAsJsonArray()) {
                JsonObject row = element.getAsJsonObject();
                List<String> sources = new ArrayList<>();
                if (row.has("sources")) {
                    for (JsonElement source : row.getAsJsonArray("sources")) {
                        sources.add(source.getAsString());
                    }
                }
                rows.add(
                        new RawMaterialEntry(
                                row.get("itemId").getAsString(),
                                row.get("count").getAsInt(),
                                sources));
            }
            target.put(entry.getKey(), rows);
        }
    }

    static JsonObject writeRawRows(Map<String, List<RawMaterialEntry>> lists) {
        JsonObject data = new JsonObject();
        for (var entry : lists.entrySet()) {
            JsonArray rows = new JsonArray();
            for (RawMaterialEntry row : entry.getValue()) {
                JsonObject object = new JsonObject();
                object.addProperty("itemId", row.itemId());
                object.addProperty("count", row.count());
                JsonArray sources = new JsonArray();
                for (String source : row.sources()) sources.add(source);
                object.add("sources", sources);
                rows.add(object);
            }
            data.add(entry.getKey(), rows);
        }
        return data;
    }
}
