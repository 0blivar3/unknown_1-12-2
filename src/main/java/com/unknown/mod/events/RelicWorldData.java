package com.unknown.mod.events;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.Random;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistent state for The Relic's first-contact sequence.
 */
public class RelicWorldData extends WorldSavedData {

    public static final String DATA_NAME = "unknown_relic_data";

    private long activeTicks;
    private int introDelayTicks;
    private boolean timerStarted;
    private boolean joinedMessageSent;
    private long ticksSinceJoin;
    private int leaveDelayTicks;
    private boolean leftMessageSent;
    private final List<String> dialogueHistory = new ArrayList<>();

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
        if (!timerStarted) return;
        if (!joinedMessageSent) {
            activeTicks++;
            if (activeTicks % 200L == 0L) markDirty();
        } else if (!leftMessageSent) {
            ticksSinceJoin++;
            if (ticksSinceJoin % 200L == 0L) markDirty();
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

    public long getTicksSinceJoin() {
        return ticksSinceJoin;
    }

    public void startLeaveTimer(Random random) {
        if (leaveDelayTicks > 0 || leftMessageSent) return;
        leaveDelayTicks = 2400 + random.nextInt(3601);
        markDirty();
    }

    public boolean shouldSendLeaveMessage() {
        return joinedMessageSent && !leftMessageSent && leaveDelayTicks > 0
                && ticksSinceJoin >= leaveDelayTicks;
    }

    public void markLeaveMessageSent() {
        leftMessageSent = true;
        markDirty();
    }

    public void addDialogueLine(String role, String message) {
        if (message == null || message.trim().isEmpty()) return;
        dialogueHistory.add(role + ": " + message);
        while (dialogueHistory.size() > 24) dialogueHistory.remove(0);
        markDirty();
    }

    public String getDialogueContext() {
        StringBuilder builder = new StringBuilder();
        for (String line : dialogueHistory) {
            if (builder.length() > 0) builder.append((char) 10);
            builder.append(line);
        }
        return builder.toString();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        activeTicks = compound.getLong("ActiveTicks");
        introDelayTicks = compound.getInteger("IntroDelayTicks");
        timerStarted = compound.getBoolean("TimerStarted");
        joinedMessageSent = compound.getBoolean("JoinedMessageSent");
        ticksSinceJoin = compound.getLong("TicksSinceJoin");
        leaveDelayTicks = compound.getInteger("LeaveDelayTicks");
        leftMessageSent = compound.getBoolean("LeftMessageSent");
        dialogueHistory.clear();
        NBTTagList history = compound.getTagList("DialogueHistory", 8);
        for (int i = 0; i < history.tagCount(); i++) dialogueHistory.add(history.getStringTagAt(i));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setLong("ActiveTicks", activeTicks);
        compound.setInteger("IntroDelayTicks", introDelayTicks);
        compound.setBoolean("TimerStarted", timerStarted);
        compound.setBoolean("JoinedMessageSent", joinedMessageSent);
        compound.setLong("TicksSinceJoin", ticksSinceJoin);
        compound.setInteger("LeaveDelayTicks", leaveDelayTicks);
        compound.setBoolean("LeftMessageSent", leftMessageSent);
        NBTTagList history = new NBTTagList();
        for (String line : dialogueHistory) history.appendTag(new NBTTagString(line));
        compound.setTag("DialogueHistory", history);
        return compound;
    }
}
