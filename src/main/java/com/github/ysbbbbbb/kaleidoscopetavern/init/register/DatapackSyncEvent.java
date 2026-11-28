package com.github.ysbbbbbb.kaleidoscopetavern.init.register;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.DrinkEffectDataReloadListener;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopetavern.network.NetworkHandler;
import com.github.ysbbbbbb.kaleidoscopetavern.network.message.DrinkEffectSyncS2CMessage;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

@EventBusSubscriber(modid = KaleidoscopeTavern.MOD_ID)
public class DatapackSyncEvent {
    @SubscribeEvent
    public static void onDatapackSyncEvent(OnDatapackSyncEvent event) {
        event.sendRecipes(
                ModRecipes.BARREL_RECIPE.get(),
                ModRecipes.PRESSING_TUB_RECIPE.get(),
                ModRecipes.SHAKER_RECIPE.get()
        );
        var message = new DrinkEffectSyncS2CMessage(DrinkEffectDataReloadListener.entries(event.getPlayerList().getServer()));
        event.getRelevantPlayers()
                .filter(player -> player.connection.hasChannel(DrinkEffectSyncS2CMessage.TYPE))
                .forEach(player -> NetworkHandler.sendToClient(player, message));
    }
}
