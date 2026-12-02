package com.backdoored.client;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class Holes {
    private Holes() {}

    static boolean check(World world, BlockPos pos, boolean threeBlocks, String material) {
        if (!world.isBlockLoaded(pos) || !world.isAirBlock(pos) || !world.isAirBlock(pos.up())
                || threeBlocks && !world.isAirBlock(pos.up(2)) || !wall(world, pos.down(), material)) {
            return false;
        }
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (!wall(world, pos.offset(side), material)) {
                return false;
            }
        }
        return true;
    }

    private static boolean wall(World world, BlockPos pos, String material) {
        if (!world.isBlockLoaded(pos)) {
            return false;
        }
        Block block = world.getBlockState(pos).getBlock();
        if ("Only Bedrock".equals(material)) {
            return block == Blocks.BEDROCK;
        }
        if ("Bedrock and Obby".equals(material)) {
            return block == Blocks.BEDROCK || block == Blocks.OBSIDIAN;
        }
        return world.getBlockState(pos).getMaterial().isSolid();
    }
}
