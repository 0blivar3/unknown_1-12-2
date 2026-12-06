package com.unknown.mod.events;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Remembers a compact, non-destructive snapshot of simple player-built blocks
 * around the original spawn. The snapshot can later be echoed elsewhere.
 */
public class RelicWorldMemory extends WorldSavedData {

    private static final String DATA_NAME = "unknown_relic_memory";
    private final List<MemoryBlock> blocks = new ArrayList<>();
    private boolean captured;
    private int worldSpawnX;
    private int worldSpawnY;
    private int worldSpawnZ;
    private boolean echoCreated;
    private final Set<String> visitedRegions = new LinkedHashSet<>();
    private final List<String> notableChanges = new ArrayList<>();

    public RelicWorldMemory() {
        super(DATA_NAME);
    }

    public RelicWorldMemory(String name) {
        super(name);
    }

    public static RelicWorldMemory get(World world) {
        RelicWorldMemory data = (RelicWorldMemory) world.getPerWorldStorage()
                .getOrLoadData(RelicWorldMemory.class, DATA_NAME);
        if (data == null) {
            data = new RelicWorldMemory();
            world.getPerWorldStorage().setData(DATA_NAME, data);
        }
        return data;
    }

    public boolean captureSpawn(World world) {
        if (captured) return true;
        BlockPos origin = new BlockPos(world.getWorldInfo().getSpawnX(),
                world.getWorldInfo().getSpawnY(), world.getWorldInfo().getSpawnZ());
        worldSpawnX = origin.getX();
        worldSpawnY = origin.getY();
        worldSpawnZ = origin.getZ();
        if (!world.isBlockLoaded(origin)) return false;

        List<MemoryBlock> found = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos pos = origin.add(x, y, z);
                    if (!world.isBlockLoaded(pos)) continue;
                    Block block = world.getBlockState(pos).getBlock();
                    if (!isMemorable(block)) continue;
                    found.add(new MemoryBlock(x, y, z,
                            Block.getStateId(world.getBlockState(pos))));
                }
            }
        }

        captured = true;
        if (found.size() >= 8) blocks.addAll(found);
        markDirty();
        return true;
    }

    public boolean createEcho(World world, BlockPos target) {
        if (!captured || echoCreated || blocks.size() < 8) return false;

        // Preflight first: never overwrite terrain, builds, tile entities, or entities.
        for (MemoryBlock block : blocks) {
            BlockPos pos = target.add(block.x, block.y, block.z);
            if (!world.isBlockLoaded(pos) || !world.isAirBlock(pos)
                    || world.getTileEntity(pos) != null
                    || !world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos)).isEmpty()) return false;
        }

        for (MemoryBlock block : blocks) {
            BlockPos pos = target.add(block.x, block.y, block.z);
            world.setBlockState(pos, Block.getStateById(block.stateId), 3);
        }
        echoCreated = true;
        markDirty();
        return true;
    }

    public boolean hasSnapshot() {
        return captured && blocks.size() >= 8;
    }

    public void rememberPlayerPosition(BlockPos pos) {
        int regionX = Math.floorDiv(pos.getX(), 32);
        int regionZ = Math.floorDiv(pos.getZ(), 32);
        String region = regionX + "," + regionZ;
        if (visitedRegions.add(region)) {
            while (visitedRegions.size() > 32) {
                String first = visitedRegions.iterator().next();
                visitedRegions.remove(first);
            }
            markDirty();
        }
    }

    public void rememberBlockChange(String action, String playerName, BlockPos pos, Block block) {
        if (pos == null || block == null) return;
        ResourceLocation registryName = block.getRegistryName();
        String blockName = registryName == null ? "unknown" : registryName.toString();
        String actor = playerName == null || playerName.trim().isEmpty() ? "unknown player" : playerName;
        String entry = actor + " " + action + " " + blockName + " at "
                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        if (!notableChanges.isEmpty() && notableChanges.get(notableChanges.size() - 1).equals(entry)) return;
        notableChanges.add(entry);
        while (notableChanges.size() > 32) notableChanges.remove(0);
        markDirty();
    }

    public String getMemorySummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("The old world's original spawn is at ")
                .append(worldSpawnX).append(", ").append(worldSpawnY).append(", ").append(worldSpawnZ).append(". ");
        if (!visitedRegions.isEmpty()) {
            summary.append("Regions explored by the player (32-block grid, X/Z): ");
            for (String region : visitedRegions) summary.append(region).append("; ");
        }
        if (!notableChanges.isEmpty()) {
            summary.append("Recent player actions (newest at the end): ");
            for (String change : notableChanges) summary.append(change).append("; ");
        }
        summary.append("A compact snapshot of simple structures near the original spawn: ")
                .append(hasSnapshot() ? "available" : "not found").append(".");
        return summary.toString();
    }

    private boolean isMemorable(Block block) {
        return block == Blocks.PLANKS || block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE || block == Blocks.STONEBRICK
                || block == Blocks.GLASS || block == Blocks.GLASS_PANE
                || block == Blocks.LOG || block == Blocks.LOG2
                || block == Blocks.BRICK_BLOCK || block == Blocks.SANDSTONE
                || block == Blocks.STONE_SLAB || block == Blocks.WOODEN_SLAB
                || block == Blocks.OAK_STAIRS || block == Blocks.STONE_BRICK_STAIRS
                || block == Blocks.OAK_FENCE || block == Blocks.NETHER_BRICK_FENCE;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        captured = nbt.getBoolean("Captured");
        worldSpawnX = nbt.getInteger("SpawnX");
        worldSpawnY = nbt.getInteger("SpawnY");
        worldSpawnZ = nbt.getInteger("SpawnZ");
        visitedRegions.clear();
        NBTTagList visited = nbt.getTagList("VisitedRegions", 8);
        for (int i = 0; i < visited.tagCount(); i++) visitedRegions.add(visited.getStringTagAt(i));
        echoCreated = nbt.getBoolean("EchoCreated");
        notableChanges.clear();
        NBTTagList changes = nbt.getTagList("NotableChanges", 8);
        for (int i = 0; i < changes.tagCount(); i++) notableChanges.add(changes.getStringTagAt(i));
        blocks.clear();
        NBTTagList list = nbt.getTagList("Blocks", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            blocks.add(new MemoryBlock(entry.getInteger("X"), entry.getInteger("Y"),
                    entry.getInteger("Z"), entry.getInteger("State")));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setBoolean("Captured", captured);
        nbt.setInteger("SpawnX", worldSpawnX);
        nbt.setInteger("SpawnY", worldSpawnY);
        nbt.setInteger("SpawnZ", worldSpawnZ);
        NBTTagList visited = new NBTTagList();
        for (String region : visitedRegions) visited.appendTag(new net.minecraft.nbt.NBTTagString(region));
        nbt.setTag("VisitedRegions", visited);
        nbt.setBoolean("EchoCreated", echoCreated);
        NBTTagList changes = new NBTTagList();
        for (String change : notableChanges) changes.appendTag(new NBTTagString(change));
        nbt.setTag("NotableChanges", changes);
        NBTTagList list = new NBTTagList();
        for (MemoryBlock block : blocks) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("X", block.x);
            entry.setInteger("Y", block.y);
            entry.setInteger("Z", block.z);
            entry.setInteger("State", block.stateId);
            list.appendTag(entry);
        }
        nbt.setTag("Blocks", list);
        return nbt;
    }

    private static class MemoryBlock {
        private final int x, y, z, stateId;
        private MemoryBlock(int x, int y, int z, int stateId) {
            this.x = x; this.y = y; this.z = z; this.stateId = stateId;
        }
    }
}
