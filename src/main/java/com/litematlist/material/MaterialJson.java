package com.litematlist.material;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

final class MaterialJson {
    private MaterialJson() {}

    static MaterialTable read(JsonElement root, String filename) {
        String name = MaterialTable.fileStem(filename);
        List<MaterialTable.Row> rows = new ArrayList<>();
        if (root != null && root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            String title = value(object, "Name", "name");
            if (!title.isBlank()) name = title;
            root = first(object, "Materials", "Items", "items");
        }
        if (root != null && root.isJsonArray()) {
            readRows(root.getAsJsonArray(), rows);
        }
        return new MaterialTable(name, rows);
    }

    private static void readRows(JsonArray array, List<MaterialTable.Row> rows) {
        for (JsonElement entry : array) {
            if (!entry.isJsonObject()) continue;
            JsonObject object = entry.getAsJsonObject();
            if (object.has("Results")) {
                JsonElement results = object.get("Results");
                if (!results.isJsonArray()) continue;
                for (JsonElement result : results.getAsJsonArray()) {
                    if (!result.isJsonObject()) continue;
                    JsonObject product = result.getAsJsonObject();
                    MaterialTable.addRow(
                            rows, value(product, "ResultItem"), value(product, "ResultTotal"), "");
                }
            } else if (object.has("RawItem")) {
                MaterialTable.addRow(
                        rows, value(object, "RawItem"), value(object, "TotalEstimate"), "");
            } else if (object.has("Item")) {
                // 全量表中 Missing 可以为 0；仅有 Missing 的旧备货表仍以它作为需求量。
                MaterialTable.addRow(
                        rows,
                        value(object, "Item"),
                        value(object, "Total", "Count", "Missing"),
                        value(object, "Missing"));
            } else {
                MaterialTable.addRow(rows, value(object, "id"), value(object, "count"), "");
            }
        }
    }

    private static JsonElement first(JsonObject object, String... fields) {
        for (String field : fields) {
            JsonElement value = object.get(field);
            if (value != null && !value.isJsonNull()) return value;
        }
        return null;
    }

    private static String value(JsonObject object, String... fields) {
        JsonElement value = first(object, fields);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
