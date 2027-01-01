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
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Identifier;
import net.minecraft.util.DyeColor;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.List;

public class Bouldering implements ModInitializer {
    public static final String ID = "bouldering";
    public static final List<Block> COLORED = new ArrayList<>();
    private static final Map<HoldType, Item> HOLDS = new EnumMap<>(HoldType.class);

    public static final Block CLIMBING_WALL = register("climbing_wall", new WallBlock(solid(), DyeColor.BROWN));
    public static final Block CRASH_PAD = register("crash_pad", new CrashPadBlock(solid(), DyeColor.BLUE, 16));
    public static final Block CRASH_MAT = register("crash_mat", new CrashPadBlock(small(), DyeColor.CYAN, 4));
    public static final Block ROUTE_TAG = register("route_tag", new RouteTagBlock(hold()));
    public static final Block CHALK_BUCKET = register("chalk_bucket", new ChalkBucketBlock(small()));

    // The last number is how many pixels the wall leans out per block of height
    public static final Block GENTLE_OVERHANG = register("gentle_overhang", new OverhangBlock(solid().nonOpaque(), DyeColor.BROWN, 4));
    public static final Block OVERHANG = register("overhang", new OverhangBlock(solid().nonOpaque(), DyeColor.BROWN, 8));
    public static final Block STEEP_OVERHANG = register("steep_overhang", new OverhangBlock(solid().nonOpaque(), DyeColor.BROWN, 16));

    public static final Block HOLD_PANEL = Registry.register(Registries.BLOCK, new Identifier(ID, "hold_panel"),
            new HoldPanelBlock(hold().dynamicBounds()));
    public static final BlockEntityType<HoldBlockEntity> PANEL_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            new Identifier(ID, "hold_panel"), FabricBlockEntityTypeBuilder.create(HoldBlockEntity::new,
                    HOLD_PANEL, GENTLE_OVERHANG, OVERHANG, STEEP_OVERHANG).build());

    static {
        for (HoldType type : HoldType.values()) {
            HOLDS.put(type, Registry.register(Registries.ITEM, new Identifier(ID, type.id), new HoldItem(type)));
        }
    }

    public static final Item RESIZE_WAND = Registry.register(Registries.ITEM, new Identifier(ID, "resize_wand"),
            new ResizeWandItem());

    public static final Item DRILL = Registry.register(Registries.ITEM, new Identifier(ID, "drill"),
            new DrillItem());

    public static Item item(HoldType type) { return HOLDS.get(type); }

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
        Registry.register(Registries.ITEM, id, block instanceof OverhangBlock
                ? new OverhangItem(block) : new BlockItem(block, new Item.Settings()));
        COLORED.add(block);
        return block;
    }

    @Override
    public void onInitialize() {
        // Breaking a hold unbolts everything on that block
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(blockEntity instanceof HoldBlockEntity panel) || panel.holds.isEmpty()) return true;
            while (!panel.holds.isEmpty()) {
                HoldBlockEntity.Hold hold = panel.unbolt(0);
                if (!player.getAbilities().creativeMode) Block.dropStack(world, pos, new ItemStack(item(hold.type())));
            }
            panel.sync();
            return false;
        });

        Registry.register(Registries.ITEM_GROUP, new Identifier(ID, "main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.bouldering"))
                .icon(() -> new ItemStack(item(HoldType.JUG)))
                .entries((context, entries) -> {
                    entries.add(RESIZE_WAND);
                    entries.add(DRILL);
                    HOLDS.values().forEach(entries::add);
                    COLORED.forEach(entries::add);
                })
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
        DyeColor[] panels = {DyeColor.BROWN, DyeColor.CYAN, DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.BROWN};
        DyeColor[] routes = {DyeColor.RED, DyeColor.YELLOW, DyeColor.PURPLE, DyeColor.LIME, DyeColor.ORANGE};
        HoldType[] styles = {HoldType.JUG, HoldType.SLOPER, HoldType.PINCH, HoldType.POCKET, HoldType.CRIMP};
        Random random = new Random(7);

        for (int x = 0; x < 20; x++) {
            BlockPos base = origin.add(x - 10, 0, -4);
            // Clear the space first so old panels do not linger
            for (int z = 3; z >= 1; z--) {
                for (int y = 0; y < 7; y++) {
                    if (world.getBlockEntity(base.add(0, y, z)) instanceof HoldBlockEntity old) old.holds.clear();
                    world.setBlockState(base.add(0, y, z), Blocks.AIR.getDefaultState());
                }
            }
            for (int y = 0; y < 7; y++) {
                world.setBlockState(base.up(y), CLIMBING_WALL.getDefaultState().with(Colors.COLOR, panels[x / 4]));
            }
            for (int z = 1; z <= 3; z++) world.setBlockState(base.south(z), CRASH_MAT.getDefaultState());
        }

        for (int r = 0; r < 5; r++) {
            BlockPos start = origin.add(r * 4 - 9, 1, -3);
            for (int y = 0; y < 6; y++) {
                HoldType type = y == 0 || y == 5 ? HoldType.JUG : y % 2 == 0 ? styles[r] : HoldType.JUG;
                // Turned holds make side pulls and underclings
                int turn = type == HoldType.JUG && y % 5 == 0 ? 0 : new int[]{0, 0, 1, 7, 2, 4}[random.nextInt(6)];
                add(world, start.add(y % 2, y, 0), type, routes[r], .3f + random.nextFloat() * .4f, .55f, turn);
                add(world, start.add((y + 1) % 2, y, 0), HoldType.FOOT, routes[r], .25f + random.nextFloat() * .5f, .2f, 0);
            }
            world.setBlockState(start.west(), ROUTE_TAG.getDefaultState()
                    .with(HoldBlock.FACING, Direction.SOUTH)
                    .with(Colors.COLOR, DyeColor.WHITE)
                    .with(RouteTagBlock.GRADE, r));
        }
        add(world, origin.add(-7, 3, -3), HoldType.PYRAMID, DyeColor.LIGHT_GRAY, .5f, .5f, 0);
        add(world, origin.add(1, 4, -3), HoldType.DOME, DyeColor.PINK, .5f, .5f, 0);
        add(world, origin.add(6, 2, -3), HoldType.BARREL, DyeColor.BLUE, .5f, .5f, 1);
        world.setBlockState(origin.add(-8, 0, -1), CHALK_BUCKET.getDefaultState());
    }

    private static void add(ServerWorld world, BlockPos pos, HoldType type, DyeColor color, float u, float v, int turn) {
        if (!world.getBlockState(pos).isOf(HOLD_PANEL)) {
            world.setBlockState(pos, HOLD_PANEL.getDefaultState().with(HoldPanelBlock.FACING, Direction.SOUTH));
        }
        if (world.getBlockEntity(pos) instanceof HoldBlockEntity panel) {
            panel.holds.add(new HoldBlockEntity.Hold(type, color, u, v, turn, 1f));
            panel.sync();
        }
    }
}
