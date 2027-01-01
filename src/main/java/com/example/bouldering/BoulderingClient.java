package com.example.bouldering;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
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
                    BlockState state = panel.getCachedState();
                    OverhangBlock slope = state.getBlock() instanceof OverhangBlock o ? o : null;
                    if (slope == null && !state.isOf(Bouldering.HOLD_PANEL)) return;
                    if (panel.holds.isEmpty() && panel.holes.isEmpty()) return;
                    Direction facing = state.get(HoldPanelBlock.FACING);

                    // Once a hold has gone on, the wall shows its drilled grid
                    for (int i = 0; i < 4; i++) {
                        for (int j = 0; j < 4; j++) {
                            matrices.push();
                            onWall(matrices, state, slope, facing, (i + .5f) / 4, (j + .5f) / 4);
                            matrices.scale(.6f, .6f, 1f);
                            HoldMesh.hole(matrices, consumers, light, overlay);
                            matrices.pop();
                        }
                    }
                    // Bigger holes where a hold has been taken off
                    for (HoldBlockEntity.Hole hole : panel.holes) {
                        matrices.push();
                        onWall(matrices, state, slope, facing, hole.u(), hole.v());
                        matrices.translate(0, 0, .001f);
                        HoldMesh.hole(matrices, consumers, light, overlay);
                        matrices.pop();
                    }
                    for (HoldBlockEntity.Hold hold : panel.holds) {
                        matrices.push();
                        onWall(matrices, state, slope, facing, hold.u(), hold.v());
                        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45f * hold.turn()));
                        matrices.scale(hold.size(), hold.size(), hold.size());
                        HoldMesh.draw(hold.type(), Colors.rgb(hold.color()), matrices, consumers, light, overlay);
                        matrices.pop();
                    }
                });
    }

    /** Moves to a point on the wall, tilted to match it if it is an overhang. */
    private static void onWall(MatrixStack matrices, BlockState state, OverhangBlock slope, Direction facing, float u, float v) {
        matrices.translate(.5, 0, .5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
        // Sit just clear of the stepped surface so nothing flickers
        float out = slope == null ? .001f : slope.depth(state, v) + slope.run / 512f + .002f;
        matrices.translate(u - .5f, v, -.5f + out);
        if (slope != null) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(slope.angle()));
    }

    /** Walls are painted, so they are softer than the holds. Brown is bare plywood. */
    private static int surface(Block block, DyeColor color) {
        int rgb = Colors.rgb(color);
        if (block != Bouldering.CLIMBING_WALL && !(block instanceof OverhangBlock)) return rgb;
        if (color == DyeColor.BROWN) return 0xD2B282;
        int r = (((rgb >> 16) & 255) * 3 + 190) / 4;
        int g = (((rgb >> 8) & 255) * 3 + 190) / 4;
        int b = ((rgb & 255) * 3 + 190) / 4;
        return (r << 16) | (g << 8) | b;
    }
}
