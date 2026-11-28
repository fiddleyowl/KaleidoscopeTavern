package com.github.ysbbbbbb.kaleidoscopetavern.item;

import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.resources.Identifier;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModDataComponents;
import com.google.common.collect.Lists;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class SignatureCocktailBlockItem extends CocktailBlockItem {
    public SignatureCocktailBlockItem(Identifier id, Block block) {
        super(id, block);
    }

    public static boolean hasEffects(ItemStack stack) {
        return stack.has(ModDataComponents.SIGNATURE_COCKTAIL_EFFECTS);
    }

    public static List<DrinkEffectData.Entry> getEffects(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SIGNATURE_COCKTAIL_EFFECTS, List.of());
    }

    public static void setEffects(ItemStack stack, List<DrinkEffectData.Entry> effects) {
        stack.set(ModDataComponents.SIGNATURE_COCKTAIL_EFFECTS, List.copyOf(effects));
    }

    public static int getColor(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SIGNATURE_COCKTAIL_COLOR, 0x5555ff);
    }

    public static void setColor(ItemStack stack, int color) {
        stack.set(ModDataComponents.SIGNATURE_COCKTAIL_COLOR, color);
    }

    @Override
    protected void addDrinkEffect(ItemStack drink, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            applyDrinkEffects(getEffects(drink), serverLevel, entity);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        List<DrinkEffectData.Entry> effects = getEffects(stack);

        List<MobEffectInstance> effectsShow = Lists.newArrayList();
        for (DrinkEffectData.Entry entry : effects) {
            if (entry.probability() >= 1.0F) {
                int duration = entry.duration() * 20;
                int amplifier = entry.amplifier();
                effectsShow.add(new MobEffectInstance(entry.effect(), duration, amplifier));
            }
        }

        if (!effectsShow.isEmpty()) {
            tooltip.accept(CommonComponents.space());
            PotionContents.addPotionTooltip(effectsShow, tooltip, 1.0F, context.tickRate());
        }
    }
}
