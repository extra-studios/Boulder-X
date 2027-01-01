package com.example.bouldering;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;

/**
 * A leaning piece of wall that holds bolt straight onto. FACING points out of the wall.
 * The surface moves "run" pixels outwards over one block of height, starting STEP * run pixels out.
 */
public class OverhangBlock extends HorizontalFacingBlock implements BlockEntityProvider {
    public static final IntProperty STEP = IntProperty.of("step", 0, 3);

    public final int run;

    public OverhangBlock(Settings settings, DyeColor color, int run) {
        super(settings);
        this.run = run;
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH).with(Colors.COLOR, color).with(STEP, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(s -> new OverhangBlock(s, DyeColor.BROWN, run));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, Colors.COLOR, STEP);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new HoldBlockEntity(pos, state); }

    /** How far the surface sticks out (0 to 1) at height v (0 to 1). */
    public float depth(BlockState state, float v) {
        return Math.min(1f, (state.get(STEP) * run + run * v) / 16f);
    }

    /** How far the wall leans from upright, in degrees. */
    public float angle() { return (float) Math.toDegrees(Math.atan(run / 16.0)); }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = VoxelShapes.empty();
        for (int i = 0; i < 8; i++) {
            double y = i / 8.0, Y = (i + 1) / 8.0;
            double d = depth(state, (float) (y + Y) / 2);
            shape = VoxelShapes.union(shape, switch (state.get(FACING)) {
                case SOUTH -> VoxelShapes.cuboid(0, y, 0, 1, Y, d);
                case EAST -> VoxelShapes.cuboid(0, y, 0, d, Y, 1);
                case WEST -> VoxelShapes.cuboid(1 - d, y, 0, 1, Y, 1);
                default -> VoxelShapes.cuboid(0, y, 1 - d, 1, Y, 1);
            });
        }
        return shape;
    }

    /** Clicking an overhang of the same kind with another one carries the slope on upwards. */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        Direction side = context.getSide();
        PlayerEntity player = context.getPlayer();
        Direction facing = side.getAxis().isHorizontal() ? side
                : player != null ? player.getHorizontalFacing().getOpposite() : Direction.NORTH;
        BlockState state = getDefaultState().with(FACING, facing);

        // Widening: copy the piece to the left or right
        for (Direction across : Direction.Type.HORIZONTAL) {
            BlockState beside = world.getBlockState(pos.offset(across));
            if (beside.isOf(this) && beside.get(FACING).getAxis() != across.getAxis()) {
                return state.with(FACING, beside.get(FACING)).with(STEP, beside.get(STEP));
            }
        }

        // Directly below, or below and one back once the slope has crossed a whole block
        BlockState below = world.getBlockState(pos.down());
        if (below.isOf(this)) {
            int next = below.get(STEP) + 1;
            if (next * run < 16) return state.with(FACING, below.get(FACING)).with(STEP, next);
        }
        for (Direction back : Direction.Type.HORIZONTAL) {
            BlockState diagonal = world.getBlockState(pos.down().offset(back));
            if (diagonal.isOf(this) && diagonal.get(FACING) == back.getOpposite()
                    && (diagonal.get(STEP) + 1) * run >= 16) {
                return state.with(FACING, back.getOpposite());
            }
        }
        return state;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.getBlockEntity(pos) instanceof HoldBlockEntity panel) {
            float u = HoldPanelBlock.across(state.get(FACING), pos, hit.getPos());
            float v = (float) (hit.getPos().y - pos.getY());
            int i = panel.nearest(u, v);
            // Dye recolours a hold if you click on it, otherwise it paints the wall
            boolean onHold = i >= 0 && Math.hypot(panel.holds.get(i).u() - u, panel.holds.get(i).v() - v) < .2;
            if (!(stack.getItem() instanceof DyeItem) || onHold) {
                ActionResult result = HoldPanelBlock.editHold(state, world, pos, player, hand, hit);
                if (result != ActionResult.PASS) return result;
            }
        }
        return Colors.dye(state, world, pos, player, hand);
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof HoldBlockEntity panel) {
            panel.holds.forEach(hold -> dropStack(world, pos, new ItemStack(Bouldering.item(hold.type()))));
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
