package com.niferx.dmzcharslots.network;

import com.niferx.dmzcharslots.SlotSummary;
import com.niferx.dmzcharslots.client.ClientEvents;
import com.niferx.dmzcharslots.client.SlotMenuScreen;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class ClientProxy {
    private ClientProxy() {
    }

    public static void openMenu(List<SlotSummary> slots) {
        Minecraft.getInstance().setScreen(new SlotMenuScreen(slots));
    }

    public static void beginCreation() {
        ClientEvents.requestCreation();
    }
}
