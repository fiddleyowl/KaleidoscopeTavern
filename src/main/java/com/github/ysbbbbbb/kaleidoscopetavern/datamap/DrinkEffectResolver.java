package com.github.ysbbbbbb.kaleidoscopetavern.datamap;

import com.github.ysbbbbbb.kaleidoscopetavern.api.blockentity.IBarrel;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModDatapackRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class DrinkEffectResolver {
    // 每个客户端连接都有独立的注册表，切换世界时不会复用上一次的同步结果。
    private static final Map<HolderLookup.Provider, List<DrinkEffectData>> CLIENT_ENTRIES =
            Collections.synchronizedMap(new WeakHashMap<>());

    public static void setClientEntries(HolderLookup.Provider registries, List<DrinkEffectData> entries) {
        CLIENT_ENTRIES.put(registries, List.copyOf(entries));
    }

    public static Optional<DrinkEffectData> get(HolderLookup.Provider registries, ItemStack stack) {
        return get(registries, new ItemStackTemplate(stack.getItem()));
    }

    public static Optional<DrinkEffectData> get(HolderLookup.Provider registries, Item item) {
        return get(registries, new ItemStackTemplate(item));
    }

    public static Optional<DrinkEffectData> get(HolderLookup.Provider registries, ItemStackTemplate template) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && registries == server.registryAccess()) {
            return DrinkEffectDataReloadListener.entries(server).stream().filter(data -> data.item().equals(template)).findFirst();
        }

        var entries = CLIENT_ENTRIES.get(registries);
        if (entries != null) {
            return entries.stream().filter(data -> data.item().equals(template)).findFirst();
        }

        return registries.lookup(ModDatapackRegistries.DRINK_EFFECT).flatMap(lookup -> lookup.listElements()
                .map(holder -> holder.value()).filter(data -> data.item().equals(template)).findFirst());
    }

    public static List<DrinkEffectData.Entry> entriesFor(HolderLookup.Provider registries, ItemStack stack, int brewLevel) {
        return get(registries, stack)
                .map(data -> data.entriesForLevel(clampActiveBrewLevel(brewLevel)))
                .orElse(List.of());
    }

    public static List<DrinkEffectData.Entry> entriesFor(HolderLookup.Provider registries, Item item, int brewLevel) {
        return get(registries, item)
                .map(data -> data.entriesForLevel(clampActiveBrewLevel(brewLevel)))
                .orElse(List.of());
    }

    public static List<MobEffectInstance> rollInstances(List<DrinkEffectData.Entry> entries, RandomSource random) {
        List<MobEffectInstance> instances = new ArrayList<>();
        for (DrinkEffectData.Entry entry : entries) {
            if (random.nextFloat() < entry.probability()) {
                instances.add(toInstance(entry));
            }
        }
        return instances;
    }

    public static List<MobEffectInstance> guaranteedInstances(List<DrinkEffectData.Entry> entries) {
        List<MobEffectInstance> instances = new ArrayList<>();
        for (DrinkEffectData.Entry entry : entries) {
            if (entry.probability() >= 1.0F) {
                instances.add(toInstance(entry));
            }
        }
        return instances;
    }

    private static int clampActiveBrewLevel(int brewLevel) {
        if (brewLevel < IBarrel.BREWING_STARTED) {
            return IBarrel.BREWING_NOT_STARTED;
        }
        return Math.min(brewLevel, IBarrel.BREWING_FINISHED);
    }

    private static MobEffectInstance toInstance(DrinkEffectData.Entry entry) {
        return new MobEffectInstance(entry.effect(), entry.durationTicks(), entry.amplifier());
    }
}
