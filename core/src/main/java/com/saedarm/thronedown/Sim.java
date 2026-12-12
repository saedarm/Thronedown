package com.saedarm.thronedown;

import com.saedarm.thronedown.Defs.*;

/** Headless balance run: bots play the whole descent. ./gradlew core:sim -Pruns=40 */
public final class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 40;
        float[] skills = {0.25f, 0.6f, 0.9f};
        int L = Layer.values().length;
        System.out.printf("%d runs per skill, 45 min game-time cap%n", runs);
        for (float skill : skills) {
            int[] reached = new int[L + 1]; long[] layerTime = new long[L]; int[] layerDeaths = new int[L]; int[] layerClears = new int[L];
            int wins = 0; long totalKills = 0, totalBroken = 0;
            for (int i = 0; i < runs; i++) {
                Game g = new Game(1000 + i);
                Bot b = new Bot(skill, 77 + i);
                Input in = new Input();
                int maxTicks = 60 * 60 * 45;
                int cur = 0, deathsAt = 0; long t0 = 0;
                for (int t = 0; t < maxTicks; t++) {
                    b.fill(g, in);
                    g.tick(in);
                    g.clearEvents();
                    if (g.layer.ordinal() != cur) {
                        layerTime[cur] += t - t0; layerDeaths[cur] += g.deaths - deathsAt; layerClears[cur]++;
                        cur = g.layer.ordinal(); t0 = t; deathsAt = g.deaths;
                    }
                    if (g.mode == Game.Mode.VICTORY) { wins++; layerTime[cur] += t - t0; layerDeaths[cur] += g.deaths - deathsAt; layerClears[cur]++; cur = L; break; }
                }
                if (cur < L) { layerDeaths[cur] += g.deaths - deathsAt; }
                reached[Math.min(cur, L)]++;
                totalKills += g.kills; totalBroken += g.broken;
            }
            System.out.printf("%nskill %.2f   finished the game: %d/%d   avg kills %d   avg weapons broken %.1f%n", skill, wins, runs, totalKills / runs, totalBroken / (float) runs);
            for (int l = 0; l < L; l++) {
                Layer ly = Layer.values()[l];
                System.out.printf("  %-16s cleared %3d/%-3d  avg time %5.1f min  deaths there %4.1f per run%n", ly.label, layerClears[l], runs,
                        layerClears[l] == 0 ? 0 : layerTime[l] / 60f / 60f / layerClears[l], layerDeaths[l] / (float) runs);
            }
        }
        // a player who ignores hazards: walks straight at the Mole King and never dodges
        Game g = new Game(5);
        g.warpTo(Layer.CRUST);
        float bx = g.terrain.bossX, bz = g.terrain.bossZ, bl = (float) Math.sqrt(bx * bx + bz * bz);
        g.p.x = bx - bx / bl * (Terrain.ARENA_R - 1); g.p.z = bz - bz / bl * (Terrain.ARENA_R - 1);
        Input in = new Input();
        int t = 0;
        for (; t < 60 * 60 * 5 && g.deaths == 0; t++) {
            in.camYaw = (float) Math.atan2(g.boss.x - g.p.x, g.boss.z - g.p.z); in.moveZ = 1;
            if (t % 20 == 0) in.presses |= Input.ATTACK;
            g.tick(in); g.clearEvents();
        }
        System.out.printf("%nno-dodge face-tank vs Mole King: %s after %.0f s (boss at %d%%)%n", g.deaths > 0 ? "died" : "survived", t / 60f, (int) (g.boss.hpFrac() * 100));
    }
}
