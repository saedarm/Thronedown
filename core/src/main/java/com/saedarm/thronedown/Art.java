package com.saedarm.thronedown;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;
import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Game.*;

import java.util.Random;

/**
 * Every model in the game, built in code from coloured boxes (the "pixel" placeholder look).
 * Per-colour cube models with instance pools that reset each frame, so drawing allocates nothing.
 * Characters are posed procedurally (limb angles from state + time). ModelSwap can replace any of them with a Blender .glb.
 */
public final class Art implements Disposable {
    // ---- palette (Endesga 32 flavoured)
    public static final int WHITE = 0xFFFFFF, PORC = 0xF4F4F4, PORC2 = 0xC0CBDC, SKIN = 0xE8B796, ROBE = 0xB55088, ROBE2 = 0x8B3A6B, HAIR = 0x4D3528,
            PANTS = 0x265C42, SLIPPER = 0x0099DB, BROWN = 0x854C30, DKBROWN = 0x5D3A23, RED = 0xE43B44, ORANGE = 0xF77622, YELLOW = 0xFEE761,
            GREEN = 0x63C74D, DKGREEN = 0x3E8948, GREY = 0x5A6988, DKGREY = 0x3A4466, BLACK = 0x181425, PINK = 0xF6757A, GOLD = 0xFEAE34,
            CYAN = 0x2CE8F5, BLUE = 0x124E89, PURPLE = 0x68386C, MAGENTA = 0xB55088, BONE = 0xEAD4AA, CREAM = 0xE4A672, NAVY = 0x262B44;

    private final ModelBuilder mb = new ModelBuilder();
    private final IntMap<Model> cubes = new IntMap<>();
    private final IntMap<Model> glows = new IntMap<>();
    private final IntMap<Array<ModelInstance>> pools = new IntMap<>();
    private final IntMap<Integer> poolUsed = new IntMap<>();
    public final Array<ModelInstance> drawList = new Array<>(false, 2048);
    private final Matrix4 m = new Matrix4(), m2 = new Matrix4();
    private final Vector3 v = new Vector3();
    public boolean flashWhite;          // hurt flash: everything drawn while true is white
    public int tint = -1;
    public Items.Armor[] wear;
    public ModelSwap swap;                 // Blender replacements (weapons, props); null = boxes only
    private int swapKey;
    public boolean skipToilet;
    public static final String[] PROP_SLOTS = {"prop_mushroom", "prop_giant_mushroom", "prop_stalagmite", "prop_boulder", "prop_crystals", "prop_bones", "prop_ribs",
            "prop_fern", "prop_rock", "prop_nest", "prop_float_rock", "prop_lily", "prop_spike", "prop_basalt", "prop_vent", "prop_big_crystal", "prop_geode",
            "prop_float_crystal", "prop_spiral", "prop_toilet_statue", "prop_pipe", "prop_swamp_shroom", "prop_dune_rock"};
    /** standing height in metres at prop scale 1, used to size a Blender replacement */
    public static final float[] PROP_H = {3.5f, 9f, 4.5f, 1.5f, 1f, .5f, 3.4f, 4f, 1.5f, .6f, 2f, .3f, 3.5f, 4f, .7f, 3f, 1.5f, 2.2f, 4f, 3f, .8f, 2.7f, 1.2f};
    /** floating props hover this far above the ground (the .glb is normalised to sit at its origin) */
    public static float propLift(int kind, float x, float z) { return kind == Game.PR_FLOAT_ROCK || kind == Game.PR_FLOAT_CRYSTAL ? 6 + ((int) (Math.abs(x * 7 + z * 13)) % 6) : 0; }
    public static float weaponLen(Weapon w) { return w.melee ? w.reach * .45f + .1f : .6f; }           // Dale's armor for the next dale() call (null = bathrobe)

    // layer statics
    private Model terrainModel, liquidModel;
    public ModelInstance terrainInst, liquidInst;
    public ModelCache statics;
    private final Array<Model> scratch = new Array<>();
    public Layer builtFor;

    // ------------------------------------------------------------------ cube pools
    private Model cubeModel(int rgb, boolean glow) {
        IntMap<Model> map = glow ? glows : cubes;
        Model c = map.get(rgb);
        if (c == null) {
            Color col = new Color((rgb << 8) | 0xFF);
            Material mat = glow ? new Material(ColorAttribute.createDiffuse(col), ColorAttribute.createEmissive(col))
                    : new Material(ColorAttribute.createDiffuse(col));
            c = mb.createBox(1, 1, 1, mat, Usage.Position | Usage.Normal);
            map.put(rgb, c);
        }
        return c;
    }

    public void begin() {
        drawList.clear(); swapKey = 0;
        for (IntMap.Entry<Integer> e : poolUsed.entries()) e.value = 0;
        poolUsed.clear();
    }

    /** Add one box with transform t (unit cube scaled by t). */
    public void box(int rgb, Matrix4 t, boolean glow) {
        if (flashWhite) { rgb = WHITE; glow = true; }
        int key = glow ? (rgb | 0x1000000) : rgb;
        Array<ModelInstance> pool = pools.get(key);
        if (pool == null) { pool = new Array<>(); pools.put(key, pool); }
        Integer used = poolUsed.get(key, 0);
        ModelInstance mi;
        if (used < pool.size) mi = pool.get(used);
        else { mi = new ModelInstance(cubeModel(rgb, glow)); pool.add(mi); }
        poolUsed.put(key, used + 1);
        mi.transform.set(t);
        drawList.add(mi);
    }

    // ---- small transform helpers. base is the character's root frame.
    /** box centred at (x,y,z) in base frame with size (sx,sy,sz) */
    public void b(Matrix4 base, int rgb, float x, float y, float z, float sx, float sy, float sz) { b(base, rgb, x, y, z, sx, sy, sz, false); }
    public void b(Matrix4 base, int rgb, float x, float y, float z, float sx, float sy, float sz, boolean glow) {
        m.set(base).translate(x, y, z).scale(sx, sy, sz);
        box(rgb, m, glow);
    }
    /** limb: pivot at (px,py,pz), rotate by (rx, ry, rz) degrees, box offset (ox,oy,oz) from pivot */
    public void limb(Matrix4 base, int rgb, float px, float py, float pz, float rx, float ry, float rz, float ox, float oy, float oz, float sx, float sy, float sz) {
        m.set(base).translate(px, py, pz).rotate(Vector3.Y, ry).rotate(Vector3.X, rx).rotate(Vector3.Z, rz).translate(ox, oy, oz).scale(sx, sy, sz);
        box(rgb, m, false);
    }
    /** frame at the end of a limb (for holding weapons) */
    public Matrix4 limbFrame(Matrix4 out, Matrix4 base, float px, float py, float pz, float rx, float ry, float rz, float ox, float oy, float oz) {
        return out.set(base).translate(px, py, pz).rotate(Vector3.Y, ry).rotate(Vector3.X, rx).rotate(Vector3.Z, rz).translate(ox, oy, oz);
    }
    public Matrix4 root(Matrix4 out, float x, float y, float z, float yawRad, float scale) {
        return out.idt().translate(x, y, z).rotate(Vector3.Y, yawRad * MathUtils.radDeg).scale(scale, scale, scale);
    }

    // ------------------------------------------------------------------ layer build
    public void buildLayer(Game g) {
        disposeLayer();
        builtFor = g.layer;
        Terrain t = g.terrain;
        Random r = new Random(g.seed + g.layer.ordinal());
        // terrain: flat-shaded quads with per-cell colour, in chunks to stay under 64k vertices
        mb.begin();
        int CH = 45;
        for (int cz = 0; cz < Terrain.N - 1; cz += CH) for (int cx = 0; cx < Terrain.N - 1; cx += CH) {
            MeshPartBuilder pb = mb.part("t" + cx + "_" + cz, GL20.GL_TRIANGLES, Usage.Position | Usage.Normal | Usage.ColorPacked, new Material());
            for (int j = cz; j < Math.min(cz + CH, Terrain.N - 1); j++) for (int i = cx; i < Math.min(cx + CH, Terrain.N - 1); i++) {
                float x0 = -Terrain.R + i * Terrain.CELL, z0 = -Terrain.R + j * Terrain.CELL, x1 = x0 + Terrain.CELL, z1 = z0 + Terrain.CELL;
                float h00 = t.at(i, j), h10 = t.at(i + 1, j), h01 = t.at(i, j + 1), h11 = t.at(i + 1, j + 1);
                Color c = groundColor(t.biomeAtCell(i, j), g.layer, (h00 + h11) * .5f, Math.abs(h00 - h11) + Math.abs(h10 - h01), i, j);
                pb.setColor(c);
                tri(pb, x0, h00, z0, x0, h01, z1, x1, h11, z1);
                pb.setColor(c.r * .93f, c.g * .93f, c.b * .93f, 1);
                tri(pb, x0, h00, z0, x1, h11, z1, x1, h10, z0);
            }
        }
        terrainModel = mb.end();
        terrainInst = new ModelInstance(terrainModel);
        // liquid plane
        if (g.layer.liquid != 0) {
            boolean lava = g.layer.liquid == 2;
            Color lc = new Color(lava ? 0xF77622FF : 0x0099DBFF);
            Material mat = lava ? new Material(ColorAttribute.createDiffuse(lc), ColorAttribute.createEmissive(new Color(0xE43B44FF)))
                    : new Material(ColorAttribute.createDiffuse(lc), new BlendingAttribute(0.62f));
            liquidModel = mb.createBox(Terrain.R * 2, .1f, Terrain.R * 2, mat, Usage.Position | Usage.Normal);
            liquidInst = new ModelInstance(liquidModel);
            liquidInst.transform.setToTranslation(0, g.layer.liquidY - .05f, 0);
        }
        // statics: props + ceiling, merged into one cache
        begin();
        for (Prop p : g.props) prop(g.layer, p, r);
        ceiling(g, r);
        statics = new ModelCache();
        statics.begin();
        statics.add(drawList);
        statics.end();
        begin();
    }

    private static void tri(MeshPartBuilder pb, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz) {
        // flat normal
        float ux = bx - ax, uy = by - ay, uz = bz - az, vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (ny < 0) { nx = -nx; ny = -ny; nz = -nz; }
        nx /= l; ny /= l; nz /= l;
        short i1 = pb.vertex(new Vector3(ax, ay, az), new Vector3(nx, ny, nz), null, null);
        short i2 = pb.vertex(new Vector3(bx, by, bz), new Vector3(nx, ny, nz), null, null);
        short i3 = pb.vertex(new Vector3(cx, cy, cz), new Vector3(nx, ny, nz), null, null);
        pb.triangle(i1, i2, i3);
    }

    private final Color gc = new Color();
    private Color groundColor(Items.Biome bi, Layer l, float h, float steep, int i, int j) {
        int hash = (i * 73856093) ^ (j * 19349663);
        float n = ((hash >>> 8) & 255) / 255f;
        boolean cliff = steep > 1.2f || h > 12;
        boolean wet = l.liquid != 0 && h < l.liquidY + .5f;
        switch (bi) {
            case MUSHROOM_FOREST: gc.set(cliff ? 0x4D3528FF : n < .25f ? 0x68386CFF : n < .4f ? 0x2CE8F5FF : 0x3B2A40FF); break;  // purple moss, glow specks
            case DIRT_CAVERN: gc.set(cliff ? 0x5D3A23FF : n < .15f ? 0x3E8948FF : 0x6B4A30FF); break;
            case GLOW_GROTTO: gc.set(cliff ? 0x262B44FF : n < .2f ? 0x2CE8F5FF : 0x30405AFF); break;
            case BONE_FIELD: gc.set(cliff ? 0x5D3A23FF : n < .25f ? 0xEAD4AAFF : 0x8A6A4AFF); break;
            case JUNGLE: gc.set(wet ? 0xE4A672FF : cliff ? 0x3A4466FF : n < .3f ? 0x3E8948FF : 0x265C42FF); break;
            case SWAMP: gc.set(wet ? 0x3A4A3AFF : n < .3f ? 0x5A6E4AFF : 0x3E5A3AFF); break;
            case FLOATING_ISLES: gc.set(wet ? 0xE4A672FF : cliff ? 0x5A6988FF : n < .3f ? 0x63C74DFF : 0x3E8948FF); break;
            case DINO_NESTS: gc.set(wet ? 0xE4A672FF : n < .3f ? 0x9E6A3AFF : 0x6E7A3AFF); break;
            case LAVA_FIELDS: gc.set(wet ? 0x9E2835FF : n < .14f ? 0xF77622FF : 0x3A2F3BFF); break;
            case BASALT_FOREST: gc.set(wet ? 0x9E2835FF : n < .2f ? 0x262B44FF : 0x1E1B2AFF); break;
            case ASH_DUNES: gc.set(wet ? 0x9E2835FF : n < .3f ? 0x8B8B9AFF : 0x6E6A78FF); break;
            case RIB_GRAVEYARD: gc.set(wet ? 0x9E2835FF : n < .2f ? 0xEAD4AAFF : 0x4A3A3AFF); break;
            case CRYSTAL_GARDEN: gc.set(cliff ? 0x262B44FF : n < .12f ? 0x2CE8F5FF : n < .45f ? 0x68386CFF : 0x45293FFF); break;
            case GEODE_HOLLOWS: gc.set(cliff ? 0x262B44FF : n < .2f ? 0xFF77A8FF : 0x3A2F4AFF); break;
            case PORCELAIN_RUINS: gc.set(((i / 2 + j / 2) & 1) == 0 ? 0xC0CBDCFF : 0x9FC4E0FF); break;   // old bathroom tile
            default: gc.set(cliff ? 0x262B44FF : n < .2f ? 0xB55088FF : 0x4A2F5AFF);
        }
        float shade = .86f + n * .14f;
        gc.r *= shade; gc.g *= shade; gc.b *= shade;
        return gc;
    }

    private final Matrix4 pm = new Matrix4();
    void prop(Layer l, Prop p, Random r) {
        if (swap != null && swap.has(PROP_SLOTS[p.kind])) return;   // drawn per frame from the .glb instead
        Matrix4 base = pm.idt().translate(p.x, p.y, p.z).rotate(Vector3.Y, p.rot).scale(p.s, p.s, p.s);
        switch (p.kind) {
            case Game.PR_MUSHROOM: mushroom(base, r.nextInt(3), r); break;
            case Game.PR_GIANT_MUSHROOM: giantMushroom(base, r); break;
            case Game.PR_SWAMP_SHROOM: { b(base, 0x9FC4E0, 0, 1.2f, 0, .3f, 2.4f, .3f); b(base, 0x3E8948, 0, 2.5f, 0, 1.8f, .3f, 1.8f); b(base, CYAN, 0, 2.33f, 0, 1.6f, .05f, 1.6f, true); break; }
            case Game.PR_STALAGMITE: cone(base, l == Layer.CORE ? PURPLE : GREY, 1.1f, 4.5f, 5); break;
            case Game.PR_BOULDER: b(base, DKGREY, 0, .5f, 0, 1.6f, 1.1f, 1.3f); b(base, GREY, .2f, 1f, .1f, 1f, .5f, .9f); break;
            case Game.PR_CRYSTALS: for (int k = 0; k < 4; k++) b(base, l == Layer.CORE ? 0xFF77A8 : CYAN, (k - 1.5f) * .3f, .25f + (k % 2) * .3f, (k % 3) * .2f, .15f, .5f + k * .1f, .15f, true); break;
            case Game.PR_BONES: for (int k = 0; k < 3; k++) limb(base, BONE, (k - 1) * .5f, .1f, 0, 90, k * 50, 0, 0, .5f, 0, .14f, 1.1f, .14f); b(base, BONE, .3f, .25f, .3f, .4f, .35f, .45f); break;
            case Game.PR_RIBS: for (int k = 0; k < 5; k++) limb(base, BONE, k * .7f - 1.4f, 0, 0, 0, 0, 25, 0, 1.6f, 0, .25f, 3.4f, .25f); break;
            case Game.PR_FERN: fern(base, r); break;
            case Game.PR_ROCK: b(base, DKGREY, 0, .6f, 0, 1.8f, 1.3f, 1.5f); b(base, DKGREEN, 0, 1.3f, 0, 1.4f, .2f, 1.2f); break;
            case Game.PR_NEST: b(base, BROWN, 0, .15f, 0, 1.6f, .3f, 1.6f); for (int k = 0; k < 3; k++) b(base, BONE, (k - 1) * .45f, .5f, (k % 2) * .3f, .4f, .55f, .4f); break;
            case Game.PR_FLOAT_ROCK: { Matrix4 f = new Matrix4(base).translate(0, 6 + r.nextFloat() * 6, 0);
                b(f, GREY, 0, 0, 0, 2.2f, 1.2f, 1.8f); cone(new Matrix4(f).translate(0, -.6f, 0).rotate(Vector3.X, 180), DKGREY, .9f, 1.8f, 3); b(f, DKGREEN, 0, .65f, 0, 2f, .2f, 1.6f); break; }
            case Game.PR_LILY: b(base, DKGREEN, 0, .05f, 0, 1.2f, .05f, 1.2f); b(base, 0xFF77A8, 0, .25f, 0, .25f, .3f, .25f, true); break;
            case Game.PR_SPIKE: cone(base, BLACK, .9f, 3.5f, 4); break;
            case Game.PR_BASALT: for (int k = 0; k < 3; k++) b(base, k == 1 ? NAVY : 0x3A2F3B, (k - 1) * .6f, 1.2f + k * .4f, 0, .55f, 2.4f + k * .8f, .55f); break;
            case Game.PR_VENT: b(base, BLACK, 0, .3f, 0, 1.4f, .6f, 1.4f); b(base, ORANGE, 0, .62f, 0, .6f, .1f, .6f, true); break;
            case Game.PR_DUNE_ROCK: b(base, 0x5A4A4A, 0, .4f, 0, 2.2f, .8f, 1.4f); b(base, 0x6E5A55, .3f, .9f, 0, 1.2f, .4f, 1f); break;
            case Game.PR_BIG_CRYSTAL: { int c = r.nextBoolean() ? CYAN : 0xFF77A8; for (int k = 0; k < 3; k++) limb(base, c, (k - 1) * .4f, 0, 0, (k - 1) * 15, 0, (k - 1) * 18, 0, 1.2f, 0, .4f, 2.4f + k * .3f, .4f); b(base, c, 0, 2.6f, 0, .2f, .2f, .2f, true); break; }
            case Game.PR_GEODE: b(base, PURPLE, 0, .6f, 0, 1.6f, 1.2f, 1.6f); b(base, 0xFF77A8, 0, .9f, .55f, .8f, .6f, .6f, true); break;
            case Game.PR_FLOAT_CRYSTAL: { Matrix4 f = new Matrix4(base).translate(0, 5 + r.nextFloat() * 5, 0).rotate(Vector3.Z, 30); b(f, CYAN, 0, 0, 0, .7f, 2.2f, .7f, true); break; }
            case Game.PR_SPIRAL: for (int k = 0; k < 6; k++) limb(base, PORC2, 0, k * .7f, 0, 0, k * 40, 0, .5f, .3f, 0, .5f, .5f, .5f); break;
            case Game.PR_TOILET_STATUE: { // ancient toilets, three times life size, half buried
                Matrix4 f = new Matrix4(base).scale(2.6f, 2.6f, 2.6f).rotate(Vector3.Z, (r.nextFloat() - .5f) * 25);
                b(f, PORC2, 0, .18f, .05f, .35f, .36f, .45f); b(f, PORC2, 0, .42f, .12f, .55f, .16f, .7f); b(f, PORC2, 0, .78f, -.28f, .58f, .62f, .2f);
                b(f, DKGREEN, .2f, .5f, .3f, .2f, .05f, .2f); b(f, 0x9FC4E0, 0, .5f, .12f, .4f, .02f, .5f, true); break; }
            case Game.PR_PIPE: { // the old sewer line that runs through every layer
                float len = 3 + r.nextFloat() * 4;
                limb(base, 0x6E6E7A, 0, .2f, 0, 90, 0, 0, 0, len / 2, 0, .6f, len, .6f);
                b(base, 0x4A4A55, 0, .2f, 0, .8f, .8f, .2f); b(base, 0x4A4A55, 0, .2f, len, .8f, .8f, .2f);
                b(base, RED, 0, .75f, len * .5f, .35f, .08f, .35f); b(base, 0x854C30, 0, .55f, len * .5f, .08f, .3f, .08f);
                if (r.nextBoolean()) b(base, 0x3E8948, 0, .05f, len + .5f, .9f, .04f, .7f, true);   // drip puddle
                break; }
        }
    }

    void giantMushroom(Matrix4 base, Random r) {
        int[] caps = {MAGENTA, 0xA22633, 0x68386C, 0x0099DB};
        int cap = caps[r.nextInt(caps.length)];
        float h = 5 + r.nextFloat() * 4, w = 4.5f + r.nextFloat() * 2.5f;
        float lean = (r.nextFloat() - .5f) * 10;
        Matrix4 st = new Matrix4(base).rotate(Vector3.Z, lean);
        for (int k = 0; k < 4; k++) b(st, k % 2 == 0 ? CREAM : 0xD9B48A, 0, h * (k + .5f) / 4, 0, .75f - k * .06f, h / 4 + .02f, .75f - k * .06f);
        b(st, CREAM, 0, .2f, 0, 1.2f, .4f, 1.2f);
        b(st, cap, 0, h + .4f, 0, w, .8f, w);
        b(st, cap, 0, h + 1f, 0, w * .72f, .6f, w * .72f);
        b(st, cap, 0, h + 1.4f, 0, w * .4f, .4f, w * .4f);
        b(st, CYAN, 0, h - .02f, 0, w * .92f, .06f, w * .92f, true);            // glowing gills
        for (int k = 0; k < 7; k++) b(st, YELLOW, MathUtils.cosDeg(k * 51) * w * .36f, h + .82f, MathUtils.sinDeg(k * 51) * w * .36f, .3f, .1f, .3f, true);
        for (int k = 0; k < 5; k++) b(st, CYAN, MathUtils.cosDeg(k * 70) * w * .3f, h - .4f - (k % 3) * .4f, MathUtils.sinDeg(k * 70) * w * .3f, .04f, .5f + k % 3 * .3f, .04f, true); // dangling glow strands
    }

    void mushroom(Matrix4 base, int variant, Random r) {
        int cap = variant == 0 ? MAGENTA : variant == 1 ? 0xA22633 : 0x68386C;
        float h = 2.4f + r.nextFloat() * 2.5f, w = 2.2f + r.nextFloat() * 1.6f;
        b(base, CREAM, 0, h * .5f, 0, .45f * w / 2, h, .45f * w / 2);
        b(base, cap, 0, h + .25f, 0, w, .5f, w);
        b(base, cap, 0, h + .6f, 0, w * .7f, .4f, w * .7f);
        b(base, 0xF6757A, 0, h - .05f, 0, w * .9f, .1f, w * .9f);
        for (int k = 0; k < 4; k++) b(base, YELLOW, MathUtils.cosDeg(k * 90 + 20) * w * .35f, h + .52f, MathUtils.sinDeg(k * 90 + 20) * w * .35f, .18f, .08f, .18f, true);
    }
    void fern(Matrix4 base, Random r) {
        float h = 2 + r.nextFloat() * 3;
        b(base, BROWN, 0, h * .5f, 0, .3f, h, .3f);
        for (int k = 0; k < 6; k++) limb(base, k % 2 == 0 ? DKGREEN : GREEN, 0, h, 0, 35, k * 60, 0, 0, 0, 1.2f, .5f, .1f, 2.4f);
    }
    /** stacked shrinking boxes = a cone-ish spike */
    void cone(Matrix4 base, int rgb, float w, float h, int steps) {
        for (int k = 0; k < steps; k++) {
            float f = 1 - k / (float) steps;
            b(base, rgb, 0, h * (k + .5f) / steps, 0, w * f, h / steps, w * f);
        }
    }
    void ceiling(Game g, Random r) {
        int col = g.layer == Layer.MANTLE ? 0x3A2F3B : g.layer == Layer.CORE ? PURPLE : DKGREY;
        float cy = 30;
        Matrix4 c = new Matrix4();
        for (int k = 0; k < 200; k++) {
            float a = r.nextFloat() * 6.283f, d = (float) Math.sqrt(r.nextFloat()) * (Terrain.R - 4);
            float x = MathUtils.cos(a) * d, z = MathUtils.sin(a) * d;
            float len = 3 + r.nextFloat() * 9, w = .8f + r.nextFloat() * 1.8f;
            c.idt().translate(x, cy + 6, z).rotate(Vector3.X, 180);
            cone(c, col, w, len + 6, 5);
        }
        // a lid so the sky isn't a sky
        b(c.idt(), 0x0E0B16, 0, cy + 6.5f, 0, Terrain.R * 2.2f, 1, Terrain.R * 2.2f);
    }

    // ------------------------------------------------------------------ Dale
    private final Matrix4 root = new Matrix4(), hand = new Matrix4(), tmp = new Matrix4();

    /** Dale. state drives the pose. t = time in state; walk = distance-driven phase. */
    public void dale(float x, float y, float z, float yaw, PState st, float t, float len, float walk, float speed, int combo,
                     Weapon melee, Weapon ranged, boolean aiming, float charge, boolean onToilet) {
        root(root, x, y, z, yaw, 1f);
        if (st == PState.DODGE) { // roll forward
            float f = Math.min(1, t / len);
            root.translate(0, .55f, 0).rotate(Vector3.X, f * 360).translate(0, -.55f, 0);
        }
        if (st == PState.DEAD) root.translate(0, .25f, 0).rotate(Vector3.X, -90).translate(0, -.25f, 0);
        float sw = (float) Math.sin(walk * 2.2f) * Math.min(1, speed / 6f);
        boolean sit = st == PState.SIT || onToilet;
        float hipY = sit ? .55f : .85f;
        // legs: tiny waddle steps because his pants are round his ankles
        float legA = sit ? -85 : sw * 22;
        limb(root, SKIN, -.16f, hipY, 0, legA, 0, 0, 0, -.38f, 0, .2f, .7f, .2f);
        limb(root, SKIN, .16f, hipY, 0, sit ? -85 : -sw * 22, 0, 0, 0, -.38f, 0, .2f, .7f, .2f);
        Items.Armor head = wear == null ? null : wear[0], body = wear == null ? null : wear[1], feet = wear == null ? null : wear[2];
        int sock = feet == Items.Armor.FUZZY_SOCKS ? PINK : WHITE, shoe = feet == Items.Armor.LUCKY_SLIPPER ? GOLD : feet == Items.Armor.RUBBER_BOOTS ? YELLOW : feet == Items.Armor.STOMPERS ? GREY : SLIPPER;
        float bootH = feet == Items.Armor.RUBBER_BOOTS || feet == Items.Armor.STOMPERS ? .3f : .08f;
        if (!sit) {
            b(root, PANTS, 0, .2f + bootH * .3f, sw * .05f, .62f, .2f, .32f);          // pants at the ankles
            b(root, sock, -.16f, .08f, sw * .12f, .2f, .1f, .26f);
            b(root, sock, .16f, .08f, -sw * .12f, .2f, .1f, .26f);
            b(root, shoe, -.16f, bootH / 2, .05f + sw * .12f, .24f, bootH, .36f, feet == Items.Armor.LUCKY_SLIPPER);
            b(root, shoe, .16f, bootH / 2, .05f - sw * .12f, .24f, bootH, .36f, feet == Items.Armor.LUCKY_SLIPPER);
            if (feet == Items.Armor.STOMPERS) { b(root, BONE, -.16f, .1f, .28f + sw * .12f, .08f, .08f, .16f); b(root, BONE, .16f, .1f, .28f - sw * .12f, .08f, .08f, .16f); }
        } else {
            b(root, PANTS, 0, .2f, .55f, .62f, .2f, .32f);
            b(root, shoe, -.16f, .03f, .62f, .24f, .08f, .36f); b(root, shoe, .16f, .03f, .62f, .24f, .08f, .36f);
        }
        // body: bathrobe, a little belly
        float bob = sit ? 0 : Math.abs(sw) * .04f;
        b(root, ROBE, 0, hipY + .42f + bob, 0, .62f, .8f, .4f);
        b(root, ROBE2, 0, hipY + .04f + bob, 0, .66f, .18f, .44f);     // robe hem
        b(root, ROBE, 0, hipY + .3f + bob, .12f, .5f, .4f, .32f);       // belly
        b(root, PORC, 0, hipY + .55f + bob, .21f, .1f, .5f, .02f);      // undershirt V
        // head
        float headY = hipY + 1.0f + bob;
        b(root, SKIN, 0, headY, 0, .42f, .42f, .4f);
        b(root, HAIR, 0, headY + .22f, -.04f, .44f, .1f, .4f);
        b(root, HAIR, 0, headY + .05f, -.2f, .44f, .3f, .06f);
        b(root, BLACK, -.1f, headY + .03f, .2f, .06f, .06f, .02f); b(root, BLACK, .1f, headY + .03f, .2f, .06f, .06f, .02f);
        b(root, HAIR, 0, headY - .1f, .2f, .2f, .05f, .02f);           // moustache
        if (head != null) switch (head) {
            case SHOWER_CAP: b(root, 0xFF77A8, 0, headY + .2f, -.02f, .5f, .16f, .46f); b(root, WHITE, 0, headY + .13f, -.02f, .54f, .04f, .5f); break;
            case PLUNGER_HELM: b(root, RED, 0, headY + .3f, 0, .5f, .2f, .5f); b(root, 0xA22633, 0, headY + .21f, 0, .56f, .04f, .56f); b(root, BROWN, 0, headY + .7f, 0, .07f, .6f, .07f); break;
            case RAPTOR_SKULL: b(root, BONE, 0, headY + .25f, .02f, .48f, .14f, .46f); b(root, BONE, 0, headY + .2f, .32f, .26f, .12f, .3f); b(root, WHITE, 0, headY + .12f, .4f, .2f, .04f, .14f); break;
            case SPORE_MASK: b(root, DKGREEN, 0, headY - .05f, .22f, .36f, .22f, .06f); b(root, GREY, -.18f, headY - .12f, .26f, .1f, .12f, .1f); b(root, GREY, .18f, headY - .12f, .26f, .1f, .12f, .1f); break;
            case CRYSTAL_CROWN: for (int k = 0; k < 5; k++) b(root, CYAN, (k - 2) * .1f, headY + .3f + (k % 2) * .06f, 0, .07f, .16f + (k % 2) * .08f, .07f, true); break;
            default: break;
        }
        if (body != null) switch (body) {
            case BATHMAT_CAPE: b(root, 0x3E8948, 0, hipY + .45f + bob, -.26f, .7f, 1.0f, .06f); b(root, 0x63C74D, 0, hipY + .05f + bob, -.27f, .72f, .1f, .05f); break;
            case RAPTOR_VEST: b(root, GREEN, 0, hipY + .52f + bob, 0, .66f, .5f, .44f); b(root, DKGREEN, 0, hipY + .7f + bob, .22f, .5f, .06f, .02f); break;
            case TANK_LID_PLATE: b(root, PORC, 0, hipY + .5f + bob, .24f, .6f, .55f, .08f); b(root, PORC, 0, hipY + .5f + bob, -.24f, .6f, .55f, .08f); b(root, BROWN, 0, hipY + .78f + bob, 0, .7f, .05f, .5f); break;
            case BEETLE_CARAPACE: b(root, BLACK, 0, hipY + .55f + bob, -.05f, .72f, .7f, .52f); b(root, ORANGE, 0, hipY + .6f + bob, -.32f, .05f, .6f, .02f, true); break;
            default: break;
        }
        // arms
        float shY = hipY + .75f + bob;
        float rArmX = -sw * 25, rArmZ = 0, lArmX = sw * 25, lArmZ = 0;
        switch (st) {
            case SWING: {
                float f = Math.min(1, t / len);
                float wind = f < .35f ? f / .35f : 1 - Math.min(1, (f - .35f) / .3f);
                if (combo == 1) { rArmX = -80; rArmZ = MathUtils.lerp(-70, 80, f < .35f ? 0 : Math.min(1, (f - .35f) / .27f)); }
                else if (combo == 2) { rArmX = MathUtils.lerp(-170, 20, f < .3f ? 0 : Math.min(1, (f - .3f) / .32f)); }
                else { rArmX = -80; rArmZ = MathUtils.lerp(80, -70, f < .35f ? 0 : Math.min(1, (f - .35f) / .27f)); }
                lArmX = -30 * wind; break;
            }
            case CHARGE: rArmX = -190 + MathUtils.sin(t * 50) * 4 * charge; lArmX = -160; break;
            case HEAVY: { float f = Math.min(1, t / len); rArmX = MathUtils.lerp(-190, 30, f < .3f ? 0 : Math.min(1, (f - .3f) / .3f)); lArmX = rArmX + 20; break; }
            case EAT: rArmX = -140; rArmZ = 30; break;
            case STAGGER: rArmX = -40; lArmX = -40; rArmZ = 40; lArmZ = -40; break;
            case SIT: if (onToilet) { rArmX = -60; lArmX = -60; } break;
            default: if (aiming) { lArmX = -90; rArmX = -80; rArmZ = -15; }
        }
        limb(root, ROBE, -.4f, shY, 0, rArmX, 0, rArmZ, 0, -.3f, 0, .18f, .62f, .18f);
        limb(root, SKIN, -.4f, shY, 0, rArmX, 0, rArmZ, 0, -.66f, 0, .15f, .14f, .15f);
        limb(root, ROBE, .4f, shY, 0, lArmX, 0, lArmZ, 0, -.3f, 0, .18f, .62f, .18f);
        limb(root, SKIN, .4f, shY, 0, lArmX, 0, lArmZ, 0, -.66f, 0, .15f, .14f, .15f);
        // weapon in right hand: frame whose +Y points along the weapon
        if (st != PState.EAT && st != PState.DEAD && !(st == PState.SIT && onToilet)) {
            limbFrame(hand, root, -.4f, shY, 0, rArmX, 0, rArmZ, 0, -.68f, 0);
            hand.rotate(Vector3.X, 90);
            if (melee != null && melee != Weapon.FISTS) weapon(hand, melee, st == PState.CHARGE ? charge : 0);
        }
        if (st == PState.EAT) { limbFrame(hand, root, -.4f, shY, 0, rArmX, 0, rArmZ, 0, -.7f, 0); b(hand, DKBROWN, 0, 0, 0, .1f, .3f, .1f); }
        // ranged weapon: in the left hand when aiming, on the back otherwise
        if (ranged != null) {
            if (aiming) { limbFrame(hand, root, .4f, shY, 0, lArmX, 0, lArmZ, 0, -.68f, 0); hand.rotate(Vector3.X, 90); }
            else hand.set(root).translate(0, hipY + .5f, -.28f).rotate(Vector3.Z, 30);
            weapon(hand, ranged, 0);
        }
    }

    /** Weapon in a frame whose origin is the grip and +Y runs along the weapon. */
    public void weapon(Matrix4 f, Weapon w, float glow) {
        if (swap != null) { String slot = "w_" + w.name().toLowerCase(); if (swap.has(slot)) { swap.draw(slot, 200000 + swapKey++, f, weaponLen(w), "idle", 0); return; } }
        switch (w) {
            case TOILET_SEAT:
                b(f, PORC, 0, .45f, 0, .5f, .08f, .08f); b(f, PORC, 0, .95f, 0, .5f, .08f, .08f);
                b(f, PORC, -.25f, .7f, 0, .08f, .55f, .08f); b(f, PORC, .25f, .7f, 0, .08f, .55f, .08f); b(f, PORC2, 0, .15f, 0, .1f, .3f, .06f); break;
            case TOILET_BRUSH: b(f, PORC, 0, .35f, 0, .06f, .8f, .06f); b(f, GREY, 0, .85f, 0, .2f, .25f, .2f); break;
            case FEMUR_CLUB: b(f, BONE, 0, .45f, 0, .12f, 1f, .12f); b(f, BONE, 0, .98f, 0, .3f, .18f, .2f); b(f, BONE, 0, -.02f, 0, .24f, .14f, .18f); break;
            case PLUNGER: b(f, BROWN, 0, .4f, 0, .07f, 1f, .07f); b(f, RED, 0, .95f, 0, .32f, .2f, .32f); b(f, 0xA22633, 0, 1.06f, 0, .38f, .05f, .38f); break;
            case GOLDEN_PLUNGER: b(f, GOLD, 0, .4f, 0, .08f, 1f, .08f, true); b(f, YELLOW, 0, .98f, 0, .36f, .22f, .36f, true); break;
            case RAPTOR_CLAW: for (int k = -1; k <= 1; k++) limb(f, CREAM, k * .1f, .1f, 0, 15, 0, k * 8, 0, .3f, 0, .05f, .6f, .1f); break;
            case TIKI_TORCH: b(f, 0x9E6A3A, 0, .5f, 0, .08f, 1.2f, .08f); b(f, ORANGE, 0, 1.18f, 0, .2f, .25f, .2f, true); b(f, YELLOW, 0, 1.33f, 0, .12f, .18f, .12f, true); break;
            case STALAGMITE: cone(f, GREY, .3f, 1.5f, 4); break;
            case TP_ROLL: b(f, WHITE, 0, .15f, 0, .22f, .25f, .22f); b(f, PORC2, 0, .15f, 0, .08f, .26f, .08f); break;
            case SLINGSHOT: b(f, BROWN, 0, .15f, 0, .06f, .3f, .06f); limb(f, BROWN, 0, .3f, 0, 0, 0, 25, 0, .12f, 0, .05f, .25f, .05f); limb(f, BROWN, 0, .3f, 0, 0, 0, -25, 0, .12f, 0, .05f, .25f, .05f); break;
            case PLUNGER_BOW: b(f, BROWN, 0, .3f, 0, .08f, .7f, .08f); b(f, DKBROWN, 0, .55f, 0, .7f, .06f, .06f); b(f, RED, 0, .7f, 0, .16f, .1f, .16f); break;
            case AEROSOL_TORCH: b(f, SLIPPER, 0, .2f, 0, .14f, .36f, .14f); b(f, WHITE, 0, .42f, 0, .07f, .08f, .07f); break;
            case EGG_GRENADE: b(f, BONE, 0, .15f, 0, .22f, .3f, .22f); b(f, DKGREEN, .05f, .2f, .1f, .06f, .06f, .04f); break;
            case MAGMA_SLING: b(f, DKBROWN, 0, .15f, 0, .06f, .3f, .06f); b(f, ORANGE, 0, .35f, 0, .16f, .16f, .16f, true); break;
            default: break;
        }
    }

    /** First-person view model: Dale's hand and whatever he's holding, swinging with the attack state. */
    private final Matrix4 vm = new Matrix4();
    public void viewModel(Matrix4 camFrame, Weapon melee, Weapon ranged, boolean aiming, PState st, float t, float len, int combo, float charge, float walk, float speed, boolean flash) {
        flashWhite = flash;
        float bob = MathUtils.sin(walk * 2.2f) * .025f * Math.min(1, speed / 6f), sway = MathUtils.cos(walk * 1.1f) * .02f * Math.min(1, speed / 6f);
        float rx = -55, rz = 10, ox = -.3f + sway, oy = -.26f + bob, oz = .6f;
        float f = len > 0 ? Math.min(1, t / len) : 0;
        switch (st) {
            case SWING: { float k = f < .35f ? -f / .35f : (f - .35f) / .3f; k = MathUtils.clamp(k, -1, 1);
                if (combo == 1) { rz = 10 - 70 * k; ox += .12f * k; } else if (combo == 2) { rx = -55 + 80 * k; } else { rz = 10 + 70 * k; ox -= .12f * k; } break; }
            case CHARGE: rx = -95 + MathUtils.sin(t * 50) * 2 * charge; oy += .08f; break;
            case HEAVY: rx = MathUtils.lerp(-110, 40, MathUtils.clamp((f - .3f) / .3f, 0, 1)); break;
            case DODGE: oy -= .3f; break;
            case EAT: rx = -10; ox += .15f; oy += .1f; break;
            default: break;
        }
        Weapon w = aiming && ranged != null ? ranged : melee;
        if (aiming) { rx = -80; ox = -.18f; oy = -.26f; }
        vm.set(camFrame).translate(ox, oy, oz).rotate(Vector3.Z, rz).rotate(Vector3.X, rx).scale(.4f, .4f, .4f);
        b(vm, SKIN, 0, -.05f, 0, .1f, .12f, .1f);                                   // the hand
        Matrix4 arm = tmp.set(vm).translate(0, -.25f, -.02f); b(arm, ROBE, 0, 0, 0, .14f, .4f, .14f);
        if (st != PState.EAT && w != null && w != Weapon.FISTS) weapon(vm, w, 0);
        if (st == PState.EAT) b(vm, DKBROWN, 0, .08f, 0, .1f, .28f, .1f);
        flashWhite = false;
    }

    public void toilet(float x, float y, float z, float yaw, boolean golden, boolean lit, boolean noSeat) {
        root(tmp, x, y, z, yaw, 1);
        int c = golden ? GOLD : PORC, c2 = golden ? YELLOW : PORC2;
        b(tmp, c, 0, .18f, .05f, .35f, .36f, .45f, golden);
        b(tmp, c, 0, .42f, .12f, .55f, .16f, .7f, golden);
        if (!noSeat) b(tmp, c2, 0, .52f, .12f, .58f, .05f, .72f);
        b(tmp, c, 0, .78f, -.28f, .58f, .62f, .2f, golden);
        b(tmp, c2, 0, 1.11f, -.28f, .62f, .05f, .24f);
        b(tmp, golden ? WHITE : GREY, .22f, 1.0f, -.16f, .1f, .04f, .04f);
        if (lit) b(tmp, CYAN, 0, 1.6f + MathUtils.sin(lastTime * 3) * .08f, -.28f, .16f, .16f, .16f, true);
        if (golden) for (int k = 0; k < 5; k++) b(tmp, RED, (k - 2) * .12f, 1.22f + (k % 2) * .06f, -.28f, .07f, .14f, .07f, true);
    }
    public float lastTime;

    // ------------------------------------------------------------------ monsters
    public void mob(Mob mb, float time) {
        Enemy d = mb.def;
        float wind = mb.state == MState.WINDUP && mb.atk != null ? Math.min(1, mb.t / mb.atk.windup) : 0;
        boolean act = mb.state == MState.ACTIVE;
        float dying = mb.state == MState.DEAD ? Math.min(1, mb.deadT / .6f) : 0;
        if (mb.state == MState.DEAD && mb.deadT > 2.5f) return;
        float walk = time * d.speed * 1.6f + mb.id;
        float mv = Math.min(1, (Math.abs(mb.vx) + Math.abs(mb.vz)) / Math.max(1, d.speed));
        float sw = MathUtils.sin(walk) * mv;
        if (d == Enemy.TOILET_MIMIC && !mb.alerted && mb.state != MState.DEAD) { toilet(mb.x, mb.y, mb.z, 0, false, false, false); return; }
        root(root, mb.x, mb.y, mb.z, mb.yaw, mb.scale);
        if (dying > 0) root.translate(0, -dying * .3f, 0).rotate(Vector3.Z, dying * 90);
        flashWhite = mb.hurtFlash > 0;
        switch (d) {
            case CAVE_RAT:
                b(root, GREY, 0, .3f, 0, .5f, .4f, .85f); b(root, GREY, 0, .38f, .52f, .32f, .3f, .35f);
                b(root, PINK, 0, .3f, .72f, .1f, .1f, .1f); b(root, RED, -.1f, .48f, .62f, .06f, .06f, .04f, true); b(root, RED, .1f, .48f, .62f, .06f, .06f, .04f, true);
                limb(root, PINK, 0, .3f, -.42f, 70 + sw * 20, sw * 30, 0, 0, -.4f, 0, .06f, .8f, .06f);
                for (int k = 0; k < 4; k++) limb(root, DKGREY, (k % 2 == 0 ? -.2f : .2f), .15f, k < 2 ? .25f : -.25f, (k % 2 == 0 ? sw : -sw) * 40, 0, 0, 0, -.08f, 0, .1f, .18f, .1f);
                if (act) b(root, WHITE, 0, .22f, .76f, .12f, .05f, .05f);
                break;
            case MOLE_MAN: case MOLE_KING: {
                float s = d == Enemy.MOLE_KING ? 2.1f : 1f;
                root.scale(s, s, s);
                float lean = 15 + wind * 20 - (act ? 25 : 0);
                b(root, DKBROWN, 0, .85f, 0, .8f, 1f, .6f);
                b(root, DKBROWN, 0, 1.5f, .1f, .6f, .5f, .55f);
                b(root, PINK, 0, 1.45f, .45f, .22f, .18f, .2f);
                b(root, BLACK, 0, 1.62f, .34f, .5f, .1f, .06f);                    // shades
                if (d == Enemy.MOLE_MAN) { b(root, YELLOW, 0, 1.85f, .1f, .5f, .2f, .5f); b(root, YELLOW, 0, 1.85f, .38f, .14f, .14f, .1f, true); }
                else { // bottle-cap crown and a cape
                    for (int k = 0; k < 6; k++) b(root, k % 2 == 0 ? GOLD : RED, MathUtils.cosDeg(k * 60) * .25f, 1.88f, MathUtils.sinDeg(k * 60) * .25f, .14f, .16f, .05f, true);
                    b(root, RED, 0, 1.0f, -.36f, .9f, 1.3f, .08f);
                }
                float armX = -40 - wind * 100 + (act ? 120 : 0);
                limb(root, DKBROWN, -.5f, 1.2f, .1f, armX + sw * 20, 0, 0, 0, -.35f, 0, .22f, .7f, .22f);
                limb(root, PINK, -.5f, 1.2f, .1f, armX + sw * 20, 0, 0, 0, -.8f, .05f, .35f, .25f, .12f);
                limb(root, DKBROWN, .5f, 1.2f, .1f, armX - sw * 20, 0, 0, 0, -.35f, 0, .22f, .7f, .22f);
                limb(root, PINK, .5f, 1.2f, .1f, armX - sw * 20, 0, 0, 0, -.8f, .05f, .35f, .25f, .12f);
                limb(root, DKBROWN, -.2f, .4f, 0, sw * 30, 0, 0, 0, -.2f, 0, .25f, .45f, .25f);
                limb(root, DKBROWN, .2f, .4f, 0, -sw * 30, 0, 0, 0, -.2f, 0, .25f, .45f, .25f);
                break;
            }
            case SPORE_SPITTER: {
                float puff = 1 + wind * .35f - (act ? .2f : 0) + MathUtils.sin(time * 2 + mb.id) * .04f;
                b(root, CREAM, 0, .5f, 0, .45f, 1f, .45f);
                b(root, 0x9E2835, 0, 1.15f, 0, 1.4f * puff, .55f * puff, 1.4f * puff);
                b(root, MAGENTA, 0, 1.45f * puff, 0, .9f * puff, .3f, .9f * puff);
                b(root, BLACK, 0, .75f, .23f, .3f, .14f, .04f);
                for (int k = 0; k < 5; k++) b(root, GREEN, MathUtils.cosDeg(k * 72) * .5f * puff, 1.44f * puff, MathUtils.sinDeg(k * 72) * .5f * puff, .14f, .1f, .14f, true);
                break;
            }
            case RAPTOR: case TRICERATOPS: case BIG_TINA: dino(mb, d, sw, wind, act, time); break;
            case PTERODACTYL: case FIRE_BAT: {
                boolean bat = d == Enemy.FIRE_BAT;
                int c = bat ? ORANGE : BROWN;
                float flap = MathUtils.sin(time * (bat ? 22 : 9) + mb.id) * 40;
                b(root, c, 0, 0, 0, .4f, .35f, bat ? .45f : 1f, bat);
                if (!bat) { b(root, c, 0, .2f, .7f, .25f, .25f, .4f); b(root, CREAM, 0, .2f, 1.1f, .1f, .08f, .6f); b(root, c, 0, .4f, .55f, .1f, .35f, .3f); }
                else b(root, YELLOW, 0, .08f, .22f, .2f, .08f, .04f, true);
                float wl = bat ? .7f : 2.0f;
                limb(root, c, -.2f, .05f, 0, 0, 0, flap, -wl / 2, 0, 0, wl, .05f, bat ? .4f : .8f);
                limb(root, c, .2f, .05f, 0, 0, 0, -flap, wl / 2, 0, 0, wl, .05f, bat ? .4f : .8f);
                break;
            }
            case MAGMA_SALAMANDER: {
                b(root, BLACK, 0, .35f, 0, .7f, .45f, 1.5f); b(root, BLACK, 0, .45f, .95f, .55f, .4f, .55f);
                for (int k = 0; k < 4; k++) b(root, ORANGE, (k % 2 == 0 ? -.2f : .2f), .6f, -.5f + k * .35f, .16f, .05f, .16f, true);
                b(root, YELLOW, -.15f, .6f, 1.15f, .08f, .08f, .05f, true); b(root, YELLOW, .15f, .6f, 1.15f, .08f, .08f, .05f, true);
                limb(root, BLACK, 0, .35f, -.7f, 80, sw * 30, 0, 0, -.6f, 0, .2f, 1.2f, .15f);
                if (wind > 0) b(root, ORANGE, 0, .45f, 1.25f, .2f + wind * .2f, .2f + wind * .2f, .1f, true);
                for (int k = 0; k < 4; k++) limb(root, BLACK, (k % 2 == 0 ? -.4f : .4f), .25f, k < 2 ? .5f : -.4f, 0, 0, (k % 2 == 0 ? 1 : -1) * (30 + sw * 20), 0, -.2f, 0, .14f, .35f, .14f);
                break;
            }
            case LAVA_BEETLE: {
                float spin = act ? time * 900 : 0;
                Matrix4 bb = tmp.set(root).translate(0, .7f, 0).rotate(Vector3.X, spin);
                b(bb, BLACK, 0, 0, 0, 1.4f, 1.0f, 1.8f); b(bb, 0x3A2F3B, 0, .45f, 0, 1.2f, .2f, 1.6f);
                b(bb, ORANGE, 0, .52f, 0, .06f, .06f, 1.5f, true); b(bb, ORANGE, -.3f, .48f, .2f, .5f, .05f, .05f, true);
                b(bb, RED, 0, .1f, .95f, .6f, .4f, .2f, wind > 0);
                for (int k = 0; k < 6; k++) limb(root, BLACK, (k % 2 == 0 ? -.7f : .7f), .45f, -.5f + (k / 2) * .5f, 0, 0, (k % 2 == 0 ? 1 : -1) * (40 + sw * 25), 0, -.25f, 0, .1f, .5f, .1f);
                break;
            }
            case MAGMA_WYRM: {
                for (int k = 0; k < 7; k++) {
                    float ph = time * 2 + k * .7f;
                    float sy = 1 + k * 1.4f, sz = -k * .5f + MathUtils.sin(ph) * .6f;
                    int c = k % 2 == 0 ? BLACK : 0x3A2F3B;
                    b(root, c, MathUtils.sin(ph * .7f) * .5f, sy, sz, 2.2f - k * .12f, 1.5f, 2.2f - k * .12f);
                    b(root, ORANGE, MathUtils.sin(ph * .7f) * .5f, sy, sz + 1.05f - k * .06f, .8f, .3f, .1f, true);
                }
                b(root, BLACK, 0, 10.6f, .4f, 2.4f, 1.6f, 3f);
                b(root, YELLOW, -.7f, 11.2f, 1.9f, .4f, .3f, .1f, true); b(root, YELLOW, .7f, 11.2f, 1.9f, .4f, .3f, .1f, true);
                float jaw = wind * 30 + (act ? 25 : 0);
                limb(root, 0x3A2F3B, 0, 10.0f, 1f, jaw, 0, 0, 0, -.2f, .9f, 2f, .4f, 2f);
                if (act || wind > .5f) b(root, ORANGE, 0, 10.1f, 1.9f, .9f, .6f, .6f, true);
                break;
            }
            case CRYSTAL_GOLEM: {
                b(root, PURPLE, 0, 1.4f, 0, 1.4f, 1.4f, 1f); b(root, CYAN, 0, 2.4f, .1f, .8f, .7f, .7f, true);
                b(root, BLACK, -.18f, 2.45f, .46f, .14f, .14f, .02f); b(root, BLACK, .18f, 2.45f, .46f, .14f, .14f, .02f);
                float armX = -wind * 160 + (act ? 160 : 0);
                limb(root, PURPLE, -.95f, 1.9f, 0, armX + sw * 20, 0, 0, 0, -.6f, 0, .5f, 1.3f, .5f);
                limb(root, CYAN, -.95f, 1.9f, 0, armX + sw * 20, 0, 0, 0, -1.35f, 0, .6f, .4f, .6f);
                limb(root, PURPLE, .95f, 1.9f, 0, armX - sw * 20, 0, 0, 0, -.6f, 0, .5f, 1.3f, .5f);
                limb(root, CYAN, .95f, 1.9f, 0, armX - sw * 20, 0, 0, 0, -1.35f, 0, .6f, .4f, .6f);
                limb(root, PURPLE, -.35f, .7f, 0, sw * 25, 0, 0, 0, -.35f, 0, .45f, .75f, .45f);
                limb(root, PURPLE, .35f, .7f, 0, -sw * 25, 0, 0, 0, -.35f, 0, .45f, .75f, .45f);
                for (int k = 0; k < 3; k++) b(root, CYAN, (k - 1) * .4f, 2.2f + k % 2 * .2f, -.5f, .2f, .6f, .2f, true);
                break;
            }
            case FLOATING_JELLY: {
                float pul = 1 + MathUtils.sin(time * 4 + mb.id) * .08f + wind * .2f;
                b(root, 0xFF77A8, 0, 0, 0, .9f * pul, .7f * pul, .9f * pul, true);
                b(root, WHITE, -.2f, .1f, .44f, .12f, .12f, .03f); b(root, WHITE, .2f, .1f, .44f, .12f, .12f, .03f);
                for (int k = 0; k < 4; k++) limb(root, MAGENTA, MathUtils.cosDeg(k * 90) * .3f, -.3f, MathUtils.sinDeg(k * 90) * .3f, MathUtils.sin(time * 3 + k) * 20, 0, 0, 0, -.5f, 0, .08f, 1f, .08f);
                break;
            }
            case PORCELAIN_GOD: porcelainGod(mb, wind, act, time); break;
            case TOILET_MIMIC: {
                float jaw = 25 + wind * 40 + (act ? 50 : 0) + MathUtils.sin(time * 9) * 10;
                b(root, PORC, 0, .3f, .05f, .35f, .36f, .45f); b(root, PORC, 0, .54f, .12f, .55f, .16f, .7f);
                limb(root, PORC2, 0, .64f, -.18f, -jaw, 0, 0, 0, 0, .36f, .58f, .05f, .72f);
                for (int k = 0; k < 5; k++) b(root, WHITE, (k - 2) * .1f, .66f, .42f, .06f, .1f, .04f);
                b(root, RED, 0, .6f, .2f, .3f, .04f, .4f); b(root, PORC, 0, .9f, -.28f, .58f, .62f, .2f);
                b(root, RED, -.14f, 1f, -.17f, .08f, .08f, .02f, true); b(root, RED, .14f, 1f, -.17f, .08f, .08f, .02f, true);
                limb(root, PORC2, -.15f, .12f, 0, sw * 40, 0, 0, 0, -.06f, 0, .1f, .24f, .1f); limb(root, PORC2, .15f, .12f, 0, -sw * 40, 0, 0, 0, -.06f, 0, .1f, .24f, .1f);
                break;
            }
            default: b(root, RED, 0, d.height / 2, 0, d.radius * 2, d.height, d.radius * 2);
        }
        // variants wear their difference on the outside
        if (!d.boss() && d != Enemy.TOILET_MIMIC && dying == 0) {
            float h = d.height, r = d.radius;
            switch (mb.var) {
                case ARMORED: b(root, PORC, 0, h * .55f, r * .9f, r * 1.4f, h * .35f, .08f); b(root, PORC2, 0, h * .55f + h * .18f, r * .9f, r * 1.5f, .05f, .1f); break;   // a toilet tank lid, strapped on
                case SPIKY: for (int k = 0; k < 3; k++) cone(tmp.set(root).translate((k - 1) * r * .4f, h * .8f, -r * .2f), 0x9E2835, .2f, .5f, 3); break;
                case FERAL: b(root, RED, -.12f, h * .9f, r * .9f, .1f, .06f, .04f, true); b(root, RED, .12f, h * .9f, r * .9f, .1f, .06f, .04f, true); break;
                case GOLDEN: for (int k = 0; k < 4; k++) { float a = time * 3 + k * 1.57f; b(root, GOLD, MathUtils.cos(a) * r * 1.4f, h * .6f + MathUtils.sin(a * 2) * .2f, MathUtils.sin(a) * r * 1.4f, .14f, .14f, .14f, true); } break;
                default: break;
            }
        }
        flashWhite = false;
        // telegraph: a yellow ! over the head while winding up, red when it's about to land
        if (wind > 0 && mb.state != MState.DEAD) {
            float hy = mb.y + (d == Enemy.MOLE_KING ? 4.4f : d == Enemy.BIG_TINA ? 7.5f : d == Enemy.MAGMA_WYRM ? 13 : d == Enemy.PORCELAIN_GOD ? 9.5f : mb.height() + .6f);
            int c = wind > .7f ? RED : YELLOW;
            tmp.idt().translate(mb.x, hy, mb.z);
            b(tmp, c, 0, .35f, 0, .16f, .5f, .16f, true); b(tmp, c, 0, -.05f, 0, .16f, .16f, .16f, true);
        }
        if (mb.burn > 0 && mb.state != MState.DEAD) {
            tmp.idt().translate(mb.x, mb.y + mb.height() + .2f + MathUtils.sin(time * 20) * .1f, mb.z);
            b(tmp, ORANGE, 0, 0, 0, .3f, .4f, .3f, true); b(tmp, YELLOW, 0, .2f, 0, .15f, .25f, .15f, true);
        }
        if (mb.wrap > 0 && mb.state != MState.DEAD) { tmp.idt().translate(mb.x, mb.y + d.height * .5f, mb.z); b(tmp, WHITE, 0, 0, 0, d.radius * 2.1f, .2f, d.radius * 2.1f); }
    }

    void dino(Mob mb, Enemy d, float sw, float wind, boolean act, float time) {
        float s = d == Enemy.BIG_TINA ? 3.2f : d == Enemy.TRICERATOPS ? 1.6f : 1f;
        root.scale(s, s, s);
        if (d == Enemy.TRICERATOPS) {
            int c = 0x5A6E4A;
            b(root, c, 0, 1.1f, 0, 1.4f, 1.1f, 2.2f); b(root, c, 0, 1.2f, 1.4f, .9f, .8f, .8f);
            b(root, ORANGE, 0, 1.7f, 1.2f, 1.6f, 1f, .15f);
            float lower = wind * 15;
            limb(root, BONE, -.3f, 1.4f, 1.7f, 70 + lower, 0, 0, 0, .4f, 0, .1f, .8f, .1f);
            limb(root, BONE, .3f, 1.4f, 1.7f, 70 + lower, 0, 0, 0, .4f, 0, .1f, .8f, .1f);
            limb(root, BONE, 0, 1.1f, 1.85f, 50, 0, 0, 0, .2f, 0, .1f, .4f, .1f);
            limb(root, c, 0, 1.1f, -1.1f, -100 + sw * 10, sw * 15, 0, 0, .6f, 0, .4f, 1.3f, .3f);
            for (int k = 0; k < 4; k++) limb(root, c, (k % 2 == 0 ? -.5f : .5f), .7f, k < 2 ? .7f : -.7f, (k % 2 == 0 ? sw : -sw) * 25, 0, 0, 0, -.35f, 0, .35f, .7f, .35f);
            return;
        }
        int c = d == Enemy.BIG_TINA ? 0x5A6E4A : GREEN, c2 = d == Enemy.BIG_TINA ? 0x3E5A3A : DKGREEN;
        float lean = act ? 25 : -wind * 15;
        Matrix4 body = tmp.set(root).translate(0, 1.0f, 0).rotate(Vector3.X, lean);
        b(body, c, 0, 0, 0, .6f, .6f, 1.2f);
        b(body, c2, 0, .3f, 0, .4f, .1f, 1.1f);
        // neck + head
        b(body, c, 0, .4f, .6f, .35f, .5f, .35f);
        float jaw = wind * 30 + (act ? 35 : 0);
        b(body, c, 0, .7f, .95f, .4f, .32f, .6f);
        limb(body, c2, 0, .55f, .7f, jaw, 0, 0, 0, -.05f, .3f, .34f, .1f, .55f);
        b(body, YELLOW, -.16f, .8f, 1.05f, .06f, .06f, .06f, true); b(body, YELLOW, .16f, .8f, 1.05f, .06f, .06f, .06f, true);
        if (jaw > 10) b(body, WHITE, 0, .6f, 1.15f, .3f, .05f, .2f);
        if (d == Enemy.BIG_TINA) { // she wears a bow. nobody knows why.
            b(body, 0xFF77A8, -.12f, .95f, .9f, .2f, .14f, .06f); b(body, 0xFF77A8, .12f, .95f, .9f, .2f, .14f, .06f); b(body, RED, 0, .95f, .9f, .08f, .08f, .08f);
            float flail = MathUtils.sin(time * 14) * 40;
            limb(body, c, -.25f, .05f, .5f, -40 + flail, 0, 0, 0, -.12f, 0, .07f, .25f, .07f);
            limb(body, c, .25f, .05f, .5f, -40 - flail, 0, 0, 0, -.12f, 0, .07f, .25f, .07f);
        } else {
            limb(body, c2, -.25f, -.05f, .45f, -30 - wind * 40, 0, 0, 0, -.18f, 0, .08f, .35f, .08f);
            limb(body, c2, .25f, -.05f, .45f, -30 - wind * 40, 0, 0, 0, -.18f, 0, .08f, .35f, .08f);
        }
        // tail
        limb(body, c, 0, 0, -.6f, -95 + sw * 6, sw * 20, 0, 0, .55f, 0, .3f, 1.2f, .3f);
        limb(body, c2, 0, 0, -.6f, -100 + sw * 6, sw * 30, 0, 0, 1.3f, 0, .15f, .5f, .15f);
        // legs
        limb(root, c, -.25f, .9f, 0, sw * 35, 0, 0, 0, -.45f, .05f, .22f, .85f, .3f);
        limb(root, c, .25f, .9f, 0, -sw * 35, 0, 0, 0, -.45f, .05f, .22f, .85f, .3f);
        b(root, CREAM, -.25f, .05f, .15f + sw * .25f, .25f, .08f, .4f); b(root, CREAM, .25f, .05f, .15f - sw * .25f, .25f, .08f, .4f);
    }

    void porcelainGod(Mob mb, float wind, boolean act, float time) {
        root.scale(4.2f, 4.2f, 4.2f);
        float hover = MathUtils.sin(time * 1.5f) * .08f;
        root.translate(0, hover + .1f, 0);
        b(root, PORC, 0, .18f, .05f, .35f, .36f, .45f);
        b(root, PORC, 0, .42f, .12f, .55f, .16f, .7f);
        float lid = wind * 70 + (act ? 80 : 0) + (mb.phase2 ? 15 : 0);
        limb(root, PORC2, 0, .52f, -.18f, -lid, 0, 0, 0, 0, .36f, .58f, .05f, .72f);
        if (lid > 20) b(root, mb.phase2 ? RED : BLUE, 0, .5f, .12f, .4f, .04f, .5f, true);   // the swirl
        b(root, PORC, 0, .78f, -.28f, .58f, .62f, .2f);
        b(root, BLACK, -.14f, .9f, -.17f, .1f, .12f, .02f); b(root, BLACK, .14f, .9f, -.17f, .1f, .12f, .02f);
        b(root, RED, -.14f, .92f, -.16f, .04f, .04f, .02f, true); b(root, RED, .14f, .92f, -.16f, .04f, .04f, .02f, true);
        for (int k = 0; k < 5; k++) b(root, GOLD, (k - 2) * .12f, 1.18f + (k % 2) * .05f, -.28f, .07f, .12f, .07f, true);
        float arm = -wind * 120 + (act ? 120 : 0);
        limb(root, PORC2, -.35f, .8f, -.2f, arm + MathUtils.sin(time * 2) * 10, 0, 30, 0, -.3f, 0, .1f, .6f, .1f);
        limb(root, WHITE, -.35f, .8f, -.2f, arm + MathUtils.sin(time * 2) * 10, 0, 30, 0, -.62f, 0, .18f, .14f, .18f);
        limb(root, PORC2, .35f, .8f, -.2f, arm - MathUtils.sin(time * 2) * 10, 0, -30, 0, -.3f, 0, .1f, .6f, .1f);
        limb(root, WHITE, .35f, .8f, -.2f, arm - MathUtils.sin(time * 2) * 10, 0, -30, 0, -.62f, 0, .18f, .14f, .18f);
        // orbiting TP rolls
        for (int k = 0; k < 4; k++) {
            float a = time * 1.4f + k * 1.57f;
            b(root, WHITE, MathUtils.cos(a) * .7f, .6f + MathUtils.sin(a * 2) * .1f, MathUtils.sin(a) * .7f, .1f, .12f, .1f);
        }
    }

    // ------------------------------------------------------------------ pickups, projectiles, hole
    public void pickup(Pickup k, float time) {
        float bob = MathUtils.sin(time * 2.5f + k.x) * .12f;
        tmp.idt().translate(k.x, k.y + .55f + bob, k.z).rotate(Vector3.Y, k.spin);
        switch (k.kind) {
            case Game.K_WEAPON:
                hand.set(tmp).translate(0, -.4f, 0).rotate(Vector3.Z, 20);
                weapon(hand, k.w, 0);
                tmp.idt().translate(k.x, k.y, k.z);
                b(tmp, YELLOW, 0, 1.4f, 0, .05f, 2.8f, .05f, true);
                b(tmp, YELLOW, 0, .02f, 0, .8f, .03f, .8f, true);
                break;
            case Game.K_SLIPPER:
                b(tmp, SLIPPER, 0, -.2f, 0, .26f, .1f, .4f, true); b(tmp, WHITE, 0, -.12f, -.05f, .2f, .05f, .2f);
                tmp.idt().translate(k.x, k.y, k.z); b(tmp, SLIPPER, 0, 2.5f, 0, .06f, 5f, .06f, true);
                break;
            case Game.K_AMMO: b(tmp, BROWN, 0, -.2f, 0, .6f, .35f, .45f); b(tmp, ammoColor(k.ammo), 0, .05f, 0, .4f, .2f, .3f, true); break;
            case Game.K_BREW: { int c = k.brew == Items.Brew.JERKY ? DKBROWN : brewColor(k.brew);
                if (k.brew == Items.Brew.JERKY) { b(tmp, DKBROWN, 0, 0, 0, .5f, .12f, .25f); b(tmp, RED, 0, .08f, 0, .3f, .05f, .27f); }
                else { b(tmp, c, 0, -.1f, 0, .22f, .3f, .22f, true); b(tmp, BROWN, 0, .1f, 0, .1f, .12f, .1f); } break; }
            case Game.K_SQUARES: tmp.idt().translate(k.x, k.y + .3f + bob * .5f, k.z).rotate(Vector3.Y, k.spin);
                for (int i = 0; i < Math.min(4, 1 + k.count / 10); i++) b(tmp, WHITE, (i % 2) * .1f, i * .07f, 0, .36f, .05f, .36f);
                b(tmp, PORC2, 0, -.05f, 0, .02f, .02f, .02f); break;
            case Game.K_MAT: {
                Items.Mat m = k.mat;
                if (m.kind.equals("herb")) { tmp.idt().translate(k.x, k.y, k.z); int c = herbColor(m); b(tmp, DKGREEN, 0, .15f, 0, .06f, .3f, .06f); b(tmp, c, 0, .34f, 0, .3f, .14f, .3f, true); b(tmp, c, .15f, .22f, .05f, .14f, .08f, .14f, true); }
                else if (m == Items.Mat.PIPE) { tmp.rotate(Vector3.Z, 90); b(tmp, 0x6E6E7A, 0, 0, 0, .14f, .7f, .14f); }
                else if (m == Items.Mat.ROPE) { b(tmp, CREAM, 0, -.15f, 0, .4f, .12f, .4f); b(tmp, BLACK, 0, -.14f, 0, .16f, .13f, .16f); }
                else if (m == Items.Mat.PORCELAIN_SHARD) { b(tmp, PORC, 0, -.1f, 0, .3f, .06f, .22f); b(tmp, PORC2, .1f, -.06f, .05f, .14f, .06f, .14f); }
                else if (m == Items.Mat.DUCT_TAPE) { b(tmp, GREY, 0, 0, 0, .4f, .16f, .4f); b(tmp, DKGREY, 0, 0, 0, .18f, .17f, .18f); }
                else if (m == Items.Mat.BONE) { b(tmp, BONE, 0, -.2f, 0, .12f, .12f, .6f); b(tmp, BONE, 0, -.2f, .3f, .22f, .16f, .1f); }
                else b(tmp, partColor(m), 0, -.15f, 0, .32f, .2f, .32f, m.kind.equals("boss"));
                break;
            }
        }
    }
    public static int herbColor(Items.Mat m) {
        switch (m) { case GLOWCAP: return CYAN; case BITTERROOT: return 0xD9A066; case FERN_FROND: return GREEN; case SWAMP_LILY: return 0xFF77A8;
            case LAVA_PEPPER: return RED; case ASH_SAGE: return PORC2; case CRYSTAL_MOSS: return 0x8FE0FF; default: return WHITE; }
    }
    public static int partColor(Items.Mat m) {
        switch (m) { case RAT_TAIL: return PINK; case MOLE_CLAW: return PINK; case SPORE_SAC: return GREEN; case RAPTOR_HIDE: return DKGREEN; case PTERO_LEATHER: return BROWN;
            case TRIKE_HORN: return BONE; case SALAMANDER_SCALE: return ORANGE; case BEETLE_SHELL: return BLACK; case BAT_WING: return ORANGE; case CRYSTAL_SHARD: return CYAN;
            case JELLY_GOO: return 0xFF77A8; case MIMIC_TOOTH: return WHITE; case MOLE_CROWN: return GOLD; case TINA_BOW: return 0xFF77A8; case WYRM_HEART: return RED; default: return GREY; }
    }
    public static int brewColor(Items.Brew b) {
        switch (b) { case HEALING_BREW: return RED; case STAMINA_TEA: return GREEN; case FIRE_SALVE: return ORANGE; case IRON_GUT: return GREY; case RAGE_PEPPER: return 0xA22633; case CLARITY_MOSS: return CYAN; default: return DKBROWN; }
    }
    public static int ammoColor(Ammo a) {
        switch (a) { case TP: return WHITE; case PEBBLE: return GREY; case BOLT: return RED; case AEROSOL: return SLIPPER; case EGG: return BONE; case MAGMA: return ORANGE; default: return WHITE; }
    }

    public void proj(Proj p, float time) {
        tmp.idt().translate(p.x, p.y, p.z);
        if (p.owner == Game.P_PLAYER) {
            Weapon w = Weapon.values()[p.kind];
            switch (w) {
                case TP_ROLL: tmp.rotate(Vector3.X, time * 720); b(tmp, WHITE, 0, 0, 0, .3f, .34f, .3f); break;
                case SLINGSHOT: b(tmp, GREY, 0, 0, 0, .16f, .16f, .16f); break;
                case PLUNGER_BOW: tmp.rotate(Vector3.Y, MathUtils.atan2(p.vx, p.vz) * MathUtils.radDeg); b(tmp, BROWN, 0, 0, 0, .05f, .05f, .8f); b(tmp, RED, 0, 0, .4f, .2f, .2f, .1f); break;
                case AEROSOL_TORCH: { float s = .3f + (0.45f - p.life) * 1.6f; b(tmp, p.life > .25f ? YELLOW : ORANGE, 0, 0, 0, s, s, s, true); break; }
                case EGG_GRENADE: tmp.rotate(Vector3.X, time * 400); b(tmp, BONE, 0, 0, 0, .3f, .4f, .3f); break;
                case MAGMA_SLING: b(tmp, ORANGE, 0, 0, 0, .3f, .3f, .3f, true); break;
                default: b(tmp, WHITE, 0, 0, 0, .2f, .2f, .2f);
            }
        } else {
            Enemy e = Enemy.values()[p.kind - 100];
            int c = e == Enemy.SPORE_SPITTER ? GREEN : e == Enemy.FLOATING_JELLY ? 0xFF77A8 : e == Enemy.PORCELAIN_GOD ? WHITE : ORANGE;
            float s = p.radius * 1.1f;
            tmp.rotate(Vector3.Y, time * 300);
            b(tmp, c, 0, 0, 0, s, s, s, c != WHITE);
        }
    }

    // ------------------------------------------------------------------ camps, porta-potties, NPCs
    /** A camp: the toilet, a lean-to tent, a campfire and a TP-roll banner on a pipe. */
    public void camp(Toilet t, boolean active, float time) {
        if (t.kind == Game.T_GOLDEN) { toilet(t.x, t.y, t.z, 0, true, false, false); return; }
        if (t.kind == Game.T_PORTA) {
            root(tmp, t.x, t.y, t.z, 0, 1);
            b(tmp, 0x0099DB, 0, 1.15f, 0, 1.3f, 2.3f, 1.3f); b(tmp, 0x124E89, 0, 2.35f, 0, 1.4f, .12f, 1.4f);
            b(tmp, 0x124E89, 0, 1.1f, .66f, 1f, 2f, .04f); b(tmp, YELLOW, 0, 1.85f, .69f, .22f, .22f, .02f, true);   // the moon on the door
            b(tmp, WHITE, .3f, 1.1f, .7f, .08f, .2f, .04f);
            if (active) b(tmp, CYAN, 0, 2.9f + MathUtils.sin(time * 3) * .08f, 0, .2f, .2f, .2f, true);
            return;
        }
        if (!skipToilet) toilet(t.x, t.y, t.z, 0, false, active, false);
        root(tmp, t.x, t.y, t.z, 0, 1);
        // tent behind
        limb(tmp, 0xB55088, -1.1f, 0, -1.8f, 0, 0, -35, 0, 1.1f, 0, .08f, 2.4f, 2.4f);
        limb(tmp, 0x8B3A6B, 1.1f, 0, -1.8f, 0, 0, 35, 0, 1.1f, 0, .08f, 2.4f, 2.4f);
        // campfire
        b(tmp, DKBROWN, 1.8f, .08f, 1.2f, .9f, .12f, .2f); b(tmp, DKBROWN, 1.8f, .08f, 1.2f, .2f, .12f, .9f);
        float f = 1 + MathUtils.sin(time * 13 + t.x) * .15f;
        b(tmp, ORANGE, 1.8f, .3f, 1.2f, .45f * f, .4f * f, .45f * f, true); b(tmp, YELLOW, 1.8f, .55f, 1.2f, .22f * f, .35f * f, .22f * f, true);
        // banner: a TP roll on a pipe, the universal sign of a camp down here
        b(tmp, 0x6E6E7A, -1.5f, 1.3f, .6f, .1f, 2.6f, .1f); b(tmp, WHITE, -1.5f, 2.6f, .6f, .35f, .4f, .35f);
        b(tmp, WHITE, -1.3f, 2.1f + MathUtils.sin(time * 2) * .05f, .6f, .14f, .9f, .02f);
    }

    public void npc(Npc n, float time) {
        root(root, n.x, n.y, n.z, n.yaw, 1);
        float talk = MathUtils.sin(time * 3) * 4;
        switch (n.job) {
            case ELDER: { // an old mushroom with a beard
                b(root, CREAM, 0, .7f, 0, .7f, 1.4f, .7f); b(root, MAGENTA, 0, 1.6f, 0, 1.9f, .5f, 1.9f); b(root, MAGENTA, 0, 1.95f, 0, 1.2f, .3f, 1.2f);
                b(root, BLACK, -.16f, 1.05f, .36f, .1f, .1f, .02f); b(root, BLACK, .16f, 1.05f, .36f, .1f, .1f, .02f);
                b(root, WHITE, 0, .6f, .37f, .45f, .55f, .05f); for (int k = 0; k < 4; k++) b(root, YELLOW, MathUtils.cosDeg(k * 90) * .6f, 1.86f, MathUtils.sinDeg(k * 90) * .6f, .14f, .06f, .14f, true);
                limb(root, CREAM, .45f, 1f, 0, -30 + talk, 0, 0, 0, -.3f, 0, .14f, .6f, .14f); break; }
            case GEOLOGIST: {
                person(root, 0x5A6988, 0xE4A672, 0x4D3528, talk);
                b(root, YELLOW, 0, 1.92f, 0, .5f, .16f, .48f); b(root, YELLOW, 0, 1.86f, .2f, .5f, .04f, .2f);   // hard hat
                b(root, PORC, -.38f, 1.0f, .25f, .3f, .4f, .04f);                                                // clipboard
                b(root, BLACK, -.1f, 1.68f, .21f, .1f, .06f, .02f); b(root, BLACK, .1f, 1.68f, .21f, .1f, .06f, .02f); break; }
            case HANK: {
                person(root, 0x124E89, SKIN, 0x8A8A8A, talk);
                b(root, RED, 0, 1.9f, .04f, .46f, .12f, .5f); b(root, RED, 0, 1.86f, .26f, .4f, .04f, .16f);           // cap
                b(root, 0x6E6E7A, .4f, .9f, .2f, .08f, .6f, .08f); b(root, 0x6E6E7A, .4f, 1.22f, .28f, .2f, .08f, .2f); // wrench
                b(root, 0x8A8A8A, 0, 1.47f, .21f, .3f, .14f, .03f); break; }                                         // big beard
            default: { // the Toilet Oracle: an enormous ancient toilet with eyes
                Matrix4 f = new Matrix4(root).scale(2.2f, 2.2f, 2.2f);
                b(f, PORC2, 0, .18f, .05f, .35f, .36f, .45f); b(f, PORC2, 0, .42f, .12f, .55f, .16f, .7f); b(f, PORC2, 0, .78f, -.28f, .58f, .62f, .2f);
                float glow = .6f + MathUtils.sin(time * 2) * .4f;
                b(f, CYAN, -.14f, .9f, -.17f, .1f, .08f * glow + .02f, .02f, true); b(f, CYAN, .14f, .9f, -.17f, .1f, .08f * glow + .02f, .02f, true);
                b(f, PURPLE, 0, 1.2f, -.28f, .3f, .05f, .1f);
            }
        }
        // a floating ! until you've talked, then a ? while the job is open
        tmp.idt().translate(n.x, n.y + 3f + MathUtils.sin(time * 3) * .1f, n.z).rotate(Vector3.Y, time * 90);
        b(tmp, YELLOW, 0, .25f, 0, .12f, .4f, .12f, true); b(tmp, YELLOW, 0, -.1f, 0, .12f, .12f, .12f, true);
    }
    void person(Matrix4 r, int clothes, int skin, int hair, float talk) {
        b(r, clothes, -.15f, .4f, 0, .2f, .8f, .22f); b(r, clothes, .15f, .4f, 0, .2f, .8f, .22f);
        b(r, clothes, 0, 1.1f, 0, .6f, .7f, .36f); b(r, skin, 0, 1.65f, 0, .4f, .4f, .38f); b(r, hair, 0, 1.6f, -.17f, .42f, .4f, .08f);
        limb(r, clothes, -.38f, 1.4f, 0, -20, 0, 10, 0, -.3f, 0, .16f, .6f, .16f);
        limb(r, clothes, .38f, 1.4f, 0, -40 + talk * 5, 0, -10, 0, -.3f, 0, .16f, .6f, .16f);
    }

    // ------------------------------------------------------------------ mine cart and raft rides
    private final Matrix4 rm = new Matrix4();
    public void ride(Game g, float time) {
        boolean cart = g.rideKind == 0;
        float scroll = g.fallDepth;
        // ground: rails and sleepers, or the lightning sea
        for (int k = -2; k < 40; k++) {
            float z = k * 2.5f - (scroll % 2.5f);
            if (cart) {
                rm.idt().translate(0, -.1f, z); b(rm, DKBROWN, 0, 0, 0, 3.6f, .15f, .5f);
                b(rm, GREY, -1f, .12f, 0, .12f, .12f, 2.6f); b(rm, GREY, 1f, .12f, 0, .12f, .12f, 2.6f);
                b(rm, 0x3A2F3B, -6, 2, 0, 2, 7, 2.6f); b(rm, 0x3A2F3B, 6, 2, 0, 2, 7, 2.6f);    // tunnel walls
                if (((int) ((scroll + k * 2.5f) / 2.5f)) % 6 == 0) { b(rm, BROWN, -4.5f, 2.5f, 0, .4f, 5, .4f); b(rm, BROWN, 4.5f, 2.5f, 0, .4f, 5, .4f); b(rm, BROWN, 0, 5, 0, 9.4f, .4f, .4f);
                    b(rm, YELLOW, 0, 4.6f, 0, .2f, .3f, .2f, true); }                                  // support frames with lamps
            } else {
                int c = ((k + (int) (scroll / 2.5f)) & 1) == 0 ? 0x124E89 : 0x0E3A6A;
                rm.idt().translate(0, -.4f + MathUtils.sin(time * 2 + k) * .1f, z); b(rm, c, 0, 0, 0, 40, .2f, 2.5f);
            }
        }
        // hazards ahead
        for (FallThing f : g.fallThings) {
            float z = f.depth - scroll + 4;
            if (z < -6 || z > 95 || f.done && f.kind != 20) continue;
            rm.idt().translate(f.x, 0, z);
            switch (f.kind) {
                case 10: b(rm, BROWN, -f.x, 1.2f, 0, 8, .5f, .5f); b(rm, RED, -f.x, 1.5f, 0, 1, .2f, .55f, true); break;            // beam at head height
                case 11: b(rm, DKGREY, 0, .6f, 0, 1.8f, 1.2f, 1.4f); b(rm, GREY, 0, 1.2f, 0, 1.2f, .4f, 1f); break;
                case 12: b(rm, BLACK, -f.x, -.05f, 0, 4.5f, .05f, 2.6f); break;                                                   // gap in the track
                case 13: b(rm, WHITE, 0, .6f + MathUtils.sin(time * 4) * .1f, 0, .5f, .5f, .5f); b(rm, YELLOW, 0, 1.6f, 0, .06f, 2, .06f, true); break;
                case 20: { float warn = MathUtils.clamp(1 - (z - 3) / 30f, 0, 1);                                                // lightning: circle, then a strike
                    if (!f.done) { b(rm, YELLOW, 0, -.25f, 0, f.r * 2 * warn, .04f, f.r * 2 * warn, true); if (z < 10) b(rm, WHITE, 0, 10, 0, .3f, 20, .3f, true); }
                    else if (z > -6 && z < 2) b(rm, WHITE, 0, 10, 0, .5f, 20, .5f, true);
                    break; }
                case 21: for (int i = 0; i < 5; i++) { float a = time * 3 + i; b(rm, DKGREEN, (i - 2) * .9f, .2f + Math.abs(MathUtils.sin(a)) * 1.2f, 0, .8f, .8f, .8f); }
                    b(rm, YELLOW, 1.9f, 1.2f, .3f, .15f, .15f, .1f, true); break;                                                // sea serpent humps
                case 22: for (int i = 0; i < 8; i++) { float a = time * 4 + i * .785f; b(rm, 0x8FE0FF, MathUtils.cos(a) * f.r, -.2f, MathUtils.sin(a) * f.r, .5f, .1f, .5f, true); } break;
                case 23: b(rm, DKBROWN, 0, -.1f, 0, .5f, .12f, .25f); b(rm, YELLOW, 0, 1f, 0, .06f, 2, .06f, true); break;
            }
        }
        // Dale in his ride
        Player p = g.p;
        rm.idt().translate(p.x, p.y, 0);
        if (cart) {
            b(rm, 0x5A4A3A, 0, .7f, 0, 1.6f, .9f, 2f); b(rm, 0x3A2F3B, 0, 1.17f, 0, 1.7f, .1f, 2.1f);
            for (int i = 0; i < 4; i++) b(rm, BLACK, i < 2 ? -.7f : .7f, .25f, i % 2 == 0 ? -.6f : .6f, .2f, .45f, .45f);
            dale(p.x, p.y + .45f, .1f, 0, PState.SIT, 1, 1, 0, 0, 0, null, null, false, 0, true);
        } else {
            for (int i = 0; i < 5; i++) b(rm, i % 2 == 0 ? BROWN : DKBROWN, (i - 2) * .55f, -.1f, 0, .5f, .4f, 3f);
            b(rm, BROWN, 0, 1.6f, -1, .12f, 3.2f, .12f); b(rm, WHITE, .5f, 2.2f + MathUtils.sin(time * 3) * .05f, -1, 1f, 1.4f, .04f);   // shower curtain sail
            toilet(p.x - .6f, .1f, .4f, 0, false, false, true);
            dale(p.x + .6f, .1f, .3f, 0, PState.SIT, 1, 1, 0, 0, 0, Weapon.PLUNGER, null, false, 0, false);
        }
    }

    public void hole(float x, float y, float z, float time) {
        tmp.idt().translate(x, y, z);
        b(tmp, BLACK, 0, .03f, 0, 4.4f, .06f, 4.4f);
        for (int k = 0; k < 12; k++) {
            float a = k * 30 + time * 20;
            b(tmp, k % 2 == 0 ? ORANGE : YELLOW, MathUtils.cosDeg(a) * 2.5f, .1f, MathUtils.sinDeg(a) * 2.5f, .5f, .12f, .5f, true);
        }
        b(tmp, YELLOW, 0, 6, 0, .2f, 12, .2f, true);
    }

    @Override public void dispose() {
        disposeLayer();
        for (Model c : cubes.values()) c.dispose();
        for (Model c : glows.values()) c.dispose();
    }
    void disposeLayer() {
        if (terrainModel != null) terrainModel.dispose();
        if (liquidModel != null) liquidModel.dispose();
        if (statics != null) statics.dispose();
        terrainModel = liquidModel = null; statics = null; terrainInst = liquidInst = null;
    }
}
