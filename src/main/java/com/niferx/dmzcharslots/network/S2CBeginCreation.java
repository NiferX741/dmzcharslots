package com.niferx.dmzcharslots.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CBeginCreation() {
    public static void encode(S2CBeginCreation message, FriendlyByteBuf buf) {
    }

    public static S2CBeginCreation decode(FriendlyByteBuf buf) {
        return new S2CBeginCreation();
    }

    public static void handle(S2CBeginCreation message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> S2COpenMenu.callClient("beginCreation", new Class<?>[0]));
        ctx.setPacketHandled(true);
    }
}
