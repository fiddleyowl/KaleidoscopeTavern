package com.github.ysbbbbbb.kaleidoscopetavern.network.message;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.DrinkEffectResolver;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record DrinkEffectSyncS2CMessage(List<DrinkEffectData> entries) implements CustomPacketPayload {
    public static final Type<DrinkEffectSyncS2CMessage> TYPE = new Type<>(KaleidoscopeTavern.modLoc("drink_effect_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DrinkEffectSyncS2CMessage> STREAM_CODEC = ByteBufCodecs
            .fromCodecWithRegistries(DrinkEffectData.DIRECT_CODEC).apply(ByteBufCodecs.list())
            .map(DrinkEffectSyncS2CMessage::new, DrinkEffectSyncS2CMessage::entries);

    @Override
    public Type<DrinkEffectSyncS2CMessage> type() {
        return TYPE;
    }

    public static void handle(DrinkEffectSyncS2CMessage message, IPayloadContext context) {
        DrinkEffectResolver.setClientEntries(context.player().level().registryAccess(), message.entries());
    }
}
