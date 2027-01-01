package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;

/** Route grade card. Right-click with an empty hand to change the grade. */
public class RouteTagBlock extends HoldBlock {
    public static final IntProperty GRADE = IntProperty.of("grade", 0, 8);

    public RouteTagBlock(Settings settings) {
        super(settings, DyeColor.WHITE, 6, 4, 1, false);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(GRADE);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getStackInHand(hand).isEmpty()) return super.onUse(state, world, pos, player, hand, hit);
        if (!world.isClient) {
            BlockState next = state.cycle(GRADE);
            world.setBlockState(pos, next);
            player.sendMessage(Text.literal("Grade V" + next.get(GRADE)), true);
        }
        return ActionResult.success(world.isClient);
    }
}
