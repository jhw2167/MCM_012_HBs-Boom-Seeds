package com.holybuckets.boomseed.block;

import com.holybuckets.boomseed.Constants;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.block.BalmBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {

    public static Block templateBlock;
    public static Block sunjumpFlower;
    public static Block superSunjumpFlower;
    //public static Block[] scopedSharestones = new SharestoneBlock[DyeColor.values().length];

    public static void initialize(BalmBlocks blocks) {
        blocks.register(() -> templateBlock = new EmptyBlock(defaultProperties()), () -> itemBlock(templateBlock), id("template_block"));
        blocks.register(() -> sunjumpFlower = new SunJumpFlowerBlock(flowerProperties(), SunJumpFlowerBlock.LAUNCH_BLOCKS), () -> itemBlock(sunjumpFlower), id("sunjump_flower"));
        blocks.register(() -> superSunjumpFlower = new SunJumpFlowerBlock(flowerProperties(), SunJumpFlowerBlock.SUPER_LAUNCH_BLOCKS), () -> itemBlock(superSunjumpFlower), id("super_sunjump_flower"));
        Balm.getItems().addToCreativeModeTab(id(Constants.MOD_ID), () -> new ItemLike[]{ sunjumpFlower, superSunjumpFlower });

        /*
        DyeColor[] colors = DyeColor.values();
        for (DyeColor color : colors) {
            blocks.register(() -> scopedSharestones[color.ordinal()] = new SharestoneBlock(defaultProperties(), color), () -> itemBlock(scopedSharestones[color.ordinal()]), id(color.getSerializedName() + "_sharestone"));
        }
        */

    }

    private static BlockItem itemBlock(Block block) {
        return new BlockItem(block, Balm.getItems().itemProperties());
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(Constants.MOD_ID, name);
    }

    private static BlockBehaviour.Properties flowerProperties() {
        return Balm.getBlocks().blockProperties()
            .noCollission()
            .instabreak()
            .sound(SoundType.GRASS)
            .noOcclusion()
            .lightLevel(state -> 7);
    }

    private static BlockBehaviour.Properties defaultProperties() {
        return Balm.getBlocks().blockProperties().sound(SoundType.STONE).strength(5f, 2000f);
    }
}
