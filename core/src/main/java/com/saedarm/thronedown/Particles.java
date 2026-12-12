package com.saedarm.thronedown;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/** Box particles: sparks, dust, splinters, porcelain shards. Fixed pool, no allocation. */
public final class Particles {
    static final int MAX = 1500;
    final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX], vx = new float[MAX], vy = new float[MAX], vz = new float[MAX],
            life = new float[MAX], max = new float[MAX], size = new float[MAX], grav = new float[MAX];
    final int[] col = new int[MAX]; final boolean[] glow = new boolean[MAX];
    int n;
    private final Matrix4 m = new Matrix4();

    public void burst(float px, float py, float pz, int count, int color, float speed, float sz, float lifeS, float g, boolean gl) {
        for (int i = 0; i < count; i++) {
            int k = n < MAX ? n++ : MathUtils.random(MAX - 1);
            x[k] = px; y[k] = py; z[k] = pz;
            float a = MathUtils.random(6.283f), e = MathUtils.random(-.3f, 1.2f), s = speed * MathUtils.random(.4f, 1f);
            vx[k] = MathUtils.cos(a) * MathUtils.cos(e) * s; vz[k] = MathUtils.sin(a) * MathUtils.cos(e) * s; vy[k] = MathUtils.sin(e) * s;
            life[k] = max[k] = lifeS * MathUtils.random(.6f, 1.2f); size[k] = sz * MathUtils.random(.6f, 1.3f); grav[k] = g; col[k] = color; glow[k] = gl;
        }
    }

    public void update(float dt, Terrain t) {
        for (int i = 0; i < n; i++) {
            life[i] -= dt;
            if (life[i] <= 0) { n--; copy(n, i); i--; continue; }
            vy[i] -= grav[i] * dt;
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; z[i] += vz[i] * dt;
            if (t != null && grav[i] > 0) { float g = t.height(x[i], z[i]); if (y[i] < g) { y[i] = g; vy[i] *= -.3f; vx[i] *= .6f; vz[i] *= .6f; } }
        }
    }
    private void copy(int from, int to) {
        x[to] = x[from]; y[to] = y[from]; z[to] = z[from]; vx[to] = vx[from]; vy[to] = vy[from]; vz[to] = vz[from];
        life[to] = life[from]; max[to] = max[from]; size[to] = size[from]; grav[to] = grav[from]; col[to] = col[from]; glow[to] = glow[from];
    }
    public void clear() { n = 0; }

    public void draw(Art art) {
        for (int i = 0; i < n; i++) {
            float s = size[i] * Math.min(1, life[i] / max[i] * 2);
            m.idt().translate(x[i], y[i], z[i]).scale(s, s, s);
            art.box(col[i], m, glow[i]);
        }
    }
}
