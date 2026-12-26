package com.litematlist.stocking;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialDetailScreen;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.schematic.LitematicaBridge;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.selection.SelectionManager;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import fi.dy.masa.malilib.util.InventoryUtils;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//#elseif MC >= 260102
//$$ import net.minecraft.core.Holder;
//#endif
//#if MC != 11701
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
import net.minecraft.nbt.CompoundTag;
//#if MC >= 12101
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
//#endif
import net.minecraft.nbt.TagParser;
//#if MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif
//#if MC >= 12101
import net.minecraft.resources.RegistryOps;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#endif
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

//#if MC < 260102
/**
 * 备货区域管理器：同步投影选区、读取箱子追踪缓存、维护绑定关系与“已有”数量缓存。
 * 仅 1.21.10 启用。
 */
//#else
//$$ /**
 //$$ * 备货区域管理器：同步投影选区、读取箱子追踪缓存、维护绑定关系与“已有”数量缓存。
 //$$ */
//#endif
public final class StockingManager {

    public static final List<StockingRegion> REGIONS = new ArrayList<>();

    private static final Map<String, Map<Item, Integer>> NORMAL_CACHE = new HashMap<>();
    private static final Map<String, List<ExactAgg>> EXACT_CACHE = new HashMap<>();
    private static boolean cacheDirty = true;

    private static final Map<String, IKeybind> HOTKEY_CACHE = new HashMap<>();
    private static final Map<String, String> HOTKEY_SRC = new HashMap<>();

    private record ExactAgg(ItemStack stack, int count) {}

    public record SyncResult(
            boolean success,
            String messageKey,
            int containerCount,
            int itemKinds,
            StockingRegion region) {
        static SyncResult error(String key) {
            return new SyncResult(false, key, 0, 0, null);
        }
    }

    private StockingManager() {}

    public static SyncResult syncCurrentSelection() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return SyncResult.error("litematlist.message.stocking_no_world");
        if (!LitematicaBridge.isAvailable())
            return SyncResult.error("litematlist.message.stocking_no_litematica");

        AreaSelection selection;
        try {
            SelectionManager manager = DataManager.getSelectionManager();
            selection = manager.getCurrentSelection();
            if (selection == null || selection.getAllSubRegionBoxes().isEmpty()) {
                try {
                    Method simpleMethod =
                            SelectionManager.class.getDeclaredMethod("getSimpleSelection");
                    simpleMethod.setAccessible(true);
                    AreaSelection simple = (AreaSelection) simpleMethod.invoke(manager);
                    if (simple != null && !simple.getAllSubRegionBoxes().isEmpty())
                        selection = simple;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[Stocking] 读取投影选区失败: {}", t.toString());
            return SyncResult.error("litematlist.message.stocking_no_selection");
        }
        if (selection == null) return SyncResult.error("litematlist.message.stocking_no_selection");

        List<Box> boxes = selection.getAllSubRegionBoxes();
        if (boxes == null || boxes.isEmpty())
            return SyncResult.error("litematlist.message.stocking_no_selection");

        StockingSelection selected = new StockingSelection();
        for (Box box : boxes) {
            BlockPos p1 = box.getPos1();
            BlockPos p2 = box.getPos2();
            if (p1 == null || p2 == null) continue;
            selected.add(p1.getX(), p1.getY(), p1.getZ(), p2.getX(), p2.getY(), p2.getZ());
        }
        StockingSelection.Bounds bounds = selected.envelope();
        if (bounds == null) return SyncResult.error("litematlist.message.stocking_no_selection");

        if (!ChestTrackerBridge.isAvailable())
            return SyncResult.error("litematlist.message.stocking_no_chesttracker");

//#if MC < 12111
        String dimension = client.level.dimension().location().toString();
//#else
        //$$ String dimension = client.level.dimension().identifier().toString();
//#endif
        StockingRegion region =
                new StockingRegion(
                        UUID.randomUUID().toString(),
                        "",
                        dimension,
                        bounds.minX(),
                        bounds.minY(),
                        bounds.minZ(),
                        bounds.maxX(),
                        bounds.maxY(),
                        bounds.maxZ());
        region.name = uniqueName(regionBaseName(region));

        LinkedHashMap<Item, Integer> normal = new LinkedHashMap<>();
        LinkedHashMap<String, ExactAgg> exact = new LinkedHashMap<>();
        int usedContainers = 0;

        for (ChestTrackerBridge.ContainerMemory memory :
                ChestTrackerBridge.getMemories(dimension)) {
            String typeKey;
            boolean inRegion;
            if (memory.entityId() != null || memory.entityUuid() != null) {
                Entity entity = resolveEntity(client, memory.entityId(), memory.entityUuid());
                // 移动容器以实时位置为准，历史位置可能已经过时。
                if (entity == null) continue;
                typeKey = entityTypeKey(entity);
                inRegion = contains(selected, entity.blockPosition());
            } else {
                if (memory.block() == null) {
                    // 旧版箱子追踪（1.1.x）不记录容器类型，按普通箱子处理
                    if (!memory.legacy()) continue;
                    typeKey = "chest";
                    inRegion = contains(selected, memory.root());
                } else {
                    typeKey = blockTypeKey(memory.block(), !memory.otherPositions().isEmpty());
                    inRegion = contains(selected, memory.root());
                    if (!inRegion) {
                        for (BlockPos other : memory.otherPositions()) {
                            if (contains(selected, other)) {
                                inRegion = true;
                                break;
                            }
                        }
                    }
                }
            }
            if (!inRegion || typeKey == null || !Configs.Statistics.enabled(typeKey)) continue;

            usedContainers++;
            for (ItemStack stack : memory.items()) {
                // 递归展开潜影盒/收纳袋（含多层收纳袋）内容
                addStackDeep(normal, exact, stack, 0);
            }
        }

        if (usedContainers == 0 || (normal.isEmpty() && exact.isEmpty())) {
            return SyncResult.error("litematlist.message.stocking_no_containers");
        }

        for (Map.Entry<Item, Integer> entry : normal.entrySet()) {
            region.materials.add(
                    new LitematicReader.MaterialEntry(
                            entry.getKey(),
//#if MC >= 12104 && MC < 260102
                            entry.getKey().getName().getString(),
//#elseif MC < 12104
                            //$$ entry.getKey().getDescription().getString(),
//#else
                            //$$ entry.getKey().getName(new ItemStack(entry.getKey())).getString(),
//#endif
                            entry.getValue(),
                            0,
                            null,
                            LitematicReader.MaterialEntry.CATEGORY_CONTAINER));
        }
        for (Map.Entry<String, ExactAgg> entry : exact.entrySet()) {
            ExactAgg agg = entry.getValue();
            region.materials.add(
                    new LitematicReader.MaterialEntry(
                            agg.stack().getItem(),
                            entry.getKey(),
                            agg.count(),
                            0,
                            agg.stack(),
                            LitematicReader.MaterialEntry.CATEGORY_CONTAINER));
        }

        REGIONS.add(region);
        sortRegions();
        cacheDirty = true;
        save();

        return new SyncResult(
                true,
                "litematlist.message.stocking_sync_success",
                usedContainers,
                region.materials.size(),
                region);
    }

    /** 将当前玩家背包（含快捷栏、盔甲与副手）快照为一个备货区域。 */
    public static SyncResult cachePlayerInventory() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return SyncResult.error("litematlist.message.stocking_no_world");
        if (client.player == null)
            return SyncResult.error("litematlist.message.stocking_no_player");

//#if MC < 12111
        String dimension = client.level.dimension().location().toString();
//#else
        //$$ String dimension = client.level.dimension().identifier().toString();
//#endif
        BlockPos pos = client.player.blockPosition();
        StockingRegion region =
                new StockingRegion(
                        UUID.randomUUID().toString(),
                        "",
                        dimension,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        pos.getX(),
                        pos.getY(),
                        pos.getZ());
        region.name = uniqueName(backpackBaseName());

        LinkedHashMap<Item, Integer> normal = new LinkedHashMap<>();
        LinkedHashMap<String, ExactAgg> exact = new LinkedHashMap<>();
        int usedSlots = 0;

        for (int slot = 0; slot < client.player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            usedSlots++;
//#if MC < 260102
            // 递归统计容器内容（潜影盒、收纳袋），副手槽位同样包含在 size() 内
//#else
            //$$ // 递归统计容器内容（潜影盒、收纳袋），副手槽位同样包含在 getContainerSize() 内
//#endif
            addStackDeep(normal, exact, stack, 0);
        }

        if (normal.isEmpty() && exact.isEmpty()) {
            return SyncResult.error("litematlist.message.stocking_backpack_empty");
        }

        for (Map.Entry<Item, Integer> entry : normal.entrySet()) {
            region.materials.add(
                    new LitematicReader.MaterialEntry(
                            entry.getKey(),
//#if MC >= 12104 && MC < 260102
                            entry.getKey().getName().getString(),
//#elseif MC < 12104
                            //$$ entry.getKey().getDescription().getString(),
//#else
                            //$$ entry.getKey().getName(new ItemStack(entry.getKey())).getString(),
//#endif
                            entry.getValue(),
                            0,
                            null,
                            LitematicReader.MaterialEntry.CATEGORY_CONTAINER));
        }
        for (Map.Entry<String, ExactAgg> entry : exact.entrySet()) {
            ExactAgg agg = entry.getValue();
            region.materials.add(
                    new LitematicReader.MaterialEntry(
                            agg.stack().getItem(),
                            entry.getKey(),
                            agg.count(),
                            0,
                            agg.stack(),
                            LitematicReader.MaterialEntry.CATEGORY_CONTAINER));
        }

        REGIONS.add(region);
        sortRegions();
        cacheDirty = true;
        save();

        return new SyncResult(
                true,
                "litematlist.message.stocking_backpack_success",
                usedSlots,
                region.materials.size(),
                region);
    }

    private static boolean contains(StockingSelection selection, BlockPos pos) {
        return selection.contains(pos.getX(), pos.getY(), pos.getZ());
    }

    private static Entity resolveEntity(Minecraft client, Integer entityId, UUID entityUuid) {
        if (client.level == null) return null;
        Entity byId = entityId == null ? null : client.level.getEntity(entityId);
        return StockingEntityLookup.resolve(
                byId, entityUuid, client.level.entitiesForRendering(), Entity::getUUID);
    }

    /** 统计物品本身，并递归展开其中的潜影盒/收纳袋内容 */
    private static void addStackDeep(
            LinkedHashMap<Item, Integer> normal,
            LinkedHashMap<String, ExactAgg> exact,
            ItemStack stack,
            int depth) {
        if (stack == null || stack.isEmpty()) return;
        addStack(normal, exact, stack);
        if (depth >= 8) return;

        if (InventoryUtils.shulkerBoxHasItems(stack)) {
            for (ItemStack stored : InventoryUtils.getStoredItems(stack)) {
                addStackDeep(normal, exact, stored, depth + 1);
//#if MC >= 12101
            }
        }
        if (InventoryUtils.bundleHasItems(stack)) {
            for (ItemStack stored : InventoryUtils.getBundleItems(stack)) {
                addStackDeep(normal, exact, stored, depth + 1);
//#endif
            }
        }
    }

    private static void addStack(
            LinkedHashMap<Item, Integer> normal,
            LinkedHashMap<String, ExactAgg> exact,
            ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        ItemStack one = stack.copy();
        one.setCount(1);
        ItemStack plain = new ItemStack(stack.getItem(), 1);
//#if MC >= 12101
        if (ItemStack.isSameItemSameComponents(one, plain)) {
//#else
        //$$ if (ItemStack.isSameItemSameTags(one, plain)) {
//#endif
            normal.merge(stack.getItem(), stack.getCount(), Integer::sum);
            return;
        }
//#if MC >= 12101
        String key = itemId(stack.getItem()) + "|" + stack.getComponents();
//#else
        //$$ String key = itemId(stack.getItem()) + "|" + String.valueOf(stack.getTag());
//#endif
        ExactAgg existing = exact.get(key);
        if (existing == null) {
            exact.put(key, new ExactAgg(one, stack.getCount()));
        } else {
            exact.put(key, new ExactAgg(existing.stack(), existing.count() + stack.getCount()));
        }
    }

    private static String regionBaseName(StockingRegion region) {
        // 命名规则：[yyyy.MM.dd-H:mm:ss]--[坐标1]-[坐标2]
        String timestamp =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd-H:mm:ss"));
        return "["
                + timestamp
                + "]--["
                + region.minX
                + ","
                + region.minY
                + ","
                + region.minZ
                + "]-["
                + region.maxX
                + ","
                + region.maxY
                + ","
                + region.maxZ
                + "]";
    }

    private static String backpackBaseName() {
        // 命名规则：backpack-yyyy.MM.dd--HH:mm:ss
        String timestamp =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd--HH:mm:ss"));
        return "backpack-" + timestamp;
    }

    private static String uniqueName(String base) {
        String name = base;
        int suffix = 2;
        while (hasRegionName(name)) {
            name = base + " (" + suffix + ")";
            suffix++;
        }
        return name;
    }

    private static boolean hasRegionName(String name) {
        for (StockingRegion region : REGIONS) {
            if (region.name.equals(name)) return true;
        }
        return false;
    }

    private static String blockTypeKey(Block block, boolean large) {
//#if MC < 12111
        ResourceLocation id = blockId(block);
//#else
        //$$ Identifier id = blockId(block);
//#endif
        if (!"minecraft".equals(id.getNamespace())) return null;
        String path = id.getPath();
        if (path.equals("chest")) return large ? "largeChest" : "chest";
        if (path.equals("trapped_chest")) return large ? "largeTrappedChest" : "trappedChest";
        if (path.contains("copper_chest")) return large ? "largeCopperChest" : "copperChest";
        if (path.equals("shulker_box") || path.endsWith("_shulker_box")) return "shulkerBox";
        return switch (path) {
            case "furnace" -> "furnace";
            case "smoker" -> "smoker";
            case "blast_furnace" -> "blastFurnace";
            case "brewing_stand" -> "brewingStand";
            case "dispenser" -> "dispenser";
            case "dropper" -> "dropper";
            case "hopper" -> "hopper";
            case "crafter" -> "crafter";
            case "barrel" -> "barrel";
            case "decorated_pot" -> "decoratedPot";
            case "flower_pot" -> "flowerPot";
            case "chiseled_bookshelf" -> "chiseledBookshelf";
            case "lectern" -> "lectern";
            case "shelf" -> "shelf";
            case "jukebox" -> "jukebox";
            case "end_portal_frame" -> "endPortalFrame";
            case "respawn_anchor" -> "respawnAnchor";
            case "cauldron" -> "cauldron";
            default -> null;
        };
    }

    private static String entityTypeKey(Entity entity) {
//#if MC < 12111
        ResourceLocation id = entityTypeId(entity);
//#else
        //$$ Identifier id = entityTypeId(entity);
//#endif
        if (!"minecraft".equals(id.getNamespace())) return null;
        String path = id.getPath();
        if (path.equals("chest_minecart")) return "chestMinecart";
        if (path.equals("hopper_minecart")) return "hopperMinecart";
        if (path.equals("chest_boat") || path.endsWith("_chest_boat")) return "chestBoat";
        if (path.equals("donkey") || path.equals("mule")) return "donkeyWithChest";
        if (path.equals("llama") || path.equals("trader_llama")) return "llamaWithChest";
        if (path.equals("armor_stand")) return "armorStandArmor";
        if (path.equals("item_frame")) return "itemFrame";
        if (path.equals("glow_item_frame")) return "glowItemFrame";
        return null;
    }

    public static void bind(StockingRegion region, MaterialListScreen.LoadedEntry target) {
        if (target.isProject()) {
            region.boundProject = target.name();
            region.boundPath = null;
        } else if (target.filePath() != null) {
            region.boundPath = target.filePath().toString();
            region.boundProject = null;
        } else {
            return;
        }
        cacheDirty = true;
        save();
    }

    public static void unbind(StockingRegion region) {
        region.boundPath = null;
        region.boundProject = null;
        cacheDirty = true;
        save();
    }

    public static void unbindForPath(Path path) {
        String key = path == null ? null : path.toString();
        if (key == null) return;
        for (StockingRegion region : REGIONS) {
            if (key.equals(region.boundPath)) {
                region.boundPath = null;
                region.boundProject = null;
            }
        }
        cacheDirty = true;
        save();
    }

    public static void unbindForProject(
            String projectName, List<MaterialListScreen.LoadedEntry> children) {
        for (StockingRegion region : REGIONS) {
            boolean projectBound = projectName.equals(region.boundProject);
            boolean childBound = false;
            if (region.boundPath != null && children != null) {
                for (MaterialListScreen.LoadedEntry child : children) {
                    if (child.filePath() != null
                            && region.boundPath.equals(child.filePath().toString())) {
                        childBound = true;
                        break;
                    }
                }
            }
            if (projectBound || childBound) {
                region.boundPath = null;
                region.boundProject = null;
            }
        }
        cacheDirty = true;
        save();
    }

    public static boolean hasBindingForPath(Path path) {
        if (path == null) return false;
        String key = path.toString();
        for (StockingRegion region : REGIONS) {
            if (key.equals(region.boundPath)) return true;
        }
        return false;
    }

    public static boolean hasBindingForProject(
            String projectName, List<MaterialListScreen.LoadedEntry> children) {
        for (StockingRegion region : REGIONS) {
            if (projectName.equals(region.boundProject)) return true;
            if (region.boundPath != null && children != null) {
                for (MaterialListScreen.LoadedEntry child : children) {
                    if (child.filePath() != null
                            && region.boundPath.equals(child.filePath().toString())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static void remove(StockingRegion region) {
        REGIONS.remove(region);
        MaterialDataStore.getImportedMaterials().remove(virtualPath(region));
        if (region.id.equals(MaterialDataStore.existingUploadedRegionId)) {
            MaterialDataStore.existingUploadedRegionId = null;
        }
        cacheDirty = true;
        save();
    }

    public static StockingRegion getUploadedRegion() {
        String id = MaterialDataStore.existingUploadedRegionId;
        if (id == null || id.isEmpty()) return null;
        for (StockingRegion region : REGIONS) {
            if (id.equals(region.id)) return region;
        }
        return null;
    }

    public static void uploadToExisting(StockingRegion region) {
        MaterialDataStore.existingUploadedRegionId = region.id;
        MaterialDataStore.getImportedMaterials()
                .put(virtualPath(region), new ArrayList<>(region.materials));
        cacheDirty = true;
        save();
    }

    public static void withdrawExisting() {
        MaterialDataStore.existingUploadedRegionId = null;
        save();
    }

    public static void refreshExistingUpload(StockingRegion region) {
        MaterialDataStore.getImportedMaterials()
                .put(virtualPath(region), new ArrayList<>(region.materials));
        cacheDirty = true;
        save();
    }

    public static void togglePin(StockingRegion region) {
        region.pinned = !region.pinned;
        sortRegions();
        save();
    }

    public static void moveRegion(int from, int to) {
        if (from < 0 || to < 0 || from >= REGIONS.size() || to >= REGIONS.size() || from == to)
            return;
        StockingRegion a = REGIONS.get(from);
        StockingRegion b = REGIONS.get(to);
        if (a.pinned != b.pinned) return;
        Collections.swap(REGIONS, from, to);
        save();
    }

    public static void sortRegions() {
        REGIONS.sort((a, b) -> Boolean.compare(!a.pinned, !b.pinned));
    }

    /** 忽略/替换等区域级设置发生变化后，重新计算“已有”缓存 */
    public static void invalidateCache() {
        cacheDirty = true;
        try {
            MaterialListHudRenderer.forceRefreshHud();
        } catch (Throwable ignored) {
        }
    }

    public static void onListRemoved(Path path) {
        unbindForPath(path);
    }

    public static void onProjectRemoved(
            String projectName, List<MaterialListScreen.LoadedEntry> children) {
        unbindForProject(projectName, children);
    }

    public static void onPathRenamed(String oldPath, String newPath) {
        for (StockingRegion region : REGIONS) {
            if (oldPath.equals(region.boundPath)) {
                region.boundPath = newPath;
                cacheDirty = true;
            }
        }
    }

    public static void onProjectRenamed(String oldName, String newName) {
        boolean changed = false;
        for (StockingRegion region : REGIONS) {
            if (oldName.equals(region.boundProject)) {
                region.boundProject = newName;
                changed = true;
            }
        }
        if (changed) {
            cacheDirty = true;
            save();
        }
    }

    public static String targetDisplay(StockingRegion region) {
        if (region.boundProject != null && !region.boundProject.isEmpty())
            return region.boundProject;
        if (region.boundPath != null && !region.boundPath.isEmpty()) {
            for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
                if (entry.filePath() != null
                        && region.boundPath.equals(entry.filePath().toString())) {
                    return entry.name();
                }
            }
            return Path.of(region.boundPath).getFileName().toString();
        }
        return "";
    }

    public static int getCountForPath(Path path, Item item, ItemStack exactStack) {
        if (path == null) return 0;
        ensureCache();
        return countForKey("L:" + path, item, exactStack);
    }

    /** HUD 用：按物品类型统计该列表全部备货数量（含精确物品） */
    public static int getItemCountForPath(Path path, Item item) {
        if (path == null) return 0;
        ensureCache();
        return itemCountForKey("L:" + path, item);
    }

    public static int getItemCountForProject(
            String projectName, List<MaterialListScreen.LoadedEntry> children, Item item) {
        ensureCache();
        int total = itemCountForKey("P:" + projectName, item);
        if (children != null) {
            for (MaterialListScreen.LoadedEntry child : children) {
                if (child.filePath() != null) {
                    total += itemCountForKey("L:" + child.filePath(), item);
                }
            }
        }
        return total;
    }

    private static int itemCountForKey(String key, Item item) {
        int total = 0;
        Map<Item, Integer> normal = NORMAL_CACHE.get(key);
        if (normal != null) total += normal.getOrDefault(item, 0);
        List<ExactAgg> exact = EXACT_CACHE.get(key);
        if (exact != null) {
            for (ExactAgg agg : exact) {
                if (agg.stack().getItem() == item) total += agg.count();
            }
        }
        return total;
    }

    public static int getCountForProject(
            String projectName,
            List<MaterialListScreen.LoadedEntry> children,
            Item item,
            ItemStack exactStack) {
        ensureCache();
        int total = countForKey("P:" + projectName, item, exactStack);
        if (children != null) {
            for (MaterialListScreen.LoadedEntry child : children) {
                if (child.filePath() != null) {
                    total += countForKey("L:" + child.filePath(), item, exactStack);
                }
            }
        }
        return total;
    }

    private static int countForKey(String key, Item item, ItemStack exactStack) {
        if (exactStack != null && !exactStack.isEmpty()) {
            List<ExactAgg> exact = EXACT_CACHE.get(key);
            if (exact == null || exact.isEmpty()) return 0;
            int total = 0;
            for (ExactAgg agg : exact) {
//#if MC >= 12101
                if (ItemStack.isSameItemSameComponents(agg.stack(), exactStack)) {
//#else
                //$$ if (ItemStack.isSameItemSameTags(agg.stack(), exactStack)) {
//#endif
                    total += agg.count();
                }
            }
            return total;
        }
        Map<Item, Integer> normal = NORMAL_CACHE.get(key);
        return normal == null ? 0 : normal.getOrDefault(item, 0);
    }

    private static void ensureCache() {
        if (!cacheDirty) return;
        NORMAL_CACHE.clear();
        EXACT_CACHE.clear();
        for (StockingRegion region : REGIONS) {
            if (region.boundPath != null && !region.boundPath.isEmpty()) {
                addToCache("L:" + region.boundPath, region);
            }
            if (region.boundProject != null && !region.boundProject.isEmpty()) {
                addToCache("P:" + region.boundProject, region);
            }
        }
        cacheDirty = false;
    }

    private static void addToCache(String key, StockingRegion region) {
        Map<Item, Integer> normal = NORMAL_CACHE.computeIfAbsent(key, k -> new HashMap<>());
        List<ExactAgg> exact = EXACT_CACHE.computeIfAbsent(key, k -> new ArrayList<>());

        // 区域自己的「查看材料列表」中的忽略/替换也要反映到“已有”统计
        Path virtual = virtualPath(region);
        Set<Item> ignored = MaterialDataStore.getIgnoredForPath(virtual);
        Set<String> exactIgnored = MaterialDataStore.getExactIgnoredForPath(virtual);
        Map<String, String> exactReplacements =
                MaterialDataStore.getExactReplacementsForPath(virtual);

        for (LitematicReader.MaterialEntry entry : region.materials) {
            if (entry.exactStack() != null && !entry.exactStack().isEmpty()) {
                if (exactIgnored.contains(entry.blockName())) continue;
                String replacementId = exactReplacements.get(entry.blockName());
                if (replacementId != null) {
//#if MC < 12111
                    ResourceLocation id = ResourceLocation.tryParse(replacementId);
//#else
                    //$$ Identifier id = Identifier.tryParse(replacementId);
//#endif
                    Item replacement = id == null ? Items.AIR : itemById(id);
                    if (replacement != Items.AIR) {
                        normal.merge(replacement, entry.totalCount(), Integer::sum);
                        continue;
                    }
                }
                exact.add(new ExactAgg(entry.exactStack(), entry.totalCount()));
            } else {
                Item display = MaterialDataStore.getReplacement(virtual, entry.item());
                if (ignored.contains(display)) continue;
                normal.merge(display, entry.totalCount(), Integer::sum);
            }
        }
    }

    public static Path virtualPath(StockingRegion region) {
        return FabricLoader.getInstance()
                .getGameDir()
                .resolve("litematlist")
                .resolve("stocking")
                .resolve(region.id + ".json");
    }

    public static void openMaterialList(GuiBase parent, StockingRegion region) {
        Path virtual = virtualPath(region);
        try {
            Files.createDirectories(virtual.getParent());
        } catch (Exception ignored) {
        }
        MaterialDataStore.getImportedMaterials().put(virtual, new ArrayList<>(region.materials));
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(new MaterialDetailScreen(parent, region.name, virtual, false, true));
//#else
                //$$ .setScreenAndShow(
                        //$$ new MaterialDetailScreen(parent, region.name, virtual, false, true));
//#endif
    }

    public static void handleHotkeys(Minecraft client) {
        if (REGIONS.isEmpty()) return;
        for (StockingRegion region : REGIONS) {
            if (region.hotkey == null || region.hotkey.isEmpty()) continue;
            IKeybind keybind = HOTKEY_CACHE.get(region.id);
            String cachedSrc = HOTKEY_SRC.get(region.id);
            if (cachedSrc == null || !cachedSrc.equals(region.hotkey)) {
                keybind = buildHotkey(region.hotkey);
                if (keybind != null) {
                    HOTKEY_CACHE.put(region.id, keybind);
                    HOTKEY_SRC.put(region.id, region.hotkey);
                }
            }
            if (keybind == null) continue;
            keybind.updateIsPressed();
            if (keybind.isPressed()) {
                openMaterialList(new MaterialListScreen(), region);
            }
            keybind.tick();
        }
    }

    private static IKeybind buildHotkey(String hotkey) {
        try {
            ConfigHotkey holder =
//#if MC >= 12101
                    new ConfigHotkey("stocking_hotkey", hotkey, KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                    //$$ new ConfigHotkey(
                            //$$ "stocking_hotkey", hotkey, KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
            return holder.getKeybind();
        } catch (Exception e) {
            return null;
        }
    }

    public static void clearHotkeyCache() {
        HOTKEY_CACHE.clear();
        HOTKEY_SRC.clear();
    }

    public static void clearAll() {
        REGIONS.clear();
        NORMAL_CACHE.clear();
        EXACT_CACHE.clear();
        cacheDirty = true;
        clearHotkeyCache();
    }

    public static void save() {
        MaterialDataStore.savePersistence();
    }

    public static JsonArray toJson() {
        JsonArray array = new JsonArray();
        for (StockingRegion region : REGIONS) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", region.id);
            obj.addProperty("name", region.name);
            obj.addProperty("dimension", region.dimension);
            obj.addProperty("minX", region.minX);
            obj.addProperty("minY", region.minY);
            obj.addProperty("minZ", region.minZ);
            obj.addProperty("maxX", region.maxX);
            obj.addProperty("maxY", region.maxY);
            obj.addProperty("maxZ", region.maxZ);
            obj.addProperty("pinned", region.pinned);
            if (region.boundPath != null) obj.addProperty("boundPath", region.boundPath);
            if (region.boundProject != null) obj.addProperty("boundProject", region.boundProject);
            if (region.hotkey != null && !region.hotkey.isEmpty())
                obj.addProperty("hotkey", region.hotkey);

            JsonArray materials = new JsonArray();
            for (LitematicReader.MaterialEntry entry : region.materials) {
                JsonObject m = new JsonObject();
                m.addProperty("item", itemId(entry.item()).toString());
                m.addProperty("name", entry.blockName());
                m.addProperty("count", entry.totalCount());
                m.addProperty("category", entry.category());
                if (entry.exactStack() != null && !entry.exactStack().isEmpty()) {
                    String snbt = encodeStack(entry.exactStack());
                    if (!snbt.isEmpty()) m.addProperty("exact", snbt);
                }
                materials.add(m);
            }
            obj.add("materials", materials);
            array.add(obj);
        }
        return array;
    }

    public static void loadFromJson(JsonArray array) {
        REGIONS.clear();
        if (array != null) {
            for (JsonElement element : array) {
                if (!element.isJsonObject()) continue;
                JsonObject obj = element.getAsJsonObject();
                try {
                    StockingRegion region =
                            new StockingRegion(
                                    obj.has("id")
                                            ? obj.get("id").getAsString()
                                            : UUID.randomUUID().toString(),
                                    obj.has("name") ? obj.get("name").getAsString() : "region",
                                    obj.has("dimension")
                                            ? obj.get("dimension").getAsString()
                                            : "minecraft:overworld",
                                    obj.get("minX").getAsInt(),
                                    obj.get("minY").getAsInt(),
                                    obj.get("minZ").getAsInt(),
                                    obj.get("maxX").getAsInt(),
                                    obj.get("maxY").getAsInt(),
                                    obj.get("maxZ").getAsInt());
                    if (obj.has("boundPath")) region.boundPath = obj.get("boundPath").getAsString();
                    if (obj.has("boundProject"))
                        region.boundProject = obj.get("boundProject").getAsString();
                    if (obj.has("hotkey")) region.hotkey = obj.get("hotkey").getAsString();
                    if (obj.has("pinned")) region.pinned = obj.get("pinned").getAsBoolean();

                    JsonArray materials =
                            obj.has("materials")
                                    ? obj.getAsJsonArray("materials")
                                    : new JsonArray();
                    for (JsonElement mElement : materials) {
                        if (!mElement.isJsonObject()) continue;
                        JsonObject m = mElement.getAsJsonObject();
                        if (!m.has("item")) continue;
//#if MC < 12111
                        ResourceLocation id =
                                ResourceLocation.tryParse(m.get("item").getAsString());
//#else
                        //$$ Identifier id = Identifier.tryParse(m.get("item").getAsString());
//#endif
                        if (id == null) continue;
                        Item item = itemById(id);
                        if (item == Items.AIR) continue;

                        ItemStack exactStack = null;
                        if (m.has("exact")) {
                            exactStack = decodeStack(m.get("exact").getAsString());
                            // 解码失败时退化为普通物品，避免丢失数量
                        }
                        String name =
                                m.has("name")
                                        ? m.get("name").getAsString()
//#if MC >= 12104 && MC < 260102
                                        : item.getName().getString();
//#elseif MC < 12104
                                        //$$ : item.getDescription().getString();
//#else
                                        //$$ : item.getName(new ItemStack(item)).getString();
//#endif
                        int count = m.has("count") ? m.get("count").getAsInt() : 0;
                        int category =
                                m.has("category")
                                        ? m.get("category").getAsInt()
                                        : LitematicReader.MaterialEntry.CATEGORY_CONTAINER;
                        if (count <= 0) continue;
                        region.materials.add(
                                new LitematicReader.MaterialEntry(
                                        item, name, count, 0, exactStack, category));
                    }
                    REGIONS.add(region);
                } catch (Exception e) {
                    LitematListMod.LOGGER.warn("[Stocking] 读取备货区域条目失败: {}", e.toString());
                }
            }
        }
        sortRegions();
        cacheDirty = true;
        clearHotkeyCache();
    }

    private static String encodeStack(ItemStack stack) {
        try {
//#if MC >= 12101
            RegistryOps<Tag> ops = registryOps();
            var result =
                    ops != null
                            ? ItemStack.CODEC.encodeStart(ops, stack)
                            : ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, stack);
            return result.result().map(Object::toString).orElse("");
//#else
            //$$ CompoundTag tag = stack.save(new CompoundTag());
            //$$ return tag == null ? "" : tag.toString();
//#endif
        } catch (Exception e) {
            return "";
        }
    }

    private static ItemStack decodeStack(String snbt) {
        try {
//#if MC >= 12106
            CompoundTag tag = TagParser.parseCompoundFully(snbt);
//#elseif MC < 12101
            //$$ ItemStack stack = ItemStack.of(TagParser.parseTag(snbt));
            //$$ return stack.isEmpty() ? null : stack;
//#else
            //$$ CompoundTag tag = TagParser.parseTag(snbt);
//#endif
//#if MC >= 12101
            RegistryOps<Tag> ops = registryOps();
            var result =
                    ops != null
                            ? ItemStack.CODEC.parse(ops, tag)
                            : ItemStack.CODEC.parse(NbtOps.INSTANCE, tag);
            return result.result().orElse(null);
//#endif
        } catch (Exception e) {
            return null;
        }
    }

//#if MC >= 12101
    private static RegistryOps<Tag> registryOps() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.level != null) {
            return RegistryOps.create(NbtOps.INSTANCE, client.level.registryAccess());
        }
        return null;
    }

//#endif
//#if MC < 12111
    private static ResourceLocation itemId(Item item) {
//#endif
//#if MC == 11701
        //$$ return Registry.ITEM.getKey(item);
//#elseif MC >= 12111
    //$$ private static Identifier itemId(Item item) {
//#endif
//#if MC != 11701
        return BuiltInRegistries.ITEM.getKey(item);
//#endif
    }

//#if MC < 12111
    private static Item itemById(ResourceLocation id) {
//#endif
//#if MC == 11701
        //$$ return Registry.ITEM.get(id);
//#elseif MC >= 11904 && MC < 12104
        //$$ return BuiltInRegistries.ITEM.get(id);
//#elseif MC >= 12111
    //$$ private static Item itemById(Identifier id) {
//#endif
//#if MC >= 12104 && MC < 260102
        return BuiltInRegistries.ITEM.getValue(id);
//#endif
//#if MC < 260102
    }

//#endif
//#if MC < 12111
    private static ResourceLocation blockId(Block block) {
//#endif
//#if MC == 11701
        //$$ return Registry.BLOCK.getKey(block);
//#elseif MC >= 260102
        //$$ return BuiltInRegistries.ITEM.get(id).map(Holder::value).orElse(Items.AIR);
    //$$ }
//$$
//#endif
//#if MC >= 12111
    //$$ private static Identifier blockId(Block block) {
//#endif
//#if MC != 11701
        return BuiltInRegistries.BLOCK.getKey(block);
//#endif
    }

//#if MC < 12111
    private static ResourceLocation entityTypeId(Entity entity) {
//#endif
//#if MC == 11701
        //$$ return Registry.ENTITY_TYPE.getKey(entity.getType());
//#elseif MC >= 12111
    //$$ private static Identifier entityTypeId(Entity entity) {
//#endif
//#if MC != 11701
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
//#endif
    }
}
