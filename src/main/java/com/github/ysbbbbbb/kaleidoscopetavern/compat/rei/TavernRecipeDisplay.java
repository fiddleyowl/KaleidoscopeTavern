package com.github.ysbbbbbb.kaleidoscopetavern.compat.rei;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

import java.util.List;
import java.util.Optional;

public final class TavernRecipeDisplay extends BasicDisplay {
    private static final Codec<CategoryIdentifier<TavernRecipeDisplay>> CATEGORY_CODEC =
            Identifier.CODEC.xmap(CategoryIdentifier::of, CategoryIdentifier::getIdentifier);

    // 收藏可在加入世界前读取，因此保存已经展开的显示数据，避免依赖世界的数据包标签。
    private static final MapCodec<TavernRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CATEGORY_CODEC.fieldOf("category").forGetter(TavernRecipeDisplay::getCategoryIdentifier),
            Identifier.CODEC.fieldOf("recipe").forGetter(display -> display.getDisplayLocation().orElseThrow()),
            EntryIngredient.codec().listOf().fieldOf("inputs").forGetter(TavernRecipeDisplay::getInputEntries),
            EntryIngredient.codec().listOf().fieldOf("outputs").forGetter(TavernRecipeDisplay::getOutputEntries),
            EntryIngredient.codec().optionalFieldOf("carrier", EntryIngredient.empty()).forGetter(TavernRecipeDisplay::carrier),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("press_count", 0).forGetter(TavernRecipeDisplay::pressCount),
            IngredientColor.CODEC.listOf().optionalFieldOf("ingredient_colors", List.of()).forGetter(TavernRecipeDisplay::ingredientColors)
    ).apply(instance, TavernRecipeDisplay::new));

    static final DisplaySerializer<TavernRecipeDisplay> SERIALIZER =
            DisplaySerializer.of(CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));

    private final CategoryIdentifier<TavernRecipeDisplay> category;
    private final EntryIngredient carrier;
    private final int pressCount;
    private final List<IngredientColor> ingredientColors;

    public TavernRecipeDisplay(CategoryIdentifier<TavernRecipeDisplay> category, Identifier recipeId,
                               List<EntryIngredient> inputs, List<EntryIngredient> outputs,
                               EntryIngredient carrier, int pressCount, List<IngredientColor> ingredientColors) {
        super(inputs, outputs, Optional.of(recipeId));
        this.category = category;
        this.carrier = carrier;
        this.pressCount = pressCount;
        this.ingredientColors = ingredientColors;
    }

    @Override
    public CategoryIdentifier<TavernRecipeDisplay> getCategoryIdentifier() {
        return category;
    }

    @Override
    public DisplaySerializer<TavernRecipeDisplay> getSerializer() {
        return SERIALIZER;
    }

    public EntryIngredient carrier() {
        return carrier;
    }

    public int pressCount() {
        return pressCount;
    }

    public List<IngredientColor> ingredientColors() {
        return ingredientColors;
    }

    public record IngredientColor(int slot, ChatFormatting color) {
        private static final Codec<IngredientColor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("slot").forGetter(IngredientColor::slot),
                ChatFormatting.COLOR_CODEC.fieldOf("color").forGetter(IngredientColor::color)
        ).apply(instance, IngredientColor::new));
    }
}
