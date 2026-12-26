//#if MC >= 12101 && MC < 12106
//$$ package com.litematlist.recipe;
//$$
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
//#endif
//#if MC == 12101
//$$ import net.minecraft.core.HolderLookup;
//$$ import net.minecraft.resources.ResourceLocation;
//#elseif MC == 12104
//$$ import net.minecraft.util.context.ContextMap;
//$$ import net.minecraft.world.flag.FeatureFlagSet;
//#endif
//#if MC >= 12101 && MC < 12106
//$$ import net.minecraft.world.item.ItemStack;
//#endif
//#if MC == 12101
//$$ import net.minecraft.world.item.crafting.AbstractCookingRecipe;
//$$ import net.minecraft.world.item.crafting.Ingredient;
//$$ import net.minecraft.world.item.crafting.Recipe;
//$$ import net.minecraft.world.item.crafting.RecipeHolder;
//$$ import net.minecraft.world.item.crafting.ShapedRecipe;
//$$ import net.minecraft.world.item.crafting.ShapelessRecipe;
//$$ import net.minecraft.world.item.crafting.SingleItemRecipe;
//$$ import net.minecraft.world.item.crafting.SmithingRecipe;
//$$ import net.minecraft.world.item.crafting.SmithingTrimRecipe;
//#elseif MC == 12104
//$$ import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.RecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
//$$ import net.minecraft.world.item.crafting.display.RecipeDisplayId;
//$$ import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.SlotDisplay;
//$$ import net.minecraft.world.item.crafting.display.SlotDisplayContext;
//$$ import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
//$$ import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
//#endif
//#if MC >= 12101 && MC < 12106
//$$ import net.minecraft.world.level.Level;
//$$
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$
//$$ import java.util.ArrayList;
//#endif
//#if MC == 12101
//$$ import java.util.Arrays;
//#endif
//#if MC >= 12101 && MC < 12106
//$$ import java.util.LinkedHashSet;
//$$ import java.util.List;
//#endif
//#if MC == 12101
//$$ import java.util.Optional;
//#endif
//#if MC >= 12101 && MC < 12106
//$$ import java.util.Set;
//$$
//#endif
//#if MC == 12101
//$$ /**
 //$$ * 1.21.1 版 RecipeBookUtils 兼容类。
 //$$ * 1.21.1 没有 1.21.2+ 的配方显示（RecipeDisplay）体系，故此处基于旧版
 //$$ * ClientRecipeBook#getOrderedResults() + 原版配方对象实现（参考旧版 RecipeHelper 的做法），
 //$$ * 对外仍提供与 malilib 0.25.7 / 高版本一致的 Type、getMap、getDisplayEntryFromRecipeBook 接口。
 //$$ */
//#elseif MC == 12104
//$$ /**
 //$$ * 1.21.4 版 RecipeBookUtils 兼容类。
 //$$ * 镜像 malilib 0.25.7 的 fi.dy.masa.malilib.util.game.RecipeBookUtils 中本项目用到的 API 面：
 //$$ * 1.21.4 依赖的 malilib 0.23.5 不含该类，故此处基于
 //$$ * ClientRecipeBook#getOrderedResults() 实现（参考旧版 RecipeHelper 的做法）。
 //$$ */
//#endif
//#if MC >= 12101 && MC < 12106
//$$ public class RecipeBookUtils {
//$$
//#endif
//#if MC == 12101
    //$$ /** 配方类型（与 malilib 0.25.7 / 高版本的 Type 枚举一致） */
//#elseif MC == 12104
    //$$ /** 配方类型（与 malilib 0.25.7 的 Type 枚举一致） */
//#endif
//#if MC >= 12101 && MC < 12106
    //$$ public enum Type {
        //$$ FURNACE,
        //$$ SHAPED,
        //$$ SHAPELESS,
        //$$ SMITHING,
        //$$ STONECUTTER,
        //$$ UNKNOWN;
//$$
//#endif
//#if MC == 12101
        //$$ /** 按原版配方对象判定类型（对应高版本的 Type.fromRecipeDisplay） */
        //$$ public static Type fromRecipe(Recipe<?> recipe) {
            //$$ if (recipe instanceof AbstractCookingRecipe) return FURNACE;
            //$$ if (recipe instanceof ShapelessRecipe) return SHAPELESS;
            //$$ if (recipe instanceof ShapedRecipe) return SHAPED;
            //$$ if (recipe instanceof SmithingRecipe) return SMITHING;
            //$$ if (recipe instanceof SingleItemRecipe) return STONECUTTER;
            //$$ return UNKNOWN;
        //$$ }
    //$$ }
//$$
    //$$ private static HolderLookup.Provider map;
//#elseif MC == 12104
        //$$ public static Type fromRecipeDisplay(RecipeDisplay type) {
            //$$ return switch (type) {
                //$$ case FurnaceRecipeDisplay ignored -> FURNACE;
                //$$ case ShapelessCraftingRecipeDisplay ignored -> SHAPELESS;
                //$$ case ShapedCraftingRecipeDisplay ignored -> SHAPED;
                //$$ case SmithingRecipeDisplay ignored -> SMITHING;
                //$$ case StonecutterRecipeDisplay ignored -> STONECUTTER;
                //$$ case null, default -> UNKNOWN;
            //$$ };
        //$$ }
    //$$ }
//$$
    //$$ private static ContextMap map;
//#endif
//#if MC >= 12101 && MC < 12106
    //$$ private static Level cachedWorld;
    //$$ private static final int refreshTime = 300;
    //$$ private static long lastRefresh = -1L;
//$$
//#endif
//#if MC == 12101
    //$$ /**
     //$$ * 获取缓存的注册表查询（world 为 null 时返回 null）。
     //$$ * 与 malilib 0.25.7 一致的 300 秒缓存策略，并额外按 world 实例判断，
     //$$ * 避免切换存档后短时间内读取到旧世界的注册表。
     //$$ */
    //$$ public static HolderLookup.Provider getMap(Minecraft mc) {
//#elseif MC == 12104
    //$$ /**
     //$$ * 获取缓存的参数映射（world 为 null 时返回 null）。
     //$$ * 与 malilib 0.25.7 一致的 300 秒缓存策略，并额外按 world 实例判断，
     //$$ * 避免切换存档后短时间内地读取到旧世界的参数。
     //$$ */
    //$$ public static ContextMap getMap(Minecraft mc) {
//#endif
//#if MC >= 12101 && MC < 12106
        //$$ if (mc.level == null) return null;
//$$
        //$$ if (map == null
                //$$ || cachedWorld != mc.level
                //$$ || (System.currentTimeMillis() - lastRefresh) > (refreshTime * 1000L)) {
//#endif
//#if MC == 12101
            //$$ map = mc.level.registryAccess();
//#elseif MC == 12104
            //$$ map = SlotDisplayContext.fromLevel(mc.level);
//#endif
//#if MC >= 12101 && MC < 12106
            //$$ cachedWorld = mc.level;
            //$$ lastRefresh = System.currentTimeMillis();
        //$$ }
//$$
        //$$ return map;
    //$$ }
//$$
//#endif
//#if MC == 12101
    //$$ /** 原料的候选物品列表（对应高版本的 SlotDisplay#getStacks） */
    //$$ public static List<ItemStack> getIngredientStacks(Ingredient ing) {
        //$$ return Arrays.asList(ing.getItems());
    //$$ }
//$$
    //$$ /** 配方原料（对应高版本 RecipeDisplayEntry#craftingRequirements） */
    //$$ public static Optional<List<Ingredient>> getCraftingRequirements(Recipe<?> recipe) {
        //$$ return RecipeDisplayEntry.getCraftingRequirements(recipe);
    //$$ }
//$$
    //$$ /**
     //$$ * 查询配方簿中成品匹配、且类型在 types 内的配方条目（最多 3 条）。
     //$$ * 高版本经 RecipeDisplayEntry#craftingRequirements 过滤；1.21.1 版改为遍历
     //$$ * ClientRecipeBook#getOrderedResults() 读取原版配方（与旧版 RecipeHelper 的做法一致）。
     //$$ */
    //$$ public static List<Pair<ResourceLocation, RecipeDisplayEntry>> getDisplayEntryFromRecipeBook(
//#elseif MC == 12104
    //$$ /**
     //$$ * 查询配方簿中成品匹配、且类型在 types 内的配方显示条目（最多 3 条）。
     //$$ * malilib 版经其内部 mixin 读取配方映射；1.21.4 版改为遍历
     //$$ * ClientRecipeBook#getOrderedResults() 读取，其余过滤逻辑与 malilib 0.25.7 保持一致。
     //$$ */
    //$$ public static List<Pair<RecipeDisplayId, RecipeDisplayEntry>> getDisplayEntryFromRecipeBook(
//#endif
//#if MC >= 12101 && MC < 12106
            //$$ ItemStack result, List<Type> types) {
        //$$ Minecraft mc = Minecraft.getInstance();
//$$
        //$$ if (mc.level == null || mc.player == null) {
            //$$ return new ArrayList<>();
        //$$ }
//$$
//#endif
//#if MC == 12101
        //$$ HolderLookup.Provider lookup = getMap(mc);
        //$$ if (lookup == null) return new ArrayList<>();
//$$
        //$$ List<Pair<ResourceLocation, RecipeDisplayEntry>> list = new ArrayList<>();
        //$$ // 同一配方 ID 可能出现在多个结果集合中，去重
        //$$ Set<ResourceLocation> seen = new LinkedHashSet<>();
//#elseif MC == 12104
        //$$ ContextMap map = getMap(mc);
        //$$ if (map == null) return new ArrayList<>();
//$$
        //$$ FeatureFlagSet features = mc.level.enabledFeatures();
        //$$ List<Pair<RecipeDisplayId, RecipeDisplayEntry>> list = new ArrayList<>();
        //$$ // 同一 NetworkRecipeId 可能出现在多个结果集合中，去重
        //$$ Set<RecipeDisplayId> seen = new LinkedHashSet<>();
//#endif
//#if MC >= 12101 && MC < 12106
//$$
        //$$ for (RecipeCollection collection : mc.player.getRecipeBook().getCollections()) {
//#endif
//#if MC == 12101
            //$$ for (RecipeHolder<?> entry : collection.getRecipes()) {
//#elseif MC == 12104
            //$$ for (RecipeDisplayEntry entry : collection.getRecipes()) {
//#endif
//#if MC >= 12101 && MC < 12106
                //$$ if (!seen.add(entry.id())) continue;
//$$
//#endif
//#if MC == 12101
                //$$ Recipe<?> recipe = entry.value();
//$$
                //$$ // 锻造纹饰配方在显示体系中会导致崩溃，旧系统同样跳过（与 malilib 0.25.7 一致）
                //$$ if (recipe instanceof SmithingTrimRecipe) continue;
//$$
                //$$ if (!types.contains(Type.fromRecipe(recipe))) continue;
//$$
                //$$ RecipeDisplayEntry wrapper = new RecipeDisplayEntry(entry.id(), recipe);
                //$$ List<ItemStack> resultStacks = wrapper.getStacks(lookup);
                //$$ if (resultStacks.isEmpty()) continue;
                //$$ ItemStack resultSlot = resultStacks.getFirst();
//$$
                //$$ if (resultSlot.isEmpty()) continue;
//$$
                //$$ if (ItemStack.isSameItemSameComponents(result, resultSlot)
                        //$$ && wrapper.craftingRequirements().isPresent()) {
                    //$$ list.add(Pair.of(entry.id(), wrapper));
//$$
                    //$$ // 最多返回 3 条
                    //$$ if (list.size() > 2) {
                        //$$ return list;
//#elseif MC == 12104
                //$$ Type type = Type.fromRecipeDisplay(entry.display());
//$$
                //$$ // 锻造纹饰配方的结果槽会在此崩溃，跳过（与 malilib 0.25.7 一致）
                //$$ if (entry.craftingRequirements().isPresent()
                        //$$ && types.contains(type)
                        //$$ && entry.display().isEnabled(features)
                        //$$ && !(entry.display().result()
                                //$$ instanceof SlotDisplay.SmithingTrimDemoSlotDisplay)) {
                    //$$ ItemStack resultSlot = entry.display().result().resolveForFirstStack(map);
//$$
                    //$$ if (resultSlot.isEmpty()) {
                        //$$ continue;
                    //$$ }
//$$
                    //$$ if (ItemStack.isSameItemSameComponents(result, resultSlot)) {
                        //$$ list.add(Pair.of(entry.id(), entry));
//$$
                        //$$ // 最多返回 3 条
                        //$$ if (list.size() > 2) {
                            //$$ return list;
                        //$$ }
//#endif
//#if MC >= 12101 && MC < 12106
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ return list;
    //$$ }
//$$ }
//#endif
