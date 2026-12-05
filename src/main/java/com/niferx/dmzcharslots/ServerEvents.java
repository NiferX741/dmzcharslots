package com.niferx.dmzcharslots;

import com.dragonminez.common.events.DMZEvent;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzCharSlotsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerEvents {
    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onDataLoaded(DMZEvent.PlayerDataLoadEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player.getServer() == null) {
            return;
        }
        // The capability is filled just after this event, on the same server task. Read it next tick.
        player.getServer().tell(new TickTask(player.getServer().getTickCount() + 1, () -> SlotService.adoptLoaded(player)));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SlotService.rememberOnLeave(player);
        }
    }
}
