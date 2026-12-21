package com.holybuckets.boomseed.block;

import com.holybuckets.foundation.event.EventRegistrar;
import net.blay09.mods.balm.api.event.UseBlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SunJumpFlowerGrowth {

    private static final float BASE_GROW_CHANCE = 0.05f;
    private static final float NEARBY_FLOWER_MULTIPLIER = 2.0f;
    private static final int SCAN_RADIUS = 1;
    private static final int NEARBY_FLOWER_RADIUS = 4;
    private static final int BONEMEAL_PARTICLE_EVENT = 1505;

    public static void init(EventRegistrar registrar) {
        registrar.registerOnUseBlock(SunJumpFlowerGrowth::onUseBlock);
    }

    private static void onUseBlock(UseBlockEvent event) {
        Level level = event.getLevel();
        if (level == null || level.isClientSide) return;

        Player player = event.getPlayer();
        if (player == null) return;

        ItemStack held = player.getItemInHand(event.getHand());
        if (!held.is(Items.BONE_MEAL)) return;

        BlockPos clicked = event.getHitResult().getBlockPos();
        if (!level.getBlockState(clicked).is(Blocks.GRASS_BLOCK)) return;

        float chance = BASE_GROW_CHANCE;
        if (hasNearbyFlower(level, clicked)) chance *= NEARBY_FLOWER_MULTIPLIER;

        for (BlockPos pos : BlockPos.betweenClosed(
                clicked.offset(-SCAN_RADIUS, 0, -SCAN_RADIUS),
                clicked.offset(SCAN_RADIUS, 0, SCAN_RADIUS))) {

            if (!level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) continue;
            if (level.random.nextFloat() >= chance) continue;
            if (grow(level, pos.above())) return;
        }
    }

    private static boolean grow(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) return false;

        BlockState flower = ModBlocks.sunjumpFlower.defaultBlockState();
        if (!flower.canSurvive(level, pos)) return false;

        level.setBlock(pos, flower, Block.UPDATE_ALL);
        level.levelEvent(BONEMEAL_PARTICLE_EVENT, pos, 0);
        return true;
    }

    private static boolean hasNearbyFlower(Level level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-NEARBY_FLOWER_RADIUS, -1, -NEARBY_FLOWER_RADIUS),
                center.offset(NEARBY_FLOWER_RADIUS, 2, NEARBY_FLOWER_RADIUS))) {

            if (level.getBlockState(pos).is(ModBlocks.sunjumpFlower)) return true;
        }
        return false;
    }

}
