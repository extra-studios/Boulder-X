package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

public class WallBlock extends Block {
    public WallBlock(Settings settings, DyeColor color) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(Colors.COLOR, color));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(Colors.COLOR); }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Colors.dye(state, world, pos, player, hand);
    }
}
