package com.example.bouldering;

import net.minecraft.util.DyeColor;

/** Size is width, height and depth in blocks. */
public enum HoldType {
    JUG("jug_hold", DyeColor.RED, .42f, .28f, .20f),
    CRIMP("crimp_hold", DyeColor.BLUE, .30f, .11f, .08f),
    SLOPER("sloper_hold", DyeColor.YELLOW, .42f, .38f, .16f),
    POCKET("pocket_hold", DyeColor.LIME, .32f, .30f, .13f),
    PINCH("pinch_hold", DyeColor.PURPLE, .18f, .44f, .18f),
    FOOT("foot_chip", DyeColor.BLACK, .14f, .10f, .06f),
    HANGBOARD("hangboard", DyeColor.BROWN, .94f, .36f, .14f),
    PYRAMID("pyramid_volume", DyeColor.LIGHT_GRAY, .95f, .95f, .40f),
    DOME("dome_volume", DyeColor.PINK, .90f, .90f, .36f),
    BARREL("barrel_volume", DyeColor.MAGENTA, .95f, .65f, .34f);

    public final String id;
    public final DyeColor color;
    public final float w, h, d;

    HoldType(String id, DyeColor color, float w, float h, float d) {
        this.id = id; this.color = color; this.w = w; this.h = h; this.d = d;
    }
}
