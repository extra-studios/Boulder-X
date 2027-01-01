package com.example.bouldering;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

public class BoulderingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (Block block : Bouldering.COLORED) {
            ColorProviderRegistry.BLOCK.register(
                    (state, view, pos, tint) -> surface(block, state.get(Colors.COLOR)), block);
            ColorProviderRegistry.ITEM.register(
                    (stack, tint) -> surface(block, block.getDefaultState().get(Colors.COLOR)), block.asItem());
        }

        for (HoldType type : HoldType.values()) {
            BuiltinItemRendererRegistry.INSTANCE.register(Bouldering.item(type),
                    (stack, mode, matrices, consumers, light, overlay) -> {
                        matrices.push();
                        matrices.translate(.5, .5, .5);
                        float scale = .8f / Math.max(type.w, type.h);
                        matrices.scale(scale, scale, scale);
                        HoldMesh.draw(type, Colors.rgb(type.color), matrices, consumers, light, overlay);
                        matrices.pop();
                    });
        }

        BlockEntityRendererFactories.register(Bouldering.PANEL_ENTITY,
                context -> (panel, delta, matrices, consumers, light, overlay) -> {
                    if (!panel.getCachedState().isOf(Bouldering.HOLD_PANEL)) return;
                    Direction facing = panel.getCachedState().get(HoldPanelBlock.FACING);
                    for (HoldBlockEntity.Hole hole : panel.holes) {
                        matrices.push();
                        matrices.translate(.5, 0, .5);
                        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
                        matrices.translate(hole.u() - .5f, hole.v(), -.499f);
                        HoldMesh.hole(matrices, consumers, light, overlay);
                        matrices.pop();
                    }
                    for (HoldBlockEntity.Hold hold : panel.holds) {
                        matrices.push();
                        matrices.translate(.5, 0, .5);
                        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
                        matrices.translate(hold.u() - .5f, hold.v(), -.499f);
                        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45f * hold.turn()));
                        matrices.scale(hold.size(), hold.size(), hold.size());
                        HoldMesh.draw(hold.type(), Colors.rgb(hold.color()), matrices, consumers, light, overlay);
                        matrices.pop();
                    }
                });
    }

    /** Walls are painted, so they are softer than the holds. Brown is bare plywood. */
    private static int surface(Block block, DyeColor color) {
        int rgb = Colors.rgb(color);
        if (block != Bouldering.CLIMBING_WALL) return rgb;
        if (color == DyeColor.BROWN) return 0xD2B282;
        int r = (((rgb >> 16) & 255) * 3 + 190) / 4;
        int g = (((rgb >> 8) & 255) * 3 + 190) / 4;
        int b = ((rgb & 255) * 3 + 190) / 4;
        return (r << 16) | (g << 8) | b;
    }
}
