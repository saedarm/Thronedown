package com.saedarm.thronedown;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Game.*;
import com.saedarm.thronedown.Items.*;

import java.util.ArrayList;

/** In-game HUD built to hud.png: corners only, plates behind text, centre kept clear. */
public final class Hud {
    final ThroneDown td; final Ui ui;
    float trailHp = 100, hpFlash, hurtDirT, hurtX, hurtZ, bannerT; String banner = ""; Color bannerCol = Theme.TEXT;
    final ArrayList<float[]> nums = new ArrayList<>(); final ArrayList<String> numText = new ArrayList<>();
    final Vector3 v = new Vector3();
    Hud(ThroneDown td) { this.td = td; this.ui = td.ui; }

    void number(float x, float y, float z, String t, boolean crit) { if (nums.size() > 24) { nums.remove(0); numText.remove(0); } nums.add(new float[]{x, y, z, 0, crit ? 1 : 0}); numText.add(t); }
    void banner(String s, Color c) { banner = s; bannerT = 3f; bannerCol = c; }
    void hurt(float x, float z) { hurtDirT = .6f; hurtX = x; hurtZ = z; hpFlash = .08f; }

    String objective() {
        Game g = td.game;
        if (g.mode == Game.Mode.FALL) return "Fall";
        if (g.mode == Game.Mode.RIDE) return g.rideKind == 0 ? "Ride the mine cart" : "Cross the lightning sea";
        if (g.layer == Layer.CORE && g.bossDead) return "Sit on the Golden Throne";
        if (g.holeOpen) return "Jump in the hole";
        return "Find the way down";
    }
    String objectiveSub() {
        Game g = td.game;
        if (g.mode == Game.Mode.FALL) return "WASD to steer, Shift to dive";
        if (g.mode == Game.Mode.RIDE) return g.rideKind == 0 ? "A/D lanes · Space jumps beams and gaps" : "A/D steer · Ctrl paddle · avoid yellow circles";
        if (g.holeOpen || g.bossDead) return "Where the boss was";
        return "Defeat " + g.layer.boss.label;
    }
    String objectiveLong() {
        Game g = td.game;
        if (g.mode != Game.Mode.PLAY) return objectiveSub();
        if (g.bossDead) return objectiveSub() + ". Check the map (M) if you lost track.";
        return g.layer.boss.label + " is sitting on the only way out of " + g.layer.label + ". Rest at camp toilets to save, heal and craft. Yellow beams are weapons.";
    }

    void draw(PerspectiveCamera cam, int bw, int bh) {
        Game g = td.game; Player p = g.p; float W = ui.W, H = ui.H, dt = ui.dt;
        ui.inert = true;
        // ---- top-left objective
        ui.rect(Theme.MARGIN_X, H - 64 - 126, 560, 126, Theme.SURFACE, .62f);
        String where = g.mode == Game.Mode.FALL ? "FALLING" : g.mode == Game.Mode.RIDE ? (g.rideKind == 0 ? "THE OLD MINE LINE" : "THE LIGHTNING SEA") : g.layer.label.toUpperCase();
        if (g.mode == Game.Mode.PLAY) where += "  ·  " + g.terrain.biomeAt(p.x, p.z).label.toUpperCase();
        ui.text(ui.caption, where, Theme.MARGIN_X + 24, H - 64 - 28, Theme.MUTED, 0);
        ui.text(ui.caption, String.format("%,d m", g.depthMeters()), Theme.MARGIN_X + 536, H - 64 - 28, Theme.MUTED, 2);
        ui.text(ui.dispSmall, objective().toUpperCase(), Theme.MARGIN_X + 24, H - 64 - 64, Theme.TEXT, 0);
        ui.text(ui.caption, objectiveSub(), Theme.MARGIN_X + 24, H - 64 - 98, Theme.MUTED, 0);
        if (g.mode == Game.Mode.PLAY) compass(g);
        ui.drawToasts(H - 152);
        // ---- boss
        Mob boss = g.boss;
        if (g.mode == Game.Mode.PLAY && boss != null && boss.alerted && !g.bossDead) {
            ui.text(ui.h2, boss.def.label.toUpperCase(), W / 2, H - 196, Theme.TEXT, 1);
            ui.rect(W / 2 - 402, H - 238, 804, 24, Color.BLACK, .6f);
            ui.rect(W / 2 - 400, H - 236, 800, 20, Theme.BG); ui.rect(W / 2 - 400, H - 236, 800 * boss.hpFrac(), 20, Theme.DANGER);
        }
        // ---- transit progress
        if (g.mode == Game.Mode.FALL || g.mode == Game.Mode.RIDE) {
            ui.rect(W / 2 - 300, H - 160, 600, 12, Theme.BG); ui.rect(W / 2 - 300, H - 160, 600 * g.fallDepth / g.fallLen, 12, Theme.SECONDARY);
            if (g.modeT < 6) ui.text(ui.body, g.mode == Game.Mode.FALL ? (g.firstFall ? "Steer with WASD. Dodge the rocks. Grab the snacks." : "Down we go.") : objectiveSub(), W / 2, H - 200, Theme.TEXT, 1);
        }
        // ---- crosshair + lock
        if (g.mode == Game.Mode.PLAY) {
            float a = td.in.aiming ? 1 : .55f;
            ui.rect(W / 2 - 1, H / 2 - 8, 2, 16, Theme.TEXT, a); ui.rect(W / 2 - 8, H / 2 - 1, 16, 2, Theme.TEXT, a);
            Mob lock = g.lockTarget();
            if (lock != null) {
                v.set(lock.x, lock.y + lock.height() * .5f, lock.z); cam.project(v, 0, 0, bw, bh);
                if (v.z < 1) { float sx = v.x * W / bw, sy = v.y * H / bh, s = 48 + lock.radius() * 20; dashed(sx - s, sy - s, s * 2, s * 2); }
                ui.text(ui.caption, lock.name(), W / 2, H / 2 - 160, Theme.ACCENT, 1);
            }
        }
        // ---- damage numbers
        for (int i = nums.size() - 1; i >= 0; i--) {
            float[] n = nums.get(i); n[3] += dt; n[1] += dt * 1.2f;
            if (n[3] > .9f) { nums.remove(i); numText.remove(i); continue; }
            v.set(n[0], n[1], n[2]); cam.project(v, 0, 0, bw, bh);
            if (v.z > 1) continue;
            float pop = n[3] < .15f ? 1.15f - n[3] : 1;
            ui.text(n[4] == 1 ? ui.h2 : ui.dispSmall, numText.get(i), v.x * W / bw, v.y * H / bh, n[4] == 1 ? Theme.ACCENT : Theme.TEXT, 1, 1 - n[3] / .9f * (pop > 1 ? 0 : 1));
        }
        // ---- damage direction
        if (hurtDirT > 0 && g.mode == Game.Mode.PLAY) {
            hurtDirT -= dt;
            float ang = Game.angDiff(MathUtils.atan2(hurtX - p.x, hurtZ - p.z), td.camYaw);
            float sx = MathUtils.clamp(W / 2 - MathUtils.sin(ang) * W, Theme.MARGIN_X, W - Theme.MARGIN_X - 16), sy = MathUtils.clamp(H / 2 + MathUtils.cos(ang) * H, Theme.MARGIN_Y, H - Theme.MARGIN_Y - 16);
            boolean vert = Math.abs(MathUtils.sin(ang)) > Math.abs(MathUtils.cos(ang));
            if (vert) for (int k = 0; k < 12; k++) ui.rect(sx, sy - 120 + k * 20, 16, 20, Theme.DANGER, hurtDirT / .6f * (1 - Math.abs(k - 5.5f) / 6f));
            else for (int k = 0; k < 12; k++) ui.rect(sx - 120 + k * 20, sy, 20, 16, Theme.DANGER, hurtDirT / .6f * (1 - Math.abs(k - 5.5f) / 6f));
        }
        // ---- health, stamina (bottom-left)
        float x = Theme.MARGIN_X, y = Theme.MARGIN_Y;
        ui.rect(x, y, 520, 112, Theme.SURFACE, .62f);
        ui.text(ui.caption, "DALE", x + 24, y + 84, Theme.MUTED, 0);
        ui.text(ui.caption, p.hp + " / " + Game.MAX_HP, x + 496, y + 84, Theme.MUTED, 2);
        trailHp = p.hp > trailHp ? p.hp : trailHp + (p.hp - trailHp) * Math.min(1, dt * 3);
        hpFlash = Math.max(0, hpFlash - dt);
        float segW = (472 - 12) / 4f;
        for (int s = 0; s < 4; s++) {
            float s0 = s * 25, sx = x + 24 + s * (segW + 4);
            ui.rect(sx, y + 40, segW, 24, Theme.BG);
            float tf = MathUtils.clamp((trailHp - s0) / 25f, 0, 1), hf = MathUtils.clamp((p.hp - s0) / 25f, 0, 1);
            ui.rect(sx, y + 40, segW * tf, 24, Theme.TRAIL);
            boolean low = p.hp < 25 && (int) (td.time * 4) % 2 == 0;
            ui.rect(sx, y + 40, segW * hf, 24, hpFlash > 0 ? Theme.TEXT : low ? Theme.TEXT : Theme.DANGER);
        }
        ui.rect(x + 24, y + 20, 472, 12, Theme.BG); ui.rect(x + 24, y + 20, 472 * p.stamina / Game.STAM_MAX, 12, Theme.SUCCESS);
        // quick brew + squares + buffs above it
        ui.rect(x, y + 120, 520, 56, Theme.SURFACE, .62f);
        Brew q = Brew.values()[p.quick];
        ui.rect(x + 16, y + 132, 32, 32, new Color((Art.brewColor(q) << 8) | 0xff));
        ui.text(ui.body, q.label + " ×" + p.brews[q.ordinal()], x + 60, y + 148, p.brews[q.ordinal()] > 0 ? Theme.TEXT : Theme.MUTED, 0);
        ui.text(ui.caption, td.usingPad() ? "[D-up]" : "[Z]", x + 330, y + 148, Theme.MUTED, 0);
        ui.text(ui.dispSmall, p.squares + " SQ", x + 504, y + 148, Theme.TEXT, 2);
        float bx = x;
        for (int b = 1; b < Items.BUFFS; b++) if (p.buff[b] > 0) {
            Brew br = null; for (Brew c : Brew.values()) if (c.buff == b) br = c;
            ui.rect(bx, y + 184, 120, 32, Theme.SURFACE, .62f); ui.rect(bx, y + 184, 6, 32, new Color((Art.brewColor(br) << 8) | 0xff));
            ui.text(ui.caption, br.label.split(" ")[0] + " " + (int) p.buff[b], bx + 14, y + 200, Theme.TEXT, 0); bx += 128;
        }
        // ---- weapons (bottom-right)
        float wx = W - Theme.MARGIN_X - 296 * 2 - 16;
        weaponSlot(wx, y, "MELEE", td.usingPad() ? "[RB]" : "[LMB]", p.melee, true, g);
        weaponSlot(wx + 312, y, "RANGED", td.usingPad() ? "[RT]" : "[RMB]", p.ranged, false, g);
        // ---- interact prompt
        String hint = g.interactHint();
        if (hint != null) {
            float tw = ui.width(ui.body, hint) + 96, hx = W / 2 - tw / 2;
            ui.rect(hx, H / 2 - 220, tw, 56, Theme.BG, .85f);
            ui.glyph(td.usingPad() ? "X" : "E", hx + 16, H / 2 - 212, td.usingPad() ? Theme.PAD_X : Theme.ACCENT);
            ui.text(ui.body, hint, hx + 72, H / 2 - 192, Theme.TEXT, 0);
        }
        // ---- banners, death
        if (bannerT > 0) { bannerT -= dt; ui.text(ui.h1, banner, W / 2, H * .7f, bannerCol, 1, Math.min(1, bannerT)); }
        if (g.mode == Game.Mode.DEAD) { ui.rect(0, H / 2 - 80, W, 160, Theme.BG, .75f); ui.text(ui.h1, "BACK TO THE LAST TOILET...", W / 2, H / 2, Theme.DANGER, 1); }
        ui.inert = false;
    }

    void weaponSlot(float x, float y, String kind, String key, Slot s, boolean melee, Game g) {
        boolean active = melee ? !td.in.aiming : td.in.aiming;
        ui.rect(x, y, 296, 112, Theme.SURFACE, .62f);
        if (active) { ui.rect(x, y, 296, 3, Theme.ACCENT); ui.rect(x, y + 109, 296, 3, Theme.ACCENT); ui.rect(x, y, 3, 112, Theme.ACCENT); ui.rect(x + 293, y, 3, 112, Theme.ACCENT); }
        ui.text(ui.caption, kind + "  " + key, x + 24, y + 84, Theme.MUTED, 0);
        if (s == null) { ui.text(ui.dispSmall, "-", x + 24, y + 50, Theme.MUTED, 0); return; }
        String name = s.w.label.toUpperCase() + (s.level > 0 ? " +" + s.level : "");
        ui.text(ui.width(ui.dispSmall, name) > 248 ? ui.caption : ui.dispSmall, name, x + 24, y + 50, Theme.TEXT, 0);
        if (melee) { if (s.w != Weapon.FISTS) { ui.text(ui.caption, s.dur + "/" + s.w.durability, x + 272, y + 84, Theme.MUTED, 2); ui.rect(x + 24, y + 20, 248, 8, Theme.BG); ui.rect(x + 24, y + 20, 248f * s.dur / s.w.durability, 8, Theme.SECONDARY); } }
        else {
            int am = g.p.ammo[s.w.ammo.ordinal()];
            ui.text(ui.dispSmall, "×" + am, x + 272, y + 84, am > 0 ? Theme.ACCENT : Theme.DANGER, 2);
            ui.rect(x + 24, y + 20, 248, 8, Theme.BG); ui.rect(x + 24, y + 20, 248 * Math.min(1, am / 20f), 8, Theme.PRIMARY);
        }
    }

    void compass(Game g) {
        float W = ui.W, H = ui.H, cw = 560, cx = W - Theme.MARGIN_X - cw, cy = H - 64 - 64;
        ui.rect(cx, cy, cw, 64, Theme.SURFACE, .8f);
        float yaw = td.camYaw;
        String[] dirs = {"N", "W", "S", "E"};   // +x is screen-left when facing +z, so it is west
        // world +z is "N" on the map; +x is "E"
        for (int i = 0; i < 4; i++) {
            float a = Game.angDiff(i * MathUtils.HALF_PI, yaw);
            if (Math.abs(a) > 1.4f) continue;
            float x = cx + cw / 2 - a / 1.4f * (cw / 2 - 24);
            ui.text(ui.dispSmall, dirs[i], x, cy + 32, i == 0 ? Theme.TEXT : Theme.MUTED, 1);
        }
        mark(g, cx, cy, cw, yaw, g.boss != null && !g.bossDead && MapView.seen(g, g.boss.x, g.boss.z) ? g.boss.x : Float.NaN, g.boss == null ? 0 : g.boss.z, Theme.DANGER);
        if (g.holeOpen) mark(g, cx, cy, cw, yaw, g.holeX, g.holeZ, Theme.SECONDARY);
        for (Toilet t : g.toilets) if (t.found) mark(g, cx, cy, cw, yaw, t.x, t.z, t.kind == Game.T_GOLDEN ? Theme.ACCENT : Theme.PRIMARY);
        for (Npc n : g.npcs) if (MapView.seen(g, n.x, n.z)) mark(g, cx, cy, cw, yaw, n.x, n.z, Theme.ACCENT);
    }
    void mark(Game g, float cx, float cy, float cw, float yaw, float x, float z, Color c) {
        if (Float.isNaN(x)) return;
        float a = Game.angDiff(MathUtils.atan2(x - g.p.x, z - g.p.z), yaw);
        if (Math.abs(a) > 1.4f) return;
        float d = (float) Math.sqrt(Game.dist2(x, z, g.p.x, g.p.z));
        float s = d < 30 ? 16 : 12;
        ui.rect(cx + cw / 2 - a / 1.4f * (cw / 2 - 24) - s / 2, cy + 44, s, s, c);
    }
    void dashed(float x, float y, float w, float h) {
        for (float i = 0; i < w; i += 16) { ui.rect(x + i, y, 8, 4, Theme.ACCENT); ui.rect(x + i, y + h - 4, 8, 4, Theme.ACCENT); }
        for (float i = 0; i < h; i += 16) { ui.rect(x, y + i, 4, 8, Theme.ACCENT); ui.rect(x + w - 4, y + i, 4, 8, Theme.ACCENT); }
    }
}
