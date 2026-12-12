package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectFloatMap;
import com.badlogic.gdx.utils.ObjectMap;

/**
 * Immediate-mode UI in Sam's house style: if (ui.row(...)) { ... }.
 * Focus, states, motion, sounds, keyboard + mouse + gamepad all live here. Everything draws through one SpriteBatch.
 */
public final class Ui implements Disposable {
    /** UI input for one frame. Filled by the screen from keys, mouse and pad. */
    public static final class In {
        public boolean up, down, left, right, confirm, back, tabPrev, tabNext, secondary, click, mouseMoved, pad, shift;
        public float mx, my;
        void clear() { up = down = left = right = confirm = back = tabPrev = tabNext = secondary = click = mouseMoved = false; }
    }
    public final In in = new In();
    public final SpriteBatch batch;
    public final TextureRegion white;
    public BitmapFont logo, h1, h2, hero, button, body, caption, dispSmall;
    private float fontScale = 1; private int bucket = -1;
    public final GlyphLayout gl = new GlyphLayout();
    public Sfx sfx;
    public float W = 1920, H = 1080, dt;

    static final class Rect { String id; float x, y, w, h; }
    private final Array<Rect> cur = new Array<>(), prev = new Array<>();
    private final Array<Rect> pool = new Array<>();
    private final ObjectMap<String, String> focus = new ObjectMap<>();
    private final ObjectFloatMap<String> anim = new ObjectFloatMap<>();
    private String screen = "";
    public boolean inert;              // draw widgets without registering them (screen under a modal)
    private String activated;          // id confirmed this frame
    private float flashT; private String flashId;
    private String lastFocus;

    public Ui(SpriteBatch batch) {
        this.batch = batch;
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888); pm.setColor(Color.WHITE); pm.fill();
        white = new TextureRegion(new Texture(pm)); pm.dispose();
    }

    public void fonts(int backBufferHeight, float uiScale) {
        int b = Math.round(backBufferHeight * uiScale);
        if (b == bucket) return;
        bucket = b;
        fontScale = backBufferHeight / 1080f * uiScale;
        if (logo != null) { logo.dispose(); h1.dispose(); h2.dispose(); hero.dispose(); button.dispose(); body.dispose(); caption.dispose(); dispSmall.dispose(); }
        logo = font("fonts/Silkscreen-Bold.ttf", Theme.LOGO, 8); h1 = font("fonts/Silkscreen-Bold.ttf", Theme.H1, 6); h2 = font("fonts/Silkscreen-Bold.ttf", Theme.H2, 4);
        hero = font("fonts/Silkscreen-Bold.ttf", Theme.HERO, 0); dispSmall = font("fonts/Silkscreen-Bold.ttf", 24, 0);
        button = font("fonts/PixelifySans.ttf", Theme.BUTTON, 0); body = font("fonts/PixelifySans.ttf", Theme.BODY, 0); caption = font("fonts/PixelifySans.ttf", Theme.CAPTION, 0);
    }
    private BitmapFont font(String path, int size, int shadow) {
        FileHandle f = Gdx.files.internal(path); if (!f.exists()) f = Gdx.files.classpath(path);
        FreeTypeFontGenerator g = new FreeTypeFontGenerator(f);
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = Math.max(8, Math.round(size * fontScale));
        p.minFilter = p.magFilter = Texture.TextureFilter.Linear;
        if (shadow > 0) { p.shadowOffsetX = p.shadowOffsetY = Math.max(1, Math.round(shadow * fontScale)); p.shadowColor = Color.BLACK; }
        p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "·×–—…’“”";
        BitmapFont bf = g.generateFont(p); g.dispose();
        bf.getData().setScale(1f / fontScale); bf.setUseIntegerPositions(false);
        return bf;
    }

    // ------------------------------------------------------------------ frame
    public void begin(String screenId, float dt) {
        this.dt = dt;
        if (!screenId.equals(screen)) { screen = screenId; }
        activated = null;
        String f = focus.get(screen);
        // keep focus valid
        if (prev.size > 0 && (f == null || !has(prev, f))) { f = prev.first().id; focus.put(screen, f); }
        if (prev.size > 0 && (in.up || in.down)) {
            int i = indexOf(prev, f);
            i = (i + (in.down ? 1 : -1) + prev.size) % prev.size;
            f = prev.get(i).id; focus.put(screen, f); sfx("ui_move");
        }
        if (in.mouseMoved || in.click) for (Rect r : prev) if (in.mx >= r.x && in.mx <= r.x + r.w && in.my >= r.y && in.my <= r.y + r.h) {
            if (!r.id.equals(f)) { f = r.id; focus.put(screen, f); sfx("ui_move"); }
            if (in.click) activated = r.id;
        }
        if (in.confirm && f != null) activated = f;
        if (activated != null) { flashId = activated; flashT = .15f; }
        flashT = Math.max(0, flashT - dt);
        if (f != null && !f.equals(lastFocus)) lastFocus = f;
        batch.begin();
    }
    public void end() {
        batch.end();
        pool.addAll(prev); prev.clear(); prev.addAll(cur); cur.clear();
        in.clear();
    }
    private static boolean has(Array<Rect> a, String id) { for (Rect r : a) if (r.id.equals(id)) return true; return false; }
    private static int indexOf(Array<Rect> a, String id) { for (int i = 0; i < a.size; i++) if (a.get(i).id.equals(id)) return i; return 0; }
    public boolean focused(String id) { return id.equals(focus.get(screen)) && !inert; }
    public void setFocus(String id) { focus.put(screen, id); }
    private void reg(String id, float x, float y, float w, float h) {
        if (inert) return;
        Rect r = pool.size > 0 ? pool.pop() : new Rect(); r.id = id; r.x = x; r.y = y; r.w = w; r.h = h; cur.add(r);
    }
    float ease(String id, boolean on, float inDur, float outDur) {
        float a = anim.get(id, 0), target = on ? 1 : 0, dur = on ? inDur : outDur;
        a += (target - a) * (1 - (float) Math.pow(0.001, dt / dur));
        anim.put(id, a); return a;
    }
    public void sfx(String n) { if (sfx != null) sfx.play(n); }

    // ------------------------------------------------------------------ primitives
    public void rect(float x, float y, float w, float h, Color c) { batch.setColor(c); batch.draw(white, x, y, w, h); }
    public void rect(float x, float y, float w, float h, Color c, float a) { batch.setColor(c.r, c.g, c.b, c.a * a); batch.draw(white, x, y, w, h); }
    public void rectRot(float x, float y, float w, float h, float rot, Color c) { batch.setColor(c); batch.draw(white, x, y, 0, h / 2, w, h, 1, 1, rot); }
    public void panel(float x, float y, float w, float h, float alpha) {
        for (int i = 0; i < 3; i++) rect(x - i * 2, y - 8 - i * 2, w + i * 4, h + i * 2, Color.BLACK, .16f);   // drop shadow
        rect(x, y, w, h, Theme.SURFACE, alpha);
        rect(x, y + h - 2, w, 2, Color.WHITE, .1f);                                                          // light from above
    }
    public float text(BitmapFont f, CharSequence s, float x, float y, Color c, int align) {
        gl.setText(f, s);
        float ox = align == 1 ? -gl.width / 2 : align == 2 ? -gl.width : 0;
        f.setColor(c); f.draw(batch, s, x + ox, y + gl.height / 2);
        return gl.width;
    }
    public float text(BitmapFont f, CharSequence s, float x, float y, Color c, int align, float alpha) {
        Color t = tmpC.set(c); t.a *= alpha; return text(f, s, x, y, t, align);
    }
    private final Color tmpC = new Color();
    /** wrapped text, top-left at (x, y); returns height used */
    public float wrap(BitmapFont f, String s, float x, float y, float w, Color c) {
        f.setColor(c); gl.setText(f, s, c, w, com.badlogic.gdx.utils.Align.left, true); f.draw(batch, gl, x, y); return gl.height;
    }
    public float width(BitmapFont f, CharSequence s) { gl.setText(f, s); return gl.width; }

    /** the signature: a crooked, perforated strip of toilet paper behind the focused thing */
    public void tpStrip(float x, float y, float w, float h, Color fill, float a) {
        float rot = Theme.FOCUS_ROT * a;
        for (int i = 0; i < 3; i++) rectRot(x, y - 8 - i, w, h, rot, tmpC.set(0, 0, 0, .15f * a));
        rectRot(x, y, w, h, rot, tmpC.set(fill.r, fill.g, fill.b, a));
        float s = MathUtils.sinDeg(rot);
        for (float px = Theme.PERF; px < w - 4; px += Theme.PERF) rectRot(x + px, y + px * s, 2, h, rot, tmpC.set(Theme.BG.r, Theme.BG.g, Theme.BG.b, .28f * a));
        // torn end
        for (int k = 0; k < 2; k++) rectRot(x + w + 4 + k * 8, y + (w + 4 + k * 8) * s, 4, h, rot, tmpC.set(fill.r, fill.g, fill.b, a));
        rect(x - 24, y, 8, h, Theme.ACCENT, a);
    }

    // ------------------------------------------------------------------ widgets
    public static final int S_PLAIN = 0, S_HERO = 1, S_QUIT = 2, S_DANGER = 3, S_GHOST = 4, S_DISABLED = 5;

    /** list row / button. returns true when activated. */
    public boolean row(String id, String label, String sub, float x, float y, float w, float h, int style) {
        reg(id, x, y, w, h);
        boolean f = focused(id);
        float a = ease(id, f, .09f, .12f);
        boolean hero = style == S_HERO;
        if (hero) rect(x, y, w, h, Theme.PRIMARY, 1 - a);
        if (style == S_DANGER) rect(x, y, w, h, Theme.DANGER);
        if (style == S_GHOST && a < .5f) { rect(x, y, w, 2, Theme.MUTED); rect(x, y + h - 2, w, 2, Theme.MUTED); rect(x, y, 2, h, Theme.MUTED); rect(x + w - 2, y, 2, h, Theme.MUTED); }
        if (a > .01f) tpStrip(x + 6 * a, y, w * (1 + .03f * a), h, hero ? Theme.PRIMARY : style == S_DANGER ? Theme.DANGER : Theme.TEXT, a);
        Color c = f ? (style == S_DANGER ? Theme.TEXT : Theme.ON_PRIMARY) : hero ? Theme.ON_PRIMARY : style == S_QUIT || style == S_DISABLED ? Theme.MUTED : Theme.TEXT;
        float alpha = style == S_DISABLED ? .5f : 1;
        BitmapFont font = hero || style == S_DANGER ? this.hero : button;
        boolean centre = style == S_GHOST || style == S_DANGER;
        text(font, label, centre ? x + w / 2 : x + 32 + 6 * a, y + h / 2, c, centre ? 1 : 0, alpha);
        if (sub != null) text(caption, sub, x + w - 32, y + h / 2, f || hero ? Theme.ON_PRIMARY : Theme.MUTED, 2, f || hero ? .75f : 1);
        if (flashT > 0 && id.equals(flashId)) rect(x, y, w, h, Theme.ACCENT, flashT / .15f * .35f);
        boolean act = id.equals(activated) && !inert;
        if (act) { if (style == S_DISABLED) sfx("ui_error"); else sfx("ui_select"); }
        return act && style != S_DISABLED;
    }

    /** register a row that is scrolled out of view, so keyboard/pad focus can still reach it */
    public void skip(String id) { reg(id, -9999, -9999, 1, 1); }

    public boolean tab(String id, String label, boolean on, float x, float y, float h) {
        float w = width(on ? hero : button, label) + 64;
        if (on) { rect(x, y, w, h, Theme.PRIMARY); text(dispSmall, label.toUpperCase(), x + w / 2, y + h / 2, Theme.ON_PRIMARY, 1); }
        else text(button, label, x + w / 2, y + h / 2, Theme.MUTED, 1);
        return false;
    }
    public float tabsWidth;
    /** tab row with Q/E glyphs; returns the new tab index */
    public int tabs(String[] names, int sel, float x, float y) {
        if (in.tabPrev) { sel = (sel - 1 + names.length) % names.length; sfx("ui_toggle"); }
        if (in.tabNext) { sel = (sel + 1) % names.length; sfx("ui_toggle"); }
        float cx = x;
        cx += glyph(in.pad ? "LB" : "Q", cx, y + 8, Theme.MUTED) + 8;
        for (int i = 0; i < names.length; i++) {
            float w = width(i == sel ? hero : button, names[i]) + 64;
            boolean hover = in.click && in.mx >= cx && in.mx <= cx + w && in.my >= y && in.my <= y + 56;
            if (hover && i != sel) { sel = i; sfx("ui_toggle"); }
            tab("tab" + i, names[i], i == sel, cx, y, 56); cx += w + 8;
        }
        cx += glyph(in.pad ? "RB" : "E", cx, y + 8, Theme.MUTED) + 8;
        tabsWidth = cx - x;
        return sel;
    }

    /** settings row with a left/right value. returns -1, 0 or +1 for the change requested */
    public int valueRow(String id, String label, float x, float y, float w) {
        reg(id, x, y, w, 72);
        boolean f = focused(id);
        float a = ease(id, f, .09f, .12f);
        if (a > .01f) tpStrip(x + 6 * a, y, w, 72, Theme.TEXT, a);
        text(button, label, x + 32 + 6 * a, y + 36, f ? Theme.ON_PRIMARY : Theme.TEXT, 0);
        int d = 0;
        if (f && in.left) d = -1; if (f && in.right) d = 1;
        if (id.equals(activated)) d = 1;
        if (d != 0) sfx("ui_slider");
        return d;
    }
    public void stepperValue(String id, String value, float x, float y, float w) {
        boolean f = focused(id); Color c = f ? Theme.ON_PRIMARY : Theme.TEXT;
        float right = x + w - 32;
        text(dispSmall, ">", right, y + 36, f ? Theme.ON_PRIMARY : Theme.MUTED, 2);
        float vw = width(button, value);
        text(button, value, right - 40, y + 36, c, 2);
        text(dispSmall, "<", right - 40 - vw - 24, y + 36, f ? Theme.ON_PRIMARY : Theme.MUTED, 2);
    }
    public void sliderValue(String id, float v, float x, float y, float w) {
        boolean f = focused(id);
        float right = x + w - 32;
        text(button, Math.round(v * 100) + "%", right, y + 36, f ? Theme.ON_PRIMARY : Theme.TEXT, 2);
        float sx = right - 104 - 320;
        rect(sx, y + 28, 320, 16, Theme.BG); rect(sx, y + 28, 320 * v, 16, Theme.SECONDARY); rect(sx + 320 * v - 8, y + 20, 16, 32, Theme.TEXT);
    }
    public void toggleValue(String id, boolean on, float x, float y, float w) {
        float right = x + w - 32;
        rect(right - 88, y + 16, 88, 40, on ? Theme.SUCCESS : Theme.BG);
        rect(right - 88 + (on ? 52 : 4), y + 20, 32, 32, Theme.TEXT);
    }

    /** pad/key glyph; returns its width */
    public float glyph(String key, float x, float y, Color c) {
        float w = Math.max(40, width(dispSmall, key) + 16);
        rect(x, y, w, 40, c);
        text(dispSmall, key, x + w / 2, y + 20, Theme.ON_PRIMARY, 1);
        return w;
    }
    Color padColor(String k) { switch (k) { case "A": return Theme.PAD_A; case "B": return Theme.PAD_B; case "X": return Theme.PAD_X; case "Y": return Theme.PAD_Y; default: return Theme.MUTED; } }
    /** bottom-right prompt bar: pairs of (pad key, keyboard key, label) */
    public void prompts(String... t) {
        float w = 48; for (int i = 0; i < t.length; i += 3) w += Math.max(40, width(dispSmall, in.pad ? t[i] : t[i + 1]) + 16) + 12 + width(body, t[i + 2]) + 40;
        float x = W - Theme.MARGIN_X - w, y = Theme.MARGIN_Y;
        rect(x, y, w, 64, Theme.BG, .85f);
        x += 24;
        for (int i = 0; i < t.length; i += 3) {
            String k = in.pad ? t[i] : t[i + 1];
            x += glyph(k, x, y + 12, in.pad ? padColor(k) : Theme.MUTED) + 12;
            x += text(body, t[i + 2], x, y + 32, Theme.MUTED, 0) + 40;
        }
    }

    // ------------------------------------------------------------------ toasts
    final Array<String> toasts = new Array<>(); final Array<float[]> toastT = new Array<>();
    public void toast(String s, int kind) {
        if (toasts.size >= 3) { toasts.removeIndex(toasts.size - 1); toastT.removeIndex(toastT.size - 1); }
        toasts.insert(0, s); toastT.insert(0, new float[]{0, kind});
    }
    public void drawToasts(float topY) {
        for (int i = 0; i < toasts.size; i++) {
            float[] t = toastT.get(i); t[0] += dt;
            if (t[0] > 3.05f) { toasts.removeIndex(i); toastT.removeIndex(i); i--; continue; }
            float in = Math.min(1, t[0] / .2f), out = t[0] > 2.8f ? 1 - (t[0] - 2.8f) / .25f : 1;
            float slide = (1 - (float) Math.pow(1 - in, 3)) * out;
            float w = 520, x = W - Theme.MARGIN_X - w + (1 - slide) * 80, y = topY - (i + 1) * 80;
            rect(x, y, w, 64, Theme.SURFACE, .92f * out);
            rect(x, y, 8, 64, t[1] == 1 ? Theme.DANGER : t[1] == 2 ? Theme.ACCENT : Theme.SUCCESS, out);
            text(body, toasts.get(i), x + 32, y + 32, Theme.TEXT, 0, out);
        }
    }

    @Override public void dispose() { white.getTexture().dispose(); if (logo != null) { logo.dispose(); h1.dispose(); h2.dispose(); hero.dispose(); button.dispose(); body.dispose(); caption.dispose(); dispSmall.dispose(); } }
}
