package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.entity.Entity;

/** A full pad or a thin floor mat that softens falls. */
public class CrashPadBlock extends WallBlock {
    private final VoxelShape shape;

    public CrashPadBlock(Settings settings, DyeColor color, int height) {
        super(settings, color);
        shape = Block.createCuboidShape(0, 0, 0, 16, height, 16);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return shape; }

    @Override
    public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.handleFallDamage(fallDistance, 0.2f, entity.getDamageSources().fall());
    }
}
