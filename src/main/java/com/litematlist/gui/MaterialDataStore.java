package com.litematlist.gui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonIOException;
import com.google.gson.JsonObject;
import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.RecipeTreeNode;
import com.litematlist.compat.ItemIds;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.integration.SyncmaticaBridge;
import com.litematlist.material.MaterialAmounts;
import com.litematlist.material.upload.UploadSelection;
import com.litematlist.stocking.StockingManager;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.LevelResource;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 管理当前世界的材料、来源编辑、上传选择与 HUD 设置。 */
public class MaterialDataStore {
    static final Map<Path, Set<Item>> ignoredItems = new HashMap<>();
    static final Map<Path, Set<String>> exactIgnoredItems = new HashMap<>();

    static final Map<String, Map<String, String>> replacements = new HashMap<>();

    static final Map<String, Map<String, String>> exactReplacements = new HashMap<>();
    private static boolean persistenceLoaded = false;
    private static final Gson GSON = new Gson();
    private static Path persistenceFile;
    private static String currentWorldId = null;
    // 世界切换进行中标志：防止客户端 tick 的 ensurePersistenceLoaded 与 JOIN 事件并发时
    // 把旧世界条目合并进新世界并回写（曾导致已删除列表重新出现）。
    private static boolean switchingWorld = false;

    public static boolean persistedHideNoMissing = false;
    public static boolean persistedAllowPin = true;
    public static String persistedDetailSortMode = "NONE";
    public static String persistedProjectSortMode = "NONE";

    public static boolean persistedHudVisible = false;
    public static int persistedHudX = 10;
    public static int persistedHudY = 30;
    public static int persistedHudFontSize = 10;
    public static int persistedHudBgAlpha = 50;
    public static int persistedHudMaxLines = 10;
    // HUD 每行的显示格式，支持 [icon] [name] [item] [box] [stack] 五个变量与任意自定义文字
    public static String persistedHudFormat = "[icon][name]|[item]|([box],[stack])";
    public static boolean persistedHudShowBox = false; // 盒(1728)开关
    public static boolean persistedHudShowGroup = false; // 组(64)开关
    // 按比例保存HUD位置：开启后位置以「左上角占屏幕宽/高的比例」存储，屏幕UI缩放变化时相对位置不变
    public static boolean persistedHudUseRatio = false;
    public static float persistedHudRatioX = 0.02f;
    public static float persistedHudRatioY = 0.05f;
    // HUD 校准位置（比例模式的参照角）：0=左上(默认) 1=左下 2=右上 3=右下
    public static int persistedHudAnchor = 0;

    /** 原材料列表: pathKey -> raw material entries */
    public static final Map<String, List<RawMaterialEntry>> rawMaterials = new HashMap<>();

    /** 冗余列表: pathKey -> redundant items */
    public static final Map<String, List<RawMaterialEntry>> rawMaterialRedundancy = new HashMap<>();

    /** 原材料替换: pathKey -> (originalItemId -> replacementItemId) */
    public static final Map<String, Map<String, String>> rawMaterialReplacements = new HashMap<>();

    /** 原材料忽略: pathKey -> set of ignored item IDs */
    public static final Map<String, Set<String>> rawMaterialIgnored = new HashMap<>();

    public static final Map<String, Set<String>> rawMaterialSourceIgnored = new HashMap<>();

    /** 配方层数: pathKey -> 显示层数 */
    public static final Map<String, Integer> rawMaterialDepth = new HashMap<>();

    /** 上传至 PlayerControl++ 的条目 path */
    public static String playerControlPlusUploaded = null;

    /** 已上传到「已有的材料」区域的备货区域 ID（仅 1.21.10 使用） */
    public static String existingUploadedRegionId = null;

    /** PlayerControl++ 读取的配方树根节点列表（字段 k），注入后供其他模组接入 */
    public static List<RecipeTreeNode> playerControlPlusMaterialList = null;

    public record RawMaterialEntry(String itemId, int count, List<String> sources) {
        public RawMaterialEntry withCount(int newCount) {
            return new RawMaterialEntry(itemId, newCount, sources);
        }
    }

    /** 获取当前世界的标识符（单人=存档名，多人=服务器IP，主菜单=null） */
    public static String getWorldId() {
        Minecraft client = Minecraft.getInstance();
        if (client.getCurrentServer() != null) {
            return "mp_" + client.getCurrentServer().ip.replace(":", "_");
        }
        if (client.getSingleplayerServer() != null) {
            // 使用存档文件夹名而非显示名称，确保同名存档的唯一性
            MinecraftServer server = client.getSingleplayerServer();
            try {
                Path savePath = server.getWorldPath(LevelResource.ROOT).normalize();
                return "sp_" + savePath.getFileName().toString();
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("获取存档文件夹名失败，回退到显示名称", e);
                return "sp_" + server.getWorldData().getLevelName();
            }
        }
        return null;
    }

    static final Map<Path, List<LitematicReader.MaterialEntry>> importedMaterials = new HashMap<>();

    static final Map<String, Map<String, Integer>> materialCountOverrides = new HashMap<>();

    /** 读取玩家修改过的总计数量（无则返回 null） */
    public static Integer getMaterialCountOverride(String listKey, String itemKey) {
        ensurePersistenceLoaded();
        Map<String, Integer> map = materialCountOverrides.get(listKey);
        return map == null ? null : map.get(itemKey);
    }

    public static void setMaterialCountOverride(String listKey, String itemKey, int count) {
        materialCountOverrides
                .computeIfAbsent(listKey, k -> new HashMap<>())
                .put(itemKey, Math.max(0, count));
        savePersistence();
    }

    static final Set<String> manuallyIgnored = new HashSet<>();
    static final Map<String, Map<String, Integer>> manualMaterials = new HashMap<>();

    /** 获取某列表玩家手动添加的材料副本（物品ID → 数量） */
    public static Map<String, Integer> getManualMaterials(String listKey) {
        ensurePersistenceLoaded();
        Map<String, Integer> map = manualMaterials.get(listKey);
        return map == null ? new HashMap<>() : new HashMap<>(map);
    }

    /** 读取某物品在某列表中手动添加的数量（无则返回 0） */
    public static int getManualMaterialCount(String listKey, String itemId) {
        ensurePersistenceLoaded();
        Map<String, Integer> map = manualMaterials.get(listKey);
        return map == null ? 0 : map.getOrDefault(itemId, 0);
    }

    /** 增加某列表手动添加的材料数量（累加）并立即持久化 */
    public static void addManualMaterial(String listKey, String itemId, int count) {
        if (count <= 0) return;
        manualMaterials
                .computeIfAbsent(listKey, k -> new LinkedHashMap<>())
                .merge(itemId, count, MaterialAmounts::add);
        savePersistence();
    }

    /** 设置某列表手动添加的材料数量（0 表示移除）并立即持久化 */
    public static void setManualMaterialCount(String listKey, String itemId, int count) {
        Map<String, Integer> map =
                manualMaterials.computeIfAbsent(listKey, k -> new LinkedHashMap<>());
        if (count <= 0) {
            map.remove(itemId);
            manuallyIgnored.remove(listKey + "|" + itemId);
            if (map.isEmpty()) manualMaterials.remove(listKey);
        } else {
            map.put(itemId, count);
        }
        savePersistence();
    }

    /** 把手动添加的数量从旧物品迁移到新物品（替换用） */
    public static void moveManualMaterial(String listKey, String oldItemId, String newItemId) {
        ensurePersistenceLoaded();
        Map<String, Integer> map = manualMaterials.get(listKey);
        if (map == null || oldItemId == null || newItemId == null || oldItemId.equals(newItemId))
            return;
        Integer count = map.remove(oldItemId);
        if (count == null || count <= 0) return;
        if (manuallyIgnored.remove(listKey + "|" + oldItemId))
            manuallyIgnored.add(listKey + "|" + newItemId);
        map.merge(newItemId, count, MaterialAmounts::add);
        savePersistence();
    }

    public static void removeManualMaterials(String listKey) {
        manualMaterials.remove(listKey);
        materialCountOverrides.remove(listKey);
        manuallyIgnored.removeIf(entry -> entry.startsWith(listKey + "|"));
        savePersistence();
    }

    /** 重命名列表/项目时迁移手动添加材料与数量修改数据 */
    public static void renameListData(String oldKey, String newKey) {
        if (oldKey == null || newKey == null || oldKey.equals(newKey)) return;
        Map<String, Integer> manual = manualMaterials.remove(oldKey);
        if (manual != null) manualMaterials.put(newKey, manual);
        for (String entry : Set.copyOf(manuallyIgnored)) {
            if (entry.startsWith(oldKey + "|")) {
                manuallyIgnored.remove(entry);
                manuallyIgnored.add(newKey + entry.substring(oldKey.length()));
            }
        }
        Map<String, Integer> overrides = materialCountOverrides.remove(oldKey);
        if (overrides != null) materialCountOverrides.put(newKey, overrides);
    }

    /**
     * 缓存从 txt 导入的材料列表，供 MaterialDetailScreen 加载时使用。
     */
    public static void cacheMaterialList(
            Path filePath, List<LitematicReader.MaterialEntry> materials) {
        importedMaterials.put(filePath, materials);
    }

    public static Map<Path, List<LitematicReader.MaterialEntry>> getImportedMaterials() {
        return importedMaterials;
    }

    public static Set<Item> getIgnoredForPath(Path path) {
        ensurePersistenceLoaded();
        return ignoredItems.computeIfAbsent(path, k -> new HashSet<>());
    }

    public static Set<Item> getPinnedForPath(Path path) {
        ensurePersistenceLoaded();
        return pinnedItems.computeIfAbsent(path, k -> new HashSet<>());
    }

    /** 获取指定路径的已忽略精确物品集合（按精确ID） */
    public static Set<String> getExactIgnoredForPath(Path path) {
        ensurePersistenceLoaded();
        return exactIgnoredItems.computeIfAbsent(path, k -> new HashSet<>());
    }

    /** 获取指定路径的置顶精确物品集合（按精确ID） */
    public static Set<String> getExactPinnedForPath(Path path) {
        ensurePersistenceLoaded();
        return exactPinnedItems.computeIfAbsent(path, k -> new HashSet<>());
    }

    public static int getRawRecipeDepth(String pathKey) {
        ensurePersistenceLoaded();
        Integer depth = rawMaterialDepth.get(pathKey);
        return depth != null ? depth : 5;
    }

    public static void setRawRecipeDepth(String pathKey, int depth) {
        rawMaterialDepth.put(pathKey, depth);
    }

    public static Map<String, Integer> countOverrides(String key) {
        return Collections.unmodifiableMap(materialCountOverrides.getOrDefault(key, Map.of()));
    }

    public static boolean isManualIgnored(String source, String item) {
        return manuallyIgnored.contains(source + "|" + item);
    }

    public static synchronized void ensurePersistenceLoaded() {
        if (switchingWorld) return;
        String worldId = getWorldId();
        if (worldId != null && (!persistenceLoaded || !worldId.equals(currentWorldId))) {
            switchToWorld(worldId);
        }
    }

    /** 仅在持有 MaterialDataStore 类锁、且旧世界数据已清空时调用。 */
    private static void loadPersistenceInternal(String worldId) {
        if (worldId == null) return;
        persistenceLoaded = true;
        currentWorldId = worldId;
        persistenceFile =
                FabricLoader.getInstance()
                        .getConfigDir()
                        .resolve("litematlist")
                        .resolve(PersistenceFiles.directoryName(worldId))
                        .resolve("persistence.json");

        if (Files.exists(persistenceFile)) {
            try (Reader reader =
                    new InputStreamReader(
                            new FileInputStream(persistenceFile.toFile()),
                            StandardCharsets.UTF_8)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                if (root == null) throw new IllegalArgumentException("存档为空");
                if (root.has("worldId")) {
                    String storedWorldId = root.get("worldId").getAsString();
                    if (!worldId.equals(storedWorldId)) {
                        LitematListMod.LOGGER.warn(
                                "[MaterialDataStore] 持久化文件世界标识不匹配，跳过加载: file={} expected={} actual={}",
                                persistenceFile,
                                worldId,
                                storedWorldId);
                        persistenceFile = null;
                        return;
                    }
                }

                JsonObject ignoredData = root.getAsJsonObject("ignored");
                if (ignoredData != null) {
                    for (var entry : ignoredData.entrySet()) {
                        Path path = Path.of(entry.getKey());
                        Set<Item> existing =
                                ignoredItems.computeIfAbsent(path, k -> new HashSet<>());
                        JsonObject itemsObj = entry.getValue().getAsJsonObject();
                        for (var itemEntry : itemsObj.entrySet()) {
                            String itemId = itemEntry.getKey();
                            Item item = ItemIds.find(itemId);
                            if (item != null) existing.add(item);
                        }
                    }
                }
                JsonObject replData = root.getAsJsonObject("replacements");
                if (replData != null) {
                    for (var entry : replData.entrySet()) {
                        Map<String, String> map = new HashMap<>();
                        JsonObject inner = entry.getValue().getAsJsonObject();
                        for (var e : inner.entrySet()) {
                            map.put(e.getKey(), e.getValue().getAsString());
                        }
                        replacements.put(entry.getKey(), map);
                    }
                }
                JsonObject exactReplData = root.getAsJsonObject("exactReplacements");
                if (exactReplData != null) {
                    for (var entry : exactReplData.entrySet()) {
                        Map<String, String> map = new HashMap<>();
                        JsonObject inner = entry.getValue().getAsJsonObject();
                        for (var e : inner.entrySet()) {
                            map.put(e.getKey(), e.getValue().getAsString());
                        }
                        exactReplacements.put(entry.getKey(), map);
                    }
                }

                JsonObject exactIgnData = root.getAsJsonObject("exactIgnored");
                if (exactIgnData != null) {
                    for (var entry : exactIgnData.entrySet()) {
                        Path path = Path.of(entry.getKey());
                        Set<String> existing =
                                exactIgnoredItems.computeIfAbsent(path, k -> new HashSet<>());
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) existing.add(e.getAsString());
                    }
                }

                JsonObject exactPinnedData = root.getAsJsonObject("exactPinned");
                if (exactPinnedData != null) {
                    for (var entry : exactPinnedData.entrySet()) {
                        Path path = Path.of(entry.getKey());
                        Set<String> existing =
                                exactPinnedItems.computeIfAbsent(path, k -> new HashSet<>());
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) existing.add(e.getAsString());
                    }
                }

                JsonArray entriesArr = root.getAsJsonArray("entries");
                if (entriesArr != null) {
                    for (JsonElement elem : entriesArr) {
                        JsonObject obj = elem.getAsJsonObject();
                        String name = obj.get("name").getAsString();
                        // 项目文件夹持久化时 path 为空串，必须还原为 null
                        String pathStr = obj.get("path").getAsString();
                        Path path =
                                pathStr.isEmpty() ? null : PathStorage.resolveStoredPath(pathStr);
                        if (pathStr.equals(SyncmaticaBridge.SYNC_PATH.toString())) {
                            path = SyncmaticaBridge.SYNC_PATH;
                        }
                        boolean pinned = obj.has("pinned") && obj.get("pinned").getAsBoolean();
                        boolean fromLitematica =
                                obj.has("fromLitematica")
                                        && obj.get("fromLitematica").getAsBoolean();
                        boolean isProject =
                                obj.has("isProject") && obj.get("isProject").getAsBoolean();
                        boolean manualList =
                                obj.has("manualList") && obj.get("manualList").getAsBoolean();
                        MaterialListScreen.LoadedEntry le =
                                MaterialListScreen.addEntryInternal(
                                        name, path, fromLitematica, pinned, isProject, manualList);
                        if (le != null) {
                            if (obj.has("projectId"))
                                le.projectId = obj.get("projectId").getAsString();
                            if (obj.has("isProject"))
                                le.isProject = obj.get("isProject").getAsBoolean();
                            if (obj.has("manualList"))
                                le.manualList = obj.get("manualList").getAsBoolean();
                            if (obj.has("hotkey")) le.hotkey = obj.get("hotkey").getAsString();
                            if (obj.has("uploaded"))
                                le.uploaded = obj.get("uploaded").getAsBoolean();
                        }
                    }
                }

                JsonArray stockingArr = root.getAsJsonArray("stockingRegions");
                if (stockingArr != null) {
                    StockingManager.loadFromJson(stockingArr);
                }

                JsonObject countOverrides = root.getAsJsonObject("materialCountOverrides");
                if (countOverrides != null) {
                    for (var listEntry : countOverrides.entrySet()) {
                        Map<String, Integer> items =
                                materialCountOverrides.computeIfAbsent(
                                        listEntry.getKey(), k -> new HashMap<>());
                        for (var itemEntry : listEntry.getValue().getAsJsonObject().entrySet()) {
                            items.put(itemEntry.getKey(), itemEntry.getValue().getAsInt());
                        }
                    }
                }

                JsonObject manualData = root.getAsJsonObject("manualMaterials");
                if (manualData != null) {
                    for (var listEntry : manualData.entrySet()) {
                        Map<String, Integer> items =
                                manualMaterials.computeIfAbsent(
                                        listEntry.getKey(), k -> new LinkedHashMap<>());
                        for (var itemEntry : listEntry.getValue().getAsJsonObject().entrySet()) {
                            items.put(itemEntry.getKey(), itemEntry.getValue().getAsInt());
                        }
                    }
                }

                JsonObject pinnedData = root.getAsJsonObject("pinnedItems");
                if (pinnedData != null) {
                    for (var entry : pinnedData.entrySet()) {
                        Path path = Path.of(entry.getKey());
                        Set<Item> existing =
                                pinnedItems.computeIfAbsent(path, k -> new HashSet<>());
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) {
                            Item item = ItemIds.find(e.getAsString());
                            if (item != null) existing.add(item);
                        }
                    }
                }

                JsonObject screenData = root.getAsJsonObject("screenSettings");
                if (screenData != null) {
                    if (screenData.has("hideNoMissing"))
                        persistedHideNoMissing = screenData.get("hideNoMissing").getAsBoolean();
                    if (screenData.has("allowPin"))
                        persistedAllowPin = screenData.get("allowPin").getAsBoolean();
                    if (screenData.has("detailSortMode"))
                        persistedDetailSortMode = screenData.get("detailSortMode").getAsString();
                    if (screenData.has("projectSortMode"))
                        persistedProjectSortMode = screenData.get("projectSortMode").getAsString();
                    if (screenData.has("hudVisible"))
                        persistedHudVisible = screenData.get("hudVisible").getAsBoolean();
                    if (screenData.has("hudX")) persistedHudX = screenData.get("hudX").getAsInt();
                    if (screenData.has("hudY")) persistedHudY = screenData.get("hudY").getAsInt();
                    if (screenData.has("hudFontSize"))
                        persistedHudFontSize =
                                Math.max(1, Math.min(32, screenData.get("hudFontSize").getAsInt()));
                    if (screenData.has("hudBgAlpha"))
                        persistedHudBgAlpha = screenData.get("hudBgAlpha").getAsInt();
                    if (screenData.has("hudMaxLines"))
                        persistedHudMaxLines = screenData.get("hudMaxLines").getAsInt();
                    if (screenData.has("hudFormat"))
                        persistedHudFormat = screenData.get("hudFormat").getAsString();
                    // 旧默认格式迁移为带 | 对齐基准的新默认格式
                    if ("[icon][name][item]([box],[stack])".equals(persistedHudFormat)) {
                        persistedHudFormat = "[icon][name]|[item]|([box],[stack])";
                    }
                    if (screenData.has("hudShowBox"))
                        persistedHudShowBox = screenData.get("hudShowBox").getAsBoolean();
                    if (screenData.has("hudShowGroup"))
                        persistedHudShowGroup = screenData.get("hudShowGroup").getAsBoolean();
                    if (screenData.has("hudUseRatio"))
                        persistedHudUseRatio = screenData.get("hudUseRatio").getAsBoolean();
                    if (screenData.has("hudRatioX"))
                        persistedHudRatioX = screenData.get("hudRatioX").getAsFloat();
                    if (screenData.has("hudRatioY"))
                        persistedHudRatioY = screenData.get("hudRatioY").getAsFloat();
                    if (screenData.has("hudAnchor"))
                        persistedHudAnchor = screenData.get("hudAnchor").getAsInt();
                }

                JsonObject rawMatData = root.getAsJsonObject("rawMaterials");
                if (rawMatData != null) {
                    for (var entry : rawMatData.entrySet()) {
                        List<RawMaterialEntry> list = new ArrayList<>();
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) {
                            JsonObject obj = e.getAsJsonObject();
                            String itemId = obj.get("itemId").getAsString();
                            int count = obj.get("count").getAsInt();
                            List<String> sources = new ArrayList<>();
                            if (obj.has("sources")) {
                                JsonArray srcArr = obj.getAsJsonArray("sources");
                                for (JsonElement s : srcArr) sources.add(s.getAsString());
                            }
                            list.add(new RawMaterialEntry(itemId, count, sources));
                        }
                        rawMaterials.put(entry.getKey(), list);
                    }
                }
                JsonObject rawRedunData = root.getAsJsonObject("rawMaterialRedundancy");
                if (rawRedunData != null) {
                    for (var entry : rawRedunData.entrySet()) {
                        List<RawMaterialEntry> list = new ArrayList<>();
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) {
                            JsonObject obj = e.getAsJsonObject();
                            String itemId = obj.get("itemId").getAsString();
                            int count = obj.get("count").getAsInt();
                            List<String> sources = new ArrayList<>();
                            if (obj.has("sources")) {
                                JsonArray srcArr = obj.getAsJsonArray("sources");
                                for (JsonElement s : srcArr) sources.add(s.getAsString());
                            }
                            list.add(new RawMaterialEntry(itemId, count, sources));
                        }
                        rawMaterialRedundancy.put(entry.getKey(), list);
                    }
                }
                JsonObject rawReplData = root.getAsJsonObject("rawMaterialReplacements");
                if (rawReplData != null) {
                    for (var entry : rawReplData.entrySet()) {
                        Map<String, String> map = new HashMap<>();
                        JsonObject inner = entry.getValue().getAsJsonObject();
                        for (var e : inner.entrySet()) {
                            map.put(e.getKey(), e.getValue().getAsString());
                        }
                        rawMaterialReplacements.put(entry.getKey(), map);
                    }
                }
                JsonObject rawIgnData = root.getAsJsonObject("rawMaterialIgnored");
                if (rawIgnData != null) {
                    for (var entry : rawIgnData.entrySet()) {
                        Set<String> set = new HashSet<>();
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) set.add(e.getAsString());
                        rawMaterialIgnored.put(entry.getKey(), set);
                    }
                }
                JsonObject rawSrcIgnData = root.getAsJsonObject("rawMaterialSourceIgnored");
                if (rawSrcIgnData != null) {
                    for (var entry : rawSrcIgnData.entrySet()) {
                        Set<String> set = new HashSet<>();
                        JsonArray arr = entry.getValue().getAsJsonArray();
                        for (JsonElement e : arr) set.add(e.getAsString());
                        rawMaterialSourceIgnored.put(entry.getKey(), set);
                    }
                }
                JsonObject rawDepthData = root.getAsJsonObject("rawMaterialDepth");
                if (rawDepthData != null) {
                    for (var entry : rawDepthData.entrySet()) {
                        rawMaterialDepth.put(entry.getKey(), entry.getValue().getAsInt());
                    }
                }
                JsonArray ignoredManual = root.getAsJsonArray("ignoredManual");
                if (ignoredManual != null) {
                    for (JsonElement entry : ignoredManual)
                        manuallyIgnored.add(entry.getAsString());
                }
                if (root.has("playerControlPlusUploaded")) {
                    String selected = root.get("playerControlPlusUploaded").getAsString();
                    var source =
                            UploadSelection.find(selected, MaterialListScreen.getLoadedEntries());
                    if (source != null) playerControlPlusUploaded = UploadSelection.key(source);
                }
                if (root.has("existingUploadedRegionId")) {
                    existingUploadedRegionId = root.get("existingUploadedRegionId").getAsString();
                }
                // 树状图缩放档位（按世界保存，退出存档/重启客户端后恢复）
                if (root.has("treeZoomPercent")) {
                    RawMaterialScreen.setTreeZoomPercent(root.get("treeZoomPercent").getAsInt());
                }

            } catch (Exception e) {
                LitematListMod.LOGGER.error("读取材料数据失败，保留原文件 {}", persistenceFile, e);
                clearWorldData();
                if (e instanceof IOException || e instanceof JsonIOException) {
                    persistenceFile = null;
                } else {
                    try {
                        Path backup = PersistenceFiles.backup(persistenceFile);
                        LitematListMod.LOGGER.warn("损坏的材料数据已备份到 {}", backup);
                    } catch (IOException backupError) {
                        LitematListMod.LOGGER.error(
                                "无法备份材料数据，本次会话暂停写入 {}", persistenceFile, backupError);
                        persistenceFile = null;
                    }
                }
            }
        }
    }

    public static synchronized void switchToWorld(String newWorldId) {
        // 已经是目标世界：避免 JOIN 事件与 tick 并发时重复“保存 -> 清空 -> 加载”
        if (newWorldId != null && persistenceLoaded && newWorldId.equals(currentWorldId)) {
            return;
        }
        if (switchingWorld) {
            return;
        }
        if (newWorldId == null && currentWorldId == null) {
            return;
        }
        switchingWorld = true;
        try {
            if (currentWorldId != null) savePersistence();
            clearWorldData();
            persistenceLoaded = false;
            persistenceFile = null;
            currentWorldId = null;
            if (newWorldId != null) loadPersistenceInternal(newWorldId);
        } finally {
            switchingWorld = false;
        }
    }

    private static void clearWorldData() {
        synchronized (MaterialListScreen.class) {
            MaterialListScreen.clearLoadedEntries();
        }
        ignoredItems.clear();
        replacements.clear();
        pinnedItems.clear();
        exactIgnoredItems.clear();
        exactPinnedItems.clear();
        exactReplacements.clear();
        importedMaterials.clear();
        materialCountOverrides.clear();
        manualMaterials.clear();
        StockingManager.clearAll();
        reorderedItems.clear();
        rawMaterials.clear();
        rawMaterialRedundancy.clear();
        rawMaterialReplacements.clear();
        rawMaterialIgnored.clear();
        rawMaterialSourceIgnored.clear();
        rawMaterialDepth.clear();
        playerControlPlusUploaded = null;
        playerControlPlusMaterialList = null;
        manuallyIgnored.clear();
        existingUploadedRegionId = null;
        // 上传区域：清除上一世界注入到 Litematica 的材料列表，避免跨存档残留
        MaterialListInjector.clearInjection();
        // 树状图缩放档位回到默认，随后由新世界持久化数据覆盖
        RawMaterialScreen.clearWorldState();
        // HUD 开关状态随持久化保存：新世界有记录时由其恢复，无记录时沿用当前开关，
        // 避免上传区域没有列表时每次进世界都要重新打开 HUD
        MaterialListHudRenderer.clearHudItems();
        LitematListMod.clearEntryHotkeyCache();
        replacementSnapshot = null;
        MaterialListInjector.invalidateCaches();
    }

    /** 保存所有持久化数据（忽略、替换、条目列表） */
    public static synchronized void savePersistence() {
        if (persistenceFile == null) return;
        // 忽略/替换等设置变化后，备货区域的“已有”缓存需要重算
        StockingManager.invalidateCache();
        try {
            JsonObject root = new JsonObject();
            if (currentWorldId != null) {
                root.addProperty("worldId", currentWorldId);
            }

            JsonObject ignoredData = new JsonObject();
            for (var entry : ignoredItems.entrySet()) {
                JsonObject items = new JsonObject();
                for (Item item : entry.getValue()) {
                    String id = ItemIds.key(item);
                    if (id != null) items.addProperty(id, "");
                }
                ignoredData.add(entry.getKey().toString(), items);
            }
            root.add("ignored", ignoredData);

            JsonObject replData = new JsonObject();
            for (var entry : replacements.entrySet()) {
                JsonObject inner = new JsonObject();
                for (var e : entry.getValue().entrySet()) {
                    inner.addProperty(e.getKey(), e.getValue());
                }
                replData.add(entry.getKey(), inner);
            }
            root.add("replacements", replData);

            // exactReplacements（精确物品替换）
            JsonObject exactReplData = new JsonObject();
            for (var entry : exactReplacements.entrySet()) {
                JsonObject inner = new JsonObject();
                for (var e : entry.getValue().entrySet()) {
                    inner.addProperty(e.getKey(), e.getValue());
                }
                exactReplData.add(entry.getKey(), inner);
            }
            root.add("exactReplacements", exactReplData);

            // exactIgnored（精确物品忽略）
            JsonObject exactIgnData = new JsonObject();
            for (var entry : exactIgnoredItems.entrySet()) {
                JsonArray arr = new JsonArray();
                for (String s : entry.getValue()) arr.add(s);
                exactIgnData.add(entry.getKey().toString(), arr);
            }
            root.add("exactIgnored", exactIgnData);

            // exactPinned（精确物品置顶）
            JsonObject exactPinnedData = new JsonObject();
            for (var entry : exactPinnedItems.entrySet()) {
                JsonArray arr = new JsonArray();
                for (String s : entry.getValue()) arr.add(s);
                exactPinnedData.add(entry.getKey().toString(), arr);
            }
            root.add("exactPinned", exactPinnedData);

            JsonArray entriesArr = new JsonArray();
            for (MaterialListScreen.LoadedEntry le : MaterialListScreen.getLoadedEntries()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("name", le.name());
                obj.addProperty(
                        "path",
                        SyncmaticaBridge.isSyncPath(le.filePath())
                                ? le.filePath().toString()
                                : PathStorage.toStoredPath(le.filePath()));
                obj.addProperty("pinned", le.pinned);
                obj.addProperty("fromLitematica", le.fromLitematica());
                if (le.projectId != null) obj.addProperty("projectId", le.projectId);
                if (le.isProject) obj.addProperty("isProject", true);
                if (le.manualList) obj.addProperty("manualList", true);
                if (le.hotkey != null && !le.hotkey.isEmpty()) obj.addProperty("hotkey", le.hotkey);
                if (le.uploaded) obj.addProperty("uploaded", true);
                entriesArr.add(obj);
            }
            root.add("entries", entriesArr);

            root.add("stockingRegions", StockingManager.toJson());

            JsonObject countOverrides = new JsonObject();
            for (var listEntry : materialCountOverrides.entrySet()) {
                JsonObject items = new JsonObject();
                for (var itemEntry : listEntry.getValue().entrySet()) {
                    items.addProperty(itemEntry.getKey(), itemEntry.getValue());
                }
                countOverrides.add(listEntry.getKey(), items);
            }
            root.add("materialCountOverrides", countOverrides);

            JsonObject manualData = new JsonObject();
            for (var listEntry : manualMaterials.entrySet()) {
                JsonObject items = new JsonObject();
                for (var itemEntry : listEntry.getValue().entrySet()) {
                    items.addProperty(itemEntry.getKey(), itemEntry.getValue());
                }
                manualData.add(listEntry.getKey(), items);
            }
            root.add("manualMaterials", manualData);
            root.add("ignoredManual", GSON.toJsonTree(manuallyIgnored));

            // pinnedItems（材料清单中的置顶物品）
            JsonObject pinnedData = new JsonObject();
            for (var entry : pinnedItems.entrySet()) {
                JsonArray arr = new JsonArray();
                for (Item item : entry.getValue()) {
                    String id = ItemIds.key(item);
                    if (id != null) arr.add(id);
                }
                if (arr.size() > 0) {
                    pinnedData.add(entry.getKey().toString(), arr);
                }
            }
            root.add("pinnedItems", pinnedData);

            JsonObject rawMatData = new JsonObject();
            for (var entry : rawMaterials.entrySet()) {
                JsonArray arr = new JsonArray();
                for (RawMaterialEntry rme : entry.getValue()) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("itemId", rme.itemId());
                    obj.addProperty("count", rme.count());
                    JsonArray srcArr = new JsonArray();
                    for (String s : rme.sources()) srcArr.add(s);
                    obj.add("sources", srcArr);
                    arr.add(obj);
                }
                rawMatData.add(entry.getKey(), arr);
            }
            root.add("rawMaterials", rawMatData);

            JsonObject rawRedunData = new JsonObject();
            for (var entry : rawMaterialRedundancy.entrySet()) {
                JsonArray arr = new JsonArray();
                for (RawMaterialEntry rme : entry.getValue()) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("itemId", rme.itemId());
                    obj.addProperty("count", rme.count());
                    JsonArray srcArr = new JsonArray();
                    for (String s : rme.sources()) srcArr.add(s);
                    obj.add("sources", srcArr);
                    arr.add(obj);
                }
                rawRedunData.add(entry.getKey(), arr);
            }
            root.add("rawMaterialRedundancy", rawRedunData);

            JsonObject rawReplData = new JsonObject();
            for (var entry : rawMaterialReplacements.entrySet()) {
                JsonObject inner = new JsonObject();
                for (var e : entry.getValue().entrySet()) {
                    inner.addProperty(e.getKey(), e.getValue());
                }
                rawReplData.add(entry.getKey(), inner);
            }
            root.add("rawMaterialReplacements", rawReplData);

            JsonObject rawIgnData = new JsonObject();
            for (var entry : rawMaterialIgnored.entrySet()) {
                JsonArray arr = new JsonArray();
                for (String s : entry.getValue()) arr.add(s);
                rawIgnData.add(entry.getKey(), arr);
            }
            root.add("rawMaterialIgnored", rawIgnData);

            JsonObject rawSrcIgnData = new JsonObject();
            for (var entry : rawMaterialSourceIgnored.entrySet()) {
                JsonArray arr = new JsonArray();
                for (String s : entry.getValue()) arr.add(s);
                rawSrcIgnData.add(entry.getKey(), arr);
            }
            root.add("rawMaterialSourceIgnored", rawSrcIgnData);

            JsonObject rawDepthData = new JsonObject();
            for (var entry : rawMaterialDepth.entrySet()) {
                rawDepthData.addProperty(entry.getKey(), entry.getValue());
            }
            root.add("rawMaterialDepth", rawDepthData);

            if (playerControlPlusUploaded != null) {
                root.addProperty("playerControlPlusUploaded", playerControlPlusUploaded);
            }
            if (existingUploadedRegionId != null) {
                root.addProperty("existingUploadedRegionId", existingUploadedRegionId);
            }
            // 树状图缩放档位（随世界持久化）
            root.addProperty("treeZoomPercent", RawMaterialScreen.getTreeZoomPercent());

            JsonObject screenData = new JsonObject();
            screenData.addProperty("hideNoMissing", persistedHideNoMissing);
            screenData.addProperty("allowPin", persistedAllowPin);
            screenData.addProperty("detailSortMode", persistedDetailSortMode);
            screenData.addProperty("projectSortMode", persistedProjectSortMode);
            screenData.addProperty("hudVisible", persistedHudVisible);
            screenData.addProperty("hudX", persistedHudX);
            screenData.addProperty("hudY", persistedHudY);
            screenData.addProperty("hudFontSize", persistedHudFontSize);
            screenData.addProperty("hudBgAlpha", persistedHudBgAlpha);
            screenData.addProperty("hudMaxLines", persistedHudMaxLines);
            screenData.addProperty("hudFormat", persistedHudFormat);
            screenData.addProperty("hudShowBox", persistedHudShowBox);
            screenData.addProperty("hudShowGroup", persistedHudShowGroup);
            screenData.addProperty("hudUseRatio", persistedHudUseRatio);
            screenData.addProperty("hudRatioX", persistedHudRatioX);
            screenData.addProperty("hudRatioY", persistedHudRatioY);
            screenData.addProperty("hudAnchor", persistedHudAnchor);
            root.add("screenSettings", screenData);

            PersistenceFiles.save(persistenceFile, writer -> GSON.toJson(root, writer));
        } catch (Exception e) {
            LitematListMod.LOGGER.error("保存材料数据失败 {}", persistenceFile, e);
        }
    }

    public static Item getReplacement(Path filePath, Item original) {
        ensurePersistenceLoaded();
        String pathKey = filePath.toString();
        Map<String, String> fileReplacements = replacements.get(pathKey);
        if (fileReplacements == null) return original;
        String origId = ItemIds.key(original);
        if (origId == null) return original;
        String replId = fileReplacements.get(origId);
        if (replId == null) return original;
        Item replacement = ItemIds.find(replId);
        return replacement == null ? original : replacement;
    }

    /** 获取指定路径的精确物品替换映射（精确ID -> 物品ID） */
    public static Map<String, String> getExactReplacementsForPath(Path filePath) {
        ensurePersistenceLoaded();
        Map<String, String> map = exactReplacements.get(filePath.toString());
        return map == null ? Collections.emptyMap() : map;
    }

    /** 设置替换映射（供外部如 ProjectSummaryScreen 调用） */
    public static void setReplacement(Path filePath, Item original, Item replacement) {
        ensurePersistenceLoaded();
        String pathKey = filePath.toString();
        Map<String, String> fileReplacements =
                replacements.computeIfAbsent(pathKey, k -> new HashMap<>());
        String origId = ItemIds.key(original);
        String newId = ItemIds.key(replacement);
        if (origId != null && newId != null) {
            fileReplacements.put(origId, newId);
        }
    }

    /** 移除替换映射（供外部如 ProjectSummaryScreen 调用） */
    public static void removeReplacement(Path filePath, Item original) {
        ensurePersistenceLoaded();
        String pathKey = filePath.toString();
        Map<String, String> fileReplacements = replacements.get(pathKey);
        if (fileReplacements != null) {
            String origId = ItemIds.key(original);
            if (origId != null) {
                fileReplacements.remove(origId);
                if (fileReplacements.isEmpty()) {
                    replacements.remove(pathKey);
                }
            }
        }
    }

    public static void initPersistence() {
        ensurePersistenceLoaded();
    }

    /** 清理指定路径的持久化数据（替换映射和忽略物品） */
    public static void cleanupPathData(Path filePath) {
        ensurePersistenceLoaded();
        String pathKey = filePath.toString();
        replacements.remove(pathKey);
        exactReplacements.remove(pathKey);
        ignoredItems.remove(filePath);
        exactIgnoredItems.remove(filePath);
        exactPinnedItems.remove(filePath);
        importedMaterials.remove(filePath);
        pinnedItems.remove(filePath);
        reorderedItems.remove(filePath);
        manualMaterials.remove(pathKey);
        materialCountOverrides.remove(pathKey);
        rawMaterials.remove(pathKey);
        rawMaterialRedundancy.remove(pathKey);
        rawMaterialReplacements.remove(pathKey);
        rawMaterialIgnored.remove(pathKey);
        rawMaterialSourceIgnored.remove(pathKey);
        rawMaterialDepth.remove(pathKey);
    }

    static final Map<Path, List<Item>> reorderedItems = new HashMap<>();
    static final Map<Path, Set<Item>> pinnedItems = new HashMap<>();
    static final Map<Path, Set<String>> exactPinnedItems = new HashMap<>();

    public static void onPathRenamed(Path oldPath, Path newPath) {
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
    }

    /**
     * 「同步投影渲染层」替换内容快照。
     * 开关 关→开 时保存（此后玩家可正常替换）；开→关 时恢复，丢弃开启期间的替换更改。
     */
    private record ReplacementSnapshot(
            Map<String, Map<String, String>> detail, Map<String, Map<String, String>> raw) {}

    private static ReplacementSnapshot replacementSnapshot = null;

    /** 保存所有「从投影同步」条目的替换内容快照（开关 关→开 时调用） */
    public static void snapshotReplacementsForLitematicaEntries() {
        ensurePersistenceLoaded();
        Map<String, Map<String, String>> detail = new HashMap<>();
        Map<String, Map<String, String>> raw = new HashMap<>();
        for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
            if (!e.fromLitematica() || e.filePath() == null) continue;
            String key = e.filePath().toString();
            Map<String, String> d = replacements.get(key);
            if (d != null) detail.put(key, new HashMap<>(d));
            Map<String, String> r = rawMaterialReplacements.get(key);
            if (r != null) raw.put(key, new HashMap<>(r));
        }
        replacementSnapshot = new ReplacementSnapshot(detail, raw);
    }

    /** 恢复「从投影同步」条目的替换内容快照，丢弃开启期间的替换更改（开关 开→关 时调用） */
    public static void restoreReplacementsSnapshot() {
        if (replacementSnapshot == null) {
            return;
        }
        ensurePersistenceLoaded();
        for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
            if (!e.fromLitematica() || e.filePath() == null) continue;
            String key = e.filePath().toString();
            Map<String, String> d = replacementSnapshot.detail().get(key);
            if (d != null) {
                replacements.put(key, new HashMap<>(d));
            } else {
                replacements.remove(key);
            }
            Map<String, String> r = replacementSnapshot.raw().get(key);
            if (r != null) {
                rawMaterialReplacements.put(key, new HashMap<>(r));
            } else {
                rawMaterialReplacements.remove(key);
            }
        }
        replacementSnapshot = null;
        savePersistence();
    }
}
