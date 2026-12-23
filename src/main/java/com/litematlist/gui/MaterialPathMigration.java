package com.litematlist.gui;

import com.litematlist.LitematListMod;

import java.nio.file.Path;
import java.util.Map;

/**
 * 本地文件重命名时的持久化数据迁移。
 *
 * <p>集中处理所有以文件路径为键的数据表，避免各版本 MaterialDataStore 副本
 * 重复实现同一段迁移逻辑。</p>
 */
public final class MaterialPathMigration {

    private MaterialPathMigration() {
    }

    public static void onPathRenamed(Path oldPath, Path newPath) {
        MaterialDataStore.ensurePersistenceLoaded();
        migratePathKey(MaterialDataStore.ignoredItems, oldPath, newPath);
        migratePathKey(MaterialDataStore.exactIgnoredItems, oldPath, newPath);
        migratePathKey(MaterialDataStore.importedMaterials, oldPath, newPath);
        migratePathKey(MaterialDataStore.reorderedItems, oldPath, newPath);
        migratePathKey(MaterialDataStore.pinnedItems, oldPath, newPath);
        migratePathKey(MaterialDataStore.exactPinnedItems, oldPath, newPath);

        String oldKey = oldPath.toString();
        String newKey = newPath.toString();
        migrateStringKey(MaterialDataStore.replacements, oldKey, newKey);
        migrateStringKey(MaterialDataStore.exactReplacements, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterials, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterialRedundancy, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterialReplacements, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterialIgnored, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterialSourceIgnored, oldKey, newKey);
        migrateStringKey(MaterialDataStore.rawMaterialDepth, oldKey, newKey);
        migrateStringKey(MaterialDataStore.manualMaterials, oldKey, newKey);
        migrateStringKey(MaterialDataStore.materialCountOverrides, oldKey, newKey);
        if (oldKey.equals(MaterialDataStore.playerControlPlusUploaded)) {
            MaterialDataStore.playerControlPlusUploaded = newKey;
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialPathMigration] 已迁移路径数据: {} -> {}", oldKey, newKey);
    }

    private static <V> void migratePathKey(Map<Path, V> map, Path oldPath, Path newPath) {
        V value = map.remove(oldPath);
        if (value != null) {
            map.put(newPath, value);
        }
    }

    private static <V> void migrateStringKey(Map<String, V> map, String oldKey, String newKey) {
        V value = map.remove(oldKey);
        if (value != null) {
            map.put(newKey, value);
        }
    }
}
