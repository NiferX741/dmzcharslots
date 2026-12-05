package com.niferx.dmzcharslots;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Character;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One folder per account under config/dmzcharslots. Dragon Mine Z keeps saving the life that is awake;
 * the others sleep in these files.
 */
public final class SlotStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SlotStore() {
    }

    public static Account load(UUID playerId) {
        Path index = index(playerId);
        if (!Files.exists(index)) {
            return new Account();
        }
        try {
            Account account = GSON.fromJson(Files.readString(index), Account.class);
            if (account == null || account.slots == null) {
                return new Account();
            }
            return account;
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not read character slots for {}", playerId, e);
            return new Account();
        }
    }

    public static void save(UUID playerId, Account account) {
        try {
            Path dir = dir(playerId);
            Files.createDirectories(dir);
            Files.writeString(index(playerId), GSON.toJson(account));
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not write character slots for {}", playerId, e);
        }
    }

    public static void writeLife(UUID playerId, int slotId, CompoundTag stats, CompoundTag body) throws IOException {
        CompoundTag root = new CompoundTag();
        root.put("Stats", stats);
        root.put("Body", body);
        Files.createDirectories(dir(playerId));
        NbtIo.writeCompressed(root, file(playerId, slotId).toFile());
    }

    public static CompoundTag readLife(UUID playerId, int slotId) throws IOException {
        Path path = file(playerId, slotId);
        if (!Files.exists(path)) {
            return null;
        }
        return NbtIo.readCompressed(path.toFile());
    }

    public static void deleteLife(UUID playerId, int slotId) {
        try {
            Files.deleteIfExists(file(playerId, slotId));
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not delete character slot {} for {}", slotId, playerId, e);
        }
    }

    public static LifeMeta describe(StatsData data) {
        Character character = data.getCharacter();
        String race = character.getRace() == null ? "" : character.getRace();
        String characterClass = character.getCharacterClass() == null ? "" : character.getCharacterClass();
        return new LifeMeta(data.getStatus().isHasCreatedCharacter(), race, characterClass, data.getLevel());
    }

    private static Path dir(UUID playerId) {
        return FMLPaths.CONFIGDIR.get().resolve("dmzcharslots").resolve(playerId.toString());
    }

    private static Path index(UUID playerId) {
        return dir(playerId).resolve("index.json");
    }

    private static Path file(UUID playerId, int slotId) {
        return dir(playerId).resolve("slot-" + slotId + ".nbt");
    }

    public static final class Account {
        public int active;
        public int nextId = 1;
        /** Set once the copied stat sheets from older builds have been split apart. */
        public boolean statsSplit;
        public List<Entry> slots = new ArrayList<>();

        public Entry activeEntry() {
            for (Entry entry : slots) {
                if (entry.id == active) {
                    return entry;
                }
            }
            return slots.isEmpty() ? null : slots.get(0);
        }

        public Entry find(int id) {
            for (Entry entry : slots) {
                if (entry.id == id) {
                    return entry;
                }
            }
            return null;
        }
    }

    public static final class Entry {
        public int id;
        public boolean created;
        public String race = "";
        public String characterClass = "";
        public int level;

        public void apply(LifeMeta meta) {
            created = meta.created();
            race = meta.race();
            characterClass = meta.characterClass();
            level = meta.level();
        }
    }

    public record LifeMeta(boolean created, String race, String characterClass, int level) {
    }

    public static List<SlotSummary> summaries(ServerPlayer player, Account account) {
        List<SlotSummary> list = new ArrayList<>();
        for (Entry entry : account.slots) {
            list.add(new SlotSummary(
                    entry.id,
                    entry.created,
                    entry.race,
                    entry.characterClass,
                    entry.level,
                    entry.id == account.active
            ));
        }
        return list;
    }
}
