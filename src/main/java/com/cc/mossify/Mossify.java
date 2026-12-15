package com.cc.mossify;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class Mossify implements ModInitializer {
    private static final Map<Block, Block> MOSSY = Map.of(
            Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL,
            Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL, Blocks.MOSSY_STONE_BRICK_WALL
    );

    private static final int SAMPLES_PER_PLAYER_PER_TICK = 8;
    private static final int HORIZONTAL_RADIUS = 24;
    private static final int VERTICAL_RADIUS = 12;
    private static final double BASE_CHANCE = 0.01;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_LEVEL_TICK.register(Mossify::tickLevel);
    }

    private static void tickLevel(ServerLevel level) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (ServerPlayer player : level.players()) {
            BlockPos origin = player.blockPosition();

            for (int i = 0; i < SAMPLES_PER_PLAYER_PER_TICK; i++) {
                BlockPos pos = origin.offset(
                        random.nextInt(-HORIZONTAL_RADIUS, HORIZONTAL_RADIUS + 1),
                        random.nextInt(-VERTICAL_RADIUS, VERTICAL_RADIUS + 1),
                        random.nextInt(-HORIZONTAL_RADIUS, HORIZONTAL_RADIUS + 1)
                );

                if (level.hasChunkAt(pos)) {
                    tryWeather(level, pos, random);
                }
            }
        }
    }

    private static void tryWeather(ServerLevel level, BlockPos pos, ThreadLocalRandom random) {
        BlockState oldState = level.getBlockState(pos);
        Block mossyBlock = MOSSY.get(oldState.getBlock());
        if (mossyBlock == null) return;

        double chance = BASE_CHANCE;

        if (level.isRainingAt(pos.above())) chance *= 6.0;
        if (hasNearbyWater(level, pos)) chance *= 5.0;
        if (hasNearbyMoss(level, pos)) chance *= 4.0;

        if (random.nextDouble() < chance) {
            BlockState newState = mossyBlock.withPropertiesOf(oldState);
            level.setBlockAndUpdate(pos, newState);
        }
    }

    private static boolean hasNearbyWater(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private static boolean hasNearbyMoss(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            Block block = level.getBlockState(p).getBlock();
            if (block == Blocks.MOSS_BLOCK || block == Blocks.MOSS_CARPET || MOSSY.containsValue(block)) {
                return true;
            }
        }
        return false;
    }
}
