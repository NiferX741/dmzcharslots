package com.niferx.dmzcharslots;

import com.mojang.logging.LogUtils;
import com.niferx.dmzcharslots.network.ModNetwork;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(DmzCharSlotsMod.MOD_ID)
public class DmzCharSlotsMod {
    public static final String MOD_ID = "dmzcharslots";
    public static final Logger LOGGER = LogUtils.getLogger();
    /** Lives kept on one Minecraft account. */
    public static final int MAX_SLOTS = 9;

    public DmzCharSlotsMod() {
        ModNetwork.register();
    }
}
