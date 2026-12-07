package com.custom.universalencyclopedia.network;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import com.custom.universalencyclopedia.data.EncyclopediaData;
import com.custom.universalencyclopedia.data.ModAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncEncyclopediaPayload(EncyclopediaData data) implements CustomPacketPayload {
    public static final Type<SyncEncyclopediaPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(UniversalEncyclopedia.MODID, "sync_encyclopedia"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncEncyclopediaPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.fromCodecWithRegistries(EncyclopediaData.CODEC),
                    SyncEncyclopediaPayload::data,
                    SyncEncyclopediaPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncEncyclopediaPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() != null) {
                context.player().setData(ModAttachments.ENCYCLOPEDIA_DATA, payload.data());
            }
        });
    }
}