package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.SlotService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SOpenMenu() {
    public static void encode(C2SOpenMenu message, FriendlyByteBuf buf) {
    }

    public static C2SOpenMenu decode(FriendlyByteBuf buf) {
        return new C2SOpenMenu();
    }

    public static void handle(C2SOpenMenu message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayer player = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (player != null) {
                SlotService.openMenu(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
