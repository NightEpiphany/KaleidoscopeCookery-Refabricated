package com.github.ysbbbbbb.kaleidoscopecookery.network.message;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record RecipeBinderSelectMessage(int selectedSlot) implements CustomPacketPayload,
        ServerPlayNetworking.PlayPayloadHandler<RecipeBinderSelectMessage> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "recipe_binder_select");
    public static final Type<RecipeBinderSelectMessage> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeBinderSelectMessage> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, RecipeBinderSelectMessage::selectedSlot, RecipeBinderSelectMessage::new);

    public RecipeBinderSelectMessage() {
        this(-1);
    }

    @Override
    public void receive(@NonNull RecipeBinderSelectMessage message, ServerPlayNetworking.Context context) {
        var mainHand = context.player().getMainHandItem();
        if (mainHand.is(ModItems.RECIPE_BINDER)) {
            RecipeBinderItem.setSelectedIndex(mainHand, message.selectedSlot());
        }
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
