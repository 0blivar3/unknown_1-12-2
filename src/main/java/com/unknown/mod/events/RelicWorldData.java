package com.unknown.mod.events;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.Random;

/**
 * Persistent state for The Relic's first-contact sequence.
 */
public class RelicWorldData extends WorldSavedData {

    public static final String DATA_NAME = "unknown_relic_data";

    private long activeTicks;
    private int introDelayTicks;
    private boolean timerStarted;
    private boolean joinedMessageSent;

    public RelicWorldData() {
        super(DATA_NAME);
    }

    public RelicWorldData(String name) {
        super(name);
    }

    public static RelicWorldData get(World world) {
        RelicWorldData data = (RelicWorldData) world.getPerWorldStorage()
                .getOrLoadData(RelicWorldData.class, DATA_NAME);

        if (data == null) {
            data = new RelicWorldData();
            world.getPerWorldStorage().setData(DATA_NAME, data);
        }

        return data;
    }

    public void startTimer(Random random, int minTicks, int maxTicks) {
        if (timerStarted) return;

        timerStarted = true;
        int range = Math.max(1, maxTicks - minTicks + 1);
        introDelayTicks = minTicks + random.nextInt(range);
        markDirty();
    }

    public void tickActive() {
        if (!timerStarted || joinedMessageSent) return;

        activeTicks++;
        if (activeTicks % 200L == 0L) {
            markDirty();
        }
    }

    public boolean shouldSendJoinMessage() {
        return timerStarted && !joinedMessageSent && activeTicks >= introDelayTicks;
    }

    public void markJoinMessageSent() {
        joinedMessageSent = true;
        markDirty();
    }

    public boolean hasJoined() {
        return joinedMessageSent;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        activeTicks = compound.getLong("ActiveTicks");
        introDelayTicks = compound.getInteger("IntroDelayTicks");
        timerStarted = compound.getBoolean("TimerStarted");
        joinedMessageSent = compound.getBoolean("JoinedMessageSent");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setLong("ActiveTicks", activeTicks);
        compound.setInteger("IntroDelayTicks", introDelayTicks);
        compound.setBoolean("TimerStarted", timerStarted);
        compound.setBoolean("JoinedMessageSent", joinedMessageSent);
        return compound;
    }
}
