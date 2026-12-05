package com.niferx.dmzcharslots;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodData;

/**
 * Vanilla body that travels with a Dragon Mine Z life: pockets, ender chest, hunger and experience.
 * Position stays where Baba is standing.
 */
public final class PlayerBody {
    private PlayerBody() {
    }

    public static CompoundTag capture(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", player.getInventory().save(new ListTag()));
        tag.put("EnderItems", player.getEnderChestInventory().createTag());
        tag.putInt("Selected", player.getInventory().selected);
        tag.putInt("XpLevel", player.experienceLevel);
        tag.putFloat("XpP", player.experienceProgress);
        tag.putInt("XpTotal", player.totalExperience);
        tag.putFloat("Health", player.getHealth());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        tag.put("Food", food);
        ListTag effects = new ListTag();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            effects.add(effect.save(new CompoundTag()));
        }
        tag.put("Effects", effects);
        return tag;
    }

    public static void apply(ServerPlayer player, CompoundTag tag) {
        player.getInventory().clearContent();
        if (tag.contains("Inventory", Tag.TAG_LIST)) {
            player.getInventory().load(tag.getList("Inventory", Tag.TAG_COMPOUND));
        }
        player.getEnderChestInventory().clearContent();
        if (tag.contains("EnderItems", Tag.TAG_LIST)) {
            player.getEnderChestInventory().fromTag(tag.getList("EnderItems", Tag.TAG_COMPOUND));
        }
        player.getInventory().selected = tag.getInt("Selected");
        player.experienceLevel = tag.getInt("XpLevel");
        player.experienceProgress = tag.getFloat("XpP");
        player.totalExperience = tag.getInt("XpTotal");
        player.removeAllEffects();
        if (tag.contains("Effects", Tag.TAG_LIST)) {
            for (Tag effectTag : tag.getList("Effects", Tag.TAG_COMPOUND)) {
                MobEffectInstance effect = MobEffectInstance.load((CompoundTag) effectTag);
                if (effect != null) {
                    player.addEffect(effect);
                }
            }
        }
        if (tag.contains("Food", Tag.TAG_COMPOUND)) {
            player.getFoodData().readAdditionalSaveData(tag.getCompound("Food"));
        }
        if (tag.contains("Health")) {
            player.setHealth(Math.min(tag.getFloat("Health"), player.getMaxHealth()));
        }
        player.inventoryMenu.broadcastChanges();
    }

    public static void wipe(ServerPlayer player) {
        player.getInventory().clearContent();
        player.getEnderChestInventory().clearContent();
        player.getInventory().selected = 0;
        player.experienceLevel = 0;
        player.experienceProgress = 0.0F;
        player.totalExperience = 0;
        player.removeAllEffects();
        FoodData food = player.getFoodData();
        food.setFoodLevel(20);
        food.setSaturation(5.0F);
        player.setHealth(player.getMaxHealth());
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.inventoryMenu.broadcastChanges();
    }
}
