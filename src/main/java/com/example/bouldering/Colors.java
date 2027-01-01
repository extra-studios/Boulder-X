package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.item.DyeItem;
import net.minecraft.state.property.EnumProperty;

public final class Colors {
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.of("color", DyeColor.class);
    // Same order as DyeColor
    private static final int[] RGB = {0xF2F2F2, 0xF57C1F, 0xC83CC0, 0x4FB8E8, 0xF5CE24, 0x72C422, 0xF27BA5, 0x50555A,
            0xA8A8A2, 0x17969A, 0x8432BE, 0x2E4CB8, 0x8A5A32, 0x3F8A35, 0xC4302B, 0x26262A};

    public static int rgb(DyeColor color) { return RGB[color.ordinal()]; }

    public static ActionResult dye(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand) {
        if (!(player.getStackInHand(hand).getItem() instanceof DyeItem dye)) return ActionResult.PASS;
        if (!world.isClient) world.setBlockState(pos, state.with(COLOR, dye.getColor()));
        return ActionResult.success(world.isClient);
    }
}
