package com.example.bouldering;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class HoldItem extends Item {
    public final HoldType type;

    public HoldItem(HoldType type) {
        super(new Item.Settings());
        this.type = type;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        Direction side = context.getSide();

        // Overhangs carry their own holds. Their steps have tops and undersides, so those count too.
        BlockPos clicked = context.getBlockPos();
        BlockState target = world.getBlockState(clicked);
        if (target.getBlock() instanceof OverhangBlock) {
            Direction facing = target.get(HoldPanelBlock.FACING);
            if (side != facing && !side.getAxis().isVertical()) return ActionResult.PASS;
            return bolt(context, clicked, facing);
        }
        if (side.getAxis().isVertical()) return ActionResult.PASS;

        // Clicking an existing hold adds to that panel, clicking the wall uses the space in front
        BlockPos pos = context.getBlockPos();
        if (!world.getBlockState(pos).isOf(Bouldering.HOLD_PANEL)) pos = pos.offset(side);
        BlockState state = world.getBlockState(pos);
        boolean existing = state.isOf(Bouldering.HOLD_PANEL) && state.get(HoldPanelBlock.FACING) == side;
        if (!existing) {
            BlockState fresh = Bouldering.HOLD_PANEL.getDefaultState().with(HoldPanelBlock.FACING, side);
            boolean onlyHoles = state.isOf(Bouldering.HOLD_PANEL)
                    && world.getBlockEntity(pos) instanceof HoldBlockEntity old && old.holds.isEmpty();
            if (!(state.isReplaceable() || onlyHoles) || !fresh.canPlaceAt(world, pos)) return ActionResult.FAIL;
            if (world.isClient) return ActionResult.SUCCESS;
            world.setBlockState(pos, fresh);
        }
        return bolt(context, pos, side);
    }

    /** Adds this hold to the block at pos, which already has somewhere to store it. */
    private ActionResult bolt(ItemUsageContext context, BlockPos pos, Direction side) {
        World world = context.getWorld();
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof HoldBlockEntity panel)) return ActionResult.FAIL;

        PlayerEntity player = context.getPlayer();
        float u = MathHelper.clamp(HoldPanelBlock.across(side, pos, context.getHitPos()), .1f, .9f);
        float v = MathHelper.clamp((float) (context.getHitPos().y - pos.getY()), .1f, .9f);
        // Sneaking snaps the hold to the middle of the block
        if (player != null && player.isSneaking()) {
            u = .5f;
            v = .5f;
        } else {
            // Click near a drilled hole and the hold lines up with it
            for (HoldBlockEntity.Hole hole : panel.holes) {
                if (Math.hypot(hole.u() - u, hole.v() - v) < .08) {
                    u = hole.u();
                    v = hole.v();
                    break;
                }
            }
        }
        if (panel.holds.size() >= 6) return ActionResult.FAIL;
        int near = panel.nearest(u, v);
        if (near >= 0 && Math.hypot(panel.holds.get(near).u() - u, panel.holds.get(near).v() - v) < .16) {
            return ActionResult.FAIL;
        }

        DyeColor color = player != null && player.getOffHandStack().getItem() instanceof DyeItem dye
                ? dye.getColor() : type.color;
        panel.holds.add(new HoldBlockEntity.Hold(type, color, u, v, 0, 1f));
        panel.sync();
        world.playSound(null, pos, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 1f, 1.3f);
        if (player == null || !player.getAbilities().creativeMode) context.getStack().decrement(1);
        return ActionResult.SUCCESS;
    }
}
