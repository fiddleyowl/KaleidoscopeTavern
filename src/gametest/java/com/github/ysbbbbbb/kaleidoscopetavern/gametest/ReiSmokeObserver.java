package com.github.ysbbbbbb.kaleidoscopetavern.gametest;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.client.init.ClientRecipeEvent;
import com.github.ysbbbbbb.kaleidoscopetavern.compat.rei.category.ReiBarrelRecipeCategory;
import com.github.ysbbbbbb.kaleidoscopetavern.compat.rei.category.ReiPressingTubRecipeCategory;
import com.github.ysbbbbbb.kaleidoscopetavern.compat.rei.category.ReiShakerRecipeCategory;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;

import java.util.List;

public final class ReiSmokeObserver {
    public static boolean ready() {
        var categories = CategoryRegistry.getInstance();
        var recipeCategories = List.of(ReiBarrelRecipeCategory.ID, ReiPressingTubRecipeCategory.ID, ReiShakerRecipeCategory.ID);
        if (recipeCategories.stream().anyMatch(id -> categories.tryGet(id).isEmpty())) return false;

        int barrel = displays(ViewSearchBuilder.builder().addCategory(ReiBarrelRecipeCategory.ID), ReiBarrelRecipeCategory.ID);
        int pressing = displays(ViewSearchBuilder.builder().addCategory(ReiPressingTubRecipeCategory.ID), ReiPressingTubRecipeCategory.ID);
        int shaker = displays(ViewSearchBuilder.builder().addCategory(ReiShakerRecipeCategory.ID), ReiShakerRecipeCategory.ID);
        if (barrel == 0 && pressing == 0 && shaker == 0) return false;
        if (barrel != ClientRecipeEvent.BARREL_RECIPES.size() || pressing != 6 || shaker != 12) {
            throw new IllegalStateException("REI recipes: barrel=" + barrel + ", pressing=" + pressing + ", shaker=" + shaker);
        }
        int grapeOutputs = displays(ViewSearchBuilder.builder().addUsagesFor(EntryStacks.of(ModItems.GRAPE.get())), ReiPressingTubRecipeCategory.ID);
        int bucketRecipes = displays(ViewSearchBuilder.builder().addRecipesFor(EntryStacks.of(ModItems.GRAPE_BUCKET.get())), ReiPressingTubRecipeCategory.ID);
        int workstationRecipes = displays(ViewSearchBuilder.builder().addUsagesFor(EntryStacks.of(ModItems.PRESSING_TUB.get())), ReiPressingTubRecipeCategory.ID);
        if (grapeOutputs != 1 || bucketRecipes != 1 || workstationRecipes != pressing) {
            throw new IllegalStateException("REI recipe/usage/workstation view returned unexpected displays");
        }
        for (var id : recipeCategories) {
            var title = categories.get(id).getCategory().getTitle();
            ClientSmokeTest.assertTranslated(title, id.toString());
            KaleidoscopeTavern.LOGGER.info("REI_TITLE_PASS: {} = {}", id, title.getString());
        }
        KaleidoscopeTavern.LOGGER.info("REI_SMOKE_PASS: barrel={}, pressing={}, shaker={}", barrel, pressing, shaker);
        return true;
    }

    private static int displays(ViewSearchBuilder search, CategoryIdentifier<?> category) {
        return (int) search.streamDisplays().filter(display ->
                display.provideInternalDisplay().getCategoryIdentifier().equals(category)).count();
    }
}
