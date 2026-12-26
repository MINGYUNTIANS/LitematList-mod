package com.litematlist.integration;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.material.MaterialListImporter;
import com.litematlist.material.upload.UploadedMaterials;
import com.litematlist.schematic.LitematicaBridge;
import com.litematlist.schematic.SchematicMaterialReader;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 将本模组的材料列表转译为 Litematica 的 MaterialListBase 格式，
 * 并注入到 DataManager 中供 TweakerMore 读取。
 */
public class MaterialListInjector {

    private static String lastInjectedPath = null;
    private static long lastInjectTime = 0;
    private static long lastReinjectTime = 0;
    private static final long INJECT_COOLDOWN = 5000; // 5秒冷却
    private static final long FAIL_LOG_COOLDOWN = 30000;
    // 各类失败日志的最近输出时间（key 区分不同失败原因），避免每 tick 重试时刷屏
    private static final Map<String, Long> lastFailLogTimes = new HashMap<>();

    /** 按失败原因做频率限制的 warn：同一 key 30 秒内只输出一条。 */
    private static void logFailThrottled(String key, String message, Object... args) {
        long now = System.currentTimeMillis();
        Long last = lastFailLogTimes.get(key);
        if (last != null && now - last < FAIL_LOG_COOLDOWN) {
            return;
        }
        lastFailLogTimes.put(key, now);
        LitematListMod.LOGGER.warn(message, args);
    }

    // .litematic 文件解析缓存，避免每 5 秒重新解析大原理图导致卡顿
    private static final Map<Path, List<LitematicReader.MaterialEntry>> materialCache =
            new HashMap<>();
    private static final Map<Path, Long> fileLastModified = new HashMap<>();
    // 各文件最近一次解析使用的层级过滤签名（与 materialCache 对应）
    private static final Map<Path, String> fileFilterSig = new HashMap<>();

    /**
     * 将「上传区域」中的条目注入到 Litematica 的 DataManager。
     * 如果上传区域为空，则根据配置决定是否接管。
     */
    public static void injectIfNeeded() {
        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        if (uploaded != null) {
            String pathKey =
                    uploaded.isProject()
                            ? ("project:" + uploaded.name())
                            : uploaded.filePath() != null
                                    ? uploaded.filePath().toString()
                                    : uploaded.name();
            if (pathKey == null) return;

            // 检查当前 DataManager 中的材料列表是否已被覆盖（非我们的注入）
            MaterialListBase current = DataManager.getMaterialList();
            boolean needsReinject = !(current instanceof InjectedMaterialList);

            // 避免重复注入（相同路径且未被覆盖时，5秒内跳过）
            if (!needsReinject
                    && pathKey.equals(lastInjectedPath)
                    && System.currentTimeMillis() - lastInjectTime < INJECT_COOLDOWN) {
                return;
            }

            // 外部覆盖后允许立即接管，解析失败时限频重试。
            if (System.currentTimeMillis() - lastReinjectTime < INJECT_COOLDOWN) return;

            if (inject(uploaded)) {
                lastInjectedPath = pathKey;
                lastInjectTime = System.currentTimeMillis();
            } else {
                lastReinjectTime = System.currentTimeMillis();
            }
        }
    }

    /**
     * 带缓存的材料列表加载：优先命中缓存，避免重复解析大原理图。
     * .litematic 文件按「文件修改时间」缓存；txt/json/csv 依赖导入缓存。
     */
    public static List<LitematicReader.MaterialEntry> loadMaterialsCached(Path filePath) {
        if (filePath == null) {
            return null;
        }

        // 1. 优先从 MaterialDetailScreen 的导入缓存获取（txt/json/csv 导入的材料）
        List<LitematicReader.MaterialEntry> materials =
                MaterialDataStore.getImportedMaterials().get(filePath);
        if (materials != null && !materials.isEmpty()) {
            return materials;
        }

        String fileName = filePath.getFileName().toString().toLowerCase();

        // 2. .litematic 文件：按修改时间 + 层级过滤签名缓存解析结果
        if (fileName.endsWith(".litematic")) {
            // 「从投影同步」条目 + 「同步投影渲染层」开启时，按投影当前渲染层规则过滤解析
            LitematicaBridge.LayerFilter filter = null;
            if (isSyncLayerEntry(filePath)) {
                filter = LitematicaBridge.computeRenderLayerFilter(filePath);
            }
            String sig = filter == null ? "all" : filter.signature();
            long mtime = filePath.toFile().lastModified();
            Long cachedMtime = fileLastModified.get(filePath);
            String cachedSig = fileFilterSig.get(filePath);
            List<LitematicReader.MaterialEntry> cached = materialCache.get(filePath);
            if (cached != null
                    && cachedMtime != null
                    && cachedMtime == mtime
                    && sig.equals(cachedSig)) {
                return cached;
            }
            materials = LitematicReader.loadMaterialList(filePath, filter);
            if (materials != null && !materials.isEmpty()) {
                materialCache.put(filePath, materials);
                fileLastModified.put(filePath, mtime);
                fileFilterSig.put(filePath, sig);
            }
            return materials;
        }

        // 2.5 .schem / .nbt / .schematic：通过 Litematica 统一格式统计材料
        if (SchematicMaterialReader.isSupported(filePath)) {
            long mtime = filePath.toFile().lastModified();
            Long cachedMtime = fileLastModified.get(filePath);
            List<LitematicReader.MaterialEntry> cached = materialCache.get(filePath);
            if (cached != null && cachedMtime != null && cachedMtime == mtime) {
                return cached;
            }
            materials = SchematicMaterialReader.load(filePath);
            if (materials != null && !materials.isEmpty()) {
                materialCache.put(filePath, materials);
                fileLastModified.put(filePath, mtime);
                fileFilterSig.put(filePath, "all");
            }
            return materials;
        }

        // 3. txt/json/csv 文件导入
        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(filePath);
        if (result != null) {
            return result.materials();
        }
        return null;
    }

    /**
     * 从指定条目加载材料数据并注入到 DataManager。
     */
    public static void injectFromEntry(MaterialListScreen.LoadedEntry entry) {
        inject(entry);
    }

    public static void injectFromProject(MaterialListScreen.LoadedEntry project) {
        inject(project);
    }

    private static boolean inject(MaterialListScreen.LoadedEntry entry) {
        if (entry == null) return false;
        List<MaterialListEntry> materials = new ArrayList<>();
        for (LitematicReader.MaterialEntry row : UploadedMaterials.read(entry)) {
            ItemStack stack = row.isExact() ? row.exactStack().copy() : new ItemStack(row.item());
            if (stack.isEmpty()) continue;
            stack.setCount(1);
            materials.add(new MaterialListEntry(stack, row.totalCount(), row.totalCount(), 0, 0));
        }
        if (materials.isEmpty()) {
            clearInjection();
            logFailThrottled("empty", "未能从 {} 读取有效材料", entry.name());
            return false;
        }
        InjectedMaterialList injected = new InjectedMaterialList(entry.name());
        injected.setMaterialListEntries(materials);
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            MaterialListUtils.updateAvailableCounts(injected.getMaterialsAll(), client.player);
        }
        DataManager.setMaterialList(injected);
        return true;
    }

    private static boolean isSyncLayerEntry(Path filePath) {
        if (Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue() == false) {
            return false;
        }
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.fromLitematica()
                    && entry.filePath() != null
                    && entry.filePath().equals(filePath)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 清空 .litematic 解析缓存（全局解析设置如「是否计算容器数据」切换时调用，
     * 强制下次加载重新解析原理图）。
     */
    public static void invalidateCaches() {
        materialCache.clear();
        fileLastModified.clear();
        fileFilterSig.clear();
        LitematicReader.clearParseCache();
    }

    public static void clearInjection() {
        lastInjectedPath = null;
        lastInjectTime = 0;
        lastReinjectTime = 0;
        if (DataManager.getMaterialList() instanceof InjectedMaterialList) {
            DataManager.setMaterialList(null);
        }
    }

    /**
     * 同步注入状态（由 uploadEntry 直接调用后使用，防止 injectIfNeeded 立即重复注入）
     */
    public static void markInjected(MaterialListScreen.LoadedEntry entry) {
        if (!(DataManager.getMaterialList() instanceof InjectedMaterialList)) {
            lastReinjectTime = System.currentTimeMillis();
            return;
        }
        lastReinjectTime = 0;
        lastInjectedPath =
                entry.isProject()
                        ? ("project:" + entry.name())
                        : entry.filePath() != null ? entry.filePath().toString() : entry.name();
        lastInjectTime = System.currentTimeMillis();
    }

    /**
     * 自定义 MaterialListBase 子类，用于承载本模组注入的材料列表。
     */
    public static class InjectedMaterialList extends MaterialListBase {
        private final String name;

        public InjectedMaterialList(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return this.name;
        }

        @Override
        public String getTitle() {
            return this.name;
        }

        @Override
        public void reCreateMaterialList() {
            // 不需要重新创建，由本模组手动管理
        }
    }
}
