package com.github.ysbbbbbb.kaleidoscopecookery.network.message;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public record RecipeBinderSelectMessage(int selectedSlot)
        implements CustomPacketPayload, ServerPlayNetworking.PlayPayloadHandler<RecipeBinderSelectMessage> {
    public static final Type<RecipeBinderSelectMessage> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "recipe_binder_select"));
    public static final RecipeBinderSelectMessage INSTANCE = new RecipeBinderSelectMessage(-1);
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeBinderSelectMessage> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, RecipeBinderSelectMessage::selectedSlot, RecipeBinderSelectMessage::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void receive(RecipeBinderSelectMessage payload, ServerPlayNetworking.Context context) {
        if (context.player() instanceof ServerPlayer player && player.getMainHandItem().is(ModItems.RECIPE_BINDER)) {
            RecipeBinderItem.setSelectedIndex(player.getMainHandItem(), payload.selectedSlot());
        }
    }
}
