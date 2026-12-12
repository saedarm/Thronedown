package com.saedarm.thronedown;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

/**
 * Opening cutscene: Dale on the toilet in his Centerville bathroom, the floor gives out, down he goes.
 * Also the ending (Dale on the Golden Throne). Everything is boxes from Art, camera is keyframed here.
 * cue() hands the screen one-shot sound cues by name.
 */
public final class Cutscene {
    public static final float LEN = 15.5f, END_LEN = 14f;
    public final boolean ending;
    public float t;
    private float lastT = -1;
    private final Matrix4 m = new Matrix4();
    private final Vector3 pos = new Vector3(), look = new Vector3();
    // collapse: tiles near the toilet fall at staggered times
    private static final int TW = 10, TD = 8;
    private final float[] tileDrop = new float[TW * TD], tileRot = new float[TW * TD];

    public Cutscene(boolean ending) {
        this.ending = ending;
        for (int i = 0; i < TW * TD; i++) {
            float x = -2.25f + (i % TW) * .5f, z = -2.0f + (i / TW) * .5f;
            float d = (float) Math.sqrt(x * x + (z + 1.2f) * (z + 1.2f));
            tileDrop[i] = d < 1.8f ? 7.2f + d * .7f + MathUtils.random(.25f) : 999;
            tileRot[i] = MathUtils.random(-200f, 200f);
        }
    }

    public boolean done() { return t >= (ending ? END_LEN : LEN); }
    public void update(float dt) { lastT = t; t += dt; }
    /** did time cross s this frame? */
    public boolean cue(float s) { return lastT < s && t >= s; }

    public String caption() {
        if (ending) {
            if (t > 1 && t < 5) return "The center of the earth. 6,371 km down.";
            if (t > 5.5f && t < 9.5f) return "DALE: ...finally. Some privacy.";
            return null;
        }
        if (t > .5f && t < 3.6f) return "Centerville, Ohio. 7:42 AM.";
        if (t > 4.2f && t < 6.2f) return "DALE: ...huh.";
        if (t > 6.4f && t < 8.2f) return "*ominous plumbing noises*";
        if (t > 9.0f && t < 11f) return "DALE: NOT NOOOOW";
        return null;
    }
    public boolean showTitle() { return !ending && t > 11.6f || ending && t > 10; }
    public float titleAlpha() { float s = ending ? 10 : 11.6f; return MathUtils.clamp((t - s) / 1.2f, 0, 1); }

    public float shake() {
        if (ending) return 0;
        if (t > 3 && t < 7) return (t - 3) / 4 * .5f;
        if (t > 7 && t < 9.5f) return 1f;
        return 0;
    }

    /** toilet + Dale height while dropping into the hole */
    float dropY() { float s = t - 8.6f; return s <= 0 ? 0 : -.5f * 22 * s * s; }

    public void camera(PerspectiveCamera cam) {
        if (ending) {
            float f = MathUtils.clamp(t / END_LEN, 0, 1);
            pos.set(MathUtils.sin(f * 2.4f) * 6, 2.2f + f * 2, MathUtils.cos(f * 2.4f) * 6); look.set(0, 1.4f, 0);
        } else if (t < 4.2f) {
            float f = Interpolation.pow2Out.apply(t / 4.2f);
            pos.set(1.7f - f * .5f, 1.7f - f * .2f, 2.4f - f * .9f); look.set(0, .95f, -1.1f);
        } else if (t < 6.3f) {
            float f = (t - 4.2f) / 2.1f;
            pos.set(.25f + f * .1f, 1.6f, -.05f - f * .15f); look.set(0, 1.5f, -1.2f);
        } else if (t < 8.6f) {
            float f = (t - 6.3f) / 2.3f;
            pos.set(1.6f - f * .3f, .3f + f * .2f, .7f); look.set(0, .25f, -1.1f);
        } else {
            float f = MathUtils.clamp((t - 8.6f) / 3f, 0, 1);
            pos.set(0, 3.0f + f * .5f, -.3f); look.set(0, -3, -1.2f);
        }
        cam.position.set(pos);
        cam.up.set(0, 1, 0);
        cam.lookAt(look);
        cam.near = .05f; cam.far = 80; cam.fieldOfView = 62;
        cam.update();
    }

    public void draw(Art a, float time) {
        if (ending) { drawEnding(a, time); return; }
        // floor tiles: white and porcelain-blue checker
        for (int i = 0; i < TW * TD; i++) {
            float x = -2.25f + (i % TW) * .5f, z = -2.0f + (i / TW) * .5f;
            float s = t - tileDrop[i];
            float y = s > 0 ? -.5f * 18 * s * s : 0;
            if (y < -30) continue;
            m.idt().translate(x, y - .05f, z);
            if (s > 0) m.rotate(Vector3.X, tileRot[i] * s).rotate(Vector3.Z, tileRot[i] * .7f * s);
            m.scale(.49f, .1f, .49f);
            a.box(((i % TW) + (i / TW)) % 2 == 0 ? Art.PORC : 0x9FC4E0, m, false);
        }
        // cracks spreading from the toilet
        if (t > 3.2f && t < 8.4f) {
            float g = MathUtils.clamp((t - 3.2f) / 3.5f, 0, 1);
            for (int k = 0; k < 7; k++) {
                float ang = k * 51 + 13;
                m.idt().translate(0, .01f, -1.2f).rotate(Vector3.Y, ang).translate(0, 0, .5f + g * .7f).scale(.04f, .02f, .2f + g * 1.4f);
                a.box(Art.BLACK, m, false);
            }
        }
        // the hole
        if (t > 7) { m.idt().translate(0, -.2f, -1.2f).scale(3.2f, .02f, 3.2f); a.box(0x050308, m, false); }
        // walls
        m.idt().translate(0, 1.4f, -2.3f).scale(5.2f, 2.8f, .1f); a.box(0xE4D2AA, m, false);
        m.idt().translate(-2.55f, 1.4f, -.3f).scale(.1f, 2.8f, 4f); a.box(0xD9C59A, m, false);
        m.idt().translate(2.55f, 1.4f, -.3f).scale(.1f, 2.8f, 4f); a.box(0xD9C59A, m, false);
        for (int k = 0; k < 10; k++) { m.idt().translate(-2.2f + k * .5f, 1.4f, -2.24f).scale(.08f, 2.8f, .02f); a.box(0xC9B48A, m, false); }
        m.idt().translate(0, .6f, -2.24f).scale(5.2f, .08f, .03f); a.box(0x8B9BB4, m, false);           // chair rail
        // window with morning light
        m.idt().translate(1.4f, 2.0f, -2.24f).scale(.9f, .7f, .03f); a.box(0xFEE761, m, true);
        m.idt().translate(1.4f, 2.0f, -2.22f).scale(.05f, .7f, .03f); a.box(Art.WHITE, m, false);
        // sink + mirror + toothbrush cup
        m.idt().translate(-1.5f, .45f, -1.95f).scale(.3f, .9f, .3f); a.box(Art.PORC, m, false);
        m.idt().translate(-1.5f, .95f, -1.9f).scale(.8f, .15f, .55f); a.box(Art.PORC, m, false);
        m.idt().translate(-1.5f, 1.75f, -2.22f).scale(.7f, .9f, .03f); a.box(0x9FC4E0, m, false);
        float cupFall = t > 4.5f ? Math.min(.95f, (t - 4.5f) * (t - 4.5f) * 4) : 0;
        m.idt().translate(-1.25f, 1.1f - cupFall, -1.8f).rotate(Vector3.Z, cupFall * 90).scale(.08f, .14f, .08f); a.box(Art.SLIPPER, m, false);
        // bathtub and shower curtain with rubber ducks
        m.idt().translate(1.8f, .3f, -.9f).scale(1.2f, .6f, 2.4f); a.box(Art.PORC, m, false);
        for (int k = 0; k < 8; k++) { m.idt().translate(1.2f, 1.4f, -2f + k * .3f).rotate(Vector3.Y, k % 2 * 10).scale(.03f, 1.8f, .3f); a.box(k % 2 == 0 ? 0x9FC4E0 : 0x8BB0D0, m, false); }
        for (int k = 0; k < 4; k++) { m.idt().translate(1.17f, 1.0f + (k % 2) * .5f, -1.8f + k * .5f).scale(.04f, .12f, .12f); a.box(Art.YELLOW, m, false); }
        // bathmat, towel, magazine rack
        if (t < 7.6f) { m.idt().translate(-1.1f, .01f, .3f).scale(.9f, .02f, .6f); a.box(Art.ROBE2, m, false); }
        m.idt().translate(-2.48f, 1.3f, -.8f).scale(.04f, .7f, .4f); a.box(Art.GREEN, m, false);
        // toilet + Dale
        float dy = dropY();
        if (dy > -60) {
            float tilt = t > 8.6f ? (t - 8.6f) * 60 : 0;
            a.toilet(0, dy, -1.45f, 0, false, false, false);
            float wob = t > 3 && t < 8.6f ? MathUtils.sin(time * 40) * .02f * shake() : 0;
            boolean flail = t > 8.6f;
            if (!flail) {
                a.dale(wob, dy + .02f, -1.45f + .3f, 0, Game.PState.SIT, 1, 1, 0, 0, 0, null, null, false, 0, true);
                // newspaper, lowered when he hears it
                float lower = t > 4.2f ? Math.min(1, (t - 4.2f) * 2) : 0;
                m.idt().translate(wob, 1.05f - lower * .35f + dy, -.85f).rotate(Vector3.X, -15 - lower * 50).scale(.75f, .5f, .02f);
                a.box(Art.WHITE, m, false);
                m.idt().translate(wob - .15f, 1.1f - lower * .35f + dy, -.84f).rotate(Vector3.X, -15 - lower * 50).scale(.3f, .1f, .02f);
                a.box(Art.GREY, m, false);
            } else {
                a.dale(0, dy + .02f, -1.15f, MathUtils.sin(tilt * .05f) * .4f, Game.PState.STAGGER, 1, 1, time * 6, 6, 0, null, null, false, 0, true);
                // newspaper flying off
                m.idt().translate(.6f, dy * .6f + 1.4f + (t - 8.6f) * 2, -.5f).rotate(Vector3.Z, (t - 8.6f) * 300).scale(.75f, .02f, .5f);
                a.box(Art.WHITE, m, false);
            }
        }
        // falling debris down the hole
        if (t > 7.5f) for (int k = 0; k < 20; k++) {
            float s = t - 7.5f - k * .08f; if (s < 0) continue;
            m.idt().translate(MathUtils.sin(k * 3.1f) * 1.2f, -.5f * 18 * s * s + .1f, -1.2f + MathUtils.cos(k * 1.7f) * 1.2f).rotate(Vector3.X, s * 300).scale(.15f, .15f, .15f);
            a.box(k % 3 == 0 ? Art.PORC : 0x6B4A30, m, false);
        }
    }

    void drawEnding(Art a, float time) {
        // a bright crystal room around the Golden Throne
        for (int k = 0; k < 24; k++) {
            float ang = k * 15;
            m.idt().translate(MathUtils.cosDeg(ang) * 7, 0, MathUtils.sinDeg(ang) * 7).rotate(Vector3.Z, (k % 3 - 1) * 12).translate(0, 1.5f + k % 4 * .5f, 0)
                    .scale(.5f, 3 + k % 4, .5f);
            a.box(k % 2 == 0 ? Art.CYAN : 0xFF77A8, m, true);
        }
        m.idt().translate(0, -.05f, 0).scale(16, .1f, 16); a.box(Art.PURPLE, m, false);
        a.toilet(0, 0, 0, 0, true, false, false);
        if (t > 3) a.dale(0, .02f, .3f, 0, Game.PState.SIT, 1, 1, 0, 0, 0, null, null, false, 0, true);
        else a.dale(0, 0, 3 - t, (float) Math.PI, Game.PState.IDLE, 0, 1, time * 5, 3, 0, Defs.Weapon.GOLDEN_PLUNGER, null, false, 0, false);
        if (t > 6) { m.idt().translate(0, 1.4f + (t - 6) * .3f, .8f).rotate(Vector3.Y, time * 90).scale(.2f, .25f, .2f); a.box(Art.WHITE, m, false); } // TP roll ascends
    }
}
