package com.github.ysbbbbbb.kaleidoscopetavern.compat.rei;

import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class ReiUtil {
    public static <R extends Recipe<?>> void registerRecipeDisplays(
            DisplayRegistry registry, CategoryIdentifier<TavernRecipeDisplay> category,
            Supplier<List<RecipeHolder<R>>> recipes, Function<RecipeHolder<R>, TavernRecipeDisplay> factory) {
        // NeoForge 的配方清单可能晚于 REI 的常规重载，到查询时再取最新的清单。
        registry.registerDisplayGenerator(category, new DynamicDisplayGenerator<>() {
            private List<RecipeHolder<R>> lastRecipes;
            private List<TavernRecipeDisplay> displays = List.of();

            @Override
            public synchronized Optional<List<TavernRecipeDisplay>> generate(ViewSearchBuilder search) {
                List<RecipeHolder<R>> current = recipes.get();
                if (current != lastRecipes) {
                    displays = current.stream().map(factory).toList();
                    lastRecipes = current;
                }

                var usages = search.getUsagesFor();
                if (search.getCategories().contains(category)
                        || matches(CategoryRegistry.getInstance().get(category).getWorkstations(), usages)) {
                    return Optional.of(displays);
                }

                var outputs = search.getRecipesFor();
                return Optional.of(displays.stream().filter(display ->
                        matches(display.getOutputEntries(), outputs)
                                || matches(display.getInputEntries(), usages)).toList());
            }
        });
    }

    private static boolean matches(List<EntryIngredient> ingredients, List<EntryStack<?>> targets) {
        return targets.stream().anyMatch(target -> ingredients.stream().anyMatch(
                ingredient -> EntryIngredients.testFuzzy(ingredient, target)));
    }

    public static EntryIngredient ofIngredient(Ingredient ingredient) {
        return EntryIngredient.of(ingredient.items().map(holder -> new ItemStack(holder)).map(EntryStacks::of).toList());
    }

    public static EntryIngredient ofIngredient(Ingredient ingredient, int count) {
        return EntryIngredient.of(ingredient.items().map(holder -> new ItemStack(holder))
                .map(s -> EntryStacks.of(s.copyWithCount(count)))
                .toList());
    }

    public static EntryIngredient ofItem(Item item) {
        return EntryIngredient.of(EntryStacks.of(item));
    }

    public static EntryIngredient ofItem(Item item, int count) {
        return EntryIngredient.of(EntryStacks.of(new ItemStack(item, count)));
    }

    public static EntryIngredient ofItemStack(ItemStack itemStack) {
        return EntryIngredient.of(EntryStacks.of(itemStack));
    }

    public static List<EntryIngredient> ofItems(Item... items) {
        return Arrays.stream(items).map(ReiUtil::ofItem).toList();
    }

    public static List<EntryIngredient> ofItemStacks(ItemStack... items) {
        return Arrays.stream(items).map(ReiUtil::ofItemStack).toList();
    }

    public static List<EntryIngredient> ofItems(List<Item> items) {
        return items.stream().map(ReiUtil::ofItem).toList();
    }

    public static List<EntryIngredient> ofIngredients(Ingredient... ingredients) {
        return Arrays.stream(ingredients).map(ReiUtil::ofIngredient).toList();
    }

    public static List<EntryIngredient> ofIngredients(List<Ingredient> ingredients) {
        return ingredients.stream().map(ReiUtil::ofIngredient).toList();
    }
}
