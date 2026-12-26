//#if MC < 12101
//$$ package com.litematlist.recipe;
//$$
//$$ import net.minecraft.client.Minecraft;
//#endif
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//#elseif MC >= 11904 && MC < 12101
//$$ import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC < 12101
//$$ import net.minecraft.world.item.ItemStack;
//$$ import net.minecraft.world.item.crafting.Ingredient;
//$$ import net.minecraft.world.item.crafting.Recipe;
//$$ import net.minecraft.world.item.crafting.RecipeManager;
//$$ import net.minecraft.world.item.crafting.RecipeType;
//$$ import net.minecraft.world.item.crafting.ShapedRecipe;
//$$ import net.minecraft.world.item.crafting.ShapelessRecipe;
//$$
//$$ import java.util.ArrayList;
//$$ import java.util.List;
//$$
//$$ /**
 //$$ * 配方查询辅助类，抽象不同 Minecraft 版本间的配方 API 差异。
 //$$ * 1.21.1 使用 RecipeManager 直接查询。
 //$$ */
//$$ public class RecipeHelper {
//$$
    //$$ public record RecipeLookupResult(
            //$$ List<Ingredient> ingredients, List<ItemStack> resultStacks, int resultCount) {}
//$$
    //$$ public static RecipeLookupResult lookupRecipe(
            //$$ ItemStack shadow, List<String> typeGroup, Minecraft client) {
        //$$ RecipeManager recipeManager = client.level.getRecipeManager();
        //$$ for (String typeStr : typeGroup) {
            //$$ RecipeType<?> recipeType = getRecipeType(typeStr);
            //$$ // 1.20.1：listAllOfType 直接返回 List<Recipe<?>>
            //$$ List<Recipe<?>> recipes = recipeManager.getAllRecipesFor((RecipeType) recipeType);
            //$$ for (Recipe<?> recipe : recipes) {
                //$$ if (!matchesType(recipe, typeStr)) continue;
//#endif
//#if MC == 11701
                //$$ ItemStack result = recipe.getResultItem();
//#elseif MC >= 11904 && MC < 12101
                //$$ ItemStack result = recipe.getResultItem(client.level.registryAccess());
//#endif
//#if MC < 12001
                //$$ if (ItemStack.isSame(result, shadow)) {
//#elseif MC == 12001
                //$$ if (ItemStack.isSameItem(result, shadow)) {
//#endif
//#if MC < 12101
                    //$$ List<Ingredient> ingredients = LegacyIngredients.read(recipe);
                    //$$ if (ingredients.isEmpty()) continue;
                    //$$ return new RecipeLookupResult(ingredients, List.of(result), result.getCount());
                //$$ }
            //$$ }
        //$$ }
        //$$ return null;
    //$$ }
//$$
    //$$ public static List<RecipeLookupResult> lookupAllRecipes(
            //$$ ItemStack shadow, List<String> typeGroup, Minecraft client) {
        //$$ RecipeManager recipeManager = client.level.getRecipeManager();
        //$$ List<RecipeLookupResult> results = new ArrayList<>();
        //$$ for (String typeStr : typeGroup) {
            //$$ RecipeType<?> recipeType = getRecipeType(typeStr);
            //$$ List<Recipe<?>> recipes = recipeManager.getAllRecipesFor((RecipeType) recipeType);
            //$$ for (Recipe<?> recipe : recipes) {
                //$$ if (!matchesType(recipe, typeStr)) continue;
//#endif
//#if MC == 11701
                //$$ ItemStack result = recipe.getResultItem();
//#elseif MC >= 11904 && MC < 12101
                //$$ ItemStack result = recipe.getResultItem(client.level.registryAccess());
//#endif
//#if MC < 12001
                //$$ if (ItemStack.isSame(result, shadow)) {
//#elseif MC == 12001
                //$$ if (ItemStack.isSameItem(result, shadow)) {
//#endif
//#if MC < 12101
                    //$$ List<Ingredient> ingredients = LegacyIngredients.read(recipe);
                    //$$ if (ingredients.isEmpty()) continue;
                    //$$ results.add(
                            //$$ new RecipeLookupResult(
                                    //$$ ingredients, List.of(result), result.getCount()));
                //$$ }
            //$$ }
        //$$ }
        //$$ return results;
    //$$ }
//$$
    //$$ public static List<ItemStack> getIngredientStacks(Ingredient ing, Minecraft client) {
        //$$ return List.of(ing.getItems());
    //$$ }
//$$
    //$$ public static boolean ingredientContainsItem(Ingredient ing, String itemId, Minecraft client) {
        //$$ for (ItemStack stack : ing.getItems()) {
//#endif
//#if MC == 11701
            //$$ if (Registry.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
//#elseif MC >= 11904 && MC < 12101
            //$$ if (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
//#endif
//#if MC < 12101
                //$$ return true;
            //$$ }
        //$$ }
        //$$ return false;
    //$$ }
//$$
    //$$ public static boolean ingredientContainsBed(Ingredient ing, Minecraft client) {
        //$$ for (ItemStack stack : ing.getItems()) {
//#endif
//#if MC == 11701
            //$$ if (Registry.ITEM.getKey(stack.getItem()).toString().endsWith("_bed")) {
//#elseif MC >= 11904 && MC < 12101
            //$$ if (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().endsWith("_bed")) {
//#endif
//#if MC < 12101
                //$$ return true;
            //$$ }
        //$$ }
        //$$ return false;
    //$$ }
//$$
    //$$ // 有序和无序配方共享 CRAFTING，按子类型过滤以免同一配方重复进入候选。
    //$$ private static boolean matchesType(Recipe<?> recipe, String type) {
        //$$ return switch (type) {
            //$$ case "crafting_shaped", "SHAPED" -> recipe instanceof ShapedRecipe;
            //$$ case "crafting_shapeless", "SHAPELESS" -> recipe instanceof ShapelessRecipe;
            //$$ default -> true;
        //$$ };
    //$$ }
//$$
    //$$ private static RecipeType<?> getRecipeType(String typeStr) {
        //$$ return switch (typeStr) {
            //$$ // 配置字符串（RawMaterialConfig 的 mappedTypes）
            //$$ case "stonecutter" -> RecipeType.STONECUTTING;
            //$$ case "crafting_shaped", "crafting_shapeless" -> RecipeType.CRAFTING;
            //$$ case "smelting" -> RecipeType.SMELTING;
            //$$ case "smithing", "smithing_transform" -> RecipeType.SMITHING;
//$$
            //$$ case "SHAPED", "SHAPELESS" -> RecipeType.CRAFTING;
            //$$ case "STONECUTTER" -> RecipeType.STONECUTTING;
            //$$ case "FURNACE" -> RecipeType.SMELTING;
            //$$ case "SMITHING" -> RecipeType.SMITHING;
            //$$ default -> RecipeType.CRAFTING;
        //$$ };
    //$$ }
//$$
    //$$ public static String recipeTypeToJson(String typeStr) {
        //$$ return switch (typeStr) {
            //$$ // 配置字符串（RawMaterialConfig 的 mappedTypes）
            //$$ case "stonecutter" -> "stonecutting";
            //$$ case "crafting_shaped" -> "crafting_shaped";
            //$$ case "crafting_shapeless" -> "crafting_shapeless";
            //$$ case "smelting" -> "smelting";
            //$$ case "smithing", "smithing_transform" -> "smithing";
//$$
            //$$ case "SHAPED" -> "crafting_shaped";
            //$$ case "SHAPELESS" -> "crafting_shapeless";
            //$$ case "FURNACE" -> "smelting";
            //$$ case "SMITHING" -> "smithing";
            //$$ case "STONECUTTER" -> "stonecutting";
            //$$ default -> "base";
        //$$ };
    //$$ }
//$$
    //$$ public static String jsonToRecipeType(String jsonType) {
        //$$ return switch (jsonType) {
            //$$ case "crafting_shaped" -> "SHAPED";
            //$$ case "crafting_shapeless" -> "SHAPELESS";
            //$$ case "smelting" -> "FURNACE";
            //$$ case "smithing" -> "SMITHING";
            //$$ case "stonecutting" -> "STONECUTTER";
            //$$ default -> null;
        //$$ };
    //$$ }
//$$ }
//#endif
