package com.example.bouldering;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;

public class BoulderingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (Block block : Bouldering.ALL) {
            ColorProviderRegistry.BLOCK.register(
                    (state, view, pos, tint) -> Colors.rgb(state.get(Colors.COLOR)), block);
            ColorProviderRegistry.ITEM.register(
                    (stack, tint) -> Colors.rgb(block.getDefaultState().get(Colors.COLOR)), block.asItem());
        }
    }
}
