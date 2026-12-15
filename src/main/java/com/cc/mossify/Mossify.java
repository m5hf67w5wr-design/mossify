package com.cc.mossify;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class Mossify implements ModInitializer {
    private static final Map<Block, Block> MOSSY = Map.of(
            Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL,
            Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL, Blocks.MOSSY_STONE_BRICK_WALL
    );

    private static final Set<Block> VINE_TARGETS = Set.of(
            Blocks.COBBLESTONE,
            Blocks.MOSSY_COBBLESTONE,
            Blocks.COBBLESTONE_WALL,
            Blocks.MOSSY_COBBLESTONE_WALL,
            Blocks.STONE_BRICKS,
            Blocks.CRACKED_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.MOSSY_STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.MOSSY_STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL,
            Blocks.MOSSY_STONE_BRICK_WALL
    );

    // Restored to the original v1.0.1 weathering rate.
    private static final int SAMPLES_PER_PLAYER_PER_TICK = 8;
    private static final int HORIZONTAL_RADIUS = 24;
    private static final int VERTICAL_RADIUS = 12;
    private static final double BASE_MOSS_CHANCE = 0.01;

    // Independent aging effects. Their speed is separately configurable.
    private static final double BASE_CRACK_CHANCE = 0.004;
    private static final double BASE_VINE_CHANCE = 0.002;

    private static MossifyConfig config;

    @Override
    public void onInitialize() {
        config = MossifyConfig.load();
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
                    tryAge(level, pos, random);
                }
            }
        }
    }

    private static void tryAge(ServerLevel level, BlockPos pos, ThreadLocalRandom random) {
        BlockState state = level.getBlockState(pos);

        // Moss and cracking are separate rolls. Moss does not require cracking.
        if (config.enableMoss()) {
            state = tryMoss(level, pos, state, random);
        }

        if (config.enableCracking()) {
            state = tryCrack(level, pos, state, random);
        }

        if (config.enableVines()) {
            tryGrowVine(level, pos, state, random);
        }
    }

    private static BlockState tryMoss(ServerLevel level, BlockPos pos, BlockState oldState, ThreadLocalRandom random) {
        Block mossyBlock = MOSSY.get(oldState.getBlock());
        if (mossyBlock == null) {
            return oldState;
        }

        double chance = BASE_MOSS_CHANCE * config.mossSpeedMultiplier();

        if (level.isRainingAt(pos.above())) chance *= 6.0;
        if (hasNearbyWater(level, pos)) chance *= 5.0;
        if (hasNearbyMoss(level, pos)) chance *= 4.0;

        if (random.nextDouble() < Math.min(chance, 1.0)) {
            BlockState newState = mossyBlock.defaultBlockState();
            try {
                newState = newState.withPropertiesOf(oldState);
            } catch (IllegalArgumentException ignored) {
                // Full-block conversions such as cracked stone bricks -> mossy stone bricks
                // have no directional properties to preserve.
            }
            level.setBlockAndUpdate(pos, newState);
            return newState;
        }

        return oldState;
    }

    private static BlockState tryCrack(ServerLevel level, BlockPos pos, BlockState state, ThreadLocalRandom random) {
        if (state.getBlock() != Blocks.STONE_BRICKS) {
            return state;
        }

        double chance = BASE_CRACK_CHANCE * config.crackSpeedMultiplier();
        if (random.nextDouble() < Math.min(chance, 1.0)) {
            BlockState cracked = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            level.setBlockAndUpdate(pos, cracked);
            return cracked;
        }

        return state;
    }

    private static void tryGrowVine(ServerLevel level, BlockPos pos, BlockState state, ThreadLocalRandom random) {
        if (!VINE_TARGETS.contains(state.getBlock())) {
            return;
        }

        double chance = BASE_VINE_CHANCE * config.vineSpeedMultiplier();

        if (level.isRainingAt(pos.above())) chance *= 2.0;
        if (hasNearbyWater(level, pos)) chance *= 2.0;
        if (hasNearbyMoss(level, pos)) chance *= 2.0;

        if (random.nextDouble() >= Math.min(chance, 1.0)) {
            return;
        }

        Direction[] directions = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
        int start = random.nextInt(directions.length);

        for (int i = 0; i < directions.length; i++) {
            Direction outward = directions[(start + i) % directions.length];
            BlockPos vinePos = pos.relative(outward);

            if (!level.getBlockState(vinePos).isAir()) {
                continue;
            }

            var property = VineBlock.PROPERTY_BY_DIRECTION.get(outward.getOpposite());
            if (property == null) {
                continue;
            }

            BlockState vineState = Blocks.VINE.defaultBlockState().setValue(property, true);
            if (vineState.canSurvive(level, vinePos)) {
                level.setBlockAndUpdate(vinePos, vineState);
                return;
            }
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
