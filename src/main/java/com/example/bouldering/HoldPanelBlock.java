package com.example.bouldering;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;

/** An invisible block holding up to six holds on one wall face. */
public class HoldPanelBlock extends HorizontalFacingBlock implements BlockEntityProvider {
    public static final MapCodec<HoldPanelBlock> CODEC = createCodec(HoldPanelBlock::new);

    public HoldPanelBlock(Settings settings) { super(settings); }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new HoldBlockEntity(pos, state); }

    @Override
    public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.INVISIBLE; }

    /** Turns a point on the wall into the distance across it, as seen by someone facing it. */
    public static float across(Direction facing, BlockPos pos, Vec3d hit) {
        Direction right = facing.rotateYCounterclockwise();
        return (float) ((hit.x - pos.getX() - 0.5) * right.getOffsetX()
                + (hit.z - pos.getZ() - 0.5) * right.getOffsetZ() + 0.5);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = VoxelShapes.empty();
        if (!(world.getBlockEntity(pos) instanceof HoldBlockEntity panel)) return shape;
        Direction facing = state.get(FACING);
        for (HoldBlockEntity.Hold hold : panel.holds) {
            boolean sideways = hold.turn() % 4 == 2;
            double w = (sideways ? hold.type().h : hold.type().w) / 2;
            double h = (sideways ? hold.type().w : hold.type().h) / 2;
            double a = Math.max(0, hold.u() - w), b = Math.min(1, hold.u() + w);
            double y = Math.max(0, hold.v() - h), Y = Math.min(1, hold.v() + h);
            double d = hold.type().d;
            VoxelShape part = switch (facing) {
                case SOUTH -> VoxelShapes.cuboid(a, y, 0, b, Y, d);
                case EAST -> VoxelShapes.cuboid(0, y, 1 - b, d, Y, 1 - a);
                case WEST -> VoxelShapes.cuboid(1 - d, y, a, 1, Y, b);
                default -> VoxelShapes.cuboid(1 - b, y, 1 - d, 1 - a, Y, 1);
            };
            shape = VoxelShapes.union(shape, part);
        }
        return shape;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        boolean dyeing = stack.getItem() instanceof DyeItem;
        boolean empty = player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty();
        if (!dyeing && !empty) return ActionResult.PASS;
        if (!(world.getBlockEntity(pos) instanceof HoldBlockEntity panel)) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;

        int i = panel.nearest(across(state.get(FACING), pos, hit.getPos()), (float) (hit.getPos().y - pos.getY()));
        if (i < 0) return ActionResult.PASS;
        HoldBlockEntity.Hold old = panel.holds.get(i);
        if (stack.getItem() instanceof DyeItem dye) {
            panel.holds.set(i, new HoldBlockEntity.Hold(old.type(), dye.getColor(), old.u(), old.v(), old.turn()));
        } else if (player.isSneaking()) {
            panel.holds.remove(i);
            if (!player.getAbilities().creativeMode) dropStack(world, pos, new ItemStack(Bouldering.item(old.type())));
            if (panel.holds.isEmpty()) {
                world.removeBlock(pos, false);
                return ActionResult.SUCCESS;
            }
        } else {
            panel.holds.set(i, new HoldBlockEntity.Hold(old.type(), old.color(), old.u(), old.v(), (old.turn() + 1) % 8));
        }
        panel.sync();
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (player.getAbilities().creativeMode && world.getBlockEntity(pos) instanceof HoldBlockEntity panel) {
            panel.holds.clear();
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof HoldBlockEntity panel) {
            panel.holds.forEach(hold -> dropStack(world, pos, new ItemStack(Bouldering.item(hold.type()))));
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        Direction facing = state.get(FACING);
        BlockPos wall = pos.offset(facing.getOpposite());
        return world.getBlockState(wall).isSideSolidFullSquare(world, wall, facing);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return state.canPlaceAt(world, pos) ? state : Blocks.AIR.getDefaultState();
    }
}
