package com.example.bouldering;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Right-click a wall to drill a hole, or an existing hole to fill it. Sneak to line up on a grid. */
public class DrillItem extends Item {
    public DrillItem() {
        super(new Item.Settings().maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        Direction side = context.getSide();
        BlockPos pos = context.getBlockPos();
        BlockState target = world.getBlockState(pos);

        if (target.getBlock() instanceof OverhangBlock) {
            Direction facing = target.get(HoldPanelBlock.FACING);
            if (side != facing && !side.getAxis().isVertical()) return ActionResult.PASS;
            side = facing;
        } else {
            if (side.getAxis().isVertical()) return ActionResult.PASS;
            if (!target.isOf(Bouldering.HOLD_PANEL)) pos = pos.offset(side);
            BlockState state = world.getBlockState(pos);
            if (!(state.isOf(Bouldering.HOLD_PANEL) && state.get(HoldPanelBlock.FACING) == side)) {
                BlockState fresh = Bouldering.HOLD_PANEL.getDefaultState().with(HoldPanelBlock.FACING, side);
                if (!state.isReplaceable() || !fresh.canPlaceAt(world, pos)) return ActionResult.FAIL;
                if (world.isClient) return ActionResult.SUCCESS;
                world.setBlockState(pos, fresh);
            }
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof HoldBlockEntity panel)) return ActionResult.FAIL;

        float u = MathHelper.clamp(HoldPanelBlock.across(side, pos, context.getHitPos()), .05f, .95f);
        float v = MathHelper.clamp((float) (context.getHitPos().y - pos.getY()), .05f, .95f);
        PlayerEntity player = context.getPlayer();
        if (player != null && player.isSneaking()) {
            // Four rows of four, the same spacing on every block
            u = (Math.min(3, (int) (u * 4)) + .5f) / 4;
            v = (Math.min(3, (int) (v * 4)) + .5f) / 4;
        }
        float x = u, y = v;
        if (!panel.holes.removeIf(h -> Math.hypot(h.u() - x, h.v() - y) < .06)) {
            if (panel.holes.size() >= 24) return ActionResult.FAIL;
            panel.holes.add(new HoldBlockEntity.Hole(u, v));
        }
        panel.sync();
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, 1f, 1.5f);
        return ActionResult.SUCCESS;
    }
}
