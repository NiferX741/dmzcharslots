package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.SlotService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SSlotAction(int slotId, int action) {
    public static final int WAKE = 1;
    public static final int CREATE = 2;
    public static final int ERASE = 3;

    public static void encode(C2SSlotAction message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.slotId);
        buf.writeVarInt(message.action);
    }

    public static C2SSlotAction decode(FriendlyByteBuf buf) {
        return new C2SSlotAction(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SSlotAction message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayer player = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (player == null) {
                return;
            }
            switch (message.action) {
                case WAKE -> SlotService.wake(player, message.slotId);
                case CREATE -> SlotService.create(player);
                case ERASE -> SlotService.erase(player, message.slotId);
                default -> {
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
