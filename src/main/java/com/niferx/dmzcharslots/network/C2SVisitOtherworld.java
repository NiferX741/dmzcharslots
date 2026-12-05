package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.SlotService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SVisitOtherworld() {
    public static void encode(C2SVisitOtherworld message, FriendlyByteBuf buf) {
    }

    public static C2SVisitOtherworld decode(FriendlyByteBuf buf) {
        return new C2SVisitOtherworld();
    }

    public static void handle(C2SVisitOtherworld message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayer player = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (player != null) {
                SlotService.visitOtherworld(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
