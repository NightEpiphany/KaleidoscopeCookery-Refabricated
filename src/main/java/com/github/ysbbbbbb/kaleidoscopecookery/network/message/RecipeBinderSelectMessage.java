package com.github.ysbbbbbb.kaleidoscopecookery.network.message;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import com.github.ysbbbbbb.kaleidoscopecookery.network.NetworkHandler;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record RecipeBinderSelectMessage(int selectedSlot) implements FabricPacket, ServerPlayNetworking.PlayPacketHandler<RecipeBinderSelectMessage> {

    public static final PacketType<RecipeBinderSelectMessage> TYPE = PacketType.create(
            NetworkHandler.RECIPE_BINDER_SELECT_PACKET, RecipeBinderSelectMessage::new);

    public RecipeBinderSelectMessage(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    public RecipeBinderSelectMessage() {
        this(-1);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(selectedSlot);
    }

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void receive(RecipeBinderSelectMessage message, ServerPlayer player, PacketSender responseSender) {
        if (player.getMainHandItem().is(ModItems.RECIPE_BINDER)) {
            RecipeBinderItem.setSelectedIndex(player.getMainHandItem(), message.selectedSlot());
        }
    }
}
