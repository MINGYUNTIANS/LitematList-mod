package com.litematlist;

import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.config.RawMaterialConfig;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.material.MaterialAmounts;
//#if MC < 12104
//$$ import com.litematlist.recipe.LegacyIngredients;
//#endif
//#if MC < 12101
//$$ import com.litematlist.recipe.RecipeHelper;
//#elseif MC >= 12101 && MC < 12108
//$$ import com.litematlist.recipe.RecipeBookUtils;
//#endif
//#if MC == 12101
//$$ import com.litematlist.recipe.RecipeDisplayEntry;
//#endif
import com.litematlist.recipe.RecipePath;

//#if MC >= 260200
//$$ import fi.dy.masa.malilib.mixin.recipe.IMixinClientRecipeBook;
//#endif
//#if MC >= 12108
import fi.dy.masa.malilib.util.game.RecipeBookUtils;

//#endif
import net.minecraft.client.Minecraft;
//#if MC >= 11904
import net.minecraft.core.Holder;
//#else
//$$ import net.minecraft.core.Registry;
//#endif
//#if MC == 12101
//$$ import net.minecraft.core.HolderLookup;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
//#if MC >= 12104
import net.minecraft.util.context.ContextMap;
//#endif
//#if MC >= 260200
//$$ import net.minecraft.world.flag.FeatureFlagSet;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//#if MC < 12104
//$$ import net.minecraft.world.item.crafting.AbstractCookingRecipe;
//#endif
import net.minecraft.world.item.crafting.Ingredient;
//#if MC < 12104
//$$ import net.minecraft.world.item.crafting.Recipe;
//#endif
//#if MC < 12101
//$$ import net.minecraft.world.item.crafting.ShapedRecipe;
//$$ import net.minecraft.world.item.crafting.ShapelessRecipe;
//#endif
//#if MC >= 11904 && MC < 12101
//$$ import net.minecraft.world.item.crafting.SmithingRecipe;
//#endif
//#if MC < 12101
//$$ import net.minecraft.world.item.crafting.StonecutterRecipe;
//#endif
//#if MC >= 12104
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
//#elseif MC == 11701
//$$ import net.minecraft.world.item.crafting.UpgradeRecipe;
//#elseif MC == 12101
//$$ import net.minecraft.world.item.crafting.RecipeHolder;
//$$ import net.minecraft.world.item.crafting.SingleItemRecipe;
//#endif
//#if MC >= 260200
//$$ import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
//#endif
//#if MC >= 12104
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
//#endif
//#if MC >= 12101

import org.apache.commons.lang3.tuple.Pair;
//#endif

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 配方树分析器：从成品材料列表递归溯源，构建配方树结构。
 * 基于 RawMaterialAnalyzer 逻辑，但输出 RecipeTreeNode 树而非扁平列表。
 */
//#endif
public class RawMaterialTreeAnalyzer {
//#if MC == 11701 || MC == 12101
//$$
//#endif
//#if MC == 11701
    //$$ /** 1.17.1 兼容：RegistryEntry 类不存在（1.18 才引入），直接用 Item 作为标识对象。 */
    //$$ private static Item getEntry(Item item) {
        //$$ return item;
    //$$ }
//$$
    //$$ /** 1.17.1 兼容：由 ItemStack 取 Item。 */
    //$$ private static Item getEntry(ItemStack stack) {
        //$$ return stack.getItem();
    //$$ }
//$$
    //$$ /** 1.17.1 兼容：陶罐物品（1.20.3+ 才新增；本版本不存在，取回 null/AIR）。 */
    //$$ private static Item decoratedPotItem() {
        //$$ ResourceLocation id = ResourceLocation.tryParse("minecraft:decorated_pot");
        //$$ return id == null ? null : Registry.ITEM.get(id);
    //$$ }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
//#if MC >= 12101
    /** 通配成品物品ID列表：这些物品的配方材料可替换为同类物品 */
//#endif
    private static final Set<String> WILDCARD_ITEM_IDS =
            Set.of(
                    "minecraft:note_block",
                    "minecraft:jukebox",
                    "minecraft:cartography_table",
                    "minecraft:fletching_table",
                    "minecraft:smithing_table",
                    "minecraft:bookshelf",
                    "minecraft:piston",
                    "minecraft:sticky_piston",
                    "minecraft:comparator",
                    "minecraft:repeater",
                    "minecraft:daylight_detector",
                    "minecraft:wooden_sword",
                    "minecraft:wooden_pickaxe",
                    "minecraft:wooden_axe",
                    "minecraft:wooden_shovel",
                    "minecraft:wooden_hoe",
                    "minecraft:item_frame",
                    // 画（配方中的羊毛为 #minecraft:wool 标签，默认白色羊毛且可通配替换）
                    "minecraft:painting",
                    // 蛋糕（配方中的鸡蛋为 #minecraft:eggs 标签，1.21.5+ 共 3 种鸡蛋可通配互替）
                    "minecraft:cake",
                    "minecraft:stone_sword",
                    "minecraft:stone_pickaxe",
                    "minecraft:stone_axe",
                    "minecraft:stone_shovel",
                    "minecraft:stone_hoe",
                    "minecraft:chiseled_bookshelf",
//#if MC >= 12101
                    // 箱子、工作台（子材料木板应为通配可替换）
//#endif
                    "minecraft:chest",
                    "minecraft:trapped_chest",
                    "minecraft:crafting_table",
//#if MC >= 12101
                    // 木桶、织布机、熔炉、讲台（木板/半砖通配）
//#endif
                    "minecraft:barrel",
                    "minecraft:loom",
                    "minecraft:furnace",
                    "minecraft:lectern",
                    // 烟熏炉（配方中的原木为 #minecraft:logs 标签，任意原木皆可）
                    "minecraft:smoker",
//#if MC >= 12101
                    // 16色羊毛（溯源为染料+通配白色羊毛）
//#endif
                    "minecraft:white_wool",
                    "minecraft:orange_wool",
                    "minecraft:magenta_wool",
                    "minecraft:light_blue_wool",
                    "minecraft:yellow_wool",
                    "minecraft:lime_wool",
                    "minecraft:pink_wool",
                    "minecraft:gray_wool",
                    "minecraft:light_gray_wool",
                    "minecraft:cyan_wool",
                    "minecraft:purple_wool",
                    "minecraft:blue_wool",
                    "minecraft:brown_wool",
                    "minecraft:green_wool",
                    "minecraft:red_wool",
                    "minecraft:black_wool",
//#if MC >= 12101
                    // 16色床（溯源为染料+通配白色床）
//#endif
                    "minecraft:white_bed",
                    "minecraft:orange_bed",
                    "minecraft:magenta_bed",
                    "minecraft:light_blue_bed",
                    "minecraft:yellow_bed",
                    "minecraft:lime_bed",
                    "minecraft:pink_bed",
                    "minecraft:gray_bed",
                    "minecraft:light_gray_bed",
                    "minecraft:cyan_bed",
                    "minecraft:purple_bed",
                    "minecraft:blue_bed",
                    "minecraft:brown_bed",
                    "minecraft:green_bed",
                    "minecraft:red_bed",
                    "minecraft:black_bed",
                    // 17色收纳袋（无色 + 16色，与羊毛同款染色通配，溯源为染料+通配无色收纳袋）
                    "minecraft:bundle",
                    "minecraft:white_bundle",
                    "minecraft:orange_bundle",
                    "minecraft:magenta_bundle",
                    "minecraft:light_blue_bundle",
                    "minecraft:yellow_bundle",
                    "minecraft:lime_bundle",
                    "minecraft:pink_bundle",
                    "minecraft:gray_bundle",
                    "minecraft:light_gray_bundle",
                    "minecraft:cyan_bundle",
                    "minecraft:purple_bundle",
                    "minecraft:blue_bundle",
                    "minecraft:brown_bundle",
                    "minecraft:green_bundle",
                    "minecraft:red_bundle",
                    "minecraft:black_bundle",
//#if MC >= 12101
                    // 枯叶堆（熔炉烧制任意树叶，默认橡木树叶，通配所有树叶）
//#endif
                    "minecraft:leaf_litter",
                    "minecraft:tnt",
//#if MC >= 12101
                    // 发射器、投掷器、侦测器（圆石通配，同熔炉）
//#endif
                    "minecraft:dispenser",
                    "minecraft:dropper",
                    "minecraft:observer",
//#if MC >= 12101
                    // 火把、灵魂火把、铜火把（煤炭/木炭通配，铜火把仅1.21.10+）
//#else
                    //$$ // 火把、灵魂火把（煤炭/木炭通配）
//#endif
                    "minecraft:torch",
                    "minecraft:soul_torch",
//#if MC >= 12101
                    "minecraft:copper_torch",
//#endif
                    // 苔石、苔石砖（圆石+苔藓或圆石+藤蔓，默认苔藓，苔藓/藤蔓可通配替换）
                    "minecraft:mossy_cobblestone",
                    "minecraft:mossy_stone_bricks",
                    // 木棍（配方中的木板为 #minecraft:planks 标签，任意木板皆可）
                    "minecraft:stick",
                    // 营火、灵魂营火（配方中的煤炭/木炭通配，同火把）
                    "minecraft:campfire",
                    "minecraft:soul_campfire");

//#if MC >= 12101
    /** 通配原材料ID列表：成品通配物品的子材料中，这些物品可替换并显示齿轮图标 */
//#endif
    private static final Set<String> WILDCARD_MATERIAL_IDS =
            Set.of(
                    "minecraft:oak_planks",
                    "minecraft:spruce_planks",
                    "minecraft:birch_planks",
                    "minecraft:jungle_planks",
                    "minecraft:acacia_planks",
                    "minecraft:dark_oak_planks",
                    "minecraft:mangrove_planks",
                    "minecraft:cherry_planks",
                    "minecraft:bamboo_planks",
                    "minecraft:crimson_planks",
                    "minecraft:warped_planks",
//#if MC >= 12101 && MC < 260102
                    // 木板半砖变种（可替换为对应木头，用于讲台、木桶等）
//#elseif MC >= 260102
                    //$$ // 木板半砖变种（可替换为对应木头，用于雕文书架等）
//#endif
                    "minecraft:oak_slab",
                    "minecraft:spruce_slab",
                    "minecraft:birch_slab",
                    "minecraft:jungle_slab",
                    "minecraft:acacia_slab",
                    "minecraft:dark_oak_slab",
                    "minecraft:mangrove_slab",
                    "minecraft:cherry_slab",
                    "minecraft:bamboo_slab",
                    "minecraft:crimson_slab",
                    "minecraft:warped_slab",
//#if MC >= 12101
                    // 圆石（可替换为黑石、深板岩圆石等）
//#endif
                    "minecraft:cobblestone",
                    "minecraft:blackstone",
                    "minecraft:cobbled_deepslate",
//#if MC >= 12101
                    // 羊毛/床/收纳袋支持染色通配（白色/无色为默认基底）
//#endif
                    "minecraft:white_wool",
                    "minecraft:white_bed",
                    "minecraft:bundle",
//#if MC >= 12101
                    // 沙子/砂砾互替（用于TNT等配方）
//#endif
                    "minecraft:sand",
                    "minecraft:gravel",
//#if MC >= 12101
                    // 树叶（用于枯叶堆等配方，默认橡木树叶）
//#endif
                    "minecraft:oak_leaves",
                    "minecraft:spruce_leaves",
                    "minecraft:birch_leaves",
                    "minecraft:jungle_leaves",
                    "minecraft:acacia_leaves",
                    "minecraft:dark_oak_leaves",
                    "minecraft:mangrove_leaves",
                    "minecraft:cherry_leaves",
                    "minecraft:azalea_leaves",
                    "minecraft:flowering_azalea_leaves",
                    // 煤炭/木炭互替（用于火把等配方）
                    "minecraft:coal",
                    "minecraft:charcoal",
                    // 苔藓/藤蔓互替（用于苔石、苔石砖配方）
                    "minecraft:moss_block",
//#if MC >= 12108 && MC < 260102
                    "minecraft:vine"
//#elseif MC < 12108
                    //$$ "minecraft:vine");
//#else
                    //$$ "minecraft:vine",
//#endif
//#if MC >= 12108
                    // 鸡蛋（用于蛋糕配方，1.21.5+ 共 3 种，互相通配，默认普通鸡蛋）
//#endif
//#if MC >= 12108 && MC < 260102
                    ,
//#endif
//#if MC >= 12108
                    "minecraft:egg",
                    "minecraft:brown_egg",
                    "minecraft:blue_egg");
//#endif

    public static boolean isWildcard(String itemId) {
        return WILDCARD_ITEM_IDS.contains(itemId);
    }

//#if MC >= 12101
    /** 判断指定物品ID是否为通配原材料（可替换） */
//#endif
    public static boolean isWildcardMaterial(String itemId) {
        return WILDCARD_MATERIAL_IDS.contains(itemId)
                || isLogFamily(itemId)
                || isPlanksFamily(itemId);
    }

    /**
     * 判断物品是否为「原木类」物品（原木/木头/菌柄/菌核及其去皮变种）。
     * 烟熏炉等配方中的原木使用 {@code #minecraft:logs} 标签，任意原木皆可，故同样视为可替换的通配原材料。
     */
    public static boolean isLogFamily(String itemId) {
        if (itemId == null || !itemId.startsWith("minecraft:")) return false;
        String path = itemId.substring("minecraft:".length());
        return path.endsWith("_log")
                || path.endsWith("_wood")
                || path.endsWith("_stem")
                || path.endsWith("_hyphae");
    }

    /**
     * 判断物品是否为「木板类」物品（按后缀匹配，含未来新增木种如苍白橡木木板）。
     * 木棍等配方中的木板使用 {@code #minecraft:planks} 标签，任意木板皆可，故同样视为可替换的通配原材料。
     */
    public static boolean isPlanksFamily(String itemId) {
        if (itemId == null || !itemId.startsWith("minecraft:")) return false;
        return itemId.endsWith("_planks");
    }

    private final Set<Item> whitelist;
//#if MC >= 12101
    private final List<List<RecipeBookUtils.Type>> recipePriority;
//#else
    //$$ private final List<List<String>> recipePriority;
//#endif
    private final RecipePath tracePath = new RecipePath();
    private int depth = 0;
    private int maxDepth = 20;

//#if MC >= 12101 && MC < 260102
    /** 溯源记录：当前顶层条目溯源路径中出现过的物品，防止循环溯源 */
//#endif
//#if MC < 12104
    //$$ private static long lastRecipeFallbackFailLogTime = 0;
//#endif
//#if MC == 12101
//$$
//#endif
//#if MC < 12104
    //$$ private static final long RECIPE_FALLBACK_FAIL_LOG_COOLDOWN = 30000;
//$$
    //$$ /** 兜底查找失败日志的频率限制：同一 30 秒内只输出一条 */
    //$$ private static void logRecipeFallbackFailure(Exception e) {
        //$$ long now = System.currentTimeMillis();
        //$$ if (now - lastRecipeFallbackFailLogTime < RECIPE_FALLBACK_FAIL_LOG_COOLDOWN) {
            //$$ return;
        //$$ }
        //$$ lastRecipeFallbackFailLogTime = now;
        //$$ LitematListMod.LOGGER.warn("RecipeManager 兜底查找失败: {}", e.getMessage());
    //$$ }
//$$
//#endif
    private static final Map<String, String> PREFERRED_RECIPE_TYPES = new HashMap<>();

    /** 同一配方类型下的具体配方序号偏好（用于同类型多配方切换） */
    private static final Map<String, Integer> PREFERRED_RECIPE_VARIANTS = new HashMap<>();

//#if MC >= 12101
    /** 屏蔽熔炉配方的物品：铁粒/金粒/铜粒只按工作台合成溯源（锭 → 粒） */
//#endif
    private static final Set<String> FURNACE_BLOCKED_ITEM_IDS =
            Set.of("minecraft:iron_nugget", "minecraft:gold_nugget", "minecraft:copper_nugget");

//#if MC >= 12101
    /** 单次分析内的配方查询缓存：itemId + 配方类型组 → 查询结果（每次分析新建实例） */
//#endif
    private final Map<String, List<?>> recipeLookupCache = new HashMap<>();
//#if MC >= 12101

    /** 通配物品替换映射：原始物品ID → 替换后物品ID（全局同步替换） */
//#endif
    private static final Map<String, String> WILDCARD_REPLACEMENTS = new HashMap<>();
//#if MC >= 12101

    /** 通配物品按上下文替换映射：parentItemId:childItemId → 替换后物品ID（仅替换当前子合成表） */
//#endif
    private static final Map<String, String> PER_CONTEXT_REPLACEMENTS = new HashMap<>();

//#if MC >= 12101
    /** 设置全局通配物品替换（支持链式替换，自动查找原始 key） */
//#endif
    public static void setWildcardReplacement(String originalId, String newId) {
//#if MC >= 12101
        // 如果 originalId 本身是某个替换的值，找到真正的原始 key
//#endif
        String realKey = originalId;
        for (Map.Entry<String, String> e : WILDCARD_REPLACEMENTS.entrySet()) {
            if (e.getValue().equals(originalId)) {
                realKey = e.getKey();
                break;
            }
        }
//#if MC >= 12101
        // 检查 PER_CONTEXT_REPLACEMENTS（上下文替换），确保同步开时能正确追溯原始ID
//#endif
        if (realKey.equals(originalId)) {
            for (Map.Entry<String, String> e : PER_CONTEXT_REPLACEMENTS.entrySet()) {
                if (e.getValue().equals(originalId)) {
//#if MC >= 12101
                    realKey = e.getKey().substring(e.getKey().indexOf(':') + 1);
                    break;
                }
            }
        }
        // 清除所有值等于 originalId 或 realKey 的上下文替换（全局替换应覆盖上下文替换）
        final String finalOriginalId = originalId;
        final String finalRealKey = realKey;
//#else
                    //$$ realKey = e.getKey().substring(e.getKey().indexOf(58) + 1);
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
        //$$ final String fOrig = originalId, fReal = realKey;
//#endif
        PER_CONTEXT_REPLACEMENTS
                .entrySet()
//#if MC >= 12101
                .removeIf(
                        e ->
                                e.getValue().equals(finalOriginalId)
                                        || e.getValue().equals(finalRealKey));
        if (newId == null || newId.equals(realKey)) {
            WILDCARD_REPLACEMENTS.remove(realKey);
        } else {
            WILDCARD_REPLACEMENTS.put(realKey, newId);
        }
//#else
                //$$ .removeIf(e -> e.getValue().equals(fOrig) || e.getValue().equals(fReal));
        //$$ if (newId == null || newId.equals(realKey)) WILDCARD_REPLACEMENTS.remove(realKey);
        //$$ else WILDCARD_REPLACEMENTS.put(realKey, newId);
//#endif
    }

    public static String getWildcardReplacement(String itemId) {
        return WILDCARD_REPLACEMENTS.getOrDefault(itemId, itemId);
    }

//#if MC >= 12101
    /** 设置按上下文（父物品）的通配物品替换（支持链式替换） */
//#endif
    public static void setContextWildcardReplacement(
            String parentId, String childId, String newId) {
        String key = parentId + ":" + childId;
//#if MC >= 12101
        // 如果 childId 本身是某个替换的值，找到真正的原始 childId
//#endif
        String realChildId = childId;
        boolean resolvedFromGlobal = false;
        for (Map.Entry<String, String> e : PER_CONTEXT_REPLACEMENTS.entrySet()) {
            if (e.getKey().startsWith(parentId + ":") && e.getValue().equals(childId)) {
                realChildId = e.getKey().substring(parentId.length() + 1);
                break;
            }
        }
//#if MC >= 12101
        // 同样检查 WILDCARD_REPLACEMENTS（全局替换），确保同步关时也能正确追溯原始ID
//#endif
        if (realChildId.equals(childId)) {
            for (Map.Entry<String, String> e : WILDCARD_REPLACEMENTS.entrySet()) {
                if (e.getValue().equals(childId)) {
                    realChildId = e.getKey();
                    resolvedFromGlobal = true;
                    break;
                }
            }
        }
        String realKey = parentId + ":" + realChildId;
        if (newId == null || newId.equals(realChildId)) {
            PER_CONTEXT_REPLACEMENTS.remove(realKey);
//#if MC >= 12101
            // 如果 realChildId 是从全局替换中解析出来的，说明当前显示的值来自全局替换
            // 清除上下文后若不清除全局替换，树状图会回退到全局替换值而非原始值
            if (resolvedFromGlobal) {
                WILDCARD_REPLACEMENTS.remove(realChildId);
            }
//#else
            //$$ if (resolvedFromGlobal) WILDCARD_REPLACEMENTS.remove(realChildId);
//#endif
        } else {
            PER_CONTEXT_REPLACEMENTS.put(realKey, newId);
        }
    }

//#if MC >= 12101
    /** 获取按上下文的通配物品替换后的ID（未找到返回原ID） */
//#endif
    public static String getContextWildcardReplacement(String parentId, String childId) {
        String key = parentId + ":" + childId;
        return PER_CONTEXT_REPLACEMENTS.getOrDefault(key, childId);
    }

    public static void setPreferredRecipeType(String itemId, String recipeType) {
        PREFERRED_RECIPE_TYPES.put(itemId, recipeType);
    }

    public static String toggleRecipeType(
            String itemId, String currentType, List<String> alternatives) {
        PREFERRED_RECIPE_VARIANTS.remove(itemId);
        if (alternatives == null || alternatives.isEmpty()) return currentType;
        String preferred = PREFERRED_RECIPE_TYPES.get(itemId);
        if (preferred == null) {
//#if MC >= 12101
            // 当前是默认类型，切换到第一个备选
            String next = alternatives.get(0);
            PREFERRED_RECIPE_TYPES.put(itemId, next);
            return next;
        }
        // 找到当前preferred在alternatives中的位置
//#else
            //$$ PREFERRED_RECIPE_TYPES.put(itemId, alternatives.get(0));
            //$$ return alternatives.get(0);
        //$$ }
//#endif
        int idx = alternatives.indexOf(preferred);
        if (idx < 0 || idx >= alternatives.size() - 1) {
//#if MC >= 12101
            // 切换回默认（移除preference）
//#endif
            PREFERRED_RECIPE_TYPES.remove(itemId);
            return null;
        }
//#if MC >= 12101

//#endif
        String next = alternatives.get(idx + 1);
        PREFERRED_RECIPE_TYPES.put(itemId, next);
        return next;
    }

    /** 切换配方：优先在同一类型的多个具体配方间循环，循环完后再切换备选配方类型 */
    public static String toggleRecipeChoice(
            String itemId, String currentType, List<String> alternatives, int variantCount) {
        int nextVariant = PREFERRED_RECIPE_VARIANTS.getOrDefault(itemId, 0) + 1;
        if (variantCount > 1 && nextVariant < variantCount) {
            PREFERRED_RECIPE_VARIANTS.put(itemId, nextVariant);
            return currentType + " #" + (nextVariant + 1);
        }
        PREFERRED_RECIPE_VARIANTS.remove(itemId);
        if (alternatives != null && !alternatives.isEmpty()) {
            return toggleRecipeType(itemId, currentType, alternatives);
        }
        return currentType + " #1";
    }

    private final List<MaterialDataStore.RawMaterialEntry> redundancy = new ArrayList<>();

    /** 分片分析状态：待处理根物品、当前索引、累计根节点 */
    private List<MaterialEntry> pendingEntries = List.of();

    private int analyzeIndex = 0;
    private final List<RecipeTreeNode> analyzedRoots = new ArrayList<>();

    public RawMaterialTreeAnalyzer() {
        this.whitelist = RawMaterialConfig.currentWhitelist;
        this.recipePriority = RawMaterialConfig.getEnabledRecipeTypeGroups();
    }

    public void setMaxDepth(int maxDepth) {
        this.maxDepth = maxDepth;
    }

    public record TreeResult(
            List<RecipeTreeNode> roots, List<MaterialDataStore.RawMaterialEntry> redundancy) {}

//#if MC >= 12101
    /**
     * 分析材料列表，返回配方树根节点列表和冗余物品。
     */
//#endif
    public TreeResult analyze(List<MaterialEntry> entries) {
        beginAnalyze(entries);
        while (hasPendingEntries()) {
            analyzeNextEntry();
        }
        return finishAnalyze();
    }

    /** 开始一个可分批推进的分析任务（每批处理一个根物品） */
    public void beginAnalyze(List<MaterialEntry> entries) {
        this.pendingEntries = entries;
        this.analyzeIndex = 0;
        this.analyzedRoots.clear();
        redundancy.clear();
    }

    public boolean hasPendingEntries() {
        return analyzeIndex < pendingEntries.size();
    }

    /** 处理下一个根物品（单次调用仍可能包含一棵完整子树的递归） */
    public void analyzeNextEntry() {
        if (!hasPendingEntries()) return;
        analyzeOne(pendingEntries.get(analyzeIndex++));
    }

    public TreeResult finishAnalyze() {
        return new TreeResult(analyzedRoots, new ArrayList<>(redundancy));
    }

    /** 分析单个材料条目（拆分自原 analyze 的循环体） */
    private void analyzeOne(MaterialEntry entry) {
        Item item = entry.item();
        if (item == null) return;

        // - 带特殊瓦片的陶罐按精确ID中的 sherds 分解为各瓦片；
//#if MC >= 260102
        //$$ // - 带纹饰的盔甲按锻造台配方分解为 盔甲 / 纹饰模板 / 镶嵌材质 三个子节点；
//#endif
        // - 其余按基础物品溯源，其材料与普通同类物品完全一致，同时作为独立条目呈现。
        if (entry.isExact()) {
            // 装有物品的潜影盒/收纳袋：按普通潜影盒/收纳袋溯源。
            // 其精确ID的 container / bundle_contents 组件内可能嵌套盔甲纹饰物品（含 pattern/material 字段），
            // 若继续走纹饰分支会把纹饰模板错误地加到潜影盒的溯源配方上。
            if (isContainerLikeExactItem(item)) {
                depth = 0;
                RecipeTreeNode containerNode =
//#if MC >= 11904
                        traceItem(
                                item.builtInRegistryHolder(),
                                entry.totalCount(),
                                null,
                                "(顶层) " + entry.blockName());
//#else
                        //$$ traceItem(item, entry.totalCount(), null, "(顶层) " + entry.blockName());
//#endif
                if (containerNode != null) {
                    // 携带精确堆叠：界面按特殊物品渲染变种图标与名称
                    containerNode.exactStack = entry.exactStack();
                    analyzedRoots.add(containerNode);
                }
                return;
            }
            RecipeTreeNode potNode = traceDecoratedPot(entry);
            if (potNode != null) {
                analyzedRoots.add(potNode);
                return;
            }
//#if MC < 260102
            // 带纹饰的盔甲：按锻造台配方分解为 盔甲 / 纹饰模板 / 镶嵌材质 三个子节点
//#endif
            RecipeTreeNode trimNode = traceTrimmedArmor(entry);
            if (trimNode != null) {
                analyzedRoots.add(trimNode);
                return;
            }
            depth = 0;
            RecipeTreeNode exactNode =
//#if MC >= 11904
                    traceItem(
                            item.builtInRegistryHolder(),
                            entry.totalCount(),
                            null,
                            "(顶层) " + entry.blockName());
//#else
                    //$$ traceItem(item, entry.totalCount(), null, "(顶层) " + entry.blockName());
//#endif
            if (exactNode != null) {
                // 携带精确堆叠：界面按特殊物品渲染变种图标与名称
                exactNode.exactStack = entry.exactStack();
                analyzedRoots.add(exactNode);
            }
            return;
        }
        depth = 0;
        RecipeTreeNode node =
//#if MC >= 11904
                traceItem(
                        item.builtInRegistryHolder(),
                        entry.totalCount(),
                        null,
                        "(顶层) " + entry.blockName());
//#else
                //$$ traceItem(item, entry.totalCount(), null, "(顶层) " + entry.blockName());
//#endif
//#if MC >= 12101
        if (node != null) {
            analyzedRoots.add(node);
        }
    }

    /**
     * 染色潜影盒专用：直接构造「无色潜影盒 + 对应颜色染料」两个子材料。
     * 染色潜影盒配方（早期的 crafting_special_shulkerboxcoloring，1.21.10+ 的 crafting_transmute）
     * 均无法通过配方书稳定溯源，故不依赖配方数据、按颜色名直接拼装。
     */
//#else
        //$$ if (node != null) analyzedRoots.add(node);
    //$$ }
//$$
    //$$ /**
     //$$ * 染色潜影盒专用：直接构造「无色潜影盒 + 对应颜色染料」两个子材料。
     //$$ * 染色潜影盒配方（crafting_special_shulkerboxcoloring）无法通过配方书稳定溯源，
     //$$ * 故不依赖配方数据、按颜色名直接拼装。
     //$$ */
//#endif
    private RecipeTreeNode tryTraceShulkerBoxDyeing(String itemIdStr, int count) {
        String color =
                itemIdStr.substring(
                        "minecraft:".length(), itemIdStr.length() - "_shulker_box".length());
        List<RecipeTreeNode> children = new ArrayList<>();
        children.add(RecipeTreeNode.base("minecraft:shulker_box", count));
        children.add(RecipeTreeNode.base("minecraft:" + color + "_dye", count));
        return new RecipeTreeNode(itemIdStr, count, "crafting_shapeless", List.of(), children);
    }

    /**
     * 判断精确物品的基础物品是否为「容器类」（潜影盒/收纳袋）。
     * 这类物品只有装有内容物时才会成为精确物品，而内容物可能嵌套盔甲纹饰组件，
     * 需按普通潜影盒/收纳袋的配方溯源，避免被纹饰分支误匹配。
     */
    private static boolean isContainerLikeExactItem(Item item) {
//#if MC < 12101
        //$$ if (item == null) return false;
//#endif
//#if MC >= 12101
        if (item == null) {
            return false;
        }
//#elseif MC == 11701
        //$$ ResourceLocation id = Registry.ITEM.getKey(item);
//#endif
//#if MC >= 11904 && MC < 12111
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
//#endif
//#if MC < 12101
        //$$ if (id == null) return false;
//#elseif MC >= 12111
        //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
//#endif
//#if MC >= 12101
        if (id == null) {
            return false;
        }
//#endif
        String path = id.getPath();
        // 潜影盒（含全部染色变体 *_shulker_box）与收纳袋（含全部染色变体 *_bundle）
        return path.equals("bundle") || path.endsWith("_bundle") || path.endsWith("shulker_box");
    }

    /**
     * 带特殊瓦片的陶罐：从精确ID中解析 sherds 列表，分解为各瓦片子材料。
     * 非陶罐的精确物品返回 null（维持原有「不溯源」行为）。
     */
    private RecipeTreeNode traceDecoratedPot(MaterialEntry entry) {
//#if MC >= 11904
        if (entry.item() != Items.DECORATED_POT) {
//#else
        //$$ Item pot = decoratedPotItem();
        //$$ if (pot == null || entry.item() != pot) {
//#endif
            return null;
        }
        List<String> sherds = extractSherds(entry.blockName());
        if (sherds.isEmpty()) {
            return null;
        }
        // 同一瓦片可能出现多次（如两个 brick），按瓦片ID归并数量
        Map<String, Integer> sherdCounts = new LinkedHashMap<>();
        for (String sherd : sherds) {
            sherdCounts.merge(sherd, entry.totalCount(), MaterialAmounts::add);
        }
        List<RecipeTreeNode> subs = new ArrayList<>();
        for (Map.Entry<String, Integer> sherd : sherdCounts.entrySet()) {
            subs.add(RecipeTreeNode.base(sherd.getKey(), sherd.getValue()));
        }
        RecipeTreeNode node =
                new RecipeTreeNode(
                        "minecraft:decorated_pot",
                        entry.totalCount(),
                        "crafting_shaped",
                        List.of(),
                        subs);
        // 携带精确堆叠，使界面按特殊瓦片渲染变种材质（与【查看材料列表】一致）
        node.exactStack = entry.exactStack();
        return node;
    }

    /**
     * 带纹饰的盔甲：按锻造台配方（纹饰模板 + 底座盔甲 + 镶嵌材质）分解为三个子节点，
     * 与合金装备（下界合金）的锻造台分解方式一致。
     * 纹饰图案/材质从精确ID的 SNBT 中读取（如
     * {@code trim={material:"minecraft:iron",pattern:"minecraft:sentry"}}）；
     * 非纹饰物品返回 null（回退到按基础物品溯源）。
     */
    private RecipeTreeNode traceTrimmedArmor(MaterialEntry entry) {
        Item armor = entry.item();
        if (armor == null) {
            return null;
        }
        String exactId = entry.blockName();
        if (exactId == null) {
            return null;
        }
        String patternKey = extractSnbtString(exactId, "pattern");
        String materialKey = extractSnbtString(exactId, "material");
        if (patternKey == null || materialKey == null) {
            return null;
        }
        Item template = LitematicReader.trimTemplateItem(patternKey);
        Item trimMaterial = LitematicReader.trimMaterialItem(materialKey);
        if (template == null || trimMaterial == null) {
            return null;
        }
        int count = entry.totalCount();
//#if MC >= 11904
        String armorId = BuiltInRegistries.ITEM.getKey(armor).toString();
        String templateId = BuiltInRegistries.ITEM.getKey(template).toString();
        String materialId = BuiltInRegistries.ITEM.getKey(trimMaterial).toString();
//#else
        //$$ ResourceLocation armorIdObj = Registry.ITEM.getKey(armor);
        //$$ ResourceLocation templateIdObj = Registry.ITEM.getKey(template);
        //$$ ResourceLocation materialIdObj = Registry.ITEM.getKey(trimMaterial);
        //$$ if (armorIdObj == null || templateIdObj == null || materialIdObj == null) {
            //$$ return null;
        //$$ }
        //$$ String armorId = armorIdObj.toString();
        //$$ String templateId = templateIdObj.toString();
        //$$ String materialId = materialIdObj.toString();
//#endif

//#if MC < 260102
        // 三个子节点各自独立溯源（重置 depth），与合金装备分解行为一致
//#else
        //$$ // 三个子节点各自独立溯源，与合金装备分解行为一致
//#endif
        depth = 0;
//#if MC >= 11904
        RecipeTreeNode baseNode =
                traceItem(armor.builtInRegistryHolder(), count, null, "(顶层) " + exactId);
//#else
        //$$ RecipeTreeNode baseNode = traceItem(armor, count, null, "(顶层) " + exactId);
//#endif
        depth = 0;
//#if MC >= 11904
        RecipeTreeNode templateNode =
                traceItem(template.builtInRegistryHolder(), count, null, "(顶层) " + exactId);
//#else
        //$$ RecipeTreeNode templateNode = traceItem(template, count, null, "(顶层) " + exactId);
//#endif
        depth = 0;
//#if MC >= 11904
        RecipeTreeNode materialNode =
                traceItem(trimMaterial.builtInRegistryHolder(), count, null, "(顶层) " + exactId);
//#else
        //$$ RecipeTreeNode materialNode = traceItem(trimMaterial, count, null, "(顶层) " + exactId);
//#endif

        List<RecipeTreeNode> subs = new ArrayList<>();
        subs.add(baseNode != null ? baseNode : RecipeTreeNode.base(armorId, count));
        subs.add(templateNode != null ? templateNode : RecipeTreeNode.base(templateId, count));
        subs.add(materialNode != null ? materialNode : RecipeTreeNode.base(materialId, count));

        RecipeTreeNode.RecipeDetail detail = new RecipeTreeNode.RecipeDetail();
        detail.type = "smithing";
        detail.smithingType = "trim";
        detail.resultCount = count;
        detail.template = new RecipeTreeNode.RecipeSlot(templateId);
        detail.base = new RecipeTreeNode.RecipeSlot(armorId);
        detail.addition = new RecipeTreeNode.RecipeSlot(materialId);

        RecipeTreeNode node = new RecipeTreeNode(armorId, count, "smithing", List.of(detail), subs);
        // 携带精确堆叠：根节点按特殊纹饰渲染变种图标与名称
        node.exactStack = entry.exactStack();
        return node;
    }

    /** 从精确ID的 SNBT 中提取形如 {@code field:"值"} 的字符串字段（用于读取 trim 的 pattern/material）。 */
    private static String extractSnbtString(String exactId, String field) {
        String key = field + ":\"";
        int start = exactId.indexOf(key);
        if (start < 0) {
            return null;
        }
        start += key.length();
        int end = exactId.indexOf('"', start);
        if (end < 0) {
            return null;
        }
        return exactId.substring(start, end);
    }

    /**
     * 从精确ID中提取瓦片列表。新格式（1.20.5+）为
     * {@code pot_decorations=["minecraft:a",...]}；旧格式回退 {@code sherds:["a",...]}。
     */
    private static List<String> extractSherds(String exactId) {
        List<String> result = new ArrayList<>();
        if (exactId == null) {
            return result;
        }
        String prefix = "pot_decorations=[";
        int key = exactId.indexOf(prefix);
        if (key < 0) {
            prefix = "sherds:[";
            key = exactId.indexOf(prefix);
        }
        if (key < 0) {
            return result;
        }
        int start = key + prefix.length();
        int end = exactId.indexOf(']', start);
        if (end < 0) {
            return result;
        }
        for (String part : exactId.substring(start, end).split(",")) {
            String value = part.trim();
            if (value.length() >= 2
                    && (value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"'
                            || value.charAt(0) == '\''
                                    && value.charAt(value.length() - 1) == '\'')) {
                value = value.substring(1, value.length() - 1);
            }
            if (value.isEmpty() == false) {
                result.add(value);
            }
        }
        return result;
    }

//#if MC >= 11904
    private RecipeTreeNode traceItem(
            Holder<Item> item, int count, Holder<Item> prevItem, String sourceDesc) {
//#else
    //$$ private RecipeTreeNode traceItem(Item item, int count, Item prevItem, String sourceDesc) {
//#endif
        if (count <= 0) return null;
//#if MC >= 12101
        String id = item.getRegisteredName();
//#elseif MC == 11701
        //$$ String id = Registry.ITEM.getKey(item).toString();
//#else
        //$$ String id = BuiltInRegistries.ITEM.getKey(item.value()).toString();
//#endif
        return tracePath.trace(
                id,
                () -> RecipeTreeNode.base(id, count),
                () -> traceItemInternal(item, count, prevItem, sourceDesc));
    }

    private RecipeTreeNode traceItemInternal(
//#if MC >= 11904
            Holder<Item> item, int count, Holder<Item> prevItem, String sourceDesc) {
//#else
            //$$ Item item, int count, Item prevItem, String sourceDesc) {
//#endif
//#if MC < 12101
        //$$ if (depth >= maxDepth)
//#endif
//#if MC >= 12101
        if (depth >= maxDepth) {
            return RecipeTreeNode.base(item.getRegisteredName(), count);
        }

//#elseif MC == 11701
            //$$ return RecipeTreeNode.base(Registry.ITEM.getKey(item).toString(), count);
        //$$ Item mcItem = item;
//#else
            //$$ return RecipeTreeNode.base(
                    //$$ BuiltInRegistries.ITEM.getKey(item.value()).toString(), count);
//#endif
//#if MC >= 11904
        Item mcItem = item.value();
//#endif
        // 糖特殊处理：虽已列入溯源白名单，但仍保留配方溯源与工作台图标切换
        // （默认甘蔗配方，可切换为蜂蜜瓶配方）。须在白名单短路之前处理。
        if (mcItem == Items.SUGAR) {
            RecipeTreeNode sugarNode = tryTraceSugar(count, item, sourceDesc);
            if (sugarNode != null) return sugarNode;
        }
//#if MC < 12101
        //$$ if (whitelist.contains(mcItem))
//#endif
//#if MC >= 12101
        if (whitelist.contains(mcItem)) {
            return RecipeTreeNode.base(item.getRegisteredName(), count);
        }

//#elseif MC == 11701
            //$$ return RecipeTreeNode.base(Registry.ITEM.getKey(item).toString(), count);
//#else
            //$$ return RecipeTreeNode.base(
                    //$$ BuiltInRegistries.ITEM.getKey(item.value()).toString(), count);
//#endif
        Minecraft client = Minecraft.getInstance();
//#if MC < 12101
        //$$ if (client.level == null)
//#endif
//#if MC >= 12101
        if (client.level == null) {
            return RecipeTreeNode.base(item.getRegisteredName(), count);
        }

//#elseif MC == 11701
            //$$ return RecipeTreeNode.base(Registry.ITEM.getKey(item).toString(), count);
        //$$ String itemIdStr = Registry.ITEM.getKey(mcItem).toString();
//#else
            //$$ return RecipeTreeNode.base(
                    //$$ BuiltInRegistries.ITEM.getKey(item.value()).toString(), count);
//#endif
//#if MC >= 12104
        ContextMap map = RecipeBookUtils.getMap(client);
//#elseif MC == 12101
        //$$ HolderLookup.Provider map = RecipeBookUtils.getMap(client);
//#endif
//#if MC >= 11904
        String itemIdStr = BuiltInRegistries.ITEM.getKey(mcItem).toString();
//#endif

        if ("minecraft:smooth_stone_slab".equals(itemIdStr)) {
//#if MC >= 12101
            RecipeTreeNode smoothStoneNode = tryTraceSmoothStoneSlab(itemIdStr, count, map);
            if (smoothStoneNode != null) return smoothStoneNode;
        }

        // 雕纹石英特殊处理：优先使用石英块配方，而非石英台阶配方
//#else
            //$$ RecipeTreeNode n = tryTraceSmoothStoneSlab(itemIdStr, count, client);
            //$$ if (n != null) return n;
        //$$ }
//#endif
        if ("minecraft:chiseled_quartz_block".equals(itemIdStr)) {
//#if MC >= 12101
            RecipeTreeNode quartzNode = tryTraceChiseledQuartzBlock(itemIdStr, count, map);
            if (quartzNode != null) return quartzNode;
        }

//#else
            //$$ RecipeTreeNode n = tryTraceChiseledQuartzBlock(itemIdStr, count, client);
            //$$ if (n != null) return n;
        //$$ }
        //$$ // 白色床/白色羊毛：跳过"白色染料+任意彩色床/羊毛→白色"的回染配方，
        //$$ // 否则白床会被错误分解为「彩色床 + 白色染料」
//#endif
//#if MC >= 12101 && MC < 260102
        // 白色床/白色羊毛：跳过"白染料+彩色床/羊毛→白色"的回染配方，避免白床被错误分解为「彩色床+白染料」
//#elseif MC >= 260102
        //$$ // 白色羊毛/白色床特殊处理：跳过"任意羊毛/床+白色染料"的循环染色配方，只用合成配方
//#endif
        if ("minecraft:white_bed".equals(itemIdStr) || "minecraft:white_wool".equals(itemIdStr)) {
//#if MC >= 12101
            RecipeTreeNode whiteNode =
                    tryTraceWhiteDyeable(itemIdStr, count, item, sourceDesc, map);
            if (whiteNode != null) return whiteNode;
        }

        // 染色床特殊处理：所有非白色床优先走染色配方（染料+白色床）
//#else
            //$$ RecipeTreeNode n = tryTraceWhiteDyeable(itemIdStr, count, item, sourceDesc, client);
            //$$ if (n != null) return n;
        //$$ }
//#endif
        if (itemIdStr.endsWith("_bed") && !"minecraft:white_bed".equals(itemIdStr)) {
//#if MC >= 12101
            RecipeTreeNode bedNode = tryTraceBedDyeing(itemIdStr, count, item, sourceDesc, map);
            if (bedNode != null) return bedNode;
        }

//#else
            //$$ RecipeTreeNode n = tryTraceBedDyeing(itemIdStr, count, item, sourceDesc, client);
            //$$ if (n != null) return n;
        //$$ }
//#endif
        // 染色潜影盒特殊处理：直接按颜色拼出「无色潜影盒 + 对应染料」，不依赖配方数据
//#if MC >= 12101
        // （染色潜影盒配方为特殊配方/transmute，配方书取不到 ingredients）
//#endif
        if (itemIdStr.endsWith("_shulker_box") && !"minecraft:shulker_box".equals(itemIdStr)) {
            RecipeTreeNode shulkerNode = tryTraceShulkerBoxDyeing(itemIdStr, count);
            if (shulkerNode != null) return shulkerNode;
        }

//#if MC >= 12101
        // 按优先级分组查找配方，收集所有可用配方类型
        // 如果有用户偏好的配方类型，将其提前
//#endif
        String preferred = PREFERRED_RECIPE_TYPES.get(itemIdStr);
//#if MC >= 12101
        List<List<RecipeBookUtils.Type>> orderedPriority = recipePriority;
//#else
        //$$ List<List<String>> orderedPriority = recipePriority;
//#endif
        if (preferred != null) {
            orderedPriority = new ArrayList<>(recipePriority);
//#if MC >= 12101
            // 找到包含preferred类型的组，移到最前面
            RecipeBookUtils.Type prefType = jsonToRecipeType(preferred);
//#endif
            for (int i = 0; i < orderedPriority.size(); i++) {
//#if MC >= 12101
                if (orderedPriority.get(i).contains(prefType)) {
//#else
                //$$ if (groupMatchesPreferred(orderedPriority.get(i), preferred)) {
//#endif
                    if (i > 0) {
//#if MC >= 12101
                        List<RecipeBookUtils.Type> group = orderedPriority.remove(i);
                        orderedPriority.add(0, group);
                    }
                    break;
                }
            }
        }

        RecipeDisplayEntry primaryEntry = null;
//#else
                        //$$ List<String> g = orderedPriority.remove(i);
                        //$$ orderedPriority.add(0, g);
                    //$$ }
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ RecipeHelper.RecipeLookupResult primaryResult = null;
//#endif
//#if MC < 260200
        List<Ingredient> primaryIngredients = null;
//#else
        //$$ List<SlotDisplay> primaryIngredients = null;
//#endif
        int primaryResultCount = 0;
//#if MC >= 12101
        RecipeBookUtils.Type primaryTypeEnum = null;
//#else
        //$$ String primaryTypeStr = null;
//#endif
//#if MC >= 260102
        //$$ int primaryVariantCount = 1;
//#endif
        List<String> alternativeTypes = new ArrayList<>();
//#if MC < 260102
        int primaryVariantCount = 1;
//#endif
        boolean waxedBothKinds = false; // 涂蜡铜：同组内同时存在「成型」与「蜜脾涂蜡」配方
        boolean stonecutterAvailable = false; // 涂蜡铜：存在切石机配方（切换环的默认项）

        boolean blockFurnaceRecipe = FURNACE_BLOCKED_ITEM_IDS.contains(itemIdStr);

//#if MC >= 12101
        for (List<RecipeBookUtils.Type> typeGroup : orderedPriority) {
            // 铁粒/金粒/铜粒：屏蔽熔炉配方，避免变成烧炼工具/盔甲的长链条
            if (blockFurnaceRecipe && typeGroup.contains(RecipeBookUtils.Type.FURNACE)) continue;
//#else
        //$$ for (List<String> typeGroup : orderedPriority) {
            //$$ if (blockFurnaceRecipe && typeGroup.contains("smelting")) continue;
//#endif
            ItemStack shadow = new ItemStack(item);
            String recipeLookupKey = itemIdStr + "|" + typeGroup;
            List<?> cachedLookup = recipeLookupCache.get(recipeLookupKey);
            if (cachedLookup == null) {
//#if MC >= 12101 && MC < 260200
                cachedLookup = RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#elseif MC < 12101
                //$$ cachedLookup = RecipeHelper.lookupAllRecipes(shadow, typeGroup, client);
//#else
                //$$ cachedLookup = lookupRecipeEntries(shadow, typeGroup, map);
//#endif
                recipeLookupCache.put(recipeLookupKey, cachedLookup);
            }
            @SuppressWarnings("unchecked")
//#if MC >= 12104
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    (List<Pair<RecipeDisplayId, RecipeDisplayEntry>>) cachedLookup;
//#elseif MC < 12101
            //$$ List<RecipeHelper.RecipeLookupResult> lookup =
                    //$$ (List<RecipeHelper.RecipeLookupResult>) cachedLookup;
//#else
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
                    //$$ (List<Pair<ResourceLocation, RecipeDisplayEntry>>) cachedLookup;
//#endif
//#if MC >= 260102
//$$
//#endif
            if (lookup.isEmpty()) continue;
//#if MC >= 12104 && MC < 260102

            Pair<RecipeDisplayId, RecipeDisplayEntry> pair =
                    selectMainEntry(lookup, itemIdStr, preferred, map);
//#elseif MC < 12101
            //$$ RecipeHelper.RecipeLookupResult sel =
                    //$$ selectMainEntry(lookup, itemIdStr, preferred, client);
            //$$ if (typeGroup.contains("stonecutter")) stonecutterAvailable = true;
            //$$ if ((typeGroup.contains("crafting_shaped") || typeGroup.contains("crafting_shapeless"))
//#elseif MC == 12101
//$$
            //$$ Pair<ResourceLocation, RecipeDisplayEntry> pair =
                    //$$ selectMainEntry(lookup, itemIdStr, preferred);
//#endif
//#if MC >= 12101 && MC < 260102
            if (pair == null) continue;
            RecipeDisplayEntry entry = pair.getRight();
//#elseif MC == 260102
//$$
            //$$ // 遍历查找带合成需求的条目（26.x 部分display条目缺失craftingRequirements）
//#elseif MC >= 260200
//$$
//#endif
//#if MC >= 260102
            //$$ // 床类优先有序（SHAPED）配方：白床走羊毛+木板，避免选到"任意床+白色染料"的循环染色配方
            //$$ boolean preferShaped = itemIdStr.endsWith("_bed");
            //$$ List<RecipeDisplayEntry> candidates = new ArrayList<>();
            //$$ for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
                //$$ RecipeDisplayEntry candidate = pair.getRight();
//#endif
//#if MC == 260102
                //$$ if (candidate.craftingRequirements().isEmpty()) continue;
//#elseif MC >= 260200
                //$$ if (extractIngredientSlots(candidate).isEmpty()) continue;
//#endif
//#if MC >= 260102
                //$$ if (preferShaped
                        //$$ && RecipeBookUtils.Type.fromRecipeDisplay(candidate.display())
                                //$$ != RecipeBookUtils.Type.SHAPED) {
                    //$$ continue;
                //$$ }
                //$$ candidates.add(candidate);
            //$$ }
            //$$ if (candidates.isEmpty()) continue;
            //$$ RecipeDisplayEntry entry = selectMainEntry(candidates, itemIdStr, preferred, map);
//#endif
//#if MC >= 12101

            String typeName = recipeTypeToJson(typeGroup.get(0));

            if (typeGroup.contains(RecipeBookUtils.Type.STONECUTTER)) {
                stonecutterAvailable = true;
            }
            if ((typeGroup.contains(RecipeBookUtils.Type.SHAPED)
                            || typeGroup.contains(RecipeBookUtils.Type.SHAPELESS))
//#endif
                    && isWaxedCopperProduct(itemIdStr)
//#if MC >= 12104 && MC < 260102
                    && hasBothWaxKinds(lookup, map)) {
//#elseif MC < 12101
                    //$$ && hasBothWaxKinds(lookup, client)) {
//#elseif MC == 12101
                    //$$ && hasBothWaxKinds(lookup)) {
//#else
                    //$$ && hasBothWaxKinds(candidates, map)) {
//#endif
                waxedBothKinds = true;
            }
//#if MC < 12101
            //$$ if (primaryResult == null) {
                //$$ primaryResult = sel;
                //$$ primaryIngredients = sel.ingredients();
                //$$ primaryResultCount = sel.resultCount();
                //$$ primaryTypeStr = typeGroup.get(0);
                //$$ primaryVariantCount = Math.max(1, lookup.size());
            //$$ } else {
                //$$ String tn = RecipeHelper.recipeTypeToJson(typeGroup.get(0));
                //$$ if (!alternativeTypes.contains(tn)) alternativeTypes.add(tn);
            //$$ }
        //$$ }
//$$
        //$$ if (primaryResult != null) {
            //$$ if (checkLoop(primaryIngredients, item, prevItem, client))
//#endif
//#if MC >= 12101

            if (primaryEntry == null) {

                primaryEntry = entry;
//#elseif MC == 11701
                //$$ return RecipeTreeNode.base(Registry.ITEM.getKey(item).toString(), count);
//#else
                //$$ return RecipeTreeNode.base(
                        //$$ BuiltInRegistries.ITEM.getKey(item.value()).toString(), count);
//#endif
//#if MC >= 12101 && MC < 260200
                primaryIngredients = entry.craftingRequirements().get();
//#endif
//#if MC == 12101
                //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#elseif MC >= 260200
                //$$ List<SlotDisplay> slots = extractIngredientSlots(entry);
                //$$ if (slots.isEmpty()) {
                    //$$ primaryEntry = null;
                    //$$ continue;
                //$$ }
                //$$ primaryIngredients = slots;
//#endif
//#if MC >= 12104
                List<ItemStack> resultStacks = entry.resultItems(map);
//#endif
//#if MC >= 12101
                if (resultStacks.isEmpty()) {
                    primaryEntry = null;
                    continue;
                }
                primaryResultCount = resultStacks.getFirst().getCount();
                primaryTypeEnum = typeGroup.get(0);
//#endif
//#if MC >= 12101 && MC < 260102
                int validVariantCount = 0;
                for (var p : lookup) {
                    if (!p.getRight().craftingRequirements().isEmpty()) validVariantCount++;
                }
                primaryVariantCount = Math.max(1, validVariantCount);
//#elseif MC >= 260102
                //$$ primaryVariantCount = Math.max(1, candidates.size());
//#endif
//#if MC >= 12101
            } else if (!alternativeTypes.contains(typeName)) {

                alternativeTypes.add(typeName);
            }
        }

        if (primaryEntry != null) {
//#endif
//#if MC >= 12101 && MC < 260200
            List<Ingredient> ingredients = primaryIngredients;
//#elseif MC >= 260200
            //$$ List<SlotDisplay> ingredients = primaryIngredients;
//#endif
//#if MC >= 12101
            int resultCount = primaryResultCount;

            if (checkLoop(ingredients, item, prevItem, map)) {
                return RecipeTreeNode.base(item.getRegisteredName(), count);
            }

//#endif
            depth++;
            RecipeTreeNode node;
            if (WILDCARD_ITEM_IDS.contains(itemIdStr)) {
                node =
                        processWildcardRecipe(
//#if MC >= 12101
                                ingredients,
                                resultCount,
//#else
                                //$$ primaryIngredients,
                                //$$ primaryResultCount,
//#endif
                                count,
                                item,
                                sourceDesc,
//#if MC >= 12101
                                primaryTypeEnum,
                                map);
//#else
                                //$$ primaryTypeStr,
                                //$$ client);
//#endif
            } else {
                node =
                        processRecipe(
//#if MC >= 12101
                                ingredients,
                                resultCount,
//#else
                                //$$ primaryIngredients,
                                //$$ primaryResultCount,
//#endif
                                count,
                                item,
                                sourceDesc,
//#if MC >= 12101
                                primaryTypeEnum,
                                map,
                                primaryEntry.display());
//#else
                                //$$ primaryTypeStr,
                                //$$ client,
                                //$$ primaryResult);
//#endif
            }
            depth--;
            // 涂蜡铜：切换环固定为「切石机 → 成型 → 蜜脾涂蜡」，备选列表=默认项之外的部分
            if (waxedBothKinds) {
                alternativeTypes.clear();
                if (stonecutterAvailable) alternativeTypes.add("crafting_shaped");
                alternativeTypes.add("crafting_honeycomb");
            }
//#if MC >= 12101
            if (node != null && !alternativeTypes.isEmpty()) {
//#else
            //$$ if (node != null && !alternativeTypes.isEmpty())
//#endif
                node.alternativeRecipeTypes = alternativeTypes;
//#if MC >= 12101
            }
//#endif
            if (node != null) {
                node.recipeVariantCount = Math.max(1, primaryVariantCount);
                node.recipeVariantIndex =
                        Math.floorMod(
                                PREFERRED_RECIPE_VARIANTS.getOrDefault(itemIdStr, 0),
                                node.recipeVariantCount);
            }
            return node;
        }

//#if MC == 12101
        //$$ // 无匹配配方 — 尝试从RecipeManager直接兜底查找
//#endif
//#if MC < 12104
        //$$ RecipeFallback fallback = findRecipeFromManager(mcItem, blockFurnaceRecipe);
//#endif
//#if MC < 12101
        //$$ if (fallback != null && !checkLoop(fallback.ingredients, item, prevItem, client)) {
//#elseif MC == 12101
        //$$ if (fallback != null && !checkLoop(fallback.ingredients, item, prevItem, map)) {
//#endif
//#if MC < 12104
            //$$ depth++;
//#endif
//#if MC < 12101
            //$$ RecipeTreeNode node;
            //$$ if (WILDCARD_ITEM_IDS.contains(itemIdStr)) {
                //$$ node =
                        //$$ processWildcardRecipe(
                                //$$ fallback.ingredients,
                                //$$ fallback.resultCount,
                                //$$ count,
                                //$$ item,
                                //$$ sourceDesc,
                                //$$ fallback.type,
                                //$$ client);
            //$$ } else {
                //$$ node =
                        //$$ processRecipe(
                                //$$ fallback.ingredients,
                                //$$ fallback.resultCount,
                                //$$ count,
                                //$$ item,
                                //$$ sourceDesc,
                                //$$ fallback.type,
                                //$$ client,
                                //$$ null);
            //$$ }
//#elseif MC == 12101
            //$$ RecipeTreeNode node =
                    //$$ processRecipe(
                            //$$ fallback.ingredients,
                            //$$ fallback.resultCount,
                            //$$ count,
                            //$$ item,
                            //$$ sourceDesc,
                            //$$ fallback.type,
                            //$$ map,
                            //$$ fallback.recipe);
//#endif
//#if MC < 12104
            //$$ depth--;
//#endif
//#if MC < 12101
            //$$ if (node != null)
                //$$ LitematListMod.LOGGER.info(
                        //$$ "[RawMaterialTreeAnalyzer] RecipeManager兜底成功: {} (类型: {})",
                        //$$ itemIdStr,
                        //$$ fallback.type);
//#elseif MC == 12101
            //$$ if (node != null) {}
//$$
//#endif
//#if MC < 12104
            //$$ return node;
        //$$ }
//$$
//#endif
//#if MC == 11701
        //$$ return RecipeTreeNode.base(Registry.ITEM.getKey(item).toString(), count);
//#elseif MC >= 11904 && MC < 12101
        //$$ return RecipeTreeNode.base(BuiltInRegistries.ITEM.getKey(item.value()).toString(), count);
//#endif
//#if MC >= 12104 && MC < 260200
        // 客户端只同步配方簿显示数据，未解锁或无原料信息时保留为基础材料。

//#elseif MC < 12101
    //$$ }
//$$
    //$$ /** 判断配置分组是否匹配偏好类型（"crafting_honeycomb" 伪类型匹配工作台分组） */
    //$$ private static boolean groupMatchesPreferred(List<String> group, String preferred) {
        //$$ if (group.contains(preferred)) return true;
        //$$ return "crafting_honeycomb".equals(preferred)
                //$$ && (group.contains("crafting_shaped") || group.contains("crafting_shapeless"));
//#endif
//#if MC >= 12101
        return RecipeTreeNode.base(item.getRegisteredName(), count);
//#endif
    }

    /**
     * 在同一配方类型组的多条配方中挑选主配方。
     * - 涂蜡铜制品：默认取「成型」配方（由已涂蜡父材料加工），用户偏好 "crafting_honeycomb" 时取「蜜脾涂蜡」配方；
     * - 苔石/苔石砖：默认取含苔藓的配方（圆石+苔藓）；
     * - 其余情况取第一条有效配方。
     */
//#if MC >= 12104 && MC < 260102
    private static Pair<RecipeDisplayId, RecipeDisplayEntry> selectMainEntry(
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup,
//#elseif MC < 12101
    //$$ private static RecipeHelper.RecipeLookupResult selectMainEntry(
            //$$ List<RecipeHelper.RecipeLookupResult> lookup,
//#elseif MC == 12101
    //$$ private static Pair<ResourceLocation, RecipeDisplayEntry> selectMainEntry(
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup,
//#else
    //$$ private static RecipeDisplayEntry selectMainEntry(
            //$$ List<RecipeDisplayEntry> candidates,
//#endif
            String itemIdStr,
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            String preferred,
//#endif
//#if MC >= 12104
            ContextMap map) {
//#elseif MC < 12101
            //$$ Minecraft client) {
//#else
            //$$ String preferred) {
        //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> valid = new ArrayList<>();
        //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> p : lookup) {
//#endif
//#if MC >= 12104 && MC < 260102
        List<Pair<RecipeDisplayId, RecipeDisplayEntry>> valid = new ArrayList<>();
        for (Pair<RecipeDisplayId, RecipeDisplayEntry> p : lookup) {
//#endif
//#if MC >= 12101 && MC < 260102
            if (!p.getRight().craftingRequirements().isEmpty()) {
                valid.add(p);
            }
        }
        if (valid.isEmpty()) return null;

//#endif
        if (isWaxedCopperProduct(itemIdStr)) {
//#if MC >= 12104 && MC < 260102
            Pair<RecipeDisplayId, RecipeDisplayEntry> honeycombEntry = null;
            Pair<RecipeDisplayId, RecipeDisplayEntry> normalEntry = null;
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> p : valid) {
//#elseif MC < 12101
            //$$ RecipeHelper.RecipeLookupResult honeycombEntry = null;
            //$$ RecipeHelper.RecipeLookupResult normalEntry = null;
            //$$ for (RecipeHelper.RecipeLookupResult p : lookup) {
//#elseif MC == 12101
            //$$ Pair<ResourceLocation, RecipeDisplayEntry> honeycombEntry = null;
            //$$ Pair<ResourceLocation, RecipeDisplayEntry> normalEntry = null;
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> p : valid) {
//#else
            //$$ RecipeDisplayEntry honeycombEntry = null;
            //$$ RecipeDisplayEntry normalEntry = null;
            //$$ for (RecipeDisplayEntry c : candidates) {
//#endif
                boolean honeycomb =
//#if MC >= 12101 && MC < 260102
                        containsIngredient(
//#elseif MC < 12101
                        //$$ containsIngredient(p.ingredients(), "minecraft:honeycomb", client);
//#endif
//#if MC >= 12104 && MC < 260102
                                p.getRight().craftingRequirements().get(), Items.HONEYCOMB, map);
//#elseif MC == 12101
                                //$$ p.getRight().craftingRequirements().get(), Items.HONEYCOMB);
//#elseif MC == 260102
                        //$$ containsIngredient(c.craftingRequirements().get(), Items.HONEYCOMB, map);
//#elseif MC >= 260200
                        //$$ containsIngredient(extractIngredientSlots(c), Items.HONEYCOMB, map);
//#endif
                if (honeycomb && honeycombEntry == null) {
//#if MC < 260102
                    honeycombEntry = p;
//#else
                    //$$ honeycombEntry = c;
//#endif
                } else if (!honeycomb && normalEntry == null) {
//#if MC < 260102
                    normalEntry = p;
//#else
                    //$$ normalEntry = c;
//#endif
                }
            }
            if (honeycombEntry != null && normalEntry != null) {
                return "crafting_honeycomb".equals(preferred) ? honeycombEntry : normalEntry;
            }
        } else if (isMossyItem(itemIdStr)) {
//#if MC >= 12104 && MC < 260102
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> p : valid) {
//#elseif MC < 12101
            //$$ for (RecipeHelper.RecipeLookupResult p : lookup) {
                //$$ if (containsIngredient(p.ingredients(), "minecraft:moss_block", client)) {
//#elseif MC == 12101
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> p : valid) {
//#endif
//#if MC >= 12101 && MC < 260102
                if (containsIngredient(
//#endif
//#if MC >= 12104 && MC < 260102
                        p.getRight().craftingRequirements().get(), Items.MOSS_BLOCK, map)) {
//#elseif MC == 12101
                        //$$ p.getRight().craftingRequirements().get(), Items.MOSS_BLOCK)) {
//#endif
//#if MC < 260102
                    return p;
                }
            }
        }
//#endif
//#if MC >= 12101 && MC < 260102
        int variantIndex = PREFERRED_RECIPE_VARIANTS.getOrDefault(itemIdStr, 0);
        return valid.get(Math.floorMod(variantIndex, valid.size()));
//#elseif MC < 12101
        //$$ return lookup.get(
                //$$ Math.floorMod(PREFERRED_RECIPE_VARIANTS.getOrDefault(itemIdStr, 0), lookup.size()));
//#else
            //$$ for (RecipeDisplayEntry c : candidates) {
//#endif
//#if MC == 260102
                //$$ if (containsIngredient(c.craftingRequirements().get(), Items.MOSS_BLOCK, map)) {
//#elseif MC >= 260200
                //$$ if (containsIngredient(extractIngredientSlots(c), Items.MOSS_BLOCK, map)) {
//#endif
//#if MC >= 260102
                    //$$ return c;
                //$$ }
            //$$ }
        //$$ }
        //$$ return candidates.get(
                //$$ Math.floorMod(
                        //$$ PREFERRED_RECIPE_VARIANTS.getOrDefault(itemIdStr, 0), candidates.size()));
//#endif
    }

    /** 判断同一组配方中是否同时存在「蜜脾涂蜡」与「成型」两类配方（涂蜡铜可切换的前提） */
//#if MC < 260102
    private static boolean hasBothWaxKinds(
//#endif
//#if MC >= 12104 && MC < 260102
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup, ContextMap map) {
//#elseif MC < 12101
            //$$ List<RecipeHelper.RecipeLookupResult> lookup, Minecraft client) {
//#elseif MC == 12101
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup) {
//#else
    //$$ private static boolean hasBothWaxKinds(List<RecipeDisplayEntry> candidates, ContextMap map) {
//#endif
        boolean honeycomb = false;
        boolean normal = false;
//#if MC >= 12104 && MC < 260102
        for (Pair<RecipeDisplayId, RecipeDisplayEntry> p : lookup) {
//#elseif MC < 12101
        //$$ for (RecipeHelper.RecipeLookupResult p : lookup) {
            //$$ if (containsIngredient(p.ingredients(), "minecraft:honeycomb", client)) {
//#elseif MC == 12101
        //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> p : lookup) {
//#endif
//#if MC >= 12101 && MC < 260102
            if (p.getRight().craftingRequirements().isEmpty()) continue;
//#endif
//#if MC >= 12104 && MC < 260102
            if (containsIngredient(
                    p.getRight().craftingRequirements().get(), Items.HONEYCOMB, map)) {
//#elseif MC == 12101
            //$$ if (containsIngredient(p.getRight().craftingRequirements().get(), Items.HONEYCOMB)) {
//#elseif MC >= 260102
        //$$ for (RecipeDisplayEntry c : candidates) {
//#endif
//#if MC == 260102
            //$$ if (containsIngredient(c.craftingRequirements().get(), Items.HONEYCOMB, map)) {
//#elseif MC >= 260200
            //$$ if (containsIngredient(extractIngredientSlots(c), Items.HONEYCOMB, map)) {
//#endif
                honeycomb = true;
            } else {
                normal = true;
            }
        }
        return honeycomb && normal;
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    private static boolean containsIngredient(
//#endif
//#if MC >= 12104 && MC < 260200
            List<Ingredient> ingredients, Item target, ContextMap map) {
//#elseif MC < 12101
            //$$ List<Ingredient> ingredients, String itemId, Minecraft client) {
//#elseif MC == 12101
    //$$ private static boolean containsIngredient(List<Ingredient> ingredients, Item target) {
//#endif
//#if MC < 260200
        for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 260200
            for (ItemStack stack : ing.display().resolveForStacks(map)) {
//#elseif MC < 12101
            //$$ if (RecipeHelper.ingredientContainsItem(ing, itemId, client)) return true;
//#elseif MC == 12101
            //$$ for (ItemStack stack : RecipeBookUtils.getIngredientStacks(ing)) {
//#else
            //$$ List<SlotDisplay> slots, Item target, ContextMap map) {
        //$$ for (SlotDisplay slot : slots) {
            //$$ for (ItemStack stack : slot.resolveForStacks(map)) {
//#endif
//#if MC >= 12101
                if (stack.getItem() == target) return true;
            }
//#endif
        }
        return false;
    }

    /** 判断是否为涂蜡铜制品（waxed_ 前缀，且存在未涂蜡的对应物品，覆盖涂蜡块/台阶/铜链等所有变种） */
    private static boolean isWaxedCopperProduct(String itemIdStr) {
        if (!itemIdStr.startsWith("minecraft:waxed_")) return false;
        String baseId = "minecraft:" + itemIdStr.substring("minecraft:waxed_".length());
//#if MC >= 12101 && MC < 12111
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(baseId));
//#elseif MC == 11701
        //$$ ResourceLocation base = ResourceLocation.tryParse(baseId);
        //$$ return base != null && Registry.ITEM.containsKey(base);
//#elseif MC >= 11904 && MC < 12101
        //$$ return BuiltInRegistries.ITEM.containsKey(ResourceLocation.tryParse(baseId));
//#elseif MC == 12111
        //$$ return BuiltInRegistries.ITEM.containsKey(Identifier.parse(baseId));
//#elseif MC == 260102
        //$$ return BuiltInRegistries.ITEM.get(Identifier.parse(baseId)).isPresent();
//#else
        //$$ return BuiltInRegistries.ITEM.getOptional(Identifier.parse(baseId)).isPresent();
//#endif
    }

    /** 苔石/苔石砖（配方：圆石+苔藓 或 圆石+藤蔓，默认苔藓且苔藓/藤蔓可替换） */
    private static boolean isMossyItem(String itemIdStr) {
        return "minecraft:mossy_cobblestone".equals(itemIdStr)
                || "minecraft:mossy_stone_bricks".equals(itemIdStr);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
    }

//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12111
    //$$ /**
     //$$ * 糖特殊处理：默认使用甘蔗配方，可通过点击工作台图标切换为蜂蜜瓶配方。
     //$$ * 两条配方同为无序合成，无法用配方类型区分，故按原料是否含蜂蜜瓶来挑选，
     //$$ * 并以伪类型 "crafting_honey_bottle" 作为备选项。
     //$$ */
//#endif
//#if MC == 11701
    //$$ private RecipeTreeNode tryTraceSugar(int count, Item item, String sourceDesc) {
//#elseif MC >= 260200
    //$$ /**
     //$$ * 26.2 自建配方条目查找。26.2 起服务器只通过 RecipeBookAddPacket 下发配方条目，
     //$$ * 且条目可能缺失 craftingRequirements，maLib 的 getDisplayEntryFromRecipeBook
     //$$ * 会因依赖该字段而过滤掉全部条目；这里直接遍历客户端配方书 known 图，
     //$$ * 采用与 maLib 相同的匹配条件（但不依赖 craftingRequirements）。
     //$$ */
    //$$ private static List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookupRecipeEntries(
            //$$ ItemStack shadow, List<RecipeBookUtils.Type> typeGroup, ContextMap map) {
        //$$ Minecraft client = Minecraft.getInstance();
        //$$ if (client.level == null || client.player == null) return List.of();
        //$$ var book = (IMixinClientRecipeBook) client.player.getRecipeBook();
        //$$ Map<RecipeDisplayId, RecipeDisplayEntry> known = book.malilib_getRecipeMap();
        //$$ if (known == null || known.isEmpty()) return List.of();
        //$$ FeatureFlagSet flags = client.level.enabledFeatures();
        //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> out = new ArrayList<>();
        //$$ for (Map.Entry<RecipeDisplayId, RecipeDisplayEntry> e : known.entrySet()) {
            //$$ RecipeDisplayEntry entry = e.getValue();
            //$$ RecipeBookUtils.Type type = RecipeBookUtils.Type.fromRecipeDisplay(entry.display());
            //$$ if (type == null || !typeGroup.contains(type)) continue;
            //$$ if (!entry.display().isEnabled(flags)) continue;
            //$$ if (entry.display().result() instanceof SlotDisplay.SmithingTrimDemoSlotDisplay)
                //$$ continue;
            //$$ ItemStack resolved = entry.display().result().resolveForFirstStack(map);
            //$$ if (resolved.isEmpty()) continue;
            //$$ if (!ItemStack.isSameItem(shadow, resolved)) continue;
            //$$ out.add(Pair.of(e.getKey(), entry));
            //$$ if (out.size() >= 3) break;
        //$$ }
        //$$ return out;
    //$$ }
//$$
    //$$ /**
     //$$ * 提取配方条目的原料槽位列表。
     //$$ * 优先使用服务器下发的 craftingRequirements（转为 SlotDisplay）；
     //$$ * 26.2 起服务器可能不再填充该字段，此时直接从 display 实现类读取原料。
     //$$ */
    //$$ private static List<SlotDisplay> extractIngredientSlots(RecipeDisplayEntry entry) {
        //$$ if (entry.craftingRequirements().isPresent()) {
            //$$ List<SlotDisplay> out = new ArrayList<>();
            //$$ for (Ingredient ing : entry.craftingRequirements().get()) {
                //$$ SlotDisplay slot = ing.display();
                //$$ if (!(slot instanceof SlotDisplay.Empty)) out.add(slot);
            //$$ }
            //$$ return out;
        //$$ }
        //$$ if (entry.display() instanceof ShapedCraftingRecipeDisplay shaped) {
            //$$ List<SlotDisplay> out = new ArrayList<>();
            //$$ for (SlotDisplay slot : shaped.ingredients()) {
                //$$ if (!(slot instanceof SlotDisplay.Empty)) out.add(slot);
            //$$ }
            //$$ return out;
        //$$ }
        //$$ if (entry.display() instanceof ShapelessCraftingRecipeDisplay shapeless) {
            //$$ List<SlotDisplay> out = new ArrayList<>();
            //$$ for (SlotDisplay slot : shapeless.ingredients()) {
                //$$ if (!(slot instanceof SlotDisplay.Empty)) out.add(slot);
            //$$ }
            //$$ return out;
        //$$ }
        //$$ if (entry.display() instanceof SmithingRecipeDisplay smithing) {
            //$$ return List.of(smithing.template(), smithing.base(), smithing.addition());
        //$$ }
        //$$ if (entry.display() instanceof StonecutterRecipeDisplay stonecutter) {
            //$$ return List.of(stonecutter.input());
        //$$ }
        //$$ if (entry.display() instanceof FurnaceRecipeDisplay furnace) {
            //$$ return List.of(furnace.ingredient());
        //$$ }
        //$$ return List.of();
    //$$ }
//$$
    //$$ /**
     //$$ * 糖特殊处理：默认使用甘蔗配方，可通过点击工作台图标切换为蜂蜜瓶配方。
     //$$ * 两条配方同为 crafting_shapeless 且 group 相同，无法用配方类型区分，
     //$$ * 故按原料是否含蜂蜜瓶来挑选，并以伪类型 "crafting_honey_bottle" 作为备选项。
     //$$ */
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
    //$$ private RecipeTreeNode tryTraceSugar(int count, Holder<Item> item, String sourceDesc) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ Minecraft client = Minecraft.getInstance();
        //$$ if (client.level == null) return null;
//#endif
//#if MC >= 260200
        //$$ ContextMap map = RecipeBookUtils.getMap(client);
//#endif
//#if MC == 11701 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ ItemStack shadow = new ItemStack(item);
//#elseif MC == 12101
        //$$ HolderLookup.Provider map = RecipeBookUtils.getMap(client);
//#elseif MC >= 12104 && MC < 12110
        //$$ ContextMap map = RecipeBookUtils.getMap(client);
//#endif
//#if MC >= 11904 && MC < 12110
        //$$ ItemStack shadow = new ItemStack(item.value());
//#endif
//#if MC < 12101
        //$$ RecipeHelper.RecipeLookupResult caneEntry = null;
        //$$ RecipeHelper.RecipeLookupResult honeyEntry = null;
        //$$ for (RecipeHelper.RecipeLookupResult result :
                //$$ RecipeHelper.lookupAllRecipes(shadow, List.of("crafting_shapeless"), client)) {
            //$$ boolean hasHoney = false;
            //$$ for (Ingredient ing : result.ingredients()) {
                //$$ if (RecipeHelper.ingredientContainsItem(ing, "minecraft:honey_bottle", client)) {
                    //$$ hasHoney = true;
                    //$$ break;
                //$$ }
            //$$ }
            //$$ if (hasHoney) {
                //$$ if (honeyEntry == null) honeyEntry = result;
            //$$ } else if (caneEntry == null) {
                //$$ caneEntry = result;
            //$$ }
        //$$ }
//#elseif MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
//$$
        //$$ RecipeDisplayEntry caneEntry = null;
        //$$ RecipeDisplayEntry honeyEntry = null;
        //$$ RecipeBookUtils.Type recipeType = null;
        //$$ for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
//#endif
//#if MC == 12101
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#elseif MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101 && MC < 12110
                    //$$ RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif
//#if MC == 12101
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> pair : lookup) {
//#elseif MC >= 260200
                    //$$ lookupRecipeEntries(shadow, typeGroup, map);
//#endif
//#if MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC >= 12101 && MC < 12110
                //$$ if (entry.craftingRequirements().isEmpty()) continue;
//#endif
//#if MC == 12101
                //$$ if (containsIngredient(entry.craftingRequirements().get(), Items.HONEY_BOTTLE)) {
//#elseif MC >= 12104 && MC < 12110
                //$$ if (containsIngredient(
                        //$$ entry.craftingRequirements().get(), Items.HONEY_BOTTLE, map)) {
//#elseif MC >= 260200
                //$$ List<SlotDisplay> slots = extractIngredientSlots(entry);
                //$$ if (slots.isEmpty()) continue;
                //$$ if (containsIngredient(slots, Items.HONEY_BOTTLE, map)) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                    //$$ if (honeyEntry == null) {
                        //$$ honeyEntry = entry;
                        //$$ recipeType = typeGroup.get(0);
                    //$$ }
                //$$ } else if (caneEntry == null) {
                    //$$ caneEntry = entry;
                    //$$ recipeType = typeGroup.get(0);
                //$$ }
            //$$ }
            //$$ if (caneEntry != null && honeyEntry != null) break;
        //$$ }
//$$
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ String preferred = PREFERRED_RECIPE_TYPES.get("minecraft:sugar");
//#endif
//#if MC < 12101
        //$$ RecipeHelper.RecipeLookupResult chosen =
//#elseif MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ RecipeDisplayEntry chosen =
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ "crafting_honey_bottle".equals(preferred) ? honeyEntry : caneEntry;
//#endif
//#if MC < 12101
        //$$ if (chosen == null) chosen = caneEntry != null ? caneEntry : honeyEntry;
        //$$ if (chosen == null) return null;
//#elseif MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ if (chosen == null) {
            //$$ chosen = caneEntry != null ? caneEntry : honeyEntry;
        //$$ }
        //$$ if (chosen == null || recipeType == null) return null;
//$$
//#endif
//#if MC == 12101
        //$$ List<ItemStack> resultStacks = chosen.getStacks(map);
//#elseif MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ List<ItemStack> resultStacks = chosen.resultItems(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ if (resultStacks.isEmpty()) return null;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
//$$
        //$$ depth++;
        //$$ RecipeTreeNode node =
                //$$ processRecipe(
//#endif
//#if MC < 12101
                        //$$ chosen.ingredients(),
                        //$$ chosen.resultCount(),
//#elseif MC >= 12101 && MC < 12110
                        //$$ chosen.craftingRequirements().get(),
//#elseif MC >= 260200
                        //$$ extractIngredientSlots(chosen),
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                        //$$ resultStacks.getFirst().getCount(),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                        //$$ count,
                        //$$ item,
                        //$$ sourceDesc,
//#endif
//#if MC < 12101
                        //$$ "crafting_shapeless",
                        //$$ client,
                        //$$ chosen);
//#elseif MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
                        //$$ recipeType,
                        //$$ map,
                        //$$ chosen.display());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ depth--;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ // 仅当两种配方都存在时才提供切换项
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ if (node != null && caneEntry != null && honeyEntry != null) {
            //$$ node.alternativeRecipeTypes = List.of("crafting_honey_bottle");
        //$$ }
        //$$ return node;
    //$$ }
//$$
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
    private RecipeTreeNode tryTraceSmoothStoneSlab(String itemIdStr, int count, ContextMap map) {
//#elseif MC < 12101
    //$$ private RecipeTreeNode tryTraceSmoothStoneSlab(String itemIdStr, int count, Minecraft client) {
//#elseif MC == 12101
    //$$ private RecipeTreeNode tryTraceSmoothStoneSlab(
            //$$ String itemIdStr, int count, HolderLookup.Provider map) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        String preferred = PREFERRED_RECIPE_TYPES.get(itemIdStr);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        List<List<RecipeBookUtils.Type>> orderedPriority = recipePriority;
//#elseif MC < 12101
        //$$ List<List<String>> orderedPriority = recipePriority;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        if (preferred != null) {
            orderedPriority = new ArrayList<>(recipePriority);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            RecipeBookUtils.Type prefType = jsonToRecipeType(preferred);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            for (int i = 0; i < orderedPriority.size(); i++) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                if (orderedPriority.get(i).contains(prefType)) {
//#elseif MC < 12101
                //$$ if (groupMatchesPreferred(orderedPriority.get(i), preferred)) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    if (i > 0) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        List<RecipeBookUtils.Type> group = orderedPriority.remove(i);
                        orderedPriority.add(0, group);
                    }
                    break;
                }
            }
        }

        RecipeDisplayEntry primaryEntry = null;
//#elseif MC < 12101
                        //$$ List<String> g = orderedPriority.remove(i);
                        //$$ orderedPriority.add(0, g);
                    //$$ }
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
        //$$ RecipeHelper.RecipeLookupResult primaryResult = null;
//#endif
//#if MC < 12111
        List<Ingredient> primaryIngredients = null;
//#elseif MC >= 260200
        //$$ List<SlotDisplay> primaryIngredients = null;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        int primaryResultCount = 0;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        RecipeBookUtils.Type primaryType = null;
//#elseif MC < 12101
        //$$ String primaryType = null;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        List<String> alternativeTypes = new ArrayList<>();
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400

        for (List<RecipeBookUtils.Type> typeGroup : orderedPriority) {
//#elseif MC < 12101
        //$$ for (List<String> typeGroup : orderedPriority) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            ItemStack shadow =
//#endif
//#if MC == 11701
                    //$$ new ItemStack(Registry.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#elseif MC >= 11904 && MC < 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    new ItemStack(
//#elseif MC < 12101
            //$$ RecipeHelper.RecipeLookupResult lookup =
                    //$$ RecipeHelper.lookupRecipe(shadow, typeGroup, client);
            //$$ if (lookup == null) continue;
            //$$ if (primaryResult == null) {
                //$$ primaryResult = lookup;
                //$$ primaryIngredients = lookup.ingredients();
                //$$ primaryResultCount = lookup.resultCount();
//#elseif MC == 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemIdStr)));
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12104 && MC < 12111
                            BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(itemIdStr)));
//#elseif MC >= 260200
                            //$$ BuiltInRegistries.ITEM
                                    //$$ .getOptional(Identifier.parse(itemIdStr))
                                    //$$ .orElse(null));
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101 && MC < 12111
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#elseif MC >= 260200
                    //$$ lookupRecipeEntries(shadow, typeGroup, map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            if (lookup.isEmpty()) continue;

//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            Pair<RecipeDisplayId, RecipeDisplayEntry> pair = lookup.getFirst();
//#elseif MC == 12101
            //$$ Pair<ResourceLocation, RecipeDisplayEntry> pair = lookup.getFirst();
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC >= 12101 && MC < 12111
            if (entry.craftingRequirements().isEmpty()) continue;
//#elseif MC >= 260200
            //$$ List<SlotDisplay> slots = extractIngredientSlots(entry);
            //$$ if (slots.isEmpty()) continue;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400

            String typeName = recipeTypeToJson(typeGroup.get(0));

            if (primaryEntry == null) {
                primaryEntry = entry;
//#endif
//#if MC >= 12101 && MC < 12111
                primaryIngredients = entry.craftingRequirements().get();
//#endif
//#if MC == 12101
                //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#elseif MC >= 260200
                //$$ primaryIngredients = slots;
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                List<ItemStack> resultStacks = entry.resultItems(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                if (resultStacks.isEmpty()) {
                    primaryEntry = null;
                    continue;
                }
                primaryResultCount = resultStacks.getFirst().getCount();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                primaryType = typeGroup.get(0);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            } else if (!alternativeTypes.contains(typeName)) {
                alternativeTypes.add(typeName);
            }
        }

        if (primaryEntry != null) {
//#elseif MC < 12101
            //$$ } else {
                //$$ String tn = RecipeHelper.recipeTypeToJson(typeGroup.get(0));
                //$$ if (!alternativeTypes.contains(tn)) alternativeTypes.add(tn);
            //$$ }
        //$$ }
        //$$ if (primaryResult != null) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            depth++;
            RecipeTreeNode node =
                    processRecipe(
                            primaryIngredients,
                            primaryResultCount,
                            count,
//#endif
//#if MC >= 11904 && MC < 12111
                            BuiltInRegistries.ITEM
//#elseif MC == 11701
                            //$$ getEntry(Registry.ITEM.get(ResourceLocation.tryParse(itemIdStr))),
//#endif
//#if MC >= 12104 && MC < 12111
                                    .getValue(ResourceLocation.parse(itemIdStr))
//#elseif MC >= 11904 && MC < 12101
                                    //$$ .get(ResourceLocation.tryParse(itemIdStr))
//#elseif MC == 12101
                                    //$$ .get(ResourceLocation.parse(itemIdStr))
//#endif
//#if MC >= 11904 && MC < 12111
                                    .builtInRegistryHolder(),
//#elseif MC >= 260200
                            //$$ BuiltInRegistries.ITEM.wrapAsHolder(
                                    //$$ BuiltInRegistries.ITEM
                                            //$$ .getOptional(Identifier.parse(itemIdStr))
                                            //$$ .orElse(null)),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            "平滑石半砖溯源",
                            primaryType,
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            map,
                            primaryEntry.display());
//#elseif MC < 12101
                            //$$ client,
                            //$$ primaryResult);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            depth--;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            if (node != null && !alternativeTypes.isEmpty()) {
//#elseif MC < 12101
            //$$ if (node != null && !alternativeTypes.isEmpty())
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                node.alternativeRecipeTypes = alternativeTypes;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            return node;
        }
        return null;
    }

    private RecipeTreeNode tryTraceChiseledQuartzBlock(
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            String itemIdStr, int count, ContextMap map) {
//#elseif MC < 12101
            //$$ String itemIdStr, int count, Minecraft client) {
//#elseif MC == 12101
            //$$ String itemIdStr, int count, HolderLookup.Provider map) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        // 优先使用石英块作为原料的配方（切石机或工作台），而非石英台阶
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        String preferred = PREFERRED_RECIPE_TYPES.get(itemIdStr);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        List<List<RecipeBookUtils.Type>> orderedPriority = recipePriority;
//#elseif MC < 12101
        //$$ List<List<String>> orderedPriority = recipePriority;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        if (preferred != null) {
            orderedPriority = new ArrayList<>(recipePriority);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            RecipeBookUtils.Type prefType = jsonToRecipeType(preferred);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            for (int i = 0; i < orderedPriority.size(); i++) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                if (orderedPriority.get(i).contains(prefType)) {
//#elseif MC < 12101
                //$$ if (groupMatchesPreferred(orderedPriority.get(i), preferred)) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    if (i > 0) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        List<RecipeBookUtils.Type> group = orderedPriority.remove(i);
                        orderedPriority.add(0, group);
                    }
                    break;
                }
            }
        }

        RecipeDisplayEntry primaryEntry = null;
//#elseif MC < 12101
                        //$$ List<String> g = orderedPriority.remove(i);
                        //$$ orderedPriority.add(0, g);
                    //$$ }
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
        //$$ RecipeHelper.RecipeLookupResult primaryResult = null;
//#endif
//#if MC < 12111
        List<Ingredient> primaryIngredients = null;
//#elseif MC >= 260200
        //$$ List<SlotDisplay> primaryIngredients = null;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        int primaryResultCount = 0;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        RecipeBookUtils.Type primaryType = null;
//#elseif MC < 12101
        //$$ String primaryType = null;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        List<String> alternativeTypes = new ArrayList<>();
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400

        for (List<RecipeBookUtils.Type> typeGroup : orderedPriority) {
//#elseif MC < 12101
        //$$ for (List<String> typeGroup : orderedPriority) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            ItemStack shadow =
//#endif
//#if MC == 11701
                    //$$ new ItemStack(Registry.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#elseif MC >= 11904 && MC < 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    new ItemStack(
//#elseif MC < 12101
            //$$ List<RecipeHelper.RecipeLookupResult> allResults =
                    //$$ RecipeHelper.lookupAllRecipes(shadow, typeGroup, client);
            //$$ for (RecipeHelper.RecipeLookupResult lookup : allResults) {
                //$$ boolean usesQuartzBlock = false;
                //$$ for (Ingredient ing : lookup.ingredients()) {
                    //$$ if (RecipeHelper.ingredientContainsItem(
                            //$$ ing, "minecraft:quartz_block", client)) {
                        //$$ usesQuartzBlock = true;
                        //$$ break;
                    //$$ }
                //$$ }
                //$$ if (usesQuartzBlock) {
                    //$$ String tn = RecipeHelper.recipeTypeToJson(typeGroup.get(0));
                    //$$ if (primaryResult == null) {
                        //$$ primaryResult = lookup;
                        //$$ primaryIngredients = lookup.ingredients();
                        //$$ primaryResultCount = lookup.resultCount();
                        //$$ primaryType = typeGroup.get(0);
                    //$$ } else if (!alternativeTypes.contains(tn)) alternativeTypes.add(tn);
                //$$ }
            //$$ }
        //$$ }
        //$$ if (primaryResult != null) {
//#elseif MC == 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemIdStr)));
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12104 && MC < 12111
                            BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(itemIdStr)));
//#elseif MC >= 260200
                            //$$ BuiltInRegistries.ITEM
                                    //$$ .getOptional(Identifier.parse(itemIdStr))
                                    //$$ .orElse(null));
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101 && MC < 12111
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif
//#if MC == 12101
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> pair : lookup) {
//#elseif MC >= 260200
                    //$$ lookupRecipeEntries(shadow, typeGroup, map);
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC >= 12101 && MC < 12111
                if (entry.craftingRequirements().isPresent()) {
                    List<Ingredient> ingredients = entry.craftingRequirements().get();
//#elseif MC >= 260200
                //$$ List<SlotDisplay> ingredients = extractIngredientSlots(entry);
                //$$ if (!ingredients.isEmpty()) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    boolean usesQuartzBlock = false;
//#endif
//#if MC >= 12101 && MC < 12111
                    for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 12111
                        SlotDisplay display = ing.display();
//#elseif MC == 12101
                        //$$ List<ItemStack> stacks = RecipeBookUtils.getIngredientStacks(ing);
//#elseif MC >= 260200
                    //$$ for (SlotDisplay display : ingredients) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        List<ItemStack> stacks = display.resolveForStacks(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        for (ItemStack stack : stacks) {
                            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            if ("minecraft:quartz_block".equals(id)) {
                                usesQuartzBlock = true;
                                break;
                            }
                        }
                        if (usesQuartzBlock) break;
                    }
                    if (usesQuartzBlock) {
                        String typeName = recipeTypeToJson(typeGroup.get(0));
                        if (primaryEntry == null) {
                            primaryEntry = entry;
                            primaryIngredients = ingredients;
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            List<ItemStack> resultStacks = entry.resultItems(map);
//#elseif MC == 12101
                            //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            if (resultStacks.isEmpty()) {
                                primaryEntry = null;
                                continue;
                            }
                            primaryResultCount = resultStacks.getFirst().getCount();
                            primaryType = typeGroup.get(0);
                        } else if (!alternativeTypes.contains(typeName)) {
                            alternativeTypes.add(typeName);
                        }
                    }
                }
            }
        }

        if (primaryEntry != null) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            depth++;
            RecipeTreeNode node =
                    processRecipe(
                            primaryIngredients,
                            primaryResultCount,
                            count,
//#endif
//#if MC >= 11904 && MC < 12111
                            BuiltInRegistries.ITEM
//#elseif MC == 11701
                            //$$ getEntry(Registry.ITEM.get(ResourceLocation.tryParse(itemIdStr))),
//#endif
//#if MC >= 12104 && MC < 12111
                                    .getValue(ResourceLocation.parse(itemIdStr))
//#elseif MC >= 11904 && MC < 12101
                                    //$$ .get(ResourceLocation.tryParse(itemIdStr))
//#elseif MC == 12101
                                    //$$ .get(ResourceLocation.parse(itemIdStr))
//#endif
//#if MC >= 11904 && MC < 12111
                                    .builtInRegistryHolder(),
//#elseif MC >= 260200
                            //$$ BuiltInRegistries.ITEM.wrapAsHolder(
                                    //$$ BuiltInRegistries.ITEM
                                            //$$ .getOptional(Identifier.parse(itemIdStr))
                                            //$$ .orElse(null)),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            "雕纹石英溯源",
                            primaryType,
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                            map,
                            primaryEntry.display());
//#elseif MC < 12101
                            //$$ client,
                            //$$ primaryResult);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            depth--;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            if (node != null && !alternativeTypes.isEmpty()) {
//#elseif MC < 12101
            //$$ if (node != null && !alternativeTypes.isEmpty())
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                node.alternativeRecipeTypes = alternativeTypes;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            return node;
        }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        // 没有石英块配方，回退到默认行为
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        return null;
    }

//#endif
//#if MC < 12101
    //$$ private RecipeTreeNode tryTraceBedDyeing(
//#endif
//#if MC >= 12101 && MC < 12111
    /**
     * 染色床特殊处理：查找染色配方（染料+白色床）。
     */
//#elseif MC == 11701
            //$$ String itemIdStr, int count, Item item, String sourceDesc, Minecraft client) {
        //$$ ItemStack shadow = new ItemStack(item);
//#elseif MC >= 11904 && MC < 12101
            //$$ String itemIdStr, int count, Holder<Item> item, String sourceDesc, Minecraft client) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
    /**
     * 白色床/白色羊毛专用：跳过"白染料+彩色床/羊毛→白色"的回染配方，避免循环分解。
     * 只接受不含床（白羊毛时还不含白色染料）的合成配方：白床=羊毛x3+木板x3，白羊毛=线x4。
     */
    private RecipeTreeNode tryTraceWhiteDyeable(
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            String itemIdStr, int count, Holder<Item> item, String sourceDesc, ContextMap map) {
//#elseif MC == 12101
            //$$ String itemIdStr,
            //$$ int count,
            //$$ Holder<Item> item,
            //$$ String sourceDesc,
            //$$ HolderLookup.Provider map) {
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        ItemStack shadow = new ItemStack(item.value());
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        boolean isWhiteWool = "minecraft:white_wool".equals(itemIdStr);
        for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
//#elseif MC < 12101
        //$$ for (List<String> typeGroup : recipePriority) {
            //$$ List<RecipeHelper.RecipeLookupResult> allResults =
                    //$$ RecipeHelper.lookupAllRecipes(shadow, typeGroup, client);
            //$$ for (RecipeHelper.RecipeLookupResult lookup : allResults) {
                //$$ boolean hasBed = false;
                //$$ for (Ingredient ing : lookup.ingredients()) {
                    //$$ if (RecipeHelper.ingredientContainsBed(ing, client)) {
                        //$$ hasBed = true;
                        //$$ break;
                    //$$ }
                //$$ }
                //$$ if (hasBed) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#elseif MC == 12101
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101 && MC < 12111
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif
//#if MC == 12101
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> pair : lookup) {
//#elseif MC >= 260200
                    //$$ lookupRecipeEntries(shadow, typeGroup, map);
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC >= 12101 && MC < 12111
                if (!entry.craftingRequirements().isPresent()) continue;
                List<Ingredient> ingredients = entry.craftingRequirements().get();
//#endif
//#if MC == 12101
                //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#elseif MC >= 260200
                //$$ List<SlotDisplay> ingredients = extractIngredientSlots(entry);
                //$$ if (ingredients.isEmpty()) continue;
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                List<ItemStack> resultStacks = entry.resultItems(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                if (resultStacks.isEmpty()) continue;
                int resultCount = resultStacks.getFirst().getCount();
//#endif
//#if MC >= 260200
                //$$ // 跳过染色配方：原料含床，或白色羊毛原料含白色染料
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                boolean isRedye = false;
//#endif
//#if MC >= 12101 && MC < 12111
                for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 12111
                    SlotDisplay display = ing.display();
//#elseif MC == 12101
                    //$$ List<ItemStack> stacks = RecipeBookUtils.getIngredientStacks(ing);
//#elseif MC >= 260200
                //$$ for (SlotDisplay display : ingredients) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    List<ItemStack> stacks = display.resolveForStacks(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    for (ItemStack stack : stacks) {
                        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        if (id.endsWith("_bed")
                                || (isWhiteWool && id.equals("minecraft:white_dye"))) {
                            isRedye = true;
                            break;
                        }
                    }
                    if (isRedye) break;
                }
                if (!isRedye) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    depth++;
                    RecipeTreeNode node =
                            processWildcardRecipe(
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                                    ingredients,
                                    resultCount,
//#elseif MC < 12101
                                    //$$ lookup.ingredients(),
                                    //$$ lookup.resultCount(),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                                    count,
                                    item,
                                    sourceDesc,
                                    typeGroup.get(0),
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                                    map);
//#elseif MC < 12101
                                    //$$ client);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    depth--;
                    return node;
                }
            }
        }
        return null;
    }

//#endif
//#if MC < 12101
    //$$ /**
     //$$ * 白色床/白色羊毛专用：优先选择「合成配方」而非「回染配方」。
     //$$ * 白床回染配方（白染料+任意彩色床→白床）与白羊毛回染配方（白染料+任意彩色羊毛→白羊毛）
     //$$ * 会造成循环分解（白床→黑床+白染料→…）；这里只接受不含床/染料的配方，
     //$$ * 即 羊毛x3+木板x3 与 线x4 的合成配方。
     //$$ */
    //$$ private RecipeTreeNode tryTraceWhiteDyeable(
//#endif
//#if MC == 11701
            //$$ String itemIdStr, int count, Item item, String sourceDesc, Minecraft client) {
        //$$ ItemStack shadow = new ItemStack(item);
//#elseif MC >= 11904 && MC < 12101
            //$$ String itemIdStr, int count, Holder<Item> item, String sourceDesc, Minecraft client) {
//#elseif MC >= 260200
    //$$ /**
     //$$ * 染色床特殊处理：查找染色配方（染料+白色床）。
     //$$ */
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
    private RecipeTreeNode tryTraceBedDyeing(
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            String itemIdStr, int count, Holder<Item> item, String sourceDesc, ContextMap map) {
//#elseif MC == 12101
            //$$ String itemIdStr,
            //$$ int count,
            //$$ Holder<Item> item,
            //$$ String sourceDesc,
            //$$ HolderLookup.Provider map) {
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        ItemStack shadow = new ItemStack(item.value());
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
        for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
//#elseif MC < 12101
        //$$ boolean isWhiteWool = "minecraft:white_wool".equals(itemIdStr);
        //$$ for (List<String> typeGroup : recipePriority) {
            //$$ List<RecipeHelper.RecipeLookupResult> allResults =
                    //$$ RecipeHelper.lookupAllRecipes(shadow, typeGroup, client);
            //$$ for (RecipeHelper.RecipeLookupResult lookup : allResults) {
                //$$ boolean isRedye = false;
                //$$ for (Ingredient ing : lookup.ingredients()) {
                    //$$ if (RecipeHelper.ingredientContainsBed(ing, client)) {
                        //$$ isRedye = true;
                        //$$ break;
                    //$$ }
                    //$$ if (isWhiteWool
                            //$$ && RecipeHelper.ingredientContainsItem(
                                    //$$ ing, "minecraft:white_dye", client)) {
                        //$$ isRedye = true;
                        //$$ break;
                    //$$ }
                //$$ }
                //$$ if (!isRedye) {
                    //$$ depth++;
                    //$$ RecipeTreeNode node =
                            //$$ processWildcardRecipe(
                                    //$$ lookup.ingredients(),
                                    //$$ lookup.resultCount(),
                                    //$$ count,
                                    //$$ item,
                                    //$$ sourceDesc,
                                    //$$ typeGroup.get(0),
                                    //$$ client);
                    //$$ depth--;
                    //$$ return node;
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#elseif MC == 12101
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101 && MC < 12111
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif
//#if MC == 12101
            //$$ for (Pair<ResourceLocation, RecipeDisplayEntry> pair : lookup) {
//#elseif MC >= 260200
                    //$$ lookupRecipeEntries(shadow, typeGroup, map);
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC >= 12101 && MC < 12111
                if (entry.craftingRequirements().isPresent()) {
                    List<Ingredient> ingredients = entry.craftingRequirements().get();
//#endif
//#if MC == 12101
                    //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#elseif MC >= 260200
                //$$ List<SlotDisplay> ingredients = extractIngredientSlots(entry);
                //$$ if (!ingredients.isEmpty()) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    List<ItemStack> resultStacks = entry.resultItems(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    if (resultStacks.isEmpty()) continue;
                    int resultCount = resultStacks.getFirst().getCount();
                    boolean hasBed = false;
//#endif
//#if MC >= 12101 && MC < 12111
                    for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 12111
                        SlotDisplay display = ing.display();
//#elseif MC == 12101
                        //$$ List<ItemStack> stacks = RecipeBookUtils.getIngredientStacks(ing);
//#elseif MC >= 260200
                    //$$ for (SlotDisplay display : ingredients) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        List<ItemStack> stacks = display.resolveForStacks(map);
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                        for (ItemStack stack : stacks) {
                            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            if (id.endsWith("_bed")) {
                                hasBed = true;
                                break;
                            }
                        }
                        if (hasBed) break;
                    }
                    if (hasBed) {
                        depth++;
                        RecipeTreeNode node =
                                processWildcardRecipe(
                                        ingredients,
                                        resultCount,
                                        count,
                                        item,
                                        sourceDesc,
                                        typeGroup.get(0),
                                        map);
                        depth--;
                        return node;
                    }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                }
            }
        }
        return null;
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    }

//#endif
//#if MC == 12110 || MC == 260102
    /**
     * 糖特殊处理：默认使用甘蔗配方，可通过点击工作台图标切换为蜂蜜瓶配方。
     * 两条配方同为 crafting_shapeless 且 group 相同，无法用配方类型区分，
     * 故按原料是否含蜂蜜瓶来挑选，并以伪类型 "crafting_honey_bottle" 作为备选项。
     */
//#endif
//#if MC >= 12110 && MC < 260200
    private RecipeTreeNode tryTraceSugar(int count, Holder<Item> item, String sourceDesc) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return null;
        ContextMap map = RecipeBookUtils.getMap(client);
//#endif
//#if MC >= 12110 && MC < 260102
        ItemStack shadow = new ItemStack(item.value());
//#elseif MC == 260102
        //$$ ItemStack shadow = new ItemStack(item);
//#endif
//#if MC >= 12110 && MC < 260200

        RecipeDisplayEntry caneEntry = null;
        RecipeDisplayEntry honeyEntry = null;
        RecipeBookUtils.Type recipeType = null;
        for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
            for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
                RecipeDisplayEntry entry = pair.getRight();
                if (entry.craftingRequirements().isEmpty()) continue;
                if (containsIngredient(
                        entry.craftingRequirements().get(), Items.HONEY_BOTTLE, map)) {
                    if (honeyEntry == null) {
                        honeyEntry = entry;
                        recipeType = typeGroup.get(0);
                    }
                } else if (caneEntry == null) {
                    caneEntry = entry;
                    recipeType = typeGroup.get(0);
                }
            }
            if (caneEntry != null && honeyEntry != null) break;
        }

        String preferred = PREFERRED_RECIPE_TYPES.get("minecraft:sugar");
        RecipeDisplayEntry chosen =
                "crafting_honey_bottle".equals(preferred) ? honeyEntry : caneEntry;
        if (chosen == null) {
            chosen = caneEntry != null ? caneEntry : honeyEntry;
        }
        if (chosen == null || recipeType == null) return null;

        List<ItemStack> resultStacks = chosen.resultItems(map);
        if (resultStacks.isEmpty()) return null;

        depth++;
        RecipeTreeNode node =
                processRecipe(
                        chosen.craftingRequirements().get(),
                        resultStacks.getFirst().getCount(),
                        count,
                        item,
                        sourceDesc,
                        recipeType,
                        map,
                        chosen.display());
        depth--;
        // 仅当两种配方都存在时才提供切换项
        if (node != null && caneEntry != null && honeyEntry != null) {
            node.alternativeRecipeTypes = List.of("crafting_honey_bottle");
        }
        return node;
//#endif
//#if MC >= 12111 && MC < 260200
    //$$ }
//$$
    //$$ private RecipeTreeNode tryTraceSmoothStoneSlab(String itemIdStr, int count, ContextMap map) {
        //$$ String preferred = PREFERRED_RECIPE_TYPES.get(itemIdStr);
        //$$ List<List<RecipeBookUtils.Type>> orderedPriority = recipePriority;
        //$$ if (preferred != null) {
            //$$ orderedPriority = new ArrayList<>(recipePriority);
            //$$ RecipeBookUtils.Type prefType = jsonToRecipeType(preferred);
            //$$ for (int i = 0; i < orderedPriority.size(); i++) {
                //$$ if (orderedPriority.get(i).contains(prefType)) {
                    //$$ if (i > 0) {
                        //$$ List<RecipeBookUtils.Type> group = orderedPriority.remove(i);
                        //$$ orderedPriority.add(0, group);
                    //$$ }
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ RecipeDisplayEntry primaryEntry = null;
        //$$ List<Ingredient> primaryIngredients = null;
        //$$ int primaryResultCount = 0;
        //$$ RecipeBookUtils.Type primaryType = null;
        //$$ List<String> alternativeTypes = new ArrayList<>();
//$$
        //$$ for (List<RecipeBookUtils.Type> typeGroup : orderedPriority) {
            //$$ ItemStack shadow =
//#endif
//#if MC == 12111
                    //$$ new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemIdStr)));
//#elseif MC == 260102
                    //$$ new ItemStack(
                            //$$ BuiltInRegistries.ITEM.get(Identifier.parse(itemIdStr)).orElseThrow());
//#endif
//#if MC >= 12111 && MC < 260200
            //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    //$$ RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
            //$$ if (lookup.isEmpty()) continue;
//$$
            //$$ Pair<RecipeDisplayId, RecipeDisplayEntry> pair = lookup.getFirst();
            //$$ RecipeDisplayEntry entry = pair.getRight();
            //$$ if (entry.craftingRequirements().isEmpty()) continue;
//$$
            //$$ String typeName = recipeTypeToJson(typeGroup.get(0));
//$$
            //$$ if (primaryEntry == null) {
                //$$ primaryEntry = entry;
                //$$ primaryIngredients = entry.craftingRequirements().get();
                //$$ List<ItemStack> resultStacks = entry.resultItems(map);
                //$$ if (resultStacks.isEmpty()) {
                    //$$ primaryEntry = null;
                    //$$ continue;
                //$$ }
                //$$ primaryResultCount = resultStacks.getFirst().getCount();
                //$$ primaryType = typeGroup.get(0);
            //$$ } else if (!alternativeTypes.contains(typeName)) {
                //$$ alternativeTypes.add(typeName);
            //$$ }
        //$$ }
//$$
        //$$ if (primaryEntry != null) {
            //$$ depth++;
            //$$ RecipeTreeNode node =
                    //$$ processRecipe(
                            //$$ primaryIngredients,
                            //$$ primaryResultCount,
                            //$$ count,
//#endif
//#if MC == 12111
                            //$$ BuiltInRegistries.ITEM
                                    //$$ .getValue(Identifier.parse(itemIdStr))
                                    //$$ .builtInRegistryHolder(),
//#elseif MC == 260102
                            //$$ BuiltInRegistries.ITEM.get(Identifier.parse(itemIdStr)).orElseThrow(),
//#endif
//#if MC >= 12111 && MC < 260200
                            //$$ "平滑石半砖溯源",
                            //$$ primaryType,
                            //$$ map,
                            //$$ primaryEntry.display());
            //$$ depth--;
            //$$ if (node != null && !alternativeTypes.isEmpty()) {
                //$$ node.alternativeRecipeTypes = alternativeTypes;
            //$$ }
            //$$ return node;
        //$$ }
        //$$ return null;
    //$$ }
//$$
    //$$ private RecipeTreeNode tryTraceChiseledQuartzBlock(
            //$$ String itemIdStr, int count, ContextMap map) {
        //$$ // 优先使用石英块作为原料的配方（切石机或工作台），而非石英台阶
        //$$ String preferred = PREFERRED_RECIPE_TYPES.get(itemIdStr);
        //$$ List<List<RecipeBookUtils.Type>> orderedPriority = recipePriority;
        //$$ if (preferred != null) {
            //$$ orderedPriority = new ArrayList<>(recipePriority);
            //$$ RecipeBookUtils.Type prefType = jsonToRecipeType(preferred);
            //$$ for (int i = 0; i < orderedPriority.size(); i++) {
                //$$ if (orderedPriority.get(i).contains(prefType)) {
                    //$$ if (i > 0) {
                        //$$ List<RecipeBookUtils.Type> group = orderedPriority.remove(i);
                        //$$ orderedPriority.add(0, group);
                    //$$ }
                    //$$ break;
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ RecipeDisplayEntry primaryEntry = null;
        //$$ List<Ingredient> primaryIngredients = null;
        //$$ int primaryResultCount = 0;
        //$$ RecipeBookUtils.Type primaryType = null;
        //$$ List<String> alternativeTypes = new ArrayList<>();
//$$
        //$$ for (List<RecipeBookUtils.Type> typeGroup : orderedPriority) {
            //$$ ItemStack shadow =
//#endif
//#if MC == 12111
                    //$$ new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemIdStr)));
//#elseif MC == 260102
                    //$$ new ItemStack(
                            //$$ BuiltInRegistries.ITEM.get(Identifier.parse(itemIdStr)).orElseThrow());
//#endif
//#if MC >= 12111 && MC < 260200
            //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    //$$ RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
            //$$ for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
                //$$ RecipeDisplayEntry entry = pair.getRight();
                //$$ if (entry.craftingRequirements().isPresent()) {
                    //$$ List<Ingredient> ingredients = entry.craftingRequirements().get();
                    //$$ boolean usesQuartzBlock = false;
                    //$$ for (Ingredient ing : ingredients) {
                        //$$ SlotDisplay display = ing.display();
                        //$$ List<ItemStack> stacks = display.resolveForStacks(map);
                        //$$ for (ItemStack stack : stacks) {
                            //$$ String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            //$$ if ("minecraft:quartz_block".equals(id)) {
                                //$$ usesQuartzBlock = true;
                                //$$ break;
                            //$$ }
                        //$$ }
                        //$$ if (usesQuartzBlock) break;
                    //$$ }
                    //$$ if (usesQuartzBlock) {
                        //$$ String typeName = recipeTypeToJson(typeGroup.get(0));
                        //$$ if (primaryEntry == null) {
                            //$$ primaryEntry = entry;
                            //$$ primaryIngredients = ingredients;
                            //$$ List<ItemStack> resultStacks = entry.resultItems(map);
                            //$$ if (resultStacks.isEmpty()) {
                                //$$ primaryEntry = null;
                                //$$ continue;
                            //$$ }
                            //$$ primaryResultCount = resultStacks.getFirst().getCount();
                            //$$ primaryType = typeGroup.get(0);
                        //$$ } else if (!alternativeTypes.contains(typeName)) {
                            //$$ alternativeTypes.add(typeName);
                        //$$ }
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ if (primaryEntry != null) {
            //$$ depth++;
            //$$ RecipeTreeNode node =
                    //$$ processRecipe(
                            //$$ primaryIngredients,
                            //$$ primaryResultCount,
                            //$$ count,
//#endif
//#if MC == 12111
                            //$$ BuiltInRegistries.ITEM
                                    //$$ .getValue(Identifier.parse(itemIdStr))
                                    //$$ .builtInRegistryHolder(),
//#elseif MC == 260102
                            //$$ BuiltInRegistries.ITEM.get(Identifier.parse(itemIdStr)).orElseThrow(),
//#endif
//#if MC >= 12111 && MC < 260200
                            //$$ "雕纹石英溯源",
                            //$$ primaryType,
                            //$$ map,
                            //$$ primaryEntry.display());
            //$$ depth--;
            //$$ if (node != null && !alternativeTypes.isEmpty()) {
                //$$ node.alternativeRecipeTypes = alternativeTypes;
            //$$ }
            //$$ return node;
        //$$ }
        //$$ // 没有石英块配方，回退到默认行为
        //$$ return null;
    //$$ }
//$$
//#endif
//#if MC == 12111
    //$$ /**
     //$$ * 染色床特殊处理：查找染色配方（染料+白色床）。
     //$$ */
//#endif
//#if MC >= 12111 && MC < 260200
    //$$ /**
     //$$ * 白色床/白色羊毛专用：跳过"白染料+彩色床/羊毛→白色"的回染配方，避免循环分解。
     //$$ * 只接受不含床（白羊毛时还不含白色染料）的合成配方：白床=羊毛x3+木板x3，白羊毛=线x4。
     //$$ */
    //$$ private RecipeTreeNode tryTraceWhiteDyeable(
            //$$ String itemIdStr, int count, Holder<Item> item, String sourceDesc, ContextMap map) {
        //$$ ItemStack shadow = new ItemStack(item.value());
        //$$ boolean isWhiteWool = "minecraft:white_wool".equals(itemIdStr);
        //$$ for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
            //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    //$$ RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
            //$$ for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
                //$$ RecipeDisplayEntry entry = pair.getRight();
//#endif
//#if MC == 12111
                //$$ if (!entry.craftingRequirements().isPresent()) continue;
//#elseif MC == 260102
                //$$ if (entry.craftingRequirements().isEmpty()) continue;
//#endif
//#if MC >= 12111 && MC < 260200
                //$$ List<Ingredient> ingredients = entry.craftingRequirements().get();
                //$$ List<ItemStack> resultStacks = entry.resultItems(map);
                //$$ if (resultStacks.isEmpty()) continue;
                //$$ int resultCount = resultStacks.getFirst().getCount();
//#endif
//#if MC == 260102
                //$$ // 跳过染色配方：原料含床，或白色羊毛原料含白色染料
//#endif
//#if MC >= 12111 && MC < 260200
                //$$ boolean isRedye = false;
                //$$ for (Ingredient ing : ingredients) {
                    //$$ SlotDisplay display = ing.display();
                    //$$ List<ItemStack> stacks = display.resolveForStacks(map);
                    //$$ for (ItemStack stack : stacks) {
                        //$$ String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        //$$ if (id.endsWith("_bed")
                                //$$ || (isWhiteWool && id.equals("minecraft:white_dye"))) {
                            //$$ isRedye = true;
                            //$$ break;
                        //$$ }
                    //$$ }
                    //$$ if (isRedye) break;
                //$$ }
                //$$ if (!isRedye) {
                    //$$ depth++;
                    //$$ RecipeTreeNode node =
                            //$$ processWildcardRecipe(
                                    //$$ ingredients,
                                    //$$ resultCount,
                                    //$$ count,
                                    //$$ item,
                                    //$$ sourceDesc,
                                    //$$ typeGroup.get(0),
                                    //$$ map);
                    //$$ depth--;
                    //$$ return node;
                //$$ }
            //$$ }
        //$$ }
        //$$ return null;
    //$$ }
//$$
//#endif
//#if MC == 260102
    //$$ /**
     //$$ * 染色床特殊处理：查找染色配方（染料+白色床）。
     //$$ */
//#endif
//#if MC >= 12111 && MC < 260200
    //$$ private RecipeTreeNode tryTraceBedDyeing(
            //$$ String itemIdStr, int count, Holder<Item> item, String sourceDesc, ContextMap map) {
        //$$ ItemStack shadow = new ItemStack(item.value());
        //$$ for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
            //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
                    //$$ RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
            //$$ for (Pair<RecipeDisplayId, RecipeDisplayEntry> pair : lookup) {
                //$$ RecipeDisplayEntry entry = pair.getRight();
                //$$ if (entry.craftingRequirements().isPresent()) {
                    //$$ List<Ingredient> ingredients = entry.craftingRequirements().get();
                    //$$ List<ItemStack> resultStacks = entry.resultItems(map);
                    //$$ if (resultStacks.isEmpty()) continue;
                    //$$ int resultCount = resultStacks.getFirst().getCount();
                    //$$ boolean hasBed = false;
                    //$$ for (Ingredient ing : ingredients) {
                        //$$ SlotDisplay display = ing.display();
                        //$$ List<ItemStack> stacks = display.resolveForStacks(map);
                        //$$ for (ItemStack stack : stacks) {
                            //$$ String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            //$$ if (id.endsWith("_bed")) {
                                //$$ hasBed = true;
                                //$$ break;
                            //$$ }
                        //$$ }
                        //$$ if (hasBed) break;
                    //$$ }
                    //$$ if (hasBed) {
                        //$$ depth++;
                        //$$ RecipeTreeNode node =
                                //$$ processWildcardRecipe(
                                        //$$ ingredients,
                                        //$$ resultCount,
                                        //$$ count,
                                        //$$ item,
                                        //$$ sourceDesc,
                                        //$$ typeGroup.get(0),
                                        //$$ map);
                        //$$ depth--;
                        //$$ return node;
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
        //$$ return null;
//#endif
//#if MC < 260200
    }

//#endif
    private RecipeTreeNode processWildcardRecipe(
//#if MC < 260200
            List<Ingredient> ingredients,
//#else
            //$$ List<SlotDisplay> ingredients,
//#endif
            int resultCount,
            int total,
//#if MC >= 11904
            Holder<Item> inputItem,
//#else
            //$$ Item inputItem,
//#endif
            String sourceDesc,
//#if MC >= 12101
            RecipeBookUtils.Type recipeType,
//#else
            //$$ String recipeType,
            //$$ Minecraft client) {
//#endif
//#if MC >= 12104
            ContextMap map) {
//#elseif MC == 12101
            //$$ HolderLookup.Provider map) {
//#endif
        MaterialAmounts.Batch batch = MaterialAmounts.batch(total, resultCount);
        int adjustedTotal = batch.crafts();
        long actualOutput = batch.output();
        int excess = batch.excess();
        if (excess > 0) {
//#if MC >= 12101
            String itemId = inputItem.getRegisteredName();
//#elseif MC == 11701
            //$$ String itemId = Registry.ITEM.getKey(inputItem).toString();
//#else
            //$$ String itemId = BuiltInRegistries.ITEM.getKey(inputItem.value()).toString();
//#endif
            String desc = sourceDesc + " (冗余: 需要" + total + "个, 产出" + actualOutput + "个)";
            redundancy.add(new MaterialDataStore.RawMaterialEntry(itemId, excess, List.of(desc)));
        }
//#if MC >= 12101

//#elseif MC == 11701
        //$$ Map<Item, Integer> dedup = new LinkedHashMap<>();
//#endif
//#if MC >= 11904
        Map<Holder<Item>, Integer> dedup = new LinkedHashMap<>();
//#endif
//#if MC < 260200
        for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 260200
            SlotDisplay display = ing.display();
//#elseif MC < 12101
            //$$ List<ItemStack> displayStacks = RecipeHelper.getIngredientStacks(ing, client);
//#elseif MC == 12101
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#else
        //$$ for (SlotDisplay display : ingredients) {
//#endif
//#if MC >= 12104
            List<ItemStack> displayStacks = display.resolveForStacks(map);
//#endif
            if (displayStacks.isEmpty()) continue;
//#if MC == 11701
            //$$ Item ingItem =
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem =
//#endif
//#if MC < 12101
                    //$$ displayStacks.size() > 1
                            //$$ ? pickBaseDyeableIngredient(displayStacks)
//#endif
//#if MC >= 12101
            Holder<Item> ingItem;
            // 对于染色类配方，如果原料匹配了多个变种（如羊毛），优先选择白色/默认变种
            if (displayStacks.size() > 1) {
                ingItem = pickBaseDyeableIngredient(displayStacks);
            } else {
//#elseif MC == 11701
                            //$$ : getEntry(displayStacks.get(0));
//#else
                            //$$ : displayStacks.get(0).getItemHolder();
//#endif
//#if MC >= 12101 && MC < 260102
                ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC >= 260102
                //$$ ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
//#if MC >= 12101
            }
//#endif
            dedup.merge(ingItem, adjustedTotal, MaterialAmounts::add);
        }
//#if MC >= 12101

//#endif
        List<RecipeTreeNode> subMaterials = new ArrayList<>();
        for (var entry : dedup.entrySet()) {
//#if MC >= 12101
            String childId = entry.getKey().getRegisteredName();
            String parentId = inputItem.getRegisteredName();
//#elseif MC == 11701
            //$$ String childId = Registry.ITEM.getKey(entry.getKey()).toString();
            //$$ String parentId = Registry.ITEM.getKey(inputItem).toString();
//#else
            //$$ String childId = BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString();
            //$$ String parentId = BuiltInRegistries.ITEM.getKey(inputItem.value()).toString();
//#endif
            // 苔石/苔石砖配方中的圆石是固定材料（黑石/深板岩圆石不能用于该配方），不参与通配替换
            boolean fixedMossyCobblestone =
                    isMossyItem(parentId) && "minecraft:cobblestone".equals(childId);
            // 只有溯源物品处于通配成品白名单中，其特定材料才允许标记为通配子材料
            boolean parentWildcard = WILDCARD_ITEM_IDS.contains(parentId) && !fixedMossyCobblestone;
            if (!fixedMossyCobblestone) {
//#if MC >= 12101
                // 优先检查按上下文（父物品）的替换
//#endif
                String contextReplaced = getContextWildcardReplacement(parentId, childId);
//#if MC >= 12101
                if (!contextReplaced.equals(childId)) {
                    childId = contextReplaced;
                } else {

//#else
                //$$ if (!contextReplaced.equals(childId)) childId = contextReplaced;
                //$$ else {
//#endif
                    String replacedId = getWildcardReplacement(childId);
//#if MC >= 12101
                    if (!replacedId.equals(childId)) {
                        childId = replacedId;
                    }
//#else
                    //$$ if (!replacedId.equals(childId)) childId = replacedId;
//#endif
                }
                // 防自环：替换后与当前溯源物品相同（如羊毛被替换为与染料同色的羊毛），回退为原始材料
//#if MC < 12101
                //$$ if (childId.equals(parentId))
//#endif
//#if MC >= 12101
                if (childId.equals(parentId)) {
                    childId = entry.getKey().getRegisteredName();
                }
            }
            if (isWildcardMaterial(entry.getKey().getRegisteredName())) {
                // 通配原材料，继续溯源但标记为可替换（如木板→原木）
                // 如果 childId 被替换了，使用替换后的物品进行溯源
//#elseif MC == 11701
                    //$$ childId = Registry.ITEM.getKey(entry.getKey()).toString();
            //$$ }
            //$$ if (isWildcardMaterial(Registry.ITEM.getKey(entry.getKey()).toString())) {
                //$$ Item traceEntry = entry.getKey();
                //$$ String originalId = Registry.ITEM.getKey(entry.getKey()).toString();
//#else
                    //$$ childId = BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString();
            //$$ }
            //$$ if (isWildcardMaterial(
                    //$$ BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString())) {
//#endif
//#if MC >= 11904
                Holder<Item> traceEntry = entry.getKey();
//#endif
//#if MC >= 12101
                String originalId = entry.getKey().getRegisteredName();
//#elseif MC >= 11904 && MC < 12101
                //$$ String originalId =
                        //$$ BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString();
//#endif
                if (!childId.equals(originalId)) {
//#if MC == 11701
                    //$$ Item ri = Registry.ITEM.get(ResourceLocation.tryParse(childId));
                    //$$ if (ri != null) traceEntry = getEntry(ri);
//#elseif MC >= 11904 && MC < 12101
                    //$$ Item ri = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(childId));
                    //$$ traceEntry = ri.builtInRegistryHolder();
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    Item replacedItem =
//#elseif MC < 12101
                //$$ }
                //$$ boolean isChiseledBookshelfSlab =
                        //$$ "minecraft:chiseled_bookshelf".equals(parentId)
                                //$$ && childId.endsWith("_slab");
//#elseif MC == 12101
                    //$$ Item replacedItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(childId));
//#endif
//#if MC >= 12104 && MC < 12111
                            BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(childId));
//#elseif MC == 12111
                    //$$ Item replacedItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(childId));
//#elseif MC >= 260102
                            //$$ BuiltInRegistries.ITEM
//#endif
//#if MC == 260102
                                    //$$ .get(Identifier.parse(childId))
                                    //$$ .map(Holder::value)
//#elseif MC >= 260200
                                    //$$ .getOptional(Identifier.parse(childId))
//#endif
//#if MC >= 260102
                                    //$$ .orElse(null);
//#endif
//#if MC >= 12101
                    traceEntry = replacedItem.builtInRegistryHolder();
                }
//#endif
                RecipeTreeNode sub = traceItem(traceEntry, entry.getValue(), inputItem, sourceDesc);
                if (sub != null) {
//#if MC >= 12101
                    sub.wildcardSubMaterial = parentWildcard;
//#else
                    //$$ sub.wildcardSubMaterial = parentWildcard && !isChiseledBookshelfSlab;
//#endif
                    subMaterials.add(sub);
                } else {
//#if MC >= 12101
                    RecipeTreeNode base =
                            RecipeTreeNode.base(
                                    entry.getKey().getRegisteredName(), entry.getValue());
                    base.wildcardSubMaterial = parentWildcard;
//#else
                    //$$ RecipeTreeNode base = RecipeTreeNode.base(childId, entry.getValue());
                    //$$ base.wildcardSubMaterial = parentWildcard && !isChiseledBookshelfSlab;
//#endif
                    subMaterials.add(base);
                }
            } else {
//#if MC >= 12101

                // 如果 childId 被替换了，使用替换后的物品进行溯源
//#elseif MC == 11701
                //$$ Item traceEntry = entry.getKey();
                //$$ String originalId = Registry.ITEM.getKey(entry.getKey()).toString();
//#endif
//#if MC >= 11904
                Holder<Item> traceEntry = entry.getKey();
//#endif
//#if MC >= 12101
                String originalId = entry.getKey().getRegisteredName();
//#elseif MC >= 11904 && MC < 12101
                //$$ String originalId =
                        //$$ BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString();
//#endif
                if (!childId.equals(originalId)) {
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    Item replacedItem =
//#elseif MC == 11701
                    //$$ Item ri = Registry.ITEM.get(ResourceLocation.tryParse(childId));
                    //$$ if (ri != null) traceEntry = getEntry(ri);
//#elseif MC >= 11904 && MC < 12101
                    //$$ Item ri = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(childId));
                    //$$ if (ri != null) traceEntry = ri.builtInRegistryHolder();
//#elseif MC == 12101
                    //$$ Item replacedItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(childId));
//#endif
//#if MC >= 12104 && MC < 12111
                            BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(childId));
//#elseif MC == 12111
                    //$$ Item replacedItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(childId));
//#elseif MC >= 260102
                            //$$ BuiltInRegistries.ITEM
//#endif
//#if MC == 260102
                                    //$$ .get(Identifier.parse(childId))
                                    //$$ .map(Holder::value)
//#elseif MC >= 260200
                                    //$$ .getOptional(Identifier.parse(childId))
//#endif
//#if MC >= 260102
                                    //$$ .orElse(null);
//#endif
//#if MC >= 12101
                    if (replacedItem != null) {
                        traceEntry = replacedItem.builtInRegistryHolder();
                    }
//#endif
                }
                RecipeTreeNode sub = traceItem(traceEntry, entry.getValue(), inputItem, sourceDesc);
//#if MC >= 12101
                if (sub != null) {
                    subMaterials.add(sub);
                }
            }
        }

        String typeName = recipeTypeToJson(recipeType);
//#else
                //$$ if (sub != null) subMaterials.add(sub);
            //$$ }
        //$$ }
//#endif
        return new RecipeTreeNode(
//#if MC == 11701
                //$$ Registry.ITEM.getKey(inputItem).toString(),
//#elseif MC >= 11904 && MC < 12101
                //$$ BuiltInRegistries.ITEM.getKey(inputItem.value()).toString(),
//#endif
//#if MC >= 12101
                inputItem.getRegisteredName(), total, typeName, List.of(), subMaterials);
//#else
                //$$ total,
                //$$ RecipeHelper.recipeTypeToJson(recipeType),
                //$$ List.of(),
                //$$ subMaterials);
//#endif
    }

    private RecipeTreeNode processRecipe(
//#if MC < 260200
            List<Ingredient> ingredients,
//#else
            //$$ List<SlotDisplay> ingredients,
//#endif
            int resultCount,
            int total,
//#if MC >= 11904
            Holder<Item> inputItem,
//#else
            //$$ Item inputItem,
//#endif
            String sourceDesc,
//#if MC >= 12101
            RecipeBookUtils.Type recipeType,
//#else
            //$$ String recipeType,
            //$$ Minecraft client,
            //$$ RecipeHelper.RecipeLookupResult lookupResult) {
//#endif
//#if MC >= 12104
            ContextMap map,
            RecipeDisplay display) {
//#elseif MC == 12101
            //$$ HolderLookup.Provider map,
            //$$ Recipe<?> display) {
//#endif
        MaterialAmounts.Batch batch = MaterialAmounts.batch(total, resultCount);
        int adjustedTotal = batch.crafts();
        long actualOutput = batch.output();
        int excess = batch.excess();
        if (excess > 0) {
//#if MC >= 12101
            String itemId = inputItem.getRegisteredName();
//#elseif MC == 11701
            //$$ String itemId = Registry.ITEM.getKey(inputItem).toString();
//#else
            //$$ String itemId = BuiltInRegistries.ITEM.getKey(inputItem.value()).toString();
//#endif
            String desc = sourceDesc + " (冗余: 需要" + total + "个, 产出" + actualOutput + "个)";
            redundancy.add(new MaterialDataStore.RawMaterialEntry(itemId, excess, List.of(desc)));
        }
//#if MC >= 12101

//#elseif MC == 11701
        //$$ Map<Item, Integer> dedup = new LinkedHashMap<>();
//#endif
//#if MC >= 11904
        Map<Holder<Item>, Integer> dedup = new LinkedHashMap<>();
//#endif
//#if MC < 260200
        for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 260200
            SlotDisplay slotDisplay = ing.display();
            List<ItemStack> displayStacks = slotDisplay.resolveForStacks(map);
//#elseif MC < 12101
            //$$ List<ItemStack> displayStacks = RecipeHelper.getIngredientStacks(ing, client);
//#elseif MC == 12101
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#else
        //$$ for (SlotDisplay slot : ingredients) {
            //$$ List<ItemStack> displayStacks = slot.resolveForStacks(map);
//#endif
            if (displayStacks.isEmpty()) continue;
//#if MC >= 12101 && MC < 260102
            Holder<Item> ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC == 11701
            //$$ Item ingItem = getEntry(displayStacks.get(0));
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem = displayStacks.get(0).getItemHolder();
//#else
            //$$ Holder<Item> ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
            dedup.merge(ingItem, adjustedTotal, MaterialAmounts::add);
        }
//#if MC >= 12101

//#endif
        List<RecipeTreeNode> subMaterials = new ArrayList<>();
        for (var entry : dedup.entrySet()) {
            // processRecipe 仅用于非通配成品，子材料不应应用替换逻辑
            // 只有 processWildcardRecipe 才应处理通配替换
            RecipeTreeNode sub = traceItem(entry.getKey(), entry.getValue(), inputItem, sourceDesc);
            if (sub != null) {
                subMaterials.add(sub);
            } else {
                RecipeTreeNode base =
//#if MC < 12101
                        //$$ RecipeTreeNode.base(
//#endif
//#if MC >= 12101
                        RecipeTreeNode.base(entry.getKey().getRegisteredName(), entry.getValue());
//#elseif MC == 11701
                                //$$ Registry.ITEM.getKey(entry.getKey()).toString(), entry.getValue());
//#else
                                //$$ BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString(),
                                //$$ entry.getValue());
//#endif
                subMaterials.add(base);
            }
        }
//#if MC >= 12101
        String typeName = recipeTypeToJson(recipeType);
        List<RecipeTreeNode.RecipeDetail> recipeDetails =
                extractRecipeDetails(display, recipeType, resultCount, map);

//#else
        //$$ List<RecipeTreeNode.RecipeDetail> recipeDetails = List.of();
//#endif
        return new RecipeTreeNode(
//#if MC == 11701
                //$$ Registry.ITEM.getKey(inputItem).toString(),
//#elseif MC >= 11904 && MC < 12101
                //$$ BuiltInRegistries.ITEM.getKey(inputItem.value()).toString(),
//#endif
//#if MC >= 12101
                inputItem.getRegisteredName(), total, typeName, recipeDetails, subMaterials);
    }

    private List<RecipeTreeNode.RecipeDetail> extractRecipeDetails(
//#else
                //$$ total,
                //$$ RecipeHelper.recipeTypeToJson(recipeType),
                //$$ recipeDetails,
                //$$ subMaterials);
//#endif
//#if MC >= 12104
            RecipeDisplay display,
//#elseif MC == 12101
            //$$ Recipe<?> display,
//#endif
//#if MC >= 12101
            RecipeBookUtils.Type recipeType,
            int resultCount,
//#endif
//#if MC >= 12104
            ContextMap map) {
//#elseif MC == 12101
            //$$ HolderLookup.Provider map) {
//#endif
//#if MC >= 12101
        List<RecipeTreeNode.RecipeDetail> details = new ArrayList<>();
        RecipeTreeNode.RecipeDetail detail = new RecipeTreeNode.RecipeDetail();
        detail.resultCount = resultCount;

        if (display == null) {
//#endif
//#if MC >= 12104
            // 兜底查找无 display 信息，仅记录类型
//#elseif MC == 12101
            //$$ // 兜底查找无配方信息，仅记录类型
//#endif
//#if MC >= 12101
            detail.type = recipeTypeToJson(recipeType);
            details.add(detail);
            return details;
        }

//#endif
//#if MC == 12101
        //$$ // 1.21.1 没有 RecipeDisplay 体系，直接按原版配方类型提取详情
//#endif
//#if MC >= 12101
        switch (recipeType) {
            case SHAPED -> detail.type = "shaped";
            case SHAPELESS -> detail.type = "shapeless";
            case FURNACE -> {
                detail.type = "smelting";
//#endif
//#if MC >= 12104
                tryExtractFurnaceDetails(display, detail, map);
//#elseif MC == 12101
                //$$ tryExtractFurnaceDetails(display, detail);
//#endif
//#if MC >= 12101
            }
            case SMITHING -> {
                detail.type = "smithing";
//#endif
//#if MC >= 12104
                tryExtractSmithingDetails(display, detail, map);
//#elseif MC == 12101
                //$$ tryExtractSmithingDetails(display, detail);
//#endif
//#if MC >= 12101
            }
            case STONECUTTER -> {
                detail.type = "stonecutting";
//#endif
//#if MC >= 12104
                tryExtractStonecutterDetails(display, detail, map);
//#elseif MC == 12101
                //$$ tryExtractStonecutterDetails(display, detail);
//#endif
//#if MC >= 12101
            }
        }
        details.add(detail);
        return details;
    }

//#endif
//#if MC >= 12104
    private void tryExtractFurnaceDetails(
            RecipeDisplay display, RecipeTreeNode.RecipeDetail detail, ContextMap map) {
//#elseif MC == 12101
    //$$ private void tryExtractFurnaceDetails(Recipe<?> display, RecipeTreeNode.RecipeDetail detail) {
        //$$ if (display instanceof AbstractCookingRecipe cooking) {
            //$$ detail.cookingTime = cooking.getCookingTime();
            //$$ detail.experience = cooking.getExperience();
            //$$ String itemId = firstIngredientSlot(cooking.getIngredients());
            //$$ if (itemId != null) detail.ingredient = new RecipeTreeNode.RecipeSlot(itemId);
        //$$ }
    //$$ }
//$$
    //$$ private void tryExtractSmithingDetails(Recipe<?> display, RecipeTreeNode.RecipeDetail detail) {
        //$$ // 1.21.1 锻造台仅有扩展（transform）配方，纹饰配方在查询时已排除
        //$$ detail.smithingType = "transform";
        //$$ RecipeBookUtils.getCraftingRequirements(display)
                //$$ .ifPresent(
                        //$$ ingredients -> {
                            //$$ if (ingredients.size() >= 3) {
                                //$$ String templateId = firstItemOfIngredient(ingredients.get(0));
                                //$$ String baseId = firstItemOfIngredient(ingredients.get(1));
                                //$$ String additionId = firstItemOfIngredient(ingredients.get(2));
                                //$$ if (templateId != null)
                                    //$$ detail.template = new RecipeTreeNode.RecipeSlot(templateId);
                                //$$ if (baseId != null)
                                    //$$ detail.base = new RecipeTreeNode.RecipeSlot(baseId);
                                //$$ if (additionId != null)
                                    //$$ detail.addition = new RecipeTreeNode.RecipeSlot(additionId);
                            //$$ }
                        //$$ });
//#endif
//#if MC >= 260200
        //$$ // 26.2 熔炉类配方统一为 FurnaceRecipeDisplay（duration/experience/ingredient 原生访问器）
//#endif
//#if MC >= 12104
        if (!(display instanceof FurnaceRecipeDisplay furnace)) return;
        detail.cookingTime = furnace.duration();
        detail.experience = furnace.experience();
        String itemId = getFirstItemFromSlot(furnace.ingredient(), map);
        if (itemId != null) detail.ingredient = new RecipeTreeNode.RecipeSlot(itemId);
    }

    private void tryExtractSmithingDetails(
            RecipeDisplay display, RecipeTreeNode.RecipeDetail detail, ContextMap map) {
//#endif
//#if MC >= 260200
        //$$ // 26.2 SmithingRecipeDisplay 不再携带 smithing 类型枚举（无 getType），仅保留原料槽位
//#endif
//#if MC >= 12104
        if (!(display instanceof SmithingRecipeDisplay smithing)) return;
        String templateId = getFirstItemFromSlot(smithing.template(), map);
        String baseId = getFirstItemFromSlot(smithing.base(), map);
        String additionId = getFirstItemFromSlot(smithing.addition(), map);
        if (templateId != null) detail.template = new RecipeTreeNode.RecipeSlot(templateId);
        if (baseId != null) detail.base = new RecipeTreeNode.RecipeSlot(baseId);
        if (additionId != null) detail.addition = new RecipeTreeNode.RecipeSlot(additionId);
//#endif
//#if MC >= 12101
    }

    private void tryExtractStonecutterDetails(
//#endif
//#if MC >= 12104
            RecipeDisplay display, RecipeTreeNode.RecipeDetail detail, ContextMap map) {
        if (!(display instanceof StonecutterRecipeDisplay stonecutter)) return;
        String itemId = getFirstItemFromSlot(stonecutter.input(), map);
        if (itemId != null) detail.ingredient = new RecipeTreeNode.RecipeSlot(itemId);
    }

    private String getFirstItemFromSlot(SlotDisplay slot, ContextMap map) {
        List<ItemStack> stacks = slot.resolveForStacks(map);
//#elseif MC == 12101
            //$$ Recipe<?> display, RecipeTreeNode.RecipeDetail detail) {
        //$$ if (display instanceof SingleItemRecipe cutting) {
            //$$ String itemId = firstIngredientSlot(cutting.getIngredients());
            //$$ if (itemId != null) detail.ingredient = new RecipeTreeNode.RecipeSlot(itemId);
        //$$ }
    //$$ }
//$$
    //$$ private String firstItemOfIngredient(Ingredient ing) {
        //$$ List<ItemStack> stacks = RecipeBookUtils.getIngredientStacks(ing);
//#endif
//#if MC >= 12101
        if (stacks.isEmpty()) return null;
        return BuiltInRegistries.ITEM.getKey(stacks.getFirst().getItem()).toString();
    }

//#endif
//#if MC == 12101
    //$$ private String firstIngredientSlot(List<Ingredient> ingredients) {
        //$$ for (Ingredient ing : ingredients) {
            //$$ String itemId = firstItemOfIngredient(ing);
            //$$ if (itemId != null) return itemId;
        //$$ }
        //$$ return null;
//#endif
//#if MC < 12104
    //$$ }
//$$
//#endif
    private boolean checkLoop(
//#if MC >= 11904 && MC < 260200
            List<Ingredient> ingredients,
//#elseif MC == 11701
            //$$ List<Ingredient> ingredients, Item inputItem, Item prevItem, Minecraft client) {
//#else
            //$$ List<SlotDisplay> ingredients,
//#endif
//#if MC >= 11904
            Holder<Item> inputItem,
            Holder<Item> prevItem,
//#endif
//#if MC >= 12104
            ContextMap map) {
//#elseif MC >= 11904 && MC < 12101
            //$$ Minecraft client) {
//#elseif MC == 12101
            //$$ HolderLookup.Provider map) {
//#endif
//#if MC < 260200
        for (Ingredient ing : ingredients) {
//#endif
//#if MC >= 12104 && MC < 260200
            SlotDisplay display = ing.display();
//#elseif MC < 12101
            //$$ List<ItemStack> displayStacks = RecipeHelper.getIngredientStacks(ing, client);
//#elseif MC == 12101
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#else
        //$$ for (SlotDisplay display : ingredients) {
//#endif
//#if MC >= 12104
            List<ItemStack> displayStacks = display.resolveForStacks(map);
//#endif
            if (displayStacks.isEmpty()) continue;
//#if MC == 11701
            //$$ Item ingItem = getEntry(displayStacks.get(0));
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem = displayStacks.get(0).getItemHolder();
//#endif
//#if MC >= 12101 && MC < 260102
            Holder<Item> ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC < 12101
            //$$ if (ingItem == inputItem || ingItem == prevItem) return true;
//#else
            //$$ Holder<Item> ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
//#if MC >= 12101
            if (ingItem == inputItem || ingItem == prevItem) {
                return true;
            }
//#endif
        }
        return false;
    }

//#if MC >= 12101
    private static String recipeTypeToJson(RecipeBookUtils.Type type) {
        return switch (type) {
            case SHAPED -> "crafting_shaped";
            case SHAPELESS -> "crafting_shapeless";
            case FURNACE -> "smelting";
            case SMITHING -> "smithing";
            case STONECUTTER -> "stonecutting";
            default -> "base";
        };
    }

    /** JSON配方类型 → RecipeBookUtils.Type 反向映射 */
    private static RecipeBookUtils.Type jsonToRecipeType(String jsonType) {
        return switch (jsonType) {
            case "crafting_shaped" -> RecipeBookUtils.Type.SHAPED;
            case "crafting_shapeless" -> RecipeBookUtils.Type.SHAPELESS;
            // 涂蜡铜「蜜脾涂蜡」变体（伪类型，用于把工作台配方组提前）
            case "crafting_honeycomb" -> RecipeBookUtils.Type.SHAPELESS;
            case "smelting" -> RecipeBookUtils.Type.FURNACE;
            case "smithing" -> RecipeBookUtils.Type.SMITHING;
            case "stonecutting" -> RecipeBookUtils.Type.STONECUTTER;
            default -> null;
        };
    }

//#else
    //$$ private record RecipeFallback(List<Ingredient> ingredients, int resultCount, String type) {}
//#endif
//#if MC == 12101
    //$$ private record RecipeFallback(
            //$$ List<Ingredient> ingredients,
            //$$ int resultCount,
            //$$ RecipeBookUtils.Type type,
            //$$ Recipe<?> recipe) {}
//#endif
//#if MC < 12104
//$$
    //$$ private RecipeFallback findRecipeFromManager(Item targetItem, boolean blockFurnaceRecipe) {
        //$$ Minecraft client = Minecraft.getInstance();
        //$$ if (client.level == null) return null;
//#endif
//#if MC < 12101
        //$$ for (Recipe<?> recipe : client.level.getRecipeManager().getRecipes()) {
//#elseif MC == 12101
        //$$ for (RecipeHolder<?> holder : client.level.getRecipeManager().getRecipes()) {
//#endif
//#if MC < 12104
            //$$ try {
//#endif
//#if MC == 11701
                //$$ ItemStack result = recipe.getResultItem();
//#elseif MC == 12101
                //$$ Recipe<?> recipe = holder.value();
//#endif
//#if MC >= 11904 && MC < 12104
                //$$ ItemStack result = recipe.getResultItem(client.level.registryAccess());
//#endif
//#if MC < 12104
                //$$ if (result.isEmpty() || result.getItem() != targetItem) continue;
//#endif
//#if MC < 12101
                //$$ String type;
                //$$ if (recipe instanceof ShapedRecipe) type = "crafting_shaped";
                //$$ else if (recipe instanceof ShapelessRecipe) type = "crafting_shapeless";
                //$$ else if (recipe instanceof AbstractCookingRecipe && !blockFurnaceRecipe)
                    //$$ type = "smelting";
                //$$ else if (recipe instanceof StonecutterRecipe) type = "stonecutter";
//#endif
//#if MC == 11701
                //$$ else if (recipe instanceof UpgradeRecipe) type = "smithing_transform";
//#elseif MC >= 11904 && MC < 12101
                //$$ else if (recipe instanceof SmithingRecipe) type = "smithing_transform";
//#endif
//#if MC < 12101
                //$$ else continue;
//#elseif MC == 12101
                //$$ RecipeBookUtils.Type type = RecipeBookUtils.Type.fromRecipe(recipe);
                //$$ if (type == RecipeBookUtils.Type.UNKNOWN
                        //$$ || (blockFurnaceRecipe && type == RecipeBookUtils.Type.FURNACE)) continue;
//#endif
//#if MC < 12104
                //$$ if (recipePriority.stream().noneMatch(group -> group.contains(type))) continue;
                //$$ List<Ingredient> ingredients = LegacyIngredients.read(recipe);
                //$$ if (!ingredients.isEmpty())
//#endif
//#if MC < 12101
                    //$$ return new RecipeFallback(ingredients, result.getCount(), type);
//#elseif MC == 12101
                    //$$ return new RecipeFallback(ingredients, result.getCount(), type, recipe);
//#endif
//#if MC < 12104
            //$$ } catch (RuntimeException error) {
                //$$ logRecipeFallbackFailure(error);
            //$$ }
        //$$ }
        //$$ return null;
    //$$ }
//$$
//#endif
//#if MC == 11701
    //$$ private static Item pickBaseDyeableIngredient(List<ItemStack> stacks) {
//#elseif MC == 260200
    //$$ /**
     //$$ * 从多匹配原料中选择白色/默认变种作为染色/通配基底。
     //$$ * 羊毛/床/收纳袋支持染色通配（默认白色/无色基底），枯叶堆默认橡木树叶。
     //$$ */
//#elseif MC >= 260300
    //$$ /**
     //$$ * 从多匹配原料中选择白色/默认变种作为染色/通配基底。
     //$$ * 仅羊毛和床支持染色通配，枯叶堆默认橡木树叶。
     //$$ */
//#endif
//#if MC >= 11904
    private static Holder<Item> pickBaseDyeableIngredient(List<ItemStack> stacks) {
//#endif
//#if MC >= 12101 && MC < 260300
        // 优先选择白色/无色/默认变种作为基底
//#elseif MC >= 260300
        //$$ // 优先选择白色/默认变种作为基底
//#endif
        for (ItemStack stack : stacks) {
//#if MC >= 11904
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
//#else
            //$$ String id = Registry.ITEM.getKey(stack.getItem()).toString();
//#endif
            if (id.equals("minecraft:white_wool")
                    || id.equals("minecraft:white_bed")
                    || id.equals("minecraft:bundle")
//#if MC == 11701
                    //$$ || id.equals("minecraft:oak_leaves")) return getEntry(stack);
//#elseif MC >= 11904 && MC < 12101
                    //$$ || id.equals("minecraft:oak_leaves")) return stack.getItemHolder();
//#endif
//#if MC >= 12101
                    || id.equals("minecraft:oak_leaves")
                    || id.equals("minecraft:egg")) {
//#else
        //$$ }
//#endif
//#if MC >= 12101 && MC < 260102
                return stack.getItemHolder();
//#elseif MC == 260102
                //$$ return stack.getItem().builtInRegistryHolder();
//#elseif MC >= 260200
                //$$ return BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem());
//#endif
//#if MC >= 12101
            }
        }
        // 木板/半砖类：优先选择橡木变种作为默认基底
//#endif
        for (ItemStack stack : stacks) {
//#if MC >= 11904
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
//#else
            //$$ String id = Registry.ITEM.getKey(stack.getItem()).toString();
//#endif
//#if MC < 12101
            //$$ if (id.equals("minecraft:oak_planks") || id.equals("minecraft:oak_slab"))
//#endif
//#if MC >= 12101
            if (id.equals("minecraft:oak_planks") || id.equals("minecraft:oak_slab")) {
//#elseif MC == 11701
                //$$ return getEntry(stack);
//#endif
//#if MC >= 11904 && MC < 260102
                return stack.getItemHolder();
//#elseif MC == 260102
                //$$ return stack.getItem().builtInRegistryHolder();
//#elseif MC >= 260200
                //$$ return BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem());
//#endif
//#if MC >= 12101
            }
//#endif
        }
        // 圆石类：优先选择圆石作为默认基底（熔炉/发射器/投掷器/侦测器配方）
        for (ItemStack stack : stacks) {
//#if MC >= 11904
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
//#else
            //$$ String id = Registry.ITEM.getKey(stack.getItem()).toString();
            //$$ if (id.equals("minecraft:cobblestone")) return getEntry(stack);
        //$$ }
        //$$ return getEntry(stacks.get(0));
//#endif
//#if MC >= 12101
            if (id.equals("minecraft:cobblestone")) {
//#elseif MC >= 11904 && MC < 12101
            //$$ if (id.equals("minecraft:cobblestone")) return stack.getItemHolder();
        //$$ }
        //$$ return stacks.get(0).getItemHolder();
//#endif
//#if MC >= 12101 && MC < 260102
                return stack.getItemHolder();
            }
        }
        return stacks.getFirst().getItemHolder();
//#elseif MC == 260102
                //$$ return stack.getItem().builtInRegistryHolder();
            //$$ }
        //$$ }
        //$$ return stacks.getFirst().getItem().builtInRegistryHolder();
//#elseif MC >= 260200
                //$$ return BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem());
            //$$ }
        //$$ }
        //$$ return BuiltInRegistries.ITEM.wrapAsHolder(stacks.getFirst().getItem());
//#endif
    }
}
