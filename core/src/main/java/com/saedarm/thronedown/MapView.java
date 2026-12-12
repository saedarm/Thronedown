package com.saedarm.thronedown;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.saedarm.thronedown.Game.*;
import com.saedarm.thronedown.Items.Biome;

/** Top-down map of the current layer, revealed as Dale walks around. Rebuilt each time it's opened (180x180 px). */
public final class MapView implements Disposable {
    private Texture tex;
    static final int S = Terrain.N - 1;

    public static int biomeColor(Biome b) {
        switch (b) {
            case MUSHROOM_FOREST: return 0x8B3A6B; case DIRT_CAVERN: return 0x6B4A30; case GLOW_GROTTO: return 0x2C6E8F; case BONE_FIELD: return 0xB09A7A;
            case JUNGLE: return 0x2E7A3A; case SWAMP: return 0x4A5E3A; case FLOATING_ISLES: return 0x5A8A4A; case DINO_NESTS: return 0x8A6A3A;
            case LAVA_FIELDS: return 0x5A2A2A; case BASALT_FOREST: return 0x2A2838; case ASH_DUNES: return 0x6E6A78; case RIB_GRAVEYARD: return 0x6A5A50;
            case CRYSTAL_GARDEN: return 0x5A3A7A; case GEODE_HOLLOWS: return 0x7A3A6A; case PORCELAIN_RUINS: return 0xA0B4CC; default: return 0x4A3A8A;
        }
    }

    public Texture texture() { return tex; }

    public void build(Game g) {
        Pixmap pm = new Pixmap(S, S, Pixmap.Format.RGBA8888);
        Terrain t = g.terrain;
        Color c = new Color();
        for (int j = 0; j < S; j++) for (int i = 0; i < S; i++) {
            int mi = i * Game.MAP_N / S, mj = j * Game.MAP_N / S;
            if (!g.mapSeen[mj * Game.MAP_N + mi]) { pm.drawPixel(S - 1 - i, S - 1 - j, Color.rgba8888(.09f, .08f, .14f, 1)); continue; }
            float h = t.at(i, j);
            c.set((biomeColor(t.biomeAtCell(i, j)) << 8) | 0xff);
            if (g.layer.liquid != 0 && h < g.layer.liquidY) c.set(g.layer.liquid == 1 ? 0x0099DBff : 0xF77622ff);
            float shade = MathUtils.clamp(.75f + h * .03f, .55f, 1.25f);
            float edge = Math.abs(t.at(Math.min(S, i + 1), j) - h) > 1.2f ? .7f : 1f;   // contour-ish cliff lines
            pm.drawPixel(S - 1 - i, S - 1 - j, Color.rgba8888(Math.min(1, c.r * shade * edge), Math.min(1, c.g * shade * edge), Math.min(1, c.b * shade * edge), 1));
        }
        if (tex != null) tex.dispose();
        tex = new Texture(pm); tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
    }

    /** draws the map into (x, y, size) and the markers on top. world +z is map up, world +x is map left (matches the camera). */
    public void draw(Ui ui, Game g, float x, float y, float size, float time) {
        if (tex == null) return;
        ui.batch.setColor(Color.WHITE);
        ui.batch.draw(tex, x, y, size, size);
        float k = size / (2 * Terrain.R);
        float mx = x + size; // mirrored x: screen x = mx - (wx + R) * k
        for (Toilet t : g.toilets) if (t.found) marker(ui, mx - (t.x + Terrain.R) * k, y + (t.z + Terrain.R) * k, t.kind == Game.T_GOLDEN ? Theme.ACCENT : Theme.PRIMARY, t == g.checkpoint ? 22 : 16);
        for (Npc n : g.npcs) if (seen(g, n.x, n.z)) marker(ui, mx - (n.x + Terrain.R) * k, y + (n.z + Terrain.R) * k, Theme.ACCENT, 14);
        if (g.boss != null && !g.bossDead && seen(g, g.boss.x, g.boss.z)) marker(ui, mx - (g.boss.x + Terrain.R) * k, y + (g.boss.z + Terrain.R) * k, Theme.DANGER, 26);
        if (g.holeOpen) marker(ui, mx - (g.holeX + Terrain.R) * k, y + (g.holeZ + Terrain.R) * k, Theme.SECONDARY, 26);
        // Dale: a blinking arrow-ish square
        float px = mx - (g.p.x + Terrain.R) * k, py = y + (g.p.z + Terrain.R) * k;
        if ((int) (time * 3) % 2 == 0) ui.rect(px - 10, py - 10, 20, 20, Theme.TEXT);
        ui.rect(px - 6, py - 6, 12, 12, Theme.SECONDARY);
        ui.rect(px - MathUtils.sin(g.p.yaw) * 16 - 3, py + MathUtils.cos(g.p.yaw) * 16 - 3, 6, 6, Theme.TEXT);
    }
    static boolean seen(Game g, float wx, float wz) {
        int i = (int) ((wx + Terrain.R) / (2 * Terrain.R) * Game.MAP_N), j = (int) ((wz + Terrain.R) / (2 * Terrain.R) * Game.MAP_N);
        return i >= 0 && j >= 0 && i < Game.MAP_N && j < Game.MAP_N && g.mapSeen[j * Game.MAP_N + i];
    }
    static void marker(Ui ui, float x, float y, Color c, float s) {
        ui.rect(x - s / 2 - 2, y - s / 2 - 2, s + 4, s + 4, Theme.BG);
        ui.rect(x - s / 2, y - s / 2, s, s, c);
    }
    @Override public void dispose() { if (tex != null) tex.dispose(); }
}
