package com.litematlist.gui;

import com.litematlist.stocking.StockingManager;

import java.nio.file.Path;
import java.util.Map;

/** 迁移本地文件的编辑数据、上传选择和备货绑定。 */
public final class MaterialPathMigration {

    private MaterialPathMigration() {}

    public static void onPathRenamed(Path oldPath, Path newPath) {
        MaterialDataStore.ensurePersistenceLoaded();
        migrate(MaterialDataStore.ignoredItems, oldPath, newPath);
        migrate(MaterialDataStore.exactIgnoredItems, oldPath, newPath);
        migrate(MaterialDataStore.importedMaterials, oldPath, newPath);
        migrate(MaterialDataStore.reorderedItems, oldPath, newPath);
        migrate(MaterialDataStore.pinnedItems, oldPath, newPath);
        migrate(MaterialDataStore.exactPinnedItems, oldPath, newPath);

        String oldKey = oldPath.toString();
        String newKey = newPath.toString();
        migrate(MaterialDataStore.replacements, oldKey, newKey);
        migrate(MaterialDataStore.exactReplacements, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterials, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterialRedundancy, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterialReplacements, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterialIgnored, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterialSourceIgnored, oldKey, newKey);
        migrate(MaterialDataStore.rawMaterialDepth, oldKey, newKey);
        MaterialDataStore.renameListData(oldKey, newKey);
        if (oldKey.equals(MaterialDataStore.playerControlPlusUploaded)) {
            MaterialDataStore.playerControlPlusUploaded = newKey;
        }
        StockingManager.onPathRenamed(oldKey, newKey);
        MaterialDataStore.savePersistence();
    }

    private static <K, V> void migrate(Map<K, V> map, K oldKey, K newKey) {
        V value = map.remove(oldKey);
        if (value != null) map.put(newKey, value);
    }
}
