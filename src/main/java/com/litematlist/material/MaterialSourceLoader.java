package com.litematlist.material;

import com.litematlist.LitematicReader;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.schematic.LitematicaBridge;
import com.litematlist.schematic.SchematicMaterialReader;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MaterialSourceLoader {
    private record CachedMaterials(long modified, List<MaterialEntry> rows) {}

    private static final Map<Path, CachedMaterials> schematics = new HashMap<>();

    private MaterialSourceLoader() {}

    public static List<MaterialEntry> load(Path path) {
        if (path == null || path.getFileName() == null) return List.of();
        List<MaterialEntry> imported = MaterialDataStore.getImportedMaterials().get(path);
        if (imported != null) return imported;

        if (path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".litematic")) {
            // LitematicReader 按修改时间与渲染层签名缓存，不能再用仅按路径的缓存覆盖。
            var filter = syncLayers(path) ? LitematicaBridge.computeRenderLayerFilter(path) : null;
            return LitematicReader.loadMaterialList(path, filter);
        }
        if (SchematicMaterialReader.isSupported(path)) return loadSchematic(path);
        var result = MaterialListImporter.importFromFile(path);
        return result == null ? List.of() : result.materials();
    }

    private static List<MaterialEntry> loadSchematic(Path path) {
        long modified = path.toFile().lastModified();
        CachedMaterials cached = schematics.get(path);
        if (cached != null && cached.modified() == modified) return cached.rows();

        List<MaterialEntry> rows = SchematicMaterialReader.load(path);
        if (rows == null || rows.isEmpty()) return List.of();
        schematics.put(path, new CachedMaterials(modified, rows));
        return rows;
    }

    private static boolean syncLayers(Path path) {
        if (!Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue()) return false;
        for (var entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.fromLitematica() && path.equals(entry.filePath())) return true;
        }
        return false;
    }

    public static void invalidateCaches() {
        schematics.clear();
        LitematicReader.clearParseCache();
    }
}
