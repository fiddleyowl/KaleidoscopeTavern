package com.github.ysbbbbbb.kaleidoscopetavern.client.init;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.PressingTubRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModRecipes;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

import java.util.List;

@EventBusSubscriber(value = Dist.CLIENT, modid = KaleidoscopeTavern.MOD_ID)
public class ClientRecipeEvent {
    public static volatile List<RecipeHolder<BarrelRecipe>> BARREL_RECIPES = List.of();
    public static volatile List<RecipeHolder<PressingTubRecipe>> PRESSING_TUB_RECIPES = List.of();

    public static volatile List<RecipeHolder<ShakerRecipe>> SHAKER_RECIPES = List.of();

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onRecipeReceived(RecipesReceivedEvent event) {
        RecipeMap recipeMap = event.getRecipeMap();
        SHAKER_RECIPES = List.copyOf(recipeMap.byType(ModRecipes.SHAKER_RECIPE.get()));
        BARREL_RECIPES = List.copyOf(recipeMap.byType(ModRecipes.BARREL_RECIPE.get()));
        PRESSING_TUB_RECIPES = List.copyOf(recipeMap.byType(ModRecipes.PRESSING_TUB_RECIPE.get()));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SHAKER_RECIPES = List.of();
        BARREL_RECIPES = List.of();
        PRESSING_TUB_RECIPES = List.of();
    }
}
