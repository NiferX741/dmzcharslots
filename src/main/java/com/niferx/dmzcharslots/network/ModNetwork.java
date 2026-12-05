package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.DmzCharSlotsMod;
import com.niferx.dmzcharslots.SlotSummary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;

public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DmzCharSlotsMod.MOD_ID, "main"),
            () -> VERSION,
            VERSION::equals,
            VERSION::equals
    );

    private static int nextId;

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2SOpenMenu.class, C2SOpenMenu::encode, C2SOpenMenu::decode, C2SOpenMenu::handle);
        CHANNEL.registerMessage(nextId++, C2SSlotAction.class, C2SSlotAction::encode, C2SSlotAction::decode, C2SSlotAction::handle);
        CHANNEL.registerMessage(nextId++, S2COpenMenu.class, S2COpenMenu::encode, S2COpenMenu::decode, S2COpenMenu::handle);
        CHANNEL.registerMessage(nextId++, S2CBeginCreation.class, S2CBeginCreation::encode, S2CBeginCreation::decode, S2CBeginCreation::handle);
        CHANNEL.registerMessage(nextId++, C2SVisitOtherworld.class, C2SVisitOtherworld::encode, C2SVisitOtherworld::decode, C2SVisitOtherworld::handle);
    }

    public static void requestMenu() {
        CHANNEL.sendToServer(new C2SOpenMenu());
    }

    public static void requestOtherworld() {
        CHANNEL.sendToServer(new C2SVisitOtherworld());
    }

    public static void sendAction(int slotId, int action) {
        CHANNEL.sendToServer(new C2SSlotAction(slotId, action));
    }

    public static void openMenu(ServerPlayer player, List<SlotSummary> slots) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2COpenMenu(slots));
    }

    public static void beginCreation(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CBeginCreation());
    }
}
