package com.saedarm.thronedown;

import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Game.*;

import java.util.Random;

/** Plays Dale. Fills the same Input struct a player does. Used for --autoplay and the Sim balance run. */
public final class Bot {
    public float skill;                 // 0..1: reaction to telegraphs, aim, greed
    private final Random r;
    private float stuckT, lastX, lastZ, strafeT, strafeDir = 1, thinkT;
    private int heldTicks; private float stuckTotal, wanderT, wanderYaw; private final java.util.HashMap<Integer, Float> ignore = new java.util.HashMap<>();
    private final java.util.HashSet<Pickup> giveUp = new java.util.HashSet<>(); private Pickup chasing; private float chaseT;

    public Bot(float skill, long seed) { this.skill = skill; r = new Random(seed); }

    public void fill(Game g, Input in) {
        in.moveX = in.moveZ = 0; in.aiming = false; in.sprint = false; in.attackHeld = false; in.aimPitch = 0;
        if (g.mode == Game.Mode.FALL) { fall(g, in); return; }
        if (g.mode == Game.Mode.RIDE) { ride(g, in); return; }
        if (g.mode != Game.Mode.PLAY) return;
        Player p = g.p;
        if (p.state == PState.SIT) { campShop(g); return; }

        // stuck? wiggle
        if (Game.dist2(p.x, p.z, lastX, lastZ) < .02f) stuckT += Game.DT; else stuckT = 0;
        lastX = p.x; lastZ = p.z;
        if (stuckT > 1.2f) { strafeT = .8f; strafeDir = r.nextBoolean() ? 1 : -1; stuckT = 0; in.presses |= Input.JUMP; stuckTotal += 1.2f; }
        if (Game.dist2(p.x, p.z, lastX, lastZ) > .001f && stuckT == 0) stuckTotal = Math.max(0, stuckTotal - Game.DT * .2f);
        if (stuckTotal > 6) { stuckTotal = 0; wanderT = 4; wanderYaw = r.nextFloat() * 6.28f; Mob any = nearestMob(g, 200, false); if (any != null) ignore.put(any.id, g.time + 40); }
        if (wanderT > 0) { wanderT -= Game.DT; walkTo(g, in, p.x + (float) Math.sin(wanderYaw) * 10, p.z + (float) Math.cos(wanderYaw) * 10, true); return; }

        Mob threat = nearestMob(g, 22, true);
        if (threat == null) threat = nearestMob(g, 9, false);
        if (p.hp < 45 && (p.brews[Items.Brew.JERKY.ordinal()] + p.brews[Items.Brew.HEALING_BREW.ordinal()]) > 0 && (threat == null || dist(p, threat) > 6)) { in.presses |= Input.EAT; return; }
        if (p.melee.w != Weapon.FISTS && p.melee.dur < 6 && p.mats[Items.Mat.DUCT_TAPE.ordinal()] > 0) in.presses |= Input.REPAIR;

        float tx, tz; boolean interactAtTarget = false;
        if (threat != null) { fight(g, in, threat); return; }
        Pickup wp = nearestWeapon(g, 26);
        if (wp != chasing) { chasing = wp; chaseT = 0; } else if ((chaseT += Game.DT) > 10) { giveUp.add(wp); wp = null; }
        Toilet throne = null; for (Toilet t : g.toilets) if (t.kind == Game.T_GOLDEN) throne = t;
        if (throne != null) { tx = throne.x; tz = throne.z; interactAtTarget = true; }
        else if (wp != null && g.p.pack.size() < Game.BACKPACK) { tx = wp.x; tz = wp.z; interactAtTarget = true; }
        else if (g.holeOpen) { tx = g.holeX; tz = g.holeZ; }
        else if (g.boss != null && !g.bossDead && p.hp > 70) { tx = g.boss.x; tz = g.boss.z; }
        else {
            Mob any = nearestMob(g, 200, false);
            if (any != null && p.hp > 60) { tx = any.x; tz = any.z; }
            else if (g.boss != null && !g.bossDead) { // heal up at a toilet first
                Toilet best = null; float bd = 1e9f;
                for (Toilet t : g.toilets) { float d = Game.dist2(p.x, p.z, t.x, t.z); if (d < bd) { bd = d; best = t; } }
                if (best != null && p.hp < 70) { tx = best.x; tz = best.z; interactAtTarget = true; } else { tx = g.boss.x; tz = g.boss.z; }
            } else { tx = 0; tz = 0; }
        }
        walkTo(g, in, tx, tz, true);
        if (interactAtTarget && Game.dist2(p.x, p.z, tx, tz) < 4) in.presses |= Input.INTERACT;
    }

    void fight(Game g, Input in, Mob m) {
        Player p = g.p;
        float d = dist(p, m);
        in.camYaw = (float) Math.atan2(m.x - p.x, m.z - p.z);
        // read telegraphs
        if (m.state == MState.WINDUP && m.atk != null && d < m.atk.range + m.def.radius + 2.5f && p.stamina > 22) {
            float reactAt = m.atk.windup * (0.45f + 0.5f * (1 - skill));
            if (m.t > reactAt && r.nextFloat() < 0.2f + 0.8f * skill) {
                in.moveX = strafeDir; in.moveZ = -.3f;
                if (m.atk.kind == AttackKind.SLAM && r.nextFloat() < .5f) in.presses |= Input.JUMP; else in.presses |= Input.DODGE;
                if (r.nextFloat() < .3f) strafeDir = -strafeDir;
                return;
            }
        }
        boolean hasRanged = p.ranged != null && p.ammo[p.ranged.w.ammo.ordinal()] > 0;
        float reach = p.melee.w.reach + m.def.radius;
        boolean flyerOutOfReach = m.def.flies && m.y - p.y > 2.5f;
        if (hasRanged && (flyerOutOfReach || d > 7 && d < 24 && r.nextFloat() < .5f + .4f * skill)) {
            in.moveX = strafeDir * .6f; in.presses |= Input.FIRE;
            if (p.ranged.w == Weapon.AEROSOL_TORCH) { in.aiming = true; in.attackHeld = true; }
            if (r.nextFloat() < .01f) strafeDir = -strafeDir;
            if (p.lockId != m.id && r.nextFloat() < .05f) in.presses |= Input.LOCK;
            return;
        }
        if (d > reach - .3f) { walkTo(g, in, m.x, m.z, d > 8); return; }
        // in range: swing, sometimes go heavy, back off when tired
        if (p.stamina < 18) { in.moveZ = -1; return; }
        if (r.nextFloat() < .25f + .25f * skill) {
            boolean heavy = m.state == MState.RECOVER || m.state == MState.STAGGER;
            if (heavy && r.nextFloat() < .4f) { in.presses |= Input.HEAVY; heldTicks = 30; }
            else in.presses |= Input.ATTACK;
        }
        if (heldTicks > 0) { heldTicks--; in.attackHeld = true; }
    }

    void walkTo(Game g, Input in, float tx, float tz, boolean sprint) {
        Player p = g.p;
        float yaw = (float) Math.atan2(tx - p.x, tz - p.z);
        // avoid lava / deep water by probing ahead
        if (g.layer.liquid != 0) {
            for (int k = 0; k < 7; k++) {
                float a = yaw + (k == 0 ? 0 : (k % 2 == 1 ? 1 : -1) * ((k + 1) / 2) * .45f);
                float px = p.x + (float) Math.sin(a) * 3, pz = p.z + (float) Math.cos(a) * 3;
                if (!g.terrain.inLiquid(px, pz) || g.layer.liquid == 1 && k > 4) { yaw = a; break; }
            }
        }
        // steer around trunks, rocks and columns
        for (int pass = 0; pass < 2; pass++) {
            float fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
            Prop block = null; float best = 4.5f;
            for (Prop pr : g.props) {
                if (pr.r <= 0 || Math.abs(pr.x - p.x) > 8 || Math.abs(pr.z - p.z) > 8) continue;
                float ox = pr.x - p.x, oz = pr.z - p.z, along = ox * fx + oz * fz;
                if (along < 0 || along > best + pr.r) continue;
                float side = ox * fz - oz * fx;
                if (Math.abs(side) < pr.r + .7f) { best = along; block = pr; }
            }
            if (block == null) break;
            float side = (block.x - p.x) * fz - (block.z - p.z) * fx;
            yaw += side > 0 ? -.7f : .7f;
        }
        in.camYaw = yaw;
        in.moveZ = 1;
        if (strafeT > 0) { strafeT -= Game.DT; in.moveX = strafeDir; in.moveZ = .3f; }
        in.sprint = sprint && p.stamina > 40;
    }

    void fall(Game g, Input in) {
        Player p = g.p;
        float ax = 0, az = 0;
        for (FallThing f : g.fallThings) {
            if (f.done || f.depth < g.fallDepth || f.depth > g.fallDepth + 14) continue;
            float dx = p.x - f.x, dz = p.z - f.z, d = (float) Math.sqrt(dx * dx + dz * dz) + .01f;
            if (f.kind <= 1) { if (d < f.r + 2.2f) { ax += dx / d * 2; az += dz / d * 2; } }
            else if (skill > .4f) { ax -= dx / d * .5f; az -= dz / d * .5f; }
        }
        ax -= p.x * .08f; az -= p.z * .08f; // drift back toward the middle
        if (r.nextFloat() > skill * .9f + .1f) { ax = 0; az = 0; } // misread
        in.camYaw = 0; // forward = +z, right = -x
        in.moveZ = clamp(az); in.moveX = clamp(-ax);
    }

    void ride(Game g, Input in) {
        Player p = g.p;
        float want = p.x, worst = 0;
        for (FallThing f : g.fallThings) {
            if (f.done || f.depth < g.fallDepth || f.depth > g.fallDepth + 14) continue;
            if (f.kind == 10 || f.kind == 12) { if (f.depth - g.fallDepth < 4 && r.nextFloat() < .3f + .7f * skill) in.presses |= Input.JUMP; continue; }
            boolean good = f.kind == 13 || f.kind == 23;
            if (good) { if (skill > .4f) want = f.x; continue; }
            if (Math.abs(p.x - f.x) < f.r + 1.2f) { want = f.x > 0 ? f.x - f.r - 1.6f : f.x + f.r + 1.6f; worst = 1; }
        }
        if (r.nextFloat() > skill * .9f + .1f) want = p.x;
        in.camYaw = 0;
        if (g.rideKind == 0) in.moveX = clamp(-want / Game.LANE);
        else in.moveX = clamp((p.x - want) * .8f);
    }

    /** at a camp: what a sensible player does. heal brews, the best weapon it can make, armor, reinforce */
    void campShop(Game g) {
        Player p = g.p;
        for (int pass = 0; pass < 6; pass++) {
            Items.Recipe best = null; int bestScore = 0;
            for (Items.Recipe r : Items.RECIPES) {
                if (!g.canCraft(r)) continue;
                int score = r.kind == Items.R_BREW ? (r.brew.heal > 0 ? 50 : 10) : r.kind == Items.R_ARMOR ? 40 + r.armor.def : r.kind == Items.R_WEAPON ? (r.weapon.melee && r.weapon.dmg > p.melee.w.dmg ? 30 + r.weapon.dmg : 0) : 5;
                if (score > bestScore) { bestScore = score; best = r; }
            }
            if (best == null) break;
            g.craft(best);
        }
        if (g.canReinforce(p.melee)) g.reinforce(p.melee);
    }

    static float clamp(float v) { return Math.max(-1, Math.min(1, v)); }
    static float dist(Player p, Mob m) { float dx = m.x - p.x, dz = m.z - p.z; return (float) Math.sqrt(dx * dx + dz * dz); }

    Mob nearestMob(Game g, float range, boolean alertedOnly) {
        Mob best = null; float bd = range * range;
        for (Mob m : g.mobs) {
            if (m.state == MState.DEAD || alertedOnly && !m.alerted || m.def == Defs.Enemy.TOILET_MIMIC && !m.alerted) continue;
            if (m.def.boss() && g.p.hp < 50 && !m.alerted) continue;
            Float ig = ignore.get(m.id); if (ig != null && ig > g.time && !m.alerted) continue;
            float d = Game.dist2(g.p.x, g.p.z, m.x, m.z);
            if (d < bd) { bd = d; best = m; }
        }
        return best;
    }
    Pickup nearestWeapon(Game g, float range) {
        Pickup best = null; float bd = range * range;
        for (Pickup k : g.pickups) {
            if (k.taken || k.kind != Game.K_WEAPON || giveUp.contains(k)) continue;
            boolean have = false; for (Slot s : g.p.pack) if (s.w == k.w) have = true;
            if (have) continue;
            float d = Game.dist2(g.p.x, g.p.z, k.x, k.z);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }
}
