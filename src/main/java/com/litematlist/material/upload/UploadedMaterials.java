package com.litematlist.material.upload;

import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.compat.ItemIds;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.gui.MaterialListScreen.LoadedEntry;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.integration.SyncmaticaBridge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 读取上传的成品需求。使用与详情页相同的编辑键，不依赖 HUD 或原材料树。 */
public final class UploadedMaterials {
    private UploadedMaterials() {}

    public static List<MaterialEntry> readForTree(String name, Path path) {
        if (path != null) return read(new LoadedEntry(name, path, false));
        for (LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.filePath() == null && entry.name().equals(name)) return read(entry);
        }
        return List.of();
    }

    private static MaterialEntry mergeSources(MaterialEntry first, MaterialEntry next) {
        if (first.isExact()) return first;
        return new MaterialEntry(
                first.item(),
                first.blockName() + ", " + next.blockName(),
                0,
                0,
                null,
                Math.min(first.category(), next.category()));
    }

    public static List<MaterialEntry> read(LoadedEntry entry) {
        if (entry == null) return List.of();
        MaterialDataStore.ensurePersistenceLoaded();
        UploadTotals<MaterialEntry> totals = new UploadTotals<>(UploadedMaterials::mergeSources);
        Map<String, Integer> projectOverrides = Map.of();
        if (entry.isProject()) {
            for (LoadedEntry child : MaterialListScreen.getProjectEntries(entry.name())) {
                addSource(totals, child, child.name() + ":");
            }
            String key = UploadSelection.key(entry);
            addManual(totals, key, Set.of(), entry.name() + ":");
            projectOverrides = overrides(key);
        } else {
            addSource(totals, entry, "");
        }
        List<MaterialEntry> result = new ArrayList<>();
        totals.forEach(
                projectOverrides,
                (row, count) ->
                        result.add(
                                new MaterialEntry(
                                        row.item(),
                                        row.blockName(),
                                        count,
                                        0,
                                        row.exactStack(),
                                        row.category())));
        return result;
    }

    private static Map<String, Integer> overrides(String key) {
        return Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()
                ? MaterialDataStore.countOverrides(key)
                : Map.of();
    }

    public static List<MaterialEntry> fileRows(Path path) {
        if (path == null) return List.of();
        List<MaterialEntry> materials =
                SyncmaticaBridge.isSyncPath(path)
                        ? SyncmaticaBridge.loadClaimedMaterialEntries()
                        : MaterialListInjector.loadMaterialsCached(path);
        return materials == null ? List.of() : materials;
    }

    public static int sourceCount(LoadedEntry entry, MaterialEntry row) {
        if (!MaterialListScreen.isTxtEntry(entry)
                && !MaterialListScreen.isJsonEntry(entry)
                && !MaterialListScreen.isCsvEntry(entry)) return row.totalCount();
        String id = row.isExact() ? "exact:" + row.blockName() : ItemIds.key(row.item());
        return overrides(UploadSelection.key(entry)).getOrDefault(id, row.totalCount());
    }

    public static Item exactReplacement(Path path, String id) {
        String target = MaterialDataStore.getExactReplacementsForPath(path).get(id);
        Item item = target == null ? null : ItemIds.find(target);
        return item == Items.AIR ? null : item;
    }

    private static void addSource(
            UploadTotals<MaterialEntry> totals, LoadedEntry entry, String prefix) {
        Path path = entry.filePath();
        String key = UploadSelection.key(entry);
        if (path == null) {
            if (entry.isManualList()) addManual(totals, key, Set.of(), prefix);
            return;
        }
        Set<Item> ignored = MaterialDataStore.getIgnoredForPath(path);
        Set<String> exactIgnored = MaterialDataStore.getExactIgnoredForPath(path);
        for (MaterialEntry row : fileRows(path)) {
            int count = sourceCount(entry, row);
            if (row.isExact()) {
                String id = row.blockName();
                if (exactIgnored.contains(id)) continue;
                Item replacement = exactReplacement(path, id);
                if (replacement == null) totals.add(id, row, count);
                else addItem(totals, replacement, count, prefix + id);
            } else {
                Item item = MaterialDataStore.getReplacement(path, row.item());
                if (item == null || item == Items.AIR || ignored.contains(item)) continue;
                totals.add(
                        ItemIds.key(item),
                        new MaterialEntry(
                                item, prefix + row.blockName(), count, 0, null, row.category()),
                        count);
            }
        }
        // 项目中手动来源可以单独忽略，不能沿用文件来源的忽略标记。
        addManual(totals, key, prefix.isEmpty() ? ignored : Set.of(), prefix);
    }

    private static void addManual(
            UploadTotals<MaterialEntry> totals, String key, Set<Item> ignored, String prefix) {
        MaterialDataStore.getManualMaterials(key)
                .forEach(
                        (id, count) -> {
                            if (!prefix.isEmpty() && MaterialDataStore.isManualIgnored(key, id))
                                return;
                            Item item = ItemIds.find(id);
                            if (item != null && !ignored.contains(item))
                                addItem(totals, item, count, prefix + id);
                        });
    }

    private static void addItem(
            UploadTotals<MaterialEntry> totals, Item item, int count, String name) {
        if (item == null || item == Items.AIR) return;
        String id = ItemIds.key(item);
        totals.add(id, new MaterialEntry(item, name, count), count);
    }
}
