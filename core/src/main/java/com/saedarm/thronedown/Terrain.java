package com.saedarm.thronedown;

import com.saedarm.thronedown.Items.Biome;

import java.util.Random;

/**
 * Heightfield + biome map for one cavern layer. Everything comes from (run seed, layer), so every descent
 * gets a different map: where you land, where the boss sits, the biome patches, hill shape, how wet it is.
 */
public final class Terrain {
    public static final float R = 90f;            // world is x,z in [-R, R]
    public static final int N = 181;              // grid points per side (1 unit per cell)
    public static final float CELL = 2 * R / (N - 1);
    public static final float ARENA_R = 16f;

    public final float[] h = new float[N * N];
    public final byte[] biome = new byte[N * N];
    public final Defs.Layer layer;
    public final float spawnX, spawnZ, bossX, bossZ;
    public final Biome[] biomes;
    private final float[] seedX, seedZ; private final int[] seedB;
    private final float rough, hills, wet;
    private final float[] lattice = new float[64 * 64];

    public Terrain(Defs.Layer layer, long seed) {
        this.layer = layer;
        Random r = new Random(seed * 31 + layer.ordinal() * 977);
        for (int i = 0; i < lattice.length; i++) lattice[i] = r.nextFloat() * 2 - 1;
        // layout: land on one side, boss on the far side (not always straight across)
        float a = r.nextFloat() * 6.2832f, b = a + (float) Math.PI + (r.nextFloat() - .5f) * 1.3f;
        spawnX = (float) Math.cos(a) * (R - 26); spawnZ = (float) Math.sin(a) * (R - 26);
        bossX = (float) Math.cos(b) * (R - 30); bossZ = (float) Math.sin(b) * (R - 30);
        rough = layer.rough * (.75f + r.nextFloat() * .6f);
        hills = layer.hills * (.6f + r.nextFloat() * .8f);
        wet = .6f + r.nextFloat() * .9f;
        // biome patches: 9 seeds, every biome of the layer appears at least once
        biomes = Biome.of(layer);
        int ns = 9; seedX = new float[ns]; seedZ = new float[ns]; seedB = new int[ns];
        for (int i = 0; i < ns; i++) {
            float sa = r.nextFloat() * 6.2832f, sd = (float) Math.sqrt(r.nextFloat()) * (R - 10);
            seedX[i] = (float) Math.cos(sa) * sd; seedZ[i] = (float) Math.sin(sa) * sd;
            seedB[i] = i < 4 ? i : r.nextInt(4);
        }
        // the Crust always gets a big mushroom forest
        if (layer == Defs.Layer.CRUST) { seedB[4] = 0; seedB[5] = 0; }
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            float x = -R + i * CELL, z = -R + j * CELL;
            int bi = biomeIndex(x, z);
            biome[j * N + i] = (byte) bi;
            h[j * N + i] = gen(x, z, biomes[bi]);
        }
    }

    private int biomeIndex(float x, float z) {
        // wobbly voronoi
        float wx = x + noise(x * .05f + 40, z * .05f) * 9, wz = z + noise(x * .05f, z * .05f + 40) * 9;
        float best = 1e9f; int bi = 0;
        for (int k = 0; k < seedX.length; k++) { float dx = wx - seedX[k], dz = wz - seedZ[k], d = dx * dx + dz * dz; if (d < best) { best = d; bi = seedB[k]; } }
        return bi;
    }
    public Biome biomeAt(float x, float z) {
        int i = Math.round((Math.max(-R, Math.min(R, x)) + R) / CELL), j = Math.round((Math.max(-R, Math.min(R, z)) + R) / CELL);
        return biomes[biome[Math.min(N - 1, j) * N + Math.min(N - 1, i)]];
    }

    private float lat(int x, int z) { return lattice[(x & 63) + (z & 63) * 64]; }
    private float noise(float x, float z) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        float fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        float a = lat(xi, zi), b = lat(xi + 1, zi), c = lat(xi, zi + 1), d = lat(xi + 1, zi + 1);
        return a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz;
    }
    private float fbm(float x, float z) {
        float s = 0, amp = 1, f = 1;
        for (int o = 0; o < 4; o++) { s += amp * noise(x * f, z * f); amp *= 0.5f; f *= 2.03f; }
        return s;
    }
    private static float smooth(float e0, float e1, float x) { float t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0))); return t * t * (3 - 2 * t); }

    private float gen(float x, float z, Biome b) {
        float y = fbm(x * 0.035f * rough, z * 0.035f * rough) * hills;
        y += noise(x * 0.25f, z * 0.25f) * 0.5f;
        switch (b) {
            case MUSHROOM_FOREST: case CRYSTAL_GARDEN: y *= .55f; break;                        // flatter, room for the giants
            case BONE_FIELD: case ASH_DUNES: y += (float) Math.sin(x * .18f + noise(x * .05f, z * .05f) * 3) * 1.6f; break; // dunes / ridges
            case BASALT_FOREST: case GEODE_HOLLOWS: y += Math.abs(noise(x * .12f, z * .12f)) * 4f; break;
            case SWAMP: y -= 2.2f; break;
            case LAVA_FIELDS: y -= 1.6f * wet; break;
            case FLOATING_ISLES: case GRAVITY_GARDEN: y += 1.5f; break;
            default: break;
        }
        if (layer.liquid != 0) y += fbm(x * 0.02f + 9, z * 0.02f + 3) * 4f * wet;
        float d = (float) Math.sqrt(x * x + z * z);
        y += smooth(R - 22, R - 2, d) * 34f;                                       // cavern wall bowl
        float ds = dist(x, z, spawnX, spawnZ), db = dist(x, z, bossX, bossZ);
        y = mix(y, 1.0f, 1 - smooth(5, 12, ds));
        y = mix(y, 0.5f, 1 - smooth(ARENA_R - 2, ARENA_R + 8, db));
        // a dry, winding path from the landing pad to the arena, above any liquid
        if (layer.liquid != 0) {
            float px = bossX - spawnX, pz = bossZ - spawnZ, pl = (float) Math.sqrt(px * px + pz * pz);
            float t = Math.max(0, Math.min(1, ((x - spawnX) * px + (z - spawnZ) * pz) / (pl * pl)));
            float cx = spawnX + px * t, cz = spawnZ + pz * t;
            float wig = (float) Math.sin(t * 9) * 10;
            float path = Math.abs((x - cx) * (-pz / pl) + (z - cz) * (px / pl) - wig);
            y += (1 - smooth(2.5f, 6f, path)) * Math.max(0, layer.liquidY + 1.2f - y);
        }
        return y;
    }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
    private static float dist(float x, float z, float x2, float z2) { float dx = x - x2, dz = z - z2; return (float) Math.sqrt(dx * dx + dz * dz); }

    public float height(float x, float z) {
        float fx = (Math.max(-R, Math.min(R - 0.001f, x)) + R) / CELL, fz = (Math.max(-R, Math.min(R - 0.001f, z)) + R) / CELL;
        int i = (int) fx, j = (int) fz; fx -= i; fz -= j;
        float a = h[j * N + i], b = h[j * N + i + 1], c = h[(j + 1) * N + i], d = h[(j + 1) * N + i + 1];
        return a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz;
    }
    public float at(int i, int j) { return h[j * N + i]; }
    public Biome biomeAtCell(int i, int j) { return biomes[biome[j * N + i]]; }
    public boolean inLiquid(float x, float z) { return layer.liquid != 0 && height(x, z) < layer.liquidY; }
    public float slope(float x, float z) {
        float hx = height(x + .5f, z) - height(x - .5f, z), hz = height(x, z + .5f) - height(x, z - .5f);
        return (float) Math.sqrt(hx * hx + hz * hz);
    }
}
