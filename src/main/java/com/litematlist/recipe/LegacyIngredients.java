//#if MC < 12104
//$$ package com.litematlist.recipe;
//$$
//#endif
//#if MC == 11701
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.core.Registry;
//$$ import net.minecraft.world.SimpleContainer;
//#elseif MC >= 11904 && MC < 12104
//$$ import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC < 12104
//$$ import net.minecraft.world.item.ItemStack;
//$$ import net.minecraft.world.item.crafting.Ingredient;
//#endif
//#if MC == 11904
//$$ import net.minecraft.world.item.crafting.LegacyUpgradeRecipe;
//#endif
//#if MC < 12104
//$$ import net.minecraft.world.item.crafting.Recipe;
//#endif
//#if MC == 11701
//$$ import net.minecraft.world.item.crafting.UpgradeRecipe;
//#elseif MC >= 11904 && MC < 12104
//$$ import net.minecraft.world.item.crafting.SmithingRecipe;
//$$ import net.minecraft.world.item.crafting.SmithingTrimRecipe;
//#endif
//#if MC < 12104
//$$
//$$ import java.util.List;
//$$ import java.util.function.Predicate;
//$$
//$$ /** 旧版锻造配方没有公开槽字段，按游戏提供的物品匹配规则还原候选项。 */
//$$ public final class LegacyIngredients {
    //$$ private LegacyIngredients() {}
//$$
    //$$ public static List<Ingredient> read(Recipe<?> recipe) {
//#endif
//#if MC == 11701
        //$$ if (recipe instanceof UpgradeRecipe upgrade) {
            //$$ Ingredient addition = matching(upgrade::isAdditionIngredient);
            //$$ if (addition.getItems().length == 0) return List.of();
            //$$ // 旧版锻造只有两个槽，固定一个有效的附加材料后再匹配基底。
            //$$ ItemStack extra = addition.getItems()[0];
            //$$ Ingredient base =
                    //$$ matching(
                            //$$ stack ->
                                    //$$ upgrade.matches(
                                            //$$ new SimpleContainer(stack, extra),
                                            //$$ Minecraft.getInstance().level));
            //$$ return base.isEmpty() ? List.of() : List.of(base, addition);
//#elseif MC >= 11904 && MC < 12104
        //$$ if (recipe instanceof SmithingTrimRecipe) return List.of();
        //$$ if (recipe instanceof SmithingRecipe smithing) {
            //$$ Ingredient template = matching(smithing::isTemplateIngredient);
            //$$ Ingredient base = matching(smithing::isBaseIngredient);
            //$$ Ingredient addition = matching(smithing::isAdditionIngredient);
            //$$ if (base.isEmpty() || addition.isEmpty()) return List.of();
//#endif
//#if MC == 11904
            //$$ if (recipe instanceof LegacyUpgradeRecipe) return List.of(base, addition);
//#endif
//#if MC >= 11904 && MC < 12104
            //$$ if (template.isEmpty()) return List.of();
            //$$ return List.of(template, base, addition);
//#endif
//#if MC < 12104
        //$$ }
        //$$ return recipe.getIngredients();
    //$$ }
//$$
    //$$ private static Ingredient matching(Predicate<ItemStack> accepts) {
//#endif
//#if MC == 11701
        //$$ return Ingredient.of(Registry.ITEM.stream().map(ItemStack::new).filter(accepts));
//#elseif MC >= 11904 && MC < 12104
        //$$ return Ingredient.of(BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(accepts));
//#endif
//#if MC < 12104
    //$$ }
//$$ }
//#endif
