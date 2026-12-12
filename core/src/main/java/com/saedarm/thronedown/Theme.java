package com.saedarm.thronedown;

import com.badlogic.gdx.graphics.Color;

/** Palette #18 Endesga 32 + type scale. No colour literals anywhere else in the UI. */
public final class Theme {
    public static final Color BG = Color.valueOf("181425ff");
    public static final Color SURFACE = Color.valueOf("262B44ff");
    public static final Color PRIMARY = Color.valueOf("0099DBff");
    public static final Color SECONDARY = Color.valueOf("F77622ff");
    public static final Color ACCENT = Color.valueOf("FEE761ff");
    public static final Color TEXT = Color.valueOf("FFFFFFff");
    public static final Color MUTED = Color.valueOf("C0CBDCff");
    public static final Color DANGER = Color.valueOf("E43B44ff");
    public static final Color SUCCESS = Color.valueOf("63C74Dff");
    public static final Color ON_PRIMARY = Color.valueOf("181425ff");
    public static final Color TRAIL = Color.valueOf("F5B7BCff");
    public static final Color PAD_A = Color.valueOf("6BCB5Bff"), PAD_B = Color.valueOf("E8574Fff"), PAD_X = Color.valueOf("4F8FE8ff"), PAD_Y = Color.valueOf("F2C94Cff");

    // type scale (px at 1080p)
    public static final int LOGO = 128, H1 = 56, H2 = 40, BUTTON = 32, HERO = 36, BODY = 26, CAPTION = 22;
    // layout (8 px grid)
    public static final float MARGIN_X = 96, MARGIN_Y = 64, ROW_H = 64, HERO_H = 88, GAP = 8, GROUP = 32, PERF = 64;
    public static final float FOCUS_ROT = -1f;   // the toilet-paper strip is a little crooked
}
