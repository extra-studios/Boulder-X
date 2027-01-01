package com.example.bouldering;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

/** Draws rounded holds. x is across, y is up, z comes out of the wall. */
public final class HoldMesh {
    private static final Identifier TEXTURE = new Identifier(Bouldering.ID, "textures/block/hold.png");

    public static void draw(HoldType type, int rgb, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        VertexConsumer out = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        Pen pen = new Pen(out, matrices.peek(), light, overlay);
        float a = type.w / 2, b = type.h / 2, d = type.d;

        if (type == HoldType.HANGBOARD) {
            pen.box(-a, -b, a, b, d * .3f, rgb);
            pen.box(-a, b * .45f, a, b, d, rgb);
            pen.box(-a, -b * .2f, a, b * .1f, d * .8f, rgb);
            pen.box(-a, -b, a, -b * .7f, d * .6f, rgb);
            return;
        }

        boolean pyramid = type == HoldType.PYRAMID;
        int around = pyramid ? 4 : 16;
        int rings = pyramid ? 1 : 6;
        Vector3f[][] p = new Vector3f[rings + 1][around];
        for (int r = 0; r <= rings; r++) {
            double t = Math.PI / 2 * r / rings;
            for (int s = 0; s < around; s++) {
                double phi = 2 * Math.PI * s / around + (pyramid ? Math.PI / 4 : 0);
                double cos = Math.cos(phi), sin = Math.sin(phi);
                double x = a * cos * Math.cos(t), y = b * sin * Math.cos(t), z = d * Math.sin(t);
                // Small lumps so that no hold is a perfect circle
                double lump = 1 + .08 * Math.sin(3 * phi + type.ordinal()) * Math.cos(t);
                switch (type) {
                    case PYRAMID -> { x *= 1.41; y *= 1.41; }
                    case JUG -> {
                        z *= sin > 0 ? 1 : .4;
                        if (sin > 0) y += .05 * Math.sin(2 * t) * sin;
                    }
                    case CRIMP -> { if (y > b * .35) y = b * .35; }
                    case PINCH -> x *= .65 + .35 * Math.abs(sin);
                    case POCKET -> { if (r > 3) z = d * (r == 4 ? .75 : r == 5 ? .4 : .2); }
                    case BARREL -> {
                        x = a * Math.signum(cos) * Math.min(1, Math.abs(cos) * 1.8) * (1 - .06 * r / rings);
                        y = b * Math.signum(sin) * Math.min(1, Math.abs(sin) * 1.4) * Math.cos(t);
                    }
                    default -> {}
                }
                if (type.ordinal() < HoldType.HANGBOARD.ordinal()) { x *= lump; y *= lump; }
                p[r][s] = new Vector3f((float) x, (float) y, (float) z);
            }
        }
        for (int r = 0; r < rings; r++) {
            int color = type == HoldType.POCKET && r >= 3 ? shade(rgb, .45f) : rgb;
            for (int s = 0; s < around; s++) {
                int n = (s + 1) % around;
                pen.quad(p[r][s], p[r][n], p[r + 1][n], p[r + 1][s], color);
            }
        }
        // Bolt
        if (type != HoldType.FOOT) {
            float z = (type == HoldType.POCKET ? d * .2f : d) + .004f;
            float k = .022f;
            pen.box(-k * 1.4f, -k * 1.4f, k * 1.4f, k * 1.4f, z, 0x9A9A9A);
            pen.box(-k * .7f, -k * .7f, k * .7f, k * .7f, z + .003f, 0x222222);
        }
    }

    public static void hole(MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        Pen pen = new Pen(consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), matrices.peek(), light, overlay);
        pen.box(-.032f, -.032f, .032f, .032f, .002f, 0x8A8A8A);
        pen.box(-.018f, -.018f, .018f, .018f, .004f, 0x1C1C1C);
    }

    private static int shade(int rgb, float f) {
        return ((int) (((rgb >> 16) & 255) * f) << 16) | ((int) (((rgb >> 8) & 255) * f) << 8) | (int) ((rgb & 255) * f);
    }

    private record Pen(VertexConsumer out, MatrixStack.Entry entry, int light, int overlay) {
        void quad(Vector3f p, Vector3f q, Vector3f r, Vector3f s, int rgb) {
            Vector3f normal = new Vector3f(r).sub(p).cross(new Vector3f(s).sub(q));
            if (normal.dot(new Vector3f(p).add(q).add(r).add(s)) < 0) normal.negate();
            if (normal.lengthSquared() > 1e-12f) normal.normalize(); else normal.set(0, 0, 1);
            // Chalk builds up on the surfaces that face upwards
            float chalk = Math.max(0, normal.y) * .4f;
            int red = (int) (((rgb >> 16) & 255) * (1 - chalk) + 240 * chalk);
            int green = (int) (((rgb >> 8) & 255) * (1 - chalk) + 240 * chalk);
            int blue = (int) ((rgb & 255) * (1 - chalk) + 240 * chalk);
            for (Vector3f v : new Vector3f[]{p, q, r, s}) {
                out.vertex(entry.getPositionMatrix(), v.x, v.y, v.z)
                        .color(red, green, blue, 255)
                        .texture(v.x + .5f, v.y + .5f)
                        .overlay(overlay)
                        .light(light)
                        .normal(entry.getNormalMatrix(), normal.x, normal.y, normal.z)
                        .next();
            }
        }

        void box(float x, float y, float X, float Y, float z, int rgb) {
            Vector3f a = new Vector3f(x, y, z), b = new Vector3f(X, y, z), c = new Vector3f(X, Y, z), d = new Vector3f(x, Y, z);
            Vector3f e = new Vector3f(x, y, 0), f = new Vector3f(X, y, 0), g = new Vector3f(X, Y, 0), h = new Vector3f(x, Y, 0);
            quad(a, b, c, d, rgb);
            quad(e, f, b, a, rgb);
            quad(d, c, g, h, rgb);
            quad(e, a, d, h, rgb);
            quad(b, f, g, c, rgb);
        }
    }
}
