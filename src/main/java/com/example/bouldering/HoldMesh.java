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
            // One bolt at each end of the top rail, which is flat
            for (float x : new float[]{-a * .75f, a * .75f}) {
                Vector3f[][] rail = {
                        {new Vector3f(x - .05f, b * .45f, d), new Vector3f(x + .05f, b * .45f, d)},
                        {new Vector3f(x - .05f, b, d), new Vector3f(x + .05f, b, d)}};
                bolt(pen, rail, x, b * .72f, rgb);
            }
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
        // Bolts sit in a shallow recess and take their tint from the hold
        if (type != HoldType.FOOT) {
            float y = switch (type) {
                case JUG -> -b * .4f;
                case POCKET -> -b * .66f;
                case PYRAMID -> -b * .35f;
                default -> 0;
            };
            bolt(pen, p, 0, y, rgb);
        }
    }

    private static void bolt(Pen pen, Vector3f[][] mesh, float x, float y, int rgb) {
        int metal = mix(rgb, 0x55585C, .55f);
        disc(pen, mesh, x, y, .022f, 12, .001f, shade(rgb, .72f));
        disc(pen, mesh, x, y, .015f, 12, .002f, metal);
        disc(pen, mesh, x, y, .007f, 6, .003f, shade(metal, .45f));
    }

    /** A circle that follows the surface of the hold. */
    private static void disc(Pen pen, Vector3f[][] mesh, float x, float y, float radius, int sides, float lift, int rgb) {
        Vector3f middle = new Vector3f(x, y, height(mesh, x, y) + lift);
        Vector3f[] rim = new Vector3f[sides];
        for (int i = 0; i < sides; i++) {
            float px = x + radius * (float) Math.cos(2 * Math.PI * i / sides);
            float py = y + radius * (float) Math.sin(2 * Math.PI * i / sides);
            rim[i] = new Vector3f(px, py, height(mesh, px, py) + lift);
        }
        for (int i = 0; i < sides; i++) pen.quad(middle, rim[i], rim[(i + 1) % sides], middle, rgb);
    }

    /** How far the front of the hold is from the wall at this point. */
    private static float height(Vector3f[][] mesh, float x, float y) {
        float best = 0;
        for (int r = 0; r + 1 < mesh.length; r++) {
            for (int s = 0; s < mesh[r].length; s++) {
                int n = (s + 1) % mesh[r].length;
                best = Math.max(best, heightIn(mesh[r][s], mesh[r][n], mesh[r + 1][n], x, y));
                best = Math.max(best, heightIn(mesh[r][s], mesh[r + 1][n], mesh[r + 1][s], x, y));
            }
        }
        return best;
    }

    private static float heightIn(Vector3f a, Vector3f b, Vector3f c, float x, float y) {
        float area = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
        if (Math.abs(area) < 1e-9f) return 0;
        float i = ((b.y - c.y) * (x - c.x) + (c.x - b.x) * (y - c.y)) / area;
        float j = ((c.y - a.y) * (x - c.x) + (a.x - c.x) * (y - c.y)) / area;
        float k = 1 - i - j;
        if (i < -1e-4f || j < -1e-4f || k < -1e-4f) return 0;
        return i * a.z + j * b.z + k * c.z;
    }

    public static void hole(int wall, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        Pen pen = new Pen(consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), matrices.peek(), light, overlay);
        flat(pen, .017f, .001f, shade(wall, .78f));
        flat(pen, .010f, .002f, shade(wall, .4f));
    }

    private static void flat(Pen pen, float radius, float z, int rgb) {
        Vector3f middle = new Vector3f(0, 0, z);
        for (int i = 0; i < 10; i++) {
            double one = 2 * Math.PI * i / 10, two = 2 * Math.PI * (i + 1) / 10;
            pen.quad(middle, new Vector3f(radius * (float) Math.cos(one), radius * (float) Math.sin(one), z),
                    new Vector3f(radius * (float) Math.cos(two), radius * (float) Math.sin(two), z), middle, rgb);
        }
    }

    private static int mix(int from, int to, float f) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) (((from >> shift) & 255) * (1 - f) + ((to >> shift) & 255) * f) << shift;
        }
        return out;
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
