package com.github.ysbbbbbb.kaleidoscopetavern.datamap;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModDatapackRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.ListenerKey;

import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = KaleidoscopeTavern.MOD_ID)
public final class DrinkEffectDataReloadListener extends SimpleJsonResourceReloadListener<DrinkEffectData> {
    private static final ListenerKey<DrinkEffectDataReloadListener> KEY =
            ListenerKey.create(KaleidoscopeTavern.modLoc("drink_effect"));

    private List<DrinkEffectData> entries = List.of();

    private DrinkEffectDataReloadListener() {
        super(DrinkEffectData.DIRECT_CODEC, FileToIdConverter.registry(ModDatapackRegistries.DRINK_EFFECT));
    }

    @SubscribeEvent
    public static void register(AddServerReloadListenersEvent event) {
        event.addRetainedListener(KEY, new DrinkEffectDataReloadListener());
    }

    public static List<DrinkEffectData> entries(MinecraftServer server) {
        return server.getServerResources().managers().getListener(KEY).entries;
    }

    @Override
    protected void apply(Map<Identifier, DrinkEffectData> data, ResourceManager manager, ProfilerFiller profiler) {
        this.entries = data.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).toList();
    }
}
