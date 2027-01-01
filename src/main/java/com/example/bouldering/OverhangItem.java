package com.example.bouldering;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Puts each new overhang where it lines up with the wall you clicked. */
public class OverhangItem extends BlockItem {
    public OverhangItem(Block block) { super(block, new Item.Settings()); }

    @Override
    public ItemPlacementContext getPlacementContext(ItemPlacementContext context) {
        Direction side = context.getSide();
        // The block that was clicked
        BlockPos pos = context.canReplaceExisting() ? context.getBlockPos() : context.getBlockPos().offset(side.getOpposite());
        BlockState state = context.getWorld().getBlockState(pos);

        if (state.isOf(getBlock())) {
            Direction facing = state.get(HoldPanelBlock.FACING);
            // The left and right sides widen the wall as usual
            if (side != facing && !side.getAxis().isVertical()) return context;
            // The front, top or underside carries the slope on upwards
            OverhangBlock slope = (OverhangBlock) getBlock();
            boolean wraps = (state.get(OverhangBlock.STEP) + 1) * slope.run >= 16;
            BlockPos next = wraps ? pos.up().offset(facing) : pos.up();
            return ItemPlacementContext.offset(context, next, facing);
        }
        // On top of an upright wall, start one block forward so the surfaces meet
        if (state.isOf(Bouldering.CLIMBING_WALL) && side == Direction.UP && context.getPlayer() != null) {
            Direction facing = context.getPlayer().getHorizontalFacing().getOpposite();
            return ItemPlacementContext.offset(context, pos.up().offset(facing), facing);
        }
        return context;
    }
}
