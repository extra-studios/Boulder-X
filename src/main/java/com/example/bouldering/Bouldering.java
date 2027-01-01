package com.example.bouldering;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class Bouldering implements ModInitializer {
    public static final String ID = "bouldering";
    private static final List<Block> ALL = new ArrayList<>();

    public static final Block CLIMBING_WALL = register("climbing_wall",
            new Block(AbstractBlock.Settings.create().strength(2.0f).sounds(BlockSoundGroup.WOOD)));
    public static final Block CRASH_PAD = register("crash_pad",
            new CrashPadBlock(AbstractBlock.Settings.create().strength(0.8f).sounds(BlockSoundGroup.WOOL)));
    public static final Block JUG = hold("jug_hold");
    public static final Block CRIMP = hold("crimp_hold");
    public static final Block SLOPER = hold("sloper_hold");
    public static final Block POCKET = hold("pocket_hold");

    private static Block hold(String name) {
        return register(name, new HoldBlock(AbstractBlock.Settings.create()
                .strength(0.5f).noCollision().nonOpaque().sounds(BlockSoundGroup.STONE)));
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
                .icon(() -> new ItemStack(JUG))
                .entries((context, entries) -> ALL.forEach(entries::add))
                .build());
    }
}
