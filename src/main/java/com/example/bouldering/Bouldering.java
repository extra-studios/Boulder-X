package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

public class Bouldering implements ModInitializer {
    public static final String ID = "bouldering";
    public static final List<Block> ALL = new ArrayList<>();

    public static final Block CLIMBING_WALL = register("climbing_wall", new WallBlock(solid(), DyeColor.BROWN));
    public static final Block CRASH_PAD = register("crash_pad", new CrashPadBlock(solid(), DyeColor.BLUE, 16));
    public static final Block CRASH_MAT = register("crash_mat", new CrashPadBlock(small(), DyeColor.CYAN, 4));
    public static final Block JUG_HOLD = register("jug_hold", new HoldBlock(hold(), DyeColor.RED, 8, 6, 4, true));
    public static final Block CRIMP_HOLD = register("crimp_hold", new HoldBlock(hold(), DyeColor.BLUE, 8, 2, 2, true));
    public static final Block SLOPER_HOLD = register("sloper_hold", new HoldBlock(hold(), DyeColor.YELLOW, 8, 6, 4, true));
    public static final Block POCKET_HOLD = register("pocket_hold", new HoldBlock(hold(), DyeColor.GREEN, 6, 6, 3, true));
    public static final Block PINCH_HOLD = register("pinch_hold", new HoldBlock(hold(), DyeColor.PURPLE, 4, 10, 4, true));
    public static final Block FOOT_CHIP = register("foot_chip", new HoldBlock(hold(), DyeColor.BLACK, 4, 2, 2, true));
    public static final Block HANGBOARD = register("hangboard", new HoldBlock(hold(), DyeColor.BROWN, 16, 8, 3, true));
    public static final Block PYRAMID_VOLUME = register("pyramid_volume", new HoldBlock(hold(), DyeColor.LIGHT_GRAY, 16, 16, 8, true));
    public static final Block DOME_VOLUME = register("dome_volume", new HoldBlock(hold(), DyeColor.PINK, 14, 14, 7, true));
    public static final Block BARREL_VOLUME = register("barrel_volume", new HoldBlock(hold(), DyeColor.MAGENTA, 16, 12, 7, true));
    public static final Block ROUTE_TAG = register("route_tag", new RouteTagBlock(hold()));
    public static final Block CHALK_BUCKET = register("chalk_bucket", new ChalkBucketBlock(small()));

    private static AbstractBlock.Settings solid() {
        return AbstractBlock.Settings.create().strength(1.5f).sounds(BlockSoundGroup.WOOD);
    }

    private static AbstractBlock.Settings small() {
        return AbstractBlock.Settings.create().strength(0.5f).nonOpaque().sounds(BlockSoundGroup.WOOL);
    }

    private static AbstractBlock.Settings hold() {
        return AbstractBlock.Settings.create().strength(0.5f).noCollision().nonOpaque().sounds(BlockSoundGroup.STONE);
    }

    private static Block register(String name, Block block) {
        Identifier id = new Identifier(ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        ALL.add(block);
        return block;
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM_GROUP, new Identifier(ID, "main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.bouldering"))
                .icon(() -> new ItemStack(JUG_HOLD))
                .entries((context, entries) -> ALL.forEach(entries::add))
                .build());

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                CommandManager.literal("climbinggym")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> {
                            ServerCommandSource source = context.getSource();
                            buildGym(source.getWorld(), BlockPos.ofFloored(source.getPosition()));
                            return 1;
                        })));
    }

    /** Builds a 20 wide, 7 high wall with five routes, north of the player. */
    private static void buildGym(ServerWorld world, BlockPos origin) {
        DyeColor[] panels = {DyeColor.BROWN, DyeColor.CYAN, DyeColor.LIGHT_GRAY, DyeColor.BLUE, DyeColor.WHITE};
        DyeColor[] routes = {DyeColor.RED, DyeColor.YELLOW, DyeColor.PURPLE, DyeColor.LIME, DyeColor.ORANGE};
        Block[] holds = {JUG_HOLD, CRIMP_HOLD, SLOPER_HOLD, PINCH_HOLD, POCKET_HOLD};

        for (int x = 0; x < 20; x++) {
            BlockPos base = origin.add(x - 10, 0, -4);
            for (int y = 0; y < 7; y++) {
                world.setBlockState(base.up(y), CLIMBING_WALL.getDefaultState().with(Colors.COLOR, panels[x / 4]));
                for (int z = 1; z <= 3; z++) world.setBlockState(base.add(0, y, z), Blocks.AIR.getDefaultState());
            }
            for (int z = 1; z <= 3; z++) world.setBlockState(base.south(z), CRASH_MAT.getDefaultState());
        }

        for (int r = 0; r < 5; r++) {
            BlockPos start = origin.add(r * 4 - 9, 1, -3);
            for (int y = 0; y < 6; y++) {
                // Harder routes use smaller holds higher up
                Block hold = y == 0 ? JUG_HOLD : holds[(y % 2 == 0) ? r : 0];
                place(world, start.add(y % 2, y, 0), hold, routes[r]);
            }
            world.setBlockState(start.west(), ROUTE_TAG.getDefaultState()
                    .with(HoldBlock.FACING, Direction.SOUTH)
                    .with(Colors.COLOR, routes[r])
                    .with(RouteTagBlock.GRADE, r));
        }
        place(world, origin.add(-7, 3, -3), PYRAMID_VOLUME, DyeColor.LIGHT_GRAY);
        place(world, origin.add(1, 4, -3), DOME_VOLUME, DyeColor.PINK);
        place(world, origin.add(6, 2, -3), BARREL_VOLUME, DyeColor.MAGENTA);
        world.setBlockState(origin.add(-8, 0, -1), CHALK_BUCKET.getDefaultState());
    }

    private static void place(ServerWorld world, BlockPos pos, Block block, DyeColor color) {
        world.setBlockState(pos, block.getDefaultState()
                .with(HoldBlock.FACING, Direction.SOUTH)
                .with(Colors.COLOR, color));
    }
}
