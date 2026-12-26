//#if MC < 12101
//$$ package com.litematlist.recipe;
//$$
//$$ import net.minecraft.core.RegistryAccess;
//$$ import net.minecraft.resources.ResourceLocation;
//$$ import net.minecraft.world.inventory.RecipeBookType;
//$$ import net.minecraft.world.item.ItemStack;
//$$ import net.minecraft.world.item.crafting.Ingredient;
//$$ import net.minecraft.world.item.crafting.Recipe;
//$$
//$$ import java.util.Collections;
//$$ import java.util.List;
//$$ import java.util.Optional;
//$$
//$$ /**
 //$$ * 配方显示条目包装器 —— 替代 malilib 的 RecipeDisplayEntry。
 //$$ * 包装 Minecraft 原版 RecipeEntry，提供与高版本 RecipeDisplayEntry 兼容的 API。
 //$$ */
//$$ public class RecipeEntry<T extends Recipe<?>> {
    //$$ private final ResourceLocation id;
    //$$ private final Recipe<?> recipe;
    //$$ private final RecipeBookType category;
//$$
    //$$ public RecipeEntry(ResourceLocation id, Recipe<?> recipe, RecipeBookType category) {
        //$$ this.id = id;
        //$$ this.recipe = recipe;
        //$$ this.category = category;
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
    //$$ public RecipeBookType category() {
        //$$ return category;
    //$$ }
//$$
    //$$ public Optional<List<Ingredient>> craftingRequirements() {
        //$$ try {
            //$$ List<Ingredient> ingredients = LegacyIngredients.read(recipe);
            //$$ return ingredients.isEmpty() ? Optional.empty() : Optional.of(ingredients);
        //$$ } catch (Exception e) {
            //$$ return Optional.empty();
        //$$ }
    //$$ }
//$$
    //$$ public List<ItemStack> getStacks(RegistryAccess lookup) {
        //$$ try {
//#endif
//#if MC == 11701
            //$$ return List.of(recipe.getResultItem());
//#elseif MC >= 11904 && MC < 12101
            //$$ return List.of(recipe.getResultItem(lookup));
//#endif
//#if MC < 12101
        //$$ } catch (Exception e) {
            //$$ return Collections.emptyList();
        //$$ }
    //$$ }
//$$
    //$$ public Recipe<?> display() {
        //$$ return recipe;
    //$$ }
//$$ }
//#endif
