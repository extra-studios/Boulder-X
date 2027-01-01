package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemPlacementContext;

/** Anything bolted to the side of a wall. FACING points away from the wall. */
public class HoldBlock extends HorizontalFacingBlock {
    public static final MapCodec<HoldBlock> CODEC = createCodec(s -> new HoldBlock(s, DyeColor.RED, 8, 6, 4, true));

    private final VoxelShape north, south, east, west;
    public final boolean climbable;

    public HoldBlock(Settings settings, DyeColor color, int w, int h, int d, boolean climbable) {
        super(settings);
        this.climbable = climbable;
        int x = 8 - w / 2, X = x + w, y = 8 - h / 2, Y = y + h;
        north = Block.createCuboidShape(x, y, 16 - d, X, Y, 16);
        south = Block.createCuboidShape(x, y, 0, X, Y, d);
        east = Block.createCuboidShape(0, y, x, d, Y, X);
        west = Block.createCuboidShape(16 - d, y, x, 16, Y, X);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(Colors.COLOR, color));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING, Colors.COLOR); }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(FACING)) {
            case SOUTH -> south;
            case EAST -> east;
            case WEST -> west;
            default -> north;
        };
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        Direction facing = state.get(FACING);
        BlockPos wall = pos.offset(facing.getOpposite());
        return world.getBlockState(wall).isSideSolidFullSquare(world, wall, facing);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        Direction side = context.getSide();
        if (side.getAxis().isVertical()) return null;
        BlockState state = getDefaultState().with(FACING, side);
        PlayerEntity player = context.getPlayer();
        // Dye in the off hand sets the route colour
        if (player != null && player.getOffHandStack().getItem() instanceof DyeItem dye) {
            state = state.with(Colors.COLOR, dye.getColor());
        }
        return state.canPlaceAt(context.getWorld(), context.getBlockPos()) ? state : null;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Colors.dye(state, world, pos, player, hand);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return state.canPlaceAt(world, pos) ? state : Blocks.AIR.getDefaultState();
    }
}
