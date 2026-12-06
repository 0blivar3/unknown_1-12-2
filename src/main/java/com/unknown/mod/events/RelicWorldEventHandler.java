package com.unknown.mod.events;

import com.unknown.mod.ModConfig;
import com.unknown.mod.entity.EntityRelic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Drives The Relic's post-arrival anomalies, tunnel generation and sightings. */
public class RelicWorldEventHandler {

    private final Random random = new Random();

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        if (!ModConfig.relicEnabled) return;
        RelicWorldMemory.get(world);
    }

    @SubscribeEvent
    public void onRelicLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityRelic)) return;
        EntityRelic relic = (EntityRelic) event.getEntityLiving();
        World world = relic.world;
        if (world.isRemote) return;

        int lifetime = relic.getEntityData().getInteger("unknown_relic_lifetime") - 1;
        relic.getEntityData().setInteger("unknown_relic_lifetime", lifetime);
        if (lifetime <= 0) {
            relic.setDead();
            return;
        }

        EntityPlayer observer = null;
        double nearest = 48.0D * 48.0D;
        for (EntityPlayer player : world.playerEntities) {
            double distance = player.getDistanceSq(relic);
            if (distance < nearest) {
                nearest = distance;
                observer = player;
            }
        }
        if (observer == null || nearest > 48.0D * 48.0D || !observer.canEntityBeSeen(relic)) {
            relic.getEntityData().setInteger("unknown_relic_seen", 0);
            return;
        }

        Vec3d toRelic = new Vec3d(relic.posX - observer.posX,
                relic.posY + relic.height * 0.5D - observer.posY - observer.getEyeHeight(),
                relic.posZ - observer.posZ).normalize();
        double lookDot = observer.getLookVec().normalize().dotProduct(toRelic);
        if (lookDot > 0.72D) {
            int seenTicks = relic.getEntityData().getInteger("unknown_relic_seen") + 1;
            relic.getEntityData().setInteger("unknown_relic_seen", seenTicks);
            if (seenTicks >= 8) relic.setDead();
        } else {
            relic.getEntityData().setInteger("unknown_relic_seen", 0);
        }
    }

    @SubscribeEvent
    public void onPlayerBlockPlace(BlockEvent.PlaceEvent event) {
        if (event.getWorld().isRemote || !ModConfig.relicEnabled) return;
        World world = (World) event.getWorld();
        if (world.provider.getDimension() != 0) return;
        RelicWorldMemory.get(world).rememberBlockChange(
                "placed", event.getPlayer().getName(), event.getPos(), event.getPlacedBlock().getBlock());
    }

    @SubscribeEvent
    public void onPlayerBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getWorld().isRemote || !ModConfig.relicEnabled) return;
        World world = (World) event.getWorld();
        if (world.provider.getDimension() != 0) return;
        RelicWorldMemory.get(world).rememberBlockChange(
                "broke", event.getPlayer().getName(), event.getPos(), event.getState().getBlock());
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        World world = event.world;
        if (world.isRemote || world.provider.getDimension() != 0
                || !ModConfig.relicEnabled || world.playerEntities.isEmpty()) return;

        RelicWorldData intro = RelicWorldData.get(world);
        if (!intro.hasJoined()) return;

        RelicWorldMemory memory = RelicWorldMemory.get(world);
        if (ModConfig.relicEchoEventsEnabled) memory.captureSpawn(world);
        for (EntityPlayer player : world.playerEntities) memory.rememberPlayerPosition(player.getPosition());
        if (intro.getTicksSinceJoin() < 2400L) return;

        long time = world.getTotalWorldTime();
        if (time % 100L != 0L) return;

        // A few minutes after the false join, the world begins to show small defects.
        if (time % 1200L == 0L) {
            EntityPlayer player = world.playerEntities.get(random.nextInt(world.playerEntities.size()));
            if (ModConfig.relicVisualAnomaliesEnabled && random.nextInt(3) == 0) createVisualAnomaly(world, player);
            if (ModConfig.relicTunnelsEnabled && random.nextInt(5) == 0) tryCreateTunnel(world, player);
            if (ModConfig.relicEntityEnabled && random.nextInt(7) == 0) trySpawnRelic(world, player);
            if (ModConfig.relicEchoEventsEnabled && random.nextInt(12) == 0) tryMajorEvent(world, player, memory);
        }
    }

    private void createVisualAnomaly(World world, EntityPlayer player) {
        BlockPos center = player.getPosition();
        for (int attempt = 0; attempt < 18; attempt++) {
            int dx = random.nextInt(25) - 12;
            int dz = random.nextInt(25) - 12;
            BlockPos pos = center.add(dx, random.nextInt(7) - 3, dz);
            if (!world.isBlockLoaded(pos) || !world.isAirBlock(pos)
                    || !world.getBlockState(pos.down()).getMaterial().blocksMovement()) continue;
            if (player.getDistanceSqToCenter(pos) < 100.0D) continue;
            if (world.getTileEntity(pos) != null) continue;

            // A single misplaced stone-brick block is temporary and never replaces terrain.
            if (world.setBlockState(pos, Blocks.STONEBRICK.getDefaultState(), 3)) {
                TemporaryBlockData.get(world).add(world, pos, 900 + random.nextInt(901));
            }
            return;
        }
    }

    private void tryCreateTunnel(World world, EntityPlayer player) {
        BlockPos base = player.getPosition();
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = 20 + random.nextInt(24);
            int x = MathHelper.floor(base.getX() + Math.cos(angle) * distance);
            int z = MathHelper.floor(base.getZ() + Math.sin(angle) * distance);
            BlockPos column = new BlockPos(x, base.getY(), z);
            if (!world.isBlockLoaded(column)) continue;

            int y = base.getY() + random.nextInt(17) - 8;
            BlockPos entrance = new BlockPos(x, y, z);
            if (!world.isBlockLoaded(entrance) || !world.isAirBlock(entrance)) continue;

            EnumFacing inward = EnumFacing.getHorizontal(random.nextInt(4));
            BlockPos floorStart = entrance.offset(inward).down();
            if (!isCarvable(world.getBlockState(floorStart))) continue;

            int length = 26 + random.nextInt(25);
            boolean valid = true;
            for (int step = 0; step < length; step++) {
                BlockPos floor = floorStart.offset(inward, step);
                for (int side = -1; side <= 0; side++) {
                    BlockPos sidePos = floor.offset(inward.rotateY(), side);
                    for (int height = 1; height <= 3; height++) {
                        BlockPos carve = sidePos.up(height);
                        if (!world.isBlockLoaded(carve) || !isCarvable(world.getBlockState(carve))) {
                            valid = false; break;
                        }
                    }
                    if (!valid) break;
                }
                if (!valid) break;
            }
            if (!valid) continue;

            for (int step = 0; step < length; step++) {
                BlockPos floor = floorStart.offset(inward, step);
                for (int side = -1; side <= 0; side++) {
                    BlockPos sidePos = floor.offset(inward.rotateY(), side);
                    for (int height = 1; height <= 3; height++) {
                        world.setBlockToAir(sidePos.up(height));
                    }
                }
            }

            // A side passage is carved only after a complete natural-stone preflight.
            if (random.nextBoolean()) {
                int branchStep = 7 + random.nextInt(Math.max(1, length - 14));
                BlockPos branchStart = floorStart.offset(inward, branchStep);
                EnumFacing branchDirection = random.nextBoolean()
                        ? inward.rotateY() : inward.rotateYCCW();
                int branchLength = 8 + random.nextInt(9);
                if (canCarvePassage(world, branchStart, branchDirection, branchLength, 1)) {
                    carvePassage(world, branchStart, branchDirection, branchLength, 1);
                    BlockPos chamber = branchStart.offset(branchDirection, branchLength);
                    if (canCarveRoom(world, chamber, 2)) carveRoom(world, chamber, 2);
                }
            }

            world.notifyNeighborsOfStateChange(entrance, Blocks.AIR, false);
            return;
        }
    }

    private boolean canCarvePassage(World world, BlockPos start, EnumFacing direction,
                                    int length, int halfWidth) {
        EnumFacing side = direction.rotateY();
        for (int step = 0; step < length; step++) {
            for (int offset = -halfWidth; offset <= halfWidth; offset++) {
                BlockPos column = start.offset(direction, step).offset(side, offset);
                for (int height = 1; height <= 3; height++) {
                    BlockPos pos = column.up(height);
                    if (!world.isBlockLoaded(pos) || !isCarvable(world.getBlockState(pos))) return false;
                }
            }
        }
        return true;
    }

    private void carvePassage(World world, BlockPos start, EnumFacing direction,
                              int length, int halfWidth) {
        EnumFacing side = direction.rotateY();
        for (int step = 0; step < length; step++) {
            for (int offset = -halfWidth; offset <= halfWidth; offset++) {
                BlockPos column = start.offset(direction, step).offset(side, offset);
                for (int height = 1; height <= 3; height++) world.setBlockToAir(column.up(height));
            }
        }
    }

    private boolean canCarveRoom(World world, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = 1; y <= 3; y++) {
                    BlockPos pos = center.add(x, y, z);
                    if (!world.isBlockLoaded(pos) || !isCarvable(world.getBlockState(pos))) return false;
                }
            }
        }
        return true;
    }

    private void carveRoom(World world, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = 1; y <= 3; y++) world.setBlockToAir(center.add(x, y, z));
            }
        }
    }

    private boolean isCarvable(IBlockState state) {
        // Andesite, diorite and granite are metadata variants of Blocks.STONE in 1.12.2.
        return state.getBlock() == Blocks.STONE || state.getBlock() == Blocks.DIRT
                || state.getBlock() == Blocks.GRAVEL;
    }

    private void trySpawnRelic(World world, EntityPlayer player) {
        if (!world.getEntitiesWithinAABB(EntityRelic.class,
                player.getEntityBoundingBox().grow(64.0D)).isEmpty()) return;

        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 22.0D + random.nextDouble() * 18.0D;
            BlockPos ground = new BlockPos(
                    player.posX + Math.cos(angle) * distance,
                    player.posY,
                    player.posZ + Math.sin(angle) * distance);
            if (!world.isBlockLoaded(ground)) continue;
            ground = world.getTopSolidOrLiquidBlock(ground);
            if (!world.isBlockLoaded(ground) || !world.isAirBlock(ground)
                    || !world.getBlockState(ground.down()).getMaterial().blocksMovement()) continue;

            EntityRelic relic = new EntityRelic(world);
            relic.setPosition(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D);
            relic.rotationYaw = (float) (Math.atan2(player.posZ - relic.posZ,
                    player.posX - relic.posX) * 180.0D / Math.PI) - 90.0F;
            relic.getEntityData().setInteger("unknown_relic_lifetime", 500 + random.nextInt(501));
            relic.getEntityData().setInteger("unknown_relic_seen", 0);
            if (player.canEntityBeSeen(relic)) continue;
            world.spawnEntity(relic);
            return;
        }
    }

    private void tryMajorEvent(World world, EntityPlayer player, RelicWorldMemory memory) {
        if (!memory.hasSnapshot()) return;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = 35 + random.nextInt(20);
            BlockPos target = new BlockPos(
                    player.posX + Math.cos(angle) * distance,
                    player.posY - 1,
                    player.posZ + Math.sin(angle) * distance);
            target = world.getTopSolidOrLiquidBlock(target);
            if (!world.isBlockLoaded(target)) continue;
            if (memory.createEcho(world, target)) {
                player.sendMessage(new TextComponentString(
                        TextFormatting.DARK_GRAY + "Something familiar is standing out there."));
                return;
            }
        }
    }
}
