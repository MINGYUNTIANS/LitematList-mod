//#if MC == 12101
//$$ package com.litematlist.recipe;
//$$
//$$ import net.minecraft.core.HolderLookup;
//$$ import net.minecraft.resources.ResourceLocation;
//$$ import net.minecraft.world.item.ItemStack;
//$$ import net.minecraft.world.item.crafting.Ingredient;
//$$ import net.minecraft.world.item.crafting.Recipe;
//$$
//$$ import java.util.Collections;
//$$ import java.util.List;
//$$ import java.util.Optional;
//$$
//$$ /**
 //$$ * 配方显示条目包装器（1.21.1）——替代 1.21.2+ 的 RecipeDisplayEntry，
 //$$ * 镜像其在本项目中用到的 API 面（id / craftingRequirements / getStacks / display），
 //$$ * 内部包装 Minecraft 原版配方对象。
 //$$ */
//$$ public class RecipeDisplayEntry {
//$$
    //$$ private final ResourceLocation id;
    //$$ private final Recipe<?> recipe;
//$$
    //$$ public RecipeDisplayEntry(ResourceLocation id, Recipe<?> recipe) {
        //$$ this.id = id;
        //$$ this.recipe = recipe;
    //$$ }
//$$
    //$$ public ResourceLocation id() {
        //$$ return id;
    //$$ }
//$$
    //$$ public Recipe<?> recipe() {
        //$$ return recipe;
    //$$ }
//$$
    //$$ public Optional<List<Ingredient>> craftingRequirements() {
        //$$ return getCraftingRequirements(recipe);
    //$$ }
//$$
    //$$ public static Optional<List<Ingredient>> getCraftingRequirements(Recipe<?> recipe) {
        //$$ if (recipe == null) return Optional.empty();
        //$$ List<Ingredient> ingredients = LegacyIngredients.read(recipe);
        //$$ return ingredients.isEmpty() ? Optional.empty() : Optional.of(ingredients);
    //$$ }
//$$
    //$$ /** 配方产物（首个元素为结果堆叠，对应高版本 RecipeDisplayEntry#getStacks） */
    //$$ public List<ItemStack> getStacks(HolderLookup.Provider lookup) {
        //$$ try {
            //$$ return List.of(recipe.getResultItem(lookup));
        //$$ } catch (Exception e) {
            //$$ return Collections.emptyList();
        //$$ }
    //$$ }
//$$
    //$$ /** 显示信息载体：1.21.1 直接返回原版配方对象（高版本为 RecipeDisplay） */
    //$$ public Recipe<?> display() {
        //$$ return recipe;
    //$$ }
//$$ }
//#endif
