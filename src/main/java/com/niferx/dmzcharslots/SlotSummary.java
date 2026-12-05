package com.niferx.dmzcharslots;

import net.minecraft.network.FriendlyByteBuf;

/**
 * What Baba shows in the crystal: identity of one life, not the life itself.
 */
public record SlotSummary(int id, boolean created, String race, String characterClass, int level, boolean active) {
    public SlotSummary {
        race = race == null ? "" : race;
        characterClass = characterClass == null ? "" : characterClass;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeBoolean(created);
        buf.writeUtf(race);
        buf.writeUtf(characterClass);
        buf.writeVarInt(level);
        buf.writeBoolean(active);
    }

    public static SlotSummary read(FriendlyByteBuf buf) {
        return new SlotSummary(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }
}
