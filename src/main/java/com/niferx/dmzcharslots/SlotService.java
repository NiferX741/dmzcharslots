package com.niferx.dmzcharslots;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.RaceStatsConfig;
import com.dragonminez.server.world.dimension.OtherworldDimension;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.C2S.NPCActionC2S;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.quest.PartyManager;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.common.stats.character.Stats;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.server.storage.StorageManager;
import com.niferx.dmzcharslots.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;

public final class SlotService {
    private SlotService() {
    }

    public static void openMenu(ServerPlayer player) {
        if (!nearBaba(player)) {
            tell(player, "dmzcharslots.chat.far");
            return;
        }
        StatsData data = stats(player);
        if (data == null || !ready(data)) {
            tell(player, "dmzcharslots.chat.loading");
            return;
        }
        SlotStore.Account account = ensureAccount(player, data);
        ModNetwork.openMenu(player, SlotStore.summaries(player, account));
    }

    public static void visitOtherworld(ServerPlayer player) {
        if (!nearBaba(player)) {
            tell(player, "dmzcharslots.chat.far");
            return;
        }
        if (!player.isAlive()) {
            tell(player, "dmzcharslots.chat.alive");
            return;
        }
        if (player.serverLevel().dimension().equals(OtherworldDimension.OTHERWORLD_KEY)) {
            tell(player, "dmzcharslots.chat.there");
            return;
        }
        ServerLevel otherworld = player.getServer().getLevel(OtherworldDimension.OTHERWORLD_KEY);
        if (otherworld == null) {
            tell(player, "dmzcharslots.chat.closed");
            return;
        }
        OtherworldDimension.teleportToSpiritArrival(player);
        tell(player, "dmzcharslots.chat.otherworld");
    }

    public static void wake(ServerPlayer player, int slotId) {
        if (!guard(player)) {
            return;
        }
        StatsData data = stats(player);
        SlotStore.Account account = ensureAccount(player, data);
        if (account.active == slotId) {
            tell(player, "dmzcharslots.chat.same");
            return;
        }
        SlotStore.Entry target = account.find(slotId);
        if (target == null) {
            tell(player, "dmzcharslots.chat.missing");
            return;
        }
        try {
            CompoundTag previousStats = data.save();
            CompoundTag previousBody = PlayerBody.capture(player);
            settle(player, data);
            writeActive(player, data, account);
            CompoundTag life = SlotStore.readLife(player.getUUID(), slotId);
            if (life == null || !life.contains("Stats")) {
                tell(player, "dmzcharslots.chat.missing");
                return;
            }
            try {
                data.load(life.getCompound("Stats"));
            } catch (Exception loadError) {
                restore(player, data, previousStats, previousBody);
                DmzCharSlotsMod.LOGGER.error("Failed to wake character slot {} for {}", slotId, player.getUUID(), loadError);
                tell(player, "dmzcharslots.chat.failed");
                return;
            }
            settle(player, data);
            if (life.contains("Body")) {
                PlayerBody.apply(player, life.getCompound("Body"));
            }
            account.active = slotId;
            target.apply(SlotStore.describe(data));
            writeActive(player, data, account);
            publish(player, data);
            Component label = Component.translatable(raceKey(target.race));
            player.displayClientMessage(Component.translatable("dmzcharslots.chat.switched", label), false);
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not switch character for {}", player.getUUID(), e);
            tell(player, "dmzcharslots.chat.failed");
        }
    }

    public static void create(ServerPlayer player) {
        if (!guard(player)) {
            return;
        }
        StatsData data = stats(player);
        SlotStore.Account account = ensureAccount(player, data);
        if (account.slots.size() >= DmzCharSlotsMod.MAX_SLOTS) {
            player.displayClientMessage(Component.translatable("dmzcharslots.chat.full", DmzCharSlotsMod.MAX_SLOTS), false);
            return;
        }
        CompoundTag previousStats = data.save();
        CompoundTag previousBody = PlayerBody.capture(player);
        try {
            settle(player, data);
            writeActive(player, data, account);
            StatsData blank = new StatsData(player);
            data.load(blank.save());
            data.getStatus().setHasCreatedCharacter(false);
            // A fresh StatsData still saves the attributes of whoever is awake. Zero them so
            // character creation can apply this race's own base stats.
            clearSheet(data.getStats());
            settle(player, data);
            PlayerBody.wipe(player);
            SlotStore.Entry created = new SlotStore.Entry();
            created.id = account.nextId++;
            created.apply(SlotStore.describe(data));
            account.slots.add(created);
            account.active = created.id;
            writeActive(player, data, account);
            publish(player, data);
            player.displayClientMessage(Component.translatable("dmzcharslots.chat.created"), false);
            ModNetwork.beginCreation(player);
        } catch (Exception e) {
            restore(player, data, previousStats, previousBody);
            DmzCharSlotsMod.LOGGER.error("Could not open a new life for {}", player.getUUID(), e);
            tell(player, "dmzcharslots.chat.failed");
        }
    }

    public static void erase(ServerPlayer player, int slotId) {
        if (!guard(player)) {
            return;
        }
        StatsData data = stats(player);
        SlotStore.Account account = ensureAccount(player, data);
        if (account.slots.size() <= 1) {
            tell(player, "dmzcharslots.chat.last");
            return;
        }
        if (account.active == slotId) {
            tell(player, "dmzcharslots.chat.active_delete");
            return;
        }
        SlotStore.Entry target = account.find(slotId);
        if (target == null) {
            tell(player, "dmzcharslots.chat.missing");
            return;
        }
        account.slots.remove(target);
        SlotStore.deleteLife(player.getUUID(), slotId);
        SlotStore.save(player.getUUID(), account);
        tell(player, "dmzcharslots.chat.deleted");
        ModNetwork.openMenu(player, SlotStore.summaries(player, account));
    }

    /**
     * After Dragon Mine Z has applied the account's awake life, mirror it into the active slot file.
     */
    public static void adoptLoaded(ServerPlayer player) {
        if (player.hasDisconnected() || StorageManager.isLoadPending(player)) {
            return;
        }
        StatsData data = stats(player);
        if (data == null || !ready(data)) {
            return;
        }
        try {
            ensureAccount(player, data);
            SlotStore.Account account = SlotStore.load(player.getUUID());
            SplitResult split = releaseCopiedSheets(player, data, account);
            if (split.releasedActive) {
                publish(player, data);
            }
            if (split.complete) {
                account.statsSplit = true;
            }
            writeActive(player, data, account);
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not adopt the loaded character for {}", player.getUUID(), e);
        }
    }

    public static void rememberOnLeave(ServerPlayer player) {
        if (StorageManager.isLoadPending(player)) {
            return;
        }
        StatsData data = stats(player);
        if (data == null || !ready(data)) {
            return;
        }
        SlotStore.Account account = SlotStore.load(player.getUUID());
        if (account.slots.isEmpty()) {
            return;
        }
        try {
            writeActive(player, data, account);
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not store the active character for {}", player.getUUID(), e);
        }
    }

    private static boolean guard(ServerPlayer player) {
        if (!nearBaba(player)) {
            tell(player, "dmzcharslots.chat.far");
            return false;
        }
        StatsData data = stats(player);
        if (data == null || !ready(data)) {
            tell(player, "dmzcharslots.chat.loading");
            return false;
        }
        if (busy(data)) {
            tell(player, "dmzcharslots.chat.busy");
            return false;
        }
        return true;
    }

    private static boolean nearBaba(ServerPlayer player) {
        return NPCActionC2S.isNpcInRange(player, "baba") || NPCActionC2S.isNpcInRange(player, "baba_earth");
    }

    private static boolean ready(StatsData data) {
        return data.isDataLoaded() || data.getStatus().isHasCreatedCharacter();
    }

    private static boolean busy(StatsData data) {
        Status status = data.getStatus();
        return status.isFused()
                || data.getCharacter().isFused()
                || status.isInGodRitual()
                || status.isSharingKi()
                || status.isMatchFrozen();
    }

    private static SlotStore.Account ensureAccount(ServerPlayer player, StatsData data) {
        SlotStore.Account account = SlotStore.load(player.getUUID());
        if (!account.slots.isEmpty()) {
            if (account.activeEntry() == null) {
                account.active = account.slots.get(0).id;
                SlotStore.save(player.getUUID(), account);
            }
            return account;
        }
        SlotStore.Entry first = new SlotStore.Entry();
        first.id = account.nextId++;
        first.apply(SlotStore.describe(data));
        account.slots.add(first);
        account.active = first.id;
        try {
            writeActive(player, data, account);
        } catch (IOException e) {
            DmzCharSlotsMod.LOGGER.error("Could not store the first character for {}", player.getUUID(), e);
        }
        return account;
    }

    private static void writeActive(ServerPlayer player, StatsData data, SlotStore.Account account) throws IOException {
        SlotStore.Entry active = account.activeEntry();
        if (active == null) {
            return;
        }
        active.apply(SlotStore.describe(data));
        SlotStore.writeLife(player.getUUID(), active.id, data.save(), PlayerBody.capture(player));
        SlotStore.save(player.getUUID(), account);
    }

    private static void restore(ServerPlayer player, StatsData data, CompoundTag stats, CompoundTag body) {
        try {
            data.load(stats);
            PlayerBody.apply(player, body);
        } catch (Exception restoreError) {
            DmzCharSlotsMod.LOGGER.error("Could not restore {} after a failed slot change", player.getUUID(), restoreError);
        }
    }

    private static void settle(ServerPlayer player, StatsData data) {
        if (PartyManager.isInParty(player)) {
            PartyManager.leaveParty(player);
        }
        powerDown(player, data);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    private static void powerDown(ServerPlayer player, StatsData data) {
        Character character = data.getCharacter();
        if (character.hasActiveForm()) {
            character.clearActiveForm(player);
        }
        if (character.hasActiveStackForm()) {
            character.clearActiveStackForm(player);
        }
        Status status = data.getStatus();
        status.setAuraActive(false);
        status.setChargingKi(false);
        status.setRageActive(false);
        status.setSurgeActive(false);
        status.setBlocking(false);
    }

    private static void publish(ServerPlayer player, StatsData data) {
        StorageManager.savePlayer(player);
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
        StatsCapability.syncSkinPixels(player, data);
        player.refreshDimensions();
    }

    /**
     * Older builds stored the awake fighter's attributes on every new life. A life that already
     * spent training points keeps its sheet. A life that only inherited one is put back on the
     * base stats of its own class. Runs once per account.
     */
    private static SplitResult releaseCopiedSheets(ServerPlayer player, StatsData data, SlotStore.Account account) {
        SplitResult result = new SplitResult();
        if (account.statsSplit) {
            return result;
        }
        for (SlotStore.Entry entry : account.slots) {
            try {
                if (entry.id == account.active) {
                    if (!inherited(data)) {
                        continue;
                    }
                    int[] bases = classBases(data.getCharacter().getRace(), data.getCharacter().getCharacterClass());
                    if (bases == null) {
                        result.complete = false;
                        continue;
                    }
                    applyBases(data.getStats(), bases);
                    result.releasedActive = true;
                    DmzCharSlotsMod.LOGGER.info("Released copied stats on the active life {} for {}", entry.id, player.getUUID());
                    continue;
                }
                CompoundTag life = SlotStore.readLife(player.getUUID(), entry.id);
                if (life == null || !life.contains("Stats")) {
                    continue;
                }
                CompoundTag saved = life.getCompound("Stats");
                if (!inherited(saved)) {
                    continue;
                }
                CompoundTag character = saved.getCompound("Character");
                int[] bases = classBases(character.getString("Race"), character.getString("Class"));
                if (bases == null) {
                    result.complete = false;
                    continue;
                }
                CompoundTag sheet = saved.getCompound("Stats");
                sheet.putInt("STR", bases[0]);
                sheet.putInt("SKP", bases[1]);
                sheet.putInt("RES", bases[2]);
                sheet.putInt("VIT", bases[3]);
                sheet.putInt("PWR", bases[4]);
                sheet.putInt("ENE", bases[5]);
                SlotStore.writeLife(player.getUUID(), entry.id, saved, life.getCompound("Body"));
                entry.level = bases[0];
                DmzCharSlotsMod.LOGGER.info("Released copied stats on stored life {} for {}", entry.id, player.getUUID());
            } catch (IOException e) {
                result.complete = false;
                DmzCharSlotsMod.LOGGER.error("Could not release copied stats on slot {} for {}", entry.id, player.getUUID(), e);
            }
        }
        return result;
    }

    private static final class SplitResult {
        private boolean releasedActive;
        private boolean complete = true;
    }

    private static boolean inherited(StatsData data) {
        if (!data.getStatus().isHasCreatedCharacter()) {
            return false;
        }
        Stats sheet = data.getStats();
        int sum = sheet.getStrength() + sheet.getStrikePower() + sheet.getResistance()
                + sheet.getVitality() + sheet.getKiPower() + sheet.getEnergy();
        return data.getResources().getTrainingPointsExact() < 500.0D && sum > 1000;
    }

    private static boolean inherited(CompoundTag saved) {
        CompoundTag sheet = saved.getCompound("Stats");
        CompoundTag resources = saved.getCompound("Resources");
        double points = resources.contains("TrainingPointsD")
                ? resources.getDouble("TrainingPointsD")
                : resources.getFloat("TrainingPointsF");
        int sum = sheet.getInt("STR") + sheet.getInt("SKP") + sheet.getInt("RES")
                + sheet.getInt("VIT") + sheet.getInt("PWR") + sheet.getInt("ENE");
        return points < 500.0D && sum > 1000;
    }

    private static int[] classBases(String race, String characterClass) {
        if (race == null || race.isBlank() || characterClass == null || characterClass.isBlank()) {
            return null;
        }
        RaceStatsConfig config = ConfigManager.getRaceStats(race);
        if (config == null) {
            return null;
        }
        RaceStatsConfig.ClassStats classStats = config.getClassStats(characterClass);
        if (classStats == null || classStats.getBaseStats() == null) {
            return null;
        }
        RaceStatsConfig.BaseStats base = classStats.getBaseStats();
        return new int[]{
                value(base.getStrength()),
                value(base.getStrikePower()),
                value(base.getResistance()),
                value(base.getVitality()),
                value(base.getKiPower()),
                value(base.getEnergy())
        };
    }

    private static int value(Integer number) {
        return number == null ? 0 : number;
    }

    private static void applyBases(Stats sheet, int[] bases) {
        sheet.setStrength(bases[0]);
        sheet.setStrikePower(bases[1]);
        sheet.setResistance(bases[2]);
        sheet.setVitality(bases[3]);
        sheet.setKiPower(bases[4]);
        sheet.setEnergy(bases[5]);
    }

    private static void clearSheet(Stats sheet) {
        applyBases(sheet, new int[]{0, 0, 0, 0, 0, 0});
    }

    private static StatsData stats(ServerPlayer player) {
        return player.getCapability(StatsCapability.INSTANCE).orElse(null);
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), false);
    }

    public static String raceKey(String race) {
        if (race == null || race.isBlank()) {
            return "dmzcharslots.screen.empty";
        }
        return "dmzcharslots.race." + race;
    }
}
