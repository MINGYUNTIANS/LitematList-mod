package com.litematlist.recipe;

import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.config.RawMaterialConfig;
import com.litematlist.gui.MaterialDataStore.RawMaterialEntry;
import com.litematlist.material.MaterialAmounts;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
//#if MC >= 12104
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplay;
//#endif

//#if MC >= 12101
import org.apache.commons.lang3.tuple.Pair;

//#endif
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 原材料溯源分析器：参考 Litematica MaterialListJsonEntry/MaterialListJsonBase 逻辑。
 * 从成品材料列表递归溯源到基础原材料，计算冗余。
 * 使用 RecipeBookUtils.getDisplayEntryFromRecipeBook 查询配方。
 */
//#else
//$$ /**
 //$$ * 原材料溯源分析器：参考 Litematica MaterialListJsonEntry/MaterialListJsonBase 逻辑。
 //$$ * 从成品材料列表递归溯源到基础原材料，计算冗余。
 //$$ * 使用 RecipeHelper.lookupAllRecipes 查询配方。
 //$$ */
//#endif
public class RawMaterialAnalyzer {

    /** 通配物品ID列表（可使用多种材料合成，溯源时停在配方原材料层级） */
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
//#endif
    private static final Set<String> WILDCARD_ITEM_IDS =
            Set.of(
                    "minecraft:crafting_table",
                    "minecraft:chest",
                    "minecraft:trapped_chest",
                    "minecraft:note_block",
                    "minecraft:jukebox",
                    "minecraft:loom",
                    "minecraft:cartography_table",
                    "minecraft:fletching_table",
                    "minecraft:smithing_table",
                    "minecraft:barrel",
                    "minecraft:bookshelf",
                    "minecraft:lectern",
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
                    "minecraft:stone_sword",
                    "minecraft:stone_pickaxe",
                    "minecraft:stone_axe",
                    "minecraft:stone_shovel",
                    "minecraft:stone_hoe",
                    "minecraft:furnace");

    private final List<RawMaterialEntry> redundancy = new ArrayList<>();
    private final List<RawMaterialEntry> rawMaterialList = new ArrayList<>();
    private final Set<Item> whitelist;
//#if MC >= 12101
    private final List<List<RecipeBookUtils.Type>> recipePriority;
//#else
    //$$ private final List<List<String>> recipePriority;
//#endif
    private int depth = 0;

    public RawMaterialAnalyzer() {
        this.whitelist = RawMaterialConfig.currentWhitelist;
        this.recipePriority = RawMaterialConfig.getEnabledRecipeTypeGroups();
    }

    public RawMaterialResult analyze(List<MaterialEntry> entries) {
        rawMaterialList.clear();
        redundancy.clear();

        for (MaterialEntry entry : entries) {
            Item item = entry.item();
            if (item == null) continue;
            // 精确物品（带非默认组件的特殊物品）不参与原材料溯源
            if (entry.isExact()) continue;
            int count = entry.totalCount();
            depth = 0;
//#if MC >= 11904
            traceItem(item.builtInRegistryHolder(), count, null, "(顶层) " + entry.blockName());
//#else
            //$$ traceItem(getEntry(item), count, null, "(顶层) " + entry.blockName());
//#endif
        }

        return new RawMaterialResult(new ArrayList<>(rawMaterialList), redundancy);
    }

//#if MC < 12101
    //$$ /**
     //$$ * 递归溯源单个物品。
     //$$ * 按配置的优先级顺序查找配方，找到第一个匹配即使用。
     //$$ * 使用 RecipeHelper.lookupAllRecipes 查询配方（参考 Litematica MaterialListJsonEntry.build）。
     //$$ */
//#endif
//#if MC >= 12101
    /**
     * 递归溯源单个物品。
     * 按配置的优先级顺序查找配方，找到第一个匹配即使用。
     * 使用 RecipeBookUtils.getDisplayEntryFromRecipeBook 查询配方（参考 Litematica MaterialListJsonEntry.build）。
     */
//#elseif MC == 11701
    //$$ private void traceItem(Item item, int count, Item prevItem, String sourceDesc) {
//#endif
//#if MC >= 11904
    private void traceItem(Holder<Item> item, int count, Holder<Item> prevItem, String sourceDesc) {
//#endif
        if (count <= 0) return;
        if (depth > RawMaterialConfig.MAX_RECURSION_DEPTH) {
            addRawMaterial(item, count, sourceDesc);
            return;
        }

//#if MC >= 11904
        Item mcItem = item.value();
//#else
        //$$ Item mcItem = item;
//#endif
        if (whitelist.contains(mcItem)) {
            addRawMaterial(item, count, sourceDesc);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            addRawMaterial(item, count, sourceDesc);
            return;
        }

//#if MC < 12101
        //$$ // ContextParameterMap not available in 1.21
//#endif
//#if MC >= 12104
        ContextMap map = RecipeBookUtils.getMap(client);
//#elseif MC == 11701
        //$$ String itemIdStr = Registry.ITEM.getKey(mcItem).toString();
//#elseif MC == 12101
        //$$ HolderLookup.Provider map = RecipeBookUtils.getMap(client);
//#endif
//#if MC >= 11904
        String itemIdStr = BuiltInRegistries.ITEM.getKey(mcItem).toString();
//#endif

        // 平滑石半砖特殊处理：若切石机配方不可用，尝试熔炉配方溯源到平滑石
        if ("minecraft:smooth_stone_slab".equals(itemIdStr)) {
//#if MC >= 12101
            boolean found = tryTraceSmoothStoneSlab(itemIdStr, count, sourceDesc, map);
//#else
            //$$ boolean found = tryTraceSmoothStoneSlab(itemIdStr, count, sourceDesc);
//#endif
            if (found) return;
        }

        // 按优先级分组查找配方（参考 Litematica MaterialListJsonEntry.build()）
//#if MC >= 12101
        for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {
//#else
        //$$ for (List<String> typeGroup : recipePriority) {
//#endif
            ItemStack shadow = new ItemStack(item);
//#if MC >= 12104
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#elseif MC < 12101
            //$$ List<RecipeHelper.RecipeLookupResult> lookup =
                    //$$ RecipeHelper.lookupAllRecipes(shadow, typeGroup, Minecraft.getInstance());
//#else
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif

            if (lookup.isEmpty()) continue;

//#if MC >= 12104
            Pair<RecipeDisplayId, RecipeDisplayEntry> pair = lookup.getFirst();
//#elseif MC < 12101
            //$$ RecipeHelper.RecipeLookupResult recipeData = lookup.get(0);
//$$
            //$$ List<Ingredient> ingredients = recipeData.ingredients();
            //$$ if (ingredients.isEmpty()) continue;
//$$
            //$$ List<ItemStack> resultStacks = recipeData.resultStacks();
//#else
            //$$ Pair<ResourceLocation, RecipeDisplayEntry> pair = lookup.getFirst();
//#endif
//#if MC >= 12101
            RecipeDisplayEntry entry = pair.getRight();

            if (entry.craftingRequirements().isEmpty()) continue;

            List<Ingredient> ingredients = entry.craftingRequirements().get();
//#endif
//#if MC >= 12104
            List<ItemStack> resultStacks = entry.resultItems(map);
//#elseif MC == 12101
            //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#endif
            if (resultStacks.isEmpty()) continue;

//#if MC >= 12101
            int resultCount = resultStacks.getFirst().getCount();

            if (checkLoop(ingredients, item, prevItem, map)) {
//#else
            //$$ int resultCount = resultStacks.get(0).getCount();
//$$
            //$$ if (checkLoop(ingredients, item, prevItem)) {
//#endif
                break;
            }

            depth++;
//#if MC >= 12101
            RecipeBookUtils.Type primaryType = typeGroup.get(0);
//#else
            //$$ String primaryType = typeGroup.get(0);
//#endif

            // 通配物品：溯源时停在配方原材料层级，不递归深入
            if (WILDCARD_ITEM_IDS.contains(itemIdStr)) {
                processWildcardRecipe(
//#if MC >= 12101
                        ingredients, resultCount, count, item, sourceDesc, primaryType, map);
            } else {
                processRecipe(ingredients, resultCount, count, item, sourceDesc, primaryType, map);
//#else
                        //$$ ingredients, resultCount, count, item, sourceDesc, primaryType);
            //$$ } else {
                //$$ processRecipe(ingredients, resultCount, count, item, sourceDesc, primaryType);
//#endif
            }
            depth--;
            return;
        }

        addRawMaterial(item, count, sourceDesc);
    }

    /**
     * 平滑石半砖特殊处理：尝试切石机→平滑石→石头，若熔炉未启用则停在平滑石。
     */
//#if MC >= 12101
    private boolean tryTraceSmoothStoneSlab(
//#else
    //$$ private boolean tryTraceSmoothStoneSlab(String itemIdStr, int count, String sourceDesc) {
//#endif
//#if MC >= 12104
            String itemIdStr, int count, String sourceDesc, ContextMap map) {
//#elseif MC == 12101
            //$$ String itemIdStr, int count, String sourceDesc, HolderLookup.Provider map) {
//#endif
        // 尝试切石机配方（平滑石半砖 ← 平滑石）
//#if MC >= 12101
        for (List<RecipeBookUtils.Type> typeGroup : recipePriority) {

            if (!typeGroup.contains(RecipeBookUtils.Type.STONECUTTER)) continue;
//#else
        //$$ for (List<String> typeGroup : recipePriority) {
//$$
            //$$ if (!typeGroup.contains("stonecutter")) continue;
//#endif
            ItemStack shadow =
//#if MC == 11701
                    //$$ new ItemStack(Registry.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#elseif MC >= 11904 && MC < 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemIdStr)));
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    new ItemStack(
//#elseif MC < 12101
            //$$ List<RecipeHelper.RecipeLookupResult> lookup =
                    //$$ RecipeHelper.lookupAllRecipes(shadow, typeGroup, Minecraft.getInstance());
//#elseif MC == 12101
                    //$$ new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemIdStr)));
            //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12104 && MC < 12111
                            BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(itemIdStr)));
//#elseif MC == 12111
                    //$$ new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemIdStr)));
//#elseif MC == 260102
                            //$$ BuiltInRegistries.ITEM.get(Identifier.parse(itemIdStr)).orElseThrow());
//#elseif MC >= 260200
                            //$$ BuiltInRegistries.ITEM
                                    //$$ .getOptional(Identifier.parse(itemIdStr))
                                    //$$ .orElse(null));
//#endif
//#if MC >= 12104
            List<Pair<RecipeDisplayId, RecipeDisplayEntry>> lookup =
//#endif
//#if MC >= 12101
                    RecipeBookUtils.getDisplayEntryFromRecipeBook(shadow, typeGroup);
//#endif
            if (!lookup.isEmpty()) {
//#if MC >= 12104
                Pair<RecipeDisplayId, RecipeDisplayEntry> pair = lookup.getFirst();
//#elseif MC < 12101
                //$$ RecipeHelper.RecipeLookupResult recipeData = lookup.get(0);
                //$$ List<Ingredient> ingredients = recipeData.ingredients();
                //$$ if (!ingredients.isEmpty()) {
                    //$$ List<ItemStack> resultStacks = recipeData.resultStacks();
//#else
                //$$ Pair<ResourceLocation, RecipeDisplayEntry> pair = lookup.getFirst();
//#endif
//#if MC >= 12101
                RecipeDisplayEntry entry = pair.getRight();
                if (entry.craftingRequirements().isPresent()) {
                    List<Ingredient> ingredients = entry.craftingRequirements().get();
//#endif
//#if MC >= 12104
                    List<ItemStack> resultStacks = entry.resultItems(map);
//#elseif MC == 12101
                    //$$ List<ItemStack> resultStacks = entry.getStacks(map);
//#endif
                    if (!resultStacks.isEmpty()) {
//#if MC >= 12101
                        int resultCount = resultStacks.getFirst().getCount();
//#else
                        //$$ int resultCount = resultStacks.get(0).getCount();
//#endif
                        depth++;
                        processRecipe(
                                ingredients,
                                resultCount,
                                count,
//#if MC >= 11904 && MC < 260200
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
//#elseif MC == 12111
                                        //$$ .getValue(Identifier.parse(itemIdStr))
//#endif
//#if MC >= 11904 && MC < 260102
                                        .builtInRegistryHolder(),
//#elseif MC == 260102
                                        //$$ .get(Identifier.parse(itemIdStr))
                                        //$$ .orElseThrow(),
//#elseif MC >= 260200
                                //$$ BuiltInRegistries.ITEM.wrapAsHolder(
                                        //$$ BuiltInRegistries.ITEM
                                                //$$ .getOptional(Identifier.parse(itemIdStr))
                                                //$$ .orElse(null)),
//#endif
                                sourceDesc,
//#if MC >= 12101
                                RecipeBookUtils.Type.STONECUTTER,
                                map);
//#else
                                //$$ "stonecutter");
//#endif
                        depth--;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 处理通配物品的配方：将配方原料直接作为原材料（不递归溯源），
     * 具体变种由 RawMaterialScreen 的通配替代逻辑处理。
     */
    private void processWildcardRecipe(
            List<Ingredient> ingredients,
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
            //$$ String recipeType) {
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
            redundancy.add(new RawMaterialEntry(itemId, excess, List.of(desc)));
        }

//#if MC >= 11904 && MC < 12111
        ResourceLocation itemId = inputItem.unwrapKey().get().location();
//#elseif MC == 11701
        //$$ ResourceLocation itemId = Registry.ITEM.getKey(inputItem);
//#else
        //$$ Identifier itemId = inputItem.unwrapKey().get().identifier();
//#endif
        String typeName =
                switch (recipeType) {
//#if MC >= 12101
                    case STONECUTTER -> "切石机";
                    case FURNACE -> "熔炉";
                    case SMITHING -> "锻造台";
//#else
                    //$$ case "stonecutter" -> "切石机";
                    //$$ case "smelting" -> "熔炉";
                    //$$ case "smithing_transform" -> "锻造台";
//#endif
                    default -> "工作台";
                };
        String desc = sourceDesc + " →[" + typeName + "]→ " + itemId.getPath();

//#if MC >= 11904
        Map<Holder<Item>, Integer> dedup = new HashMap<>();
//#else
        //$$ Map<Item, Integer> dedup = new HashMap<>();
//#endif
        for (Ingredient ing : ingredients) {
//#if MC < 12101
            //$$ ItemStack[] matchingStacks = ing.getItems();
            //$$ if (matchingStacks.length == 0) continue;
//#endif
//#if MC >= 12104
            SlotDisplay display = ing.display();
            List<ItemStack> displayStacks = display.resolveForStacks(map);
//#elseif MC == 11701
            //$$ Item ingItem = getEntry(matchingStacks[0]);
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem = matchingStacks[0].getItemHolder();
//#else
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#endif
//#if MC >= 12101
            if (displayStacks.isEmpty()) continue;
//#endif
//#if MC >= 12101 && MC < 260102
            Holder<Item> ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC >= 260102
            //$$ Holder<Item> ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
            dedup.merge(ingItem, adjustedTotal, MaterialAmounts::add);
        }

        // 通配物品的配方原料直接作为原材料，不递归溯源
        for (var entry : dedup.entrySet()) {
            addRawMaterial(entry.getKey(), entry.getValue(), desc);
        }
    }

    /**
     * 处理配方：计算批次数，递归处理每个原料。
     * 参考 MaterialListJsonEntry.build() 中的 adjustedTotal 逻辑。
     */
    private void processRecipe(
            List<Ingredient> ingredients,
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
            //$$ String recipeType) {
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
            redundancy.add(new RawMaterialEntry(itemId, excess, List.of(desc)));
        }

//#if MC >= 11904 && MC < 12111
        ResourceLocation itemId = inputItem.unwrapKey().get().location();
//#elseif MC == 11701
        //$$ ResourceLocation itemId = Registry.ITEM.getKey(inputItem);
//#else
        //$$ Identifier itemId = inputItem.unwrapKey().get().identifier();
//#endif
        String typeName =
                switch (recipeType) {
//#if MC >= 12101
                    case STONECUTTER -> "切石机";
                    case FURNACE -> "熔炉";
                    case SMITHING -> "锻造台";
//#else
                    //$$ case "stonecutter" -> "切石机";
                    //$$ case "smelting" -> "熔炉";
                    //$$ case "smithing_transform" -> "锻造台";
//#endif
                    default -> "工作台";
                };
        String desc = sourceDesc + " →[" + typeName + "]→ " + itemId.getPath();

        // 去重：同一原料在配方中可能出现多次（如工作台配方中的多个同种物品）
//#if MC >= 11904
        Map<Holder<Item>, Integer> dedup = new HashMap<>();
//#else
        //$$ Map<Item, Integer> dedup = new HashMap<>();
//#endif
        for (Ingredient ing : ingredients) {
//#if MC < 12101
            //$$ ItemStack[] matchingStacks = ing.getItems();
            //$$ if (matchingStacks.length == 0) continue;
//#endif
//#if MC >= 12104
            SlotDisplay display = ing.display();
            List<ItemStack> displayStacks = display.resolveForStacks(map);
//#elseif MC == 11701
            //$$ Item ingItem = getEntry(matchingStacks[0]);
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem = matchingStacks[0].getItemHolder();
//#else
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#endif
//#if MC >= 12101
            if (displayStacks.isEmpty()) continue;
//#endif
//#if MC >= 12101 && MC < 260102
            Holder<Item> ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC >= 260102
            //$$ Holder<Item> ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
            dedup.merge(ingItem, adjustedTotal, MaterialAmounts::add);
        }

        for (var entry : dedup.entrySet()) {
            traceItem(entry.getKey(), entry.getValue(), inputItem, desc);
        }
    }

    /**
     * 循环检测：检查配方原料中是否包含当前物品或上一级物品。
     * 参考 MaterialListJsonBase.checkIfLoop()。
     */
//#if MC >= 11904
    private boolean checkLoop(
//#else
    //$$ private boolean checkLoop(List<Ingredient> ingredients, Item inputItem, Item prevItem) {
//#endif
//#if MC >= 12101
            List<Ingredient> ingredients,
            Holder<Item> inputItem,
            Holder<Item> prevItem,
//#elseif MC >= 11904 && MC < 12101
            //$$ List<Ingredient> ingredients, Holder<Item> inputItem, Holder<Item> prevItem) {
//#endif
//#if MC >= 12104
            ContextMap map) {
//#elseif MC == 12101
            //$$ HolderLookup.Provider map) {
//#endif
        for (Ingredient ing : ingredients) {
//#if MC < 12101
            //$$ ItemStack[] matchingStacks = ing.getItems();
            //$$ if (matchingStacks.length == 0) continue;
//#endif
//#if MC >= 12104
            SlotDisplay display = ing.display();
            List<ItemStack> displayStacks = display.resolveForStacks(map);
//#elseif MC == 11701
            //$$ Item ingItem = getEntry(matchingStacks[0]);
//#elseif MC >= 11904 && MC < 12101
            //$$ Holder<Item> ingItem = matchingStacks[0].getItemHolder();
//#else
            //$$ List<ItemStack> displayStacks = RecipeBookUtils.getIngredientStacks(ing);
//#endif
//#if MC >= 12101
            if (displayStacks.isEmpty()) continue;
//#endif
//#if MC >= 12101 && MC < 260102
            Holder<Item> ingItem = displayStacks.getFirst().getItemHolder();
//#elseif MC >= 260102
            //$$ Holder<Item> ingItem = displayStacks.getFirst().getItem().builtInRegistryHolder();
//#endif
            if (ingItem == inputItem || ingItem == prevItem) {
                return true;
            }
        }
        return false;
    }

//#if MC >= 11904
    private void addRawMaterial(Holder<Item> item, int count, String sourceDesc) {
//#else
    //$$ private void addRawMaterial(Item item, int count, String sourceDesc) {
        //$$ String itemId = Registry.ITEM.getKey(item).toString();
//#endif
//#if MC >= 12101
        String itemId = item.getRegisteredName();
//#elseif MC >= 11904 && MC < 12101
        //$$ String itemId = BuiltInRegistries.ITEM.getKey(item.value()).toString();
//#endif
        // 不合并条目：同一原材料从不同来源追踪时保留独立记录，
        // 由 RawMaterialScreen.buildRows 按 itemId 合并并折叠展示
        rawMaterialList.add(
                new RawMaterialEntry(itemId, count, List.of(sourceDesc + " (" + count + "个)")));
    }

    public record RawMaterialResult(
            List<RawMaterialEntry> rawMaterials, List<RawMaterialEntry> redundancy) {}
}
