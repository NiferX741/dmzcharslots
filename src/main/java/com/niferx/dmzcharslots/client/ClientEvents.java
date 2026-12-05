package com.niferx.dmzcharslots.client;

import com.dragonminez.client.events.DMZClientEvent;
import com.dragonminez.client.events.ForgeClientEvents;
import com.dragonminez.client.gui.character.RaceSelectionScreen;
import com.dragonminez.client.gui.dialogue.DialogueOption;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.niferx.dmzcharslots.DmzCharSlotsMod;
import com.niferx.dmzcharslots.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzCharSlotsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static int creationTicks;

    private ClientEvents() {
    }

    public static void requestCreation() {
        creationTicks = 40;
        ForgeClientEvents.isHasCreatedCharacterCache = false;
    }

    @SubscribeEvent
    public static void onDialogue(DMZClientEvent.NpcDialogueOptionsEvent event) {
        String npc = event.getNpcId();
        if (!"baba".equals(npc) && !"baba_earth".equals(npc)) {
            return;
        }
        event.getOptions().add(DialogueOption.of(
                "dmzcharslots",
                Component.translatable("dmzcharslots.dialogue.slots"),
                () -> {
                    ModNetwork.requestMenu();
                    Minecraft.getInstance().setScreen(null);
                }
        ));
        event.getOptions().add(DialogueOption.of(
                "dmzcharslots_otherworld",
                Component.translatable("dmzcharslots.dialogue.otherworld"),
                () -> {
                    ModNetwork.requestOtherworld();
                    Minecraft.getInstance().setScreen(null);
                }
        ));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || creationTicks <= 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            creationTicks = 0;
            return;
        }
        creationTicks--;
        StatsData data = minecraft.player.getCapability(StatsCapability.INSTANCE).orElse(null);
        if (data == null || !data.isDataLoaded() || data.getStatus().isHasCreatedCharacter()) {
            return;
        }
        if (minecraft.screen instanceof RaceSelectionScreen) {
            creationTicks = 0;
            return;
        }
        if (creationTicks > 30) {
            return;
        }
        ForgeClientEvents.isHasCreatedCharacterCache = false;
        minecraft.setScreen(new RaceSelectionScreen(data.getCharacter()));
        creationTicks = 0;
    }
}
