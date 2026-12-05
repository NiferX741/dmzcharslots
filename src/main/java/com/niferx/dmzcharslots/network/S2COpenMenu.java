package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.DmzCharSlotsMod;
import com.niferx.dmzcharslots.SlotSummary;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record S2COpenMenu(List<SlotSummary> slots) {
    public static void encode(S2COpenMenu message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.slots.size());
        for (SlotSummary slot : message.slots) {
            slot.write(buf);
        }
    }

    public static S2COpenMenu decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<SlotSummary> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            slots.add(SlotSummary.read(buf));
        }
        return new S2COpenMenu(slots);
    }

    public static void handle(S2COpenMenu message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> callClient("openMenu", new Class<?>[]{List.class}, message.slots));
        ctx.setPacketHandled(true);
    }

    static void callClient(String method, Class<?>[] types, Object... args) {
        try {
            Method target = Class.forName("com.niferx.dmzcharslots.network.ClientProxy").getMethod(method, types);
            target.invoke(null, args);
        } catch (ReflectiveOperationException e) {
            DmzCharSlotsMod.LOGGER.error("Could not open Baba's character menu", e);
        }
    }
}
