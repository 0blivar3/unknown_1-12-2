package com.unknown.mod.events;

import com.unknown.mod.ModConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Controls The Relic's delayed, fake multiplayer arrival.
 * No network connection or fake EntityPlayer is created.
 */
public class RelicEventHandler {

    private final Random random = new Random();

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        if (!isEnabledFor(world)) return;

        // Create the persistent record on the server side.
        RelicWorldData.get(world);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        World world = event.world;
        if (world.isRemote || world.provider.getDimension() != 0) return;
        if (!isEnabledFor(world) || world.playerEntities.isEmpty()) return;

        RelicWorldData data = RelicWorldData.get(world);
        data.startTimer(random,
                ModConfig.relicIntroDelayMinMinutes * 1200,
                ModConfig.relicIntroDelayMaxMinutes * 1200);
        data.tickActive();

        if (data.shouldSendJoinMessage()) {
            for (EntityPlayer player : world.playerEntities) {
                player.sendMessage(new TextComponentString(
                        TextFormatting.GRAY + "[UnknownPlayer joined the game]"
                ));
            }
            data.markJoinMessageSent();
            data.startLeaveTimer(random);
        }

        if (data.hasJoined() && !data.shouldSendLeaveMessage()) {
            data.startLeaveTimer(random);
        }
        if (data.shouldSendLeaveMessage()) {
            for (EntityPlayer player : world.playerEntities) {
                player.sendMessage(new TextComponentString(
                        TextFormatting.GRAY + "[UnknownPlayer left the game]"
                ));
            }
            data.markLeaveMessageSent();
        }
    }

    private boolean isEnabledFor(World world) {
        return ModConfig.relicEnabled
                && (ModConfig.relicForceEnable || LegacyWorldDetector.isLegacyWorld(world));
    }
}
