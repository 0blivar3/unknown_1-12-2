package com.unknown.mod.events;

import net.minecraft.world.World;

/**
 * Conservative legacy-save detector.
 *
 * Anvil save format uses version 19133. Saves that still expose an older
 * save version are treated as legacy. Converted Alpha worlds may already
 * have been upgraded by Minecraft, so a manual config override is provided.
 */
public final class LegacyWorldDetector {

    private static final int ANVIL_SAVE_VERSION = 19133;

    private LegacyWorldDetector() {
    }

    public static boolean isLegacyWorld(World world) {
        return world != null && world.getWorldInfo() != null
                && world.getWorldInfo().getSaveVersion() > 0
                && world.getWorldInfo().getSaveVersion() < ANVIL_SAVE_VERSION;
    }
}
