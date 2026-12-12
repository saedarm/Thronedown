package com.saedarm.thronedown;

import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Items.*;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

/**
 * All rules for Throne Down. Headless: no gdx imports, fixed 60 Hz tick.
 * It never draws or plays sound; it appends Events and the screen turns them into sound, particles and shake.
 */
public final class Game {
    // ------------------------------------------------------------------ feel constants
    public static final float DT = 1 / 60f;
    public static final float WALK = 6.2f, SPRINT = 9.6f, SWIM = 3.4f, ACCEL = 40f, GRAVITY = 26f, JUMP_V = 9.5f;
    public static final float DODGE_SPEED = 14f, DODGE_TIME = .42f, DODGE_IFRAMES = .30f, DODGE_COST = 20f;
    public static final float STAM_MAX = 100f, STAM_REGEN = 38f, STAM_DELAY = .6f, SPRINT_DRAIN = 14f, SWING_COST = 7f, HEAVY_COST = 22f;
    public static final float HEAVY_CHARGE_MAX = 1.0f, HEAVY_MULT = 2.2f, CRIT_MULT = 1.8f, CRIT_CHANCE = .10f;
    public static final float HURT_IFRAMES = .6f, LAVA_DPS = 16f, STEP_UP = 1.0f;
    public static final int MAX_HP = 100, BACKPACK = 8, MAX_BREW = 9;
    public static final float FALL_SPEED = 26f, FALL_STEER = 9f, SHAFT_R = 7f, FALL_LEN_FIRST = 520f, FALL_LEN = 300f;
    public static final float RIDE_LEN = 640f, LANE = 3.6f;
    public static final float[] DIFF_DMG = {.4f, .65f, .9f, 1.25f}, DIFF_HP = {.8f, 1f, 1.2f, 1.5f};
    public static final String[] DIFF_NAMES = {"Easy", "Normal", "Hard", "Constipated"};
    public static final int MAP_N = 60;   // map discovery grid (3 m cells)

    // ------------------------------------------------------------------ events
    public static final int E_SWING = 1, E_HIT = 2, E_CRIT = 3, E_FIRE = 4, E_PLAYER_HURT = 5, E_MOB_DIE = 6, E_WEAPON_BREAK = 7,
            E_PICKUP = 8, E_SAVE = 9, E_DEATH = 10, E_DODGE = 11, E_JUMP = 12, E_LAND = 13, E_BOSS_WAKE = 14, E_BOSS_DIE = 15,
            E_HOLE_OPEN = 16, E_LAYER_ENTER = 17, E_EXPLODE = 18, E_WINDUP = 19, E_MOB_ATTACK = 20, E_PROJ_WORLD = 21, E_FALL_HIT = 22,
            E_BURN = 23, E_VICTORY = 24, E_ALERT = 25, E_SLAM = 26, E_HEAVY = 27, E_RESPAWN = 28, E_EAT = 29, E_REPAIR = 30,
            E_BOSS_PHASE = 31, E_LAVA = 32, E_SPLASH = 33, E_FALL_START = 34, E_NO_AMMO = 35, E_LOCK = 36, E_FALL_GRAB = 37, E_THRONE = 38,
            E_EQUIP = 39, E_BLOCKED = 40, E_CAMP = 41, E_CRAFT = 42, E_NPC = 43, E_JOB_DONE = 44, E_MIMIC = 45, E_RIDE_START = 46,
            E_LIGHTNING = 47, E_SQUARES = 48, E_STOMP = 49, E_REFLECT = 50, E_NOTE = 51, E_DISCOVER = 52;

    public static final class Event { public int type, a; public float x, y, z; }
    public final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<Event> eventPool = new ArrayList<>();
    void ev(int type, int a, float x, float y, float z) {
        Event e = eventPool.isEmpty() ? new Event() : eventPool.remove(eventPool.size() - 1);
        e.type = type; e.a = a; e.x = x; e.y = y; e.z = z; events.add(e);
    }
    public void clearEvents() { eventPool.addAll(events); events.clear(); }

    // ------------------------------------------------------------------ world objects
    public enum Mode { FALL, RIDE, PLAY, DEAD, VICTORY }
    public enum PState { IDLE, SWING, CHARGE, HEAVY, DODGE, STAGGER, SIT, EAT, DEAD }
    public enum MState { IDLE, CHASE, WINDUP, ACTIVE, RECOVER, STAGGER, DEAD }

    public static final class Slot { public Weapon w; public int dur, level; public Slot(Weapon w) { this.w = w; dur = w.durability; } }

    public static final class Player {
        public float x, y, z, vx, vy, vz, yaw; public boolean grounded = true, inWater, inLava;
        public int hp = MAX_HP; public float stamina = STAM_MAX, stamDelay;
        public PState state = PState.IDLE; public float stateT, stateLen; public int combo; public float comboWindow;
        public float charge, iframes, hurtFlash, wrap, burn, fireCd, swingDirX, swingDirZ, airT;
        public boolean swingHit; public final ArrayList<Integer> hitIds = new ArrayList<>();
        public final ArrayList<Slot> pack = new ArrayList<>();
        public Slot melee, ranged;
        public final int[] ammo = new int[Ammo.values().length];
        public final int[] mats = new int[Mat.values().length];
        public final boolean[] matSeen = new boolean[Mat.values().length];
        public final int[] brews = new int[Brew.values().length];
        public int quick;                   // Brew ordinal on the quick slot
        public final float[] buff = new float[Items.BUFFS];
        public final Armor[] armor = {null, Armor.BATHROBE, Armor.SLIPPERS};
        public final boolean[] owned = new boolean[Armor.values().length];
        public int squares, lockId = -1;
        public float speedNow;
        Brew eating;
    }

    public static final class Mob {
        public int id; public Enemy def; public Variant var = Variant.NORMAL; public float x, y, z, vx, vy, vz, yaw, homeX, homeZ, scale = 1;
        public int hp, maxHp; public MState state = MState.IDLE; public float t, stun, burn, wrap, hurtFlash, bob, deadT;
        public Attack atk; public float[] cd; public boolean alerted, hitThis, phase2, minion; public float dirX, dirZ, tickT;
        public float hpFrac() { return Math.max(0, hp) / (float) maxHp; }
        public float radius() { return def.radius * scale; }
        public float height() { return def.height * scale; }
        public String name() { return var == Variant.NORMAL ? def.label : var.label + " " + def.label; }
    }

    public static final int P_PLAYER = 0, P_MOB = 1;
    public static final class Proj {
        public float x, y, z, vx, vy, vz, g, life, radius; public int dmg, owner, kind;
        public boolean dead, burns, explodes, stuns, wraps, douses;
    }

    public static final int K_WEAPON = 0, K_AMMO = 1, K_BREW = 2, K_MAT = 3, K_SQUARES = 4, K_SLIPPER = 5;
    public static final class Pickup {
        public int kind, count; public Weapon w; public Ammo ammo; public Brew brew; public Mat mat; public float x, y, z; public boolean taken; public float spin;
    }
    public static final int T_CAMP = 0, T_PORTA = 1, T_GOLDEN = 2;
    public static final class Toilet { public float x, y, z; public int kind; public boolean used, found; }
    public static final class Npc { public Job job; public float x, y, z, yaw; }

    // prop kinds (global). Art draws them, rules use the radii.
    public static final int PR_MUSHROOM = 0, PR_GIANT_MUSHROOM = 1, PR_STALAGMITE = 2, PR_BOULDER = 3, PR_CRYSTALS = 4, PR_BONES = 5, PR_RIBS = 6,
            PR_FERN = 7, PR_ROCK = 8, PR_NEST = 9, PR_FLOAT_ROCK = 10, PR_LILY = 11, PR_SPIKE = 12, PR_BASALT = 13, PR_VENT = 14,
            PR_BIG_CRYSTAL = 15, PR_GEODE = 16, PR_FLOAT_CRYSTAL = 17, PR_SPIRAL = 18, PR_TOILET_STATUE = 19, PR_PIPE = 20, PR_SWAMP_SHROOM = 21, PR_DUNE_ROCK = 22;
    static final float[] PR_SOLID = {.35f, 1.1f, .5f, .8f, 0, 0, .5f, .18f, .9f, 0, 0, 0, .45f, .9f, .7f, .4f, .8f, 0, .5f, .9f, .5f, .3f, .7f};
    static final float[] PR_CAM   = {1.4f, 2.6f, .5f, .8f, 0, 0, 1.6f, 1.6f, .9f, 0, 0, 0, .45f, .9f, .7f, .6f, .8f, 0, .5f, 1.1f, .6f, 1.2f, .7f};
    public static final class Prop { public int kind; public float x, y, z, s, rot, r, cr; }
    public static final class FallThing { public float x, z, depth, r; public int kind; public boolean done; }
    // ride hazards: 10 beam (jump), 11 rock, 12 gap (jump), 13 squares bag, 20 lightning, 21 serpent, 22 whirlpool, 23 floating jerky

    // ------------------------------------------------------------------ state
    public final long seed;
    public int difficulty = 1;
    public Mode mode = Mode.FALL;
    public Layer layer = Layer.CRUST;
    public Terrain terrain;
    public final Player p = new Player();
    public final ArrayList<Mob> mobs = new ArrayList<>();
    public final ArrayList<Proj> projs = new ArrayList<>();
    public final ArrayList<Pickup> pickups = new ArrayList<>();
    public final ArrayList<Toilet> toilets = new ArrayList<>();
    public final ArrayList<Prop> props = new ArrayList<>();
    public final ArrayList<Npc> npcs = new ArrayList<>();
    public final ArrayList<FallThing> fallThings = new ArrayList<>();
    public Mob boss; public boolean bossDead, holeOpen; public float holeX, holeZ;
    public Toilet checkpoint;
    public float fallDepth, fallLen, modeT, time;
    public int rideKind;                 // 0 mine cart, 1 raft
    public boolean firstFall = true;
    public int kills, broken, deaths, nextId = 1;
    public final int[] seen = new int[Enemy.values().length], killed = new int[Enemy.values().length];
    public final int[] jobState = new int[Job.values().length];   // 0 unmet, 1 met, 2 done
    public final boolean[] notes = new boolean[Items.NOTES.length];
    public boolean[] mapSeen = new boolean[MAP_N * MAP_N];
    public final Random rnd;

    public Game(long seed) {
        this.seed = seed; rnd = new Random(seed ^ 0x5DEECE66DL);
        p.melee = new Slot(Weapon.FISTS);
        p.owned[Armor.BATHROBE.ordinal()] = p.owned[Armor.SLIPPERS.ordinal()] = true;
        p.brews[Brew.JERKY.ordinal()] = 2;
        startFall(Layer.CRUST, true);
    }

    // ------------------------------------------------------------------ transitions
    public void startFall(Layer l, boolean first) {
        layer = l; firstFall = first; mode = Mode.FALL; modeT = 0;
        fallDepth = 0; fallLen = first ? FALL_LEN_FIRST : FALL_LEN;
        resetForTransit();
        Random r = new Random(seed * 7 + l.ordinal() * 1013);
        for (float d = 40; d < fallLen - 20; d += 7 + r.nextFloat() * 6) {
            FallThing f = new FallThing(); f.depth = d; f.kind = r.nextFloat() < .7f ? 0 : 1;
            float a = r.nextFloat() * 6.283f, rr = r.nextFloat() * (SHAFT_R - 1.5f);
            f.x = (float) Math.cos(a) * rr; f.z = (float) Math.sin(a) * rr; f.r = f.kind == 0 ? 1.4f + r.nextFloat() * 1.6f : 0.8f;
            fallThings.add(f);
            if (r.nextFloat() < .35f) {
                FallThing g = new FallThing(); g.depth = d + 3; g.kind = r.nextFloat() < .5f ? 2 : 3; g.r = 1.1f;
                float a2 = r.nextFloat() * 6.283f, r2 = r.nextFloat() * (SHAFT_R - 1.5f);
                g.x = (float) Math.cos(a2) * r2; g.z = (float) Math.sin(a2) * r2; fallThings.add(g);
            }
        }
        ev(E_FALL_START, l.ordinal(), 0, 0, 0);
    }

    /** Mine cart (Crust -> Lagoon) or raft across the lightning sea (Lagoon -> Mantle). */
    public void startRide(Layer next, int kind) {
        layer = next; rideKind = kind; mode = Mode.RIDE; modeT = 0; fallDepth = 0; fallLen = RIDE_LEN; firstFall = false;
        resetForTransit();
        Random r = new Random(seed * 11 + kind * 31);
        for (float d = 50; d < RIDE_LEN - 25; d += 10 + r.nextFloat() * 9) {
            FallThing f = new FallThing(); f.depth = d;
            float roll = r.nextFloat();
            if (kind == 0) { f.kind = roll < .3f ? 10 : roll < .65f ? 11 : roll < .8f ? 12 : 13; }
            else { f.kind = roll < .5f ? 20 : roll < .72f ? 21 : roll < .88f ? 22 : 23; }
            f.x = (r.nextFloat() * 2 - 1) * (LANE - .5f);
            f.r = f.kind == 11 ? 1.1f : f.kind == 20 ? 1.8f : f.kind == 21 ? 2.4f : f.kind == 22 ? 2.6f : f.kind == 10 || f.kind == 12 ? 99 : .9f;
            fallThings.add(f);
        }
        ev(E_RIDE_START, kind, 0, 0, 0);
    }
    void resetForTransit() {
        p.x = 0; p.z = 0; p.y = 0; p.vx = p.vz = p.vy = 0; p.state = PState.IDLE; p.lockId = -1; p.grounded = true;
        fallThings.clear(); projs.clear();
    }

    // ------------------------------------------------------------------ layer setup
    void buildLayer() {
        terrain = new Terrain(layer, seed);
        mobs.clear(); projs.clear(); pickups.clear(); toilets.clear(); props.clear(); npcs.clear();
        mapSeen = new boolean[MAP_N * MAP_N];
        boss = null; bossDead = false; holeOpen = false;
        Random r = new Random(seed * 13 + layer.ordinal() * 7919);
        float sx = terrain.spawnX, sz = terrain.spawnZ;
        float sl = (float) Math.sqrt(sx * sx + sz * sz) + .01f, fwx = -sx / sl, fwz = -sz / sl;     // toward the middle
        Toilet home = toilet(T_CAMP, sx + fwx * 5 - fwz * 3, sz + fwz * 5 + fwx * 3); checkpoint = home; home.found = true;   // ahead and to the side, in view
        for (int i = 0; i < 3; i++) { float[] pt = randomSpot(r, 20, Terrain.R - 30, true); toilet(T_CAMP, pt[0], pt[1]); }
        { float[] pt = randomSpot(r, 15, Terrain.R - 25, true); toilet(T_PORTA, pt[0], pt[1]); }
        // enemy camps, mix weighted by biome
        int camps = 9 + layer.ordinal();
        for (int c = 0; c < camps; c++) {
            float[] pt = randomSpot(r, 16, Terrain.R - 24, true);
            Biome b = terrain.biomeAt(pt[0], pt[1]);
            Enemy type = layer.enemies[pickForBiome(r, b)];
            int n = type == Enemy.CAVE_RAT || type == Enemy.FIRE_BAT ? 3 + r.nextInt(3) : type.hp > 100 ? 1 + (r.nextFloat() < .3f ? 1 : 0) : 2 + r.nextInt(2);
            for (int k = 0; k < n; k++) spawnMob(type, pt[0] + (r.nextFloat() - .5f) * 6, pt[1] + (r.nextFloat() - .5f) * 6, false, rollVariant(r));
            if (r.nextFloat() < .55f) addPickup(K_AMMO, null, layer.ammo[r.nextInt(layer.ammo.length)], 6 + r.nextInt(8), pt[0] + 1.5f, pt[1]);
            if (r.nextFloat() < .5f) addJunk(r, pt[0] - 1.5f, pt[1] + 1);
        }
        // toilet mimics (from the Lagoon down, one in the Crust too for fun)
        for (int i = 0; i < 1 + layer.ordinal(); i++) { float[] pt = randomSpot(r, 20, Terrain.R - 26, true); Mob m = spawnMob(Enemy.TOILET_MIMIC, pt[0], pt[1], false, Variant.NORMAL); m.yaw = 0; }
        for (int i = 0; i < layer.weapons.length + 1; i++) {
            Weapon w = layer.weapons[i % layer.weapons.length];
            float[] pt = randomSpot(r, 12, Terrain.R - 24, true);
            addPickup(K_WEAPON, w, null, 1, pt[0], pt[1]);
        }
        for (int i = 0; i < 7; i++) { float[] pt = randomSpot(r, 10, Terrain.R - 22, true); addPickup(K_AMMO, null, layer.ammo[r.nextInt(layer.ammo.length)], 8 + r.nextInt(10), pt[0], pt[1]); }
        for (int i = 0; i < 32; i++) { float[] pt = randomSpot(r, 8, Terrain.R - 20, true); Pickup k = addPickup(K_MAT, null, null, 1, pt[0], pt[1]); k.mat = terrain.biomeAt(pt[0], pt[1]).herb(); }
        for (int i = 0; i < 8; i++) { float[] pt = randomSpot(r, 8, Terrain.R - 20, true); addJunk(r, pt[0], pt[1]); }
        for (int i = 0; i < 4; i++) { float[] pt = randomSpot(r, 10, Terrain.R - 22, true); Pickup k = addPickup(K_MAT, null, null, 1, pt[0], pt[1]); k.mat = Mat.DUCT_TAPE; }
        for (int i = 0; i < 5; i++) { float[] pt = randomSpot(r, 10, Terrain.R - 22, true); Pickup k = addPickup(K_BREW, null, null, 1, pt[0], pt[1]); k.brew = Brew.JERKY; }
        addPickup(K_AMMO, null, layer == Layer.CRUST ? Ammo.TP : layer.ammo[0], 10, sx - 2.5f, sz + 3);
        if (layer == Layer.CRUST) addPickup(K_WEAPON, Weapon.TP_ROLL, null, 1, sx - 3.5f, sz + 1.5f);
        // side-job folks, placed in their biome
        for (Job j : Job.values()) {
            if (j.layer != layer.ordinal() || jobState[j.ordinal()] == 2) continue;
            Biome want = j == Job.ELDER ? Biome.MUSHROOM_FOREST : j == Job.GEOLOGIST ? Biome.GLOW_GROTTO : j == Job.SLIPPER ? Biome.DINO_NESTS : j == Job.HANK ? null : Biome.PORCELAIN_RUINS;
            float[] pt = spotInBiome(r, want);
            if (j == Job.SLIPPER) { Pickup k = addPickup(K_SLIPPER, null, null, 1, pt[0], pt[1]); continue; }
            if (j == Job.HANK) { for (Toilet t : toilets) if (t.kind == T_PORTA) { pt[0] = t.x + 2.5f; pt[1] = t.z + 1; } }
            Npc n = new Npc(); n.job = j; n.x = pt[0]; n.z = pt[1]; n.y = terrain.height(n.x, n.z); n.yaw = r.nextFloat() * 6.28f; npcs.add(n);
        }
        boss = spawnMob(layer.boss, terrain.bossX, terrain.bossZ, false, Variant.NORMAL);
        holeX = terrain.bossX; holeZ = terrain.bossZ;
        buildProps(r);
        p.x = sx; p.z = sz; p.y = terrain.height(p.x, p.z); p.vy = 0;
        p.yaw = (float) Math.atan2(-sx, -sz);
        reveal(p.x, p.z, 22);
    }

    Toilet toilet(int kind, float x, float z) { Toilet t = new Toilet(); t.kind = kind; t.x = x; t.z = z; t.y = terrain.height(x, z); toilets.add(t); return t; }

    void buildProps(Random r) {
        for (int i = 0; i < 900; i++) {
            float[] pt = randomSpot(r, 6, Terrain.R - 4, false);
            Biome b = terrain.biomeAt(pt[0], pt[1]);
            float dens = b == Biome.MUSHROOM_FOREST ? .5f : b == Biome.JUNGLE || b == Biome.BASALT_FOREST || b == Biome.CRYSTAL_GARDEN ? .35f : .2f;
            if (r.nextFloat() > dens) continue;
            Prop pr = new Prop(); pr.x = pt[0]; pr.z = pt[1]; pr.y = terrain.height(pr.x, pr.z); pr.rot = r.nextFloat() * 360; pr.s = .6f + r.nextFloat() * 1.6f;
            float f = r.nextFloat();
            switch (b) {
                case MUSHROOM_FOREST: if (f < .3f) { pr.kind = PR_GIANT_MUSHROOM; pr.s = 1.1f + r.nextFloat() * 1.2f; } else if (f < .85f) pr.kind = PR_MUSHROOM; else pr.kind = PR_CRYSTALS; break;
                case DIRT_CAVERN: pr.kind = f < .45f ? PR_STALAGMITE : f < .8f ? PR_BOULDER : f < .93f ? PR_MUSHROOM : PR_PIPE; break;
                case GLOW_GROTTO: pr.kind = f < .5f ? PR_CRYSTALS : f < .8f ? PR_STALAGMITE : PR_MUSHROOM; break;
                case BONE_FIELD: pr.kind = f < .45f ? PR_BONES : f < .7f ? PR_RIBS : f < .9f ? PR_BOULDER : PR_PIPE; break;
                case JUNGLE: pr.kind = f < .7f ? PR_FERN : f < .9f ? PR_ROCK : PR_PIPE; break;
                case SWAMP: pr.kind = f < .45f ? PR_SWAMP_SHROOM : f < .8f ? PR_LILY : PR_FERN; break;
                case FLOATING_ISLES: pr.kind = f < .45f ? PR_FLOAT_ROCK : f < .8f ? PR_ROCK : PR_FERN; break;
                case DINO_NESTS: pr.kind = f < .4f ? PR_NEST : f < .7f ? PR_FERN : PR_BONES; break;
                case LAVA_FIELDS: pr.kind = f < .6f ? PR_SPIKE : f < .85f ? PR_VENT : PR_PIPE; break;
                case BASALT_FOREST: pr.kind = f < .75f ? PR_BASALT : PR_SPIKE; break;
                case ASH_DUNES: pr.kind = f < .6f ? PR_DUNE_ROCK : f < .85f ? PR_VENT : PR_BONES; break;
                case RIB_GRAVEYARD: pr.kind = f < .55f ? PR_RIBS : f < .85f ? PR_BONES : PR_SPIKE; break;
                case CRYSTAL_GARDEN: pr.kind = f < .6f ? PR_BIG_CRYSTAL : PR_CRYSTALS; break;
                case GEODE_HOLLOWS: pr.kind = f < .6f ? PR_GEODE : PR_BIG_CRYSTAL; break;
                case PORCELAIN_RUINS: pr.kind = f < .4f ? PR_TOILET_STATUE : f < .7f ? PR_PIPE : PR_SPIRAL; break;
                default: pr.kind = f < .5f ? PR_FLOAT_CRYSTAL : f < .8f ? PR_SPIRAL : PR_BIG_CRYSTAL;
            }
            if (dist2(pr.x, pr.z, terrain.spawnX, terrain.spawnZ) < 49) continue;
            if (dist2(pr.x, pr.z, terrain.bossX, terrain.bossZ) < (Terrain.ARENA_R - 1) * (Terrain.ARENA_R - 1)) continue;
            boolean nearThing = false;
            for (Toilet t : toilets) if (dist2(pr.x, pr.z, t.x, t.z) < 16) nearThing = true;
            for (Npc n : npcs) if (dist2(pr.x, pr.z, n.x, n.z) < 9) nearThing = true;
            if (nearThing) continue;
            pr.r = PR_SOLID[pr.kind] * pr.s; pr.cr = PR_CAM[pr.kind] * pr.s;
            if (pr.r > 0) {   // keep trunks apart so there's room to walk and see, and never bury loot or monsters
                for (Prop o : props) if (o.r > 0 && dist2(pr.x, pr.z, o.x, o.z) < (pr.r + o.r + 3f) * (pr.r + o.r + 3f)) { nearThing = true; break; }
                if (nearThing) continue;
                for (Pickup k : pickups) if (dist2(pr.x, pr.z, k.x, k.z) < (pr.r + 1.5f) * (pr.r + 1.5f)) { nearThing = true; break; }
                for (Mob m : mobs) if (dist2(pr.x, pr.z, m.homeX, m.homeZ) < (pr.r + 1.5f) * (pr.r + 1.5f)) { nearThing = true; break; }
                if (nearThing) continue;
            }
            props.add(pr);
        }
    }

    private int pickForBiome(Random r, Biome b) {
        float f = r.nextFloat();
        int bias = b.ordinal() % 4;            // each biome leans to one of the three types
        if (f < .45f) return Math.min(layer.enemies.length - 1, bias % 3);
        return r.nextInt(layer.enemies.length);
    }
    Variant rollVariant(Random r) {
        float tot = 0; for (Variant v : Variant.values()) tot += v.weight[layer.ordinal()];
        float f = r.nextFloat() * tot;
        for (Variant v : Variant.values()) { f -= v.weight[layer.ordinal()]; if (f <= 0) return v; }
        return Variant.NORMAL;
    }

    float[] randomSpot(Random r, float minD, float maxD, boolean dry) {
        for (int tries = 0; tries < 60; tries++) {
            float a = r.nextFloat() * 6.2832f, d = minD + r.nextFloat() * (maxD - minD);
            float x = (float) Math.cos(a) * d, z = (float) Math.sin(a) * d;
            if (dist2(x, z, terrain.bossX, terrain.bossZ) < (Terrain.ARENA_R + 4) * (Terrain.ARENA_R + 4)) continue;
            if (dist2(x, z, terrain.spawnX, terrain.spawnZ) < 64) continue;
            if (dry && terrain.inLiquid(x, z)) continue;
            if (terrain.slope(x, z) > 0.9f) continue;
            return new float[]{x, z};
        }
        return new float[]{(r.nextFloat() - .5f) * 30, (r.nextFloat() - .5f) * 30};
    }
    float[] spotInBiome(Random r, Biome b) {
        for (int i = 0; i < 300; i++) { float[] pt = randomSpot(r, 14, Terrain.R - 22, true); if (b == null || terrain.biomeAt(pt[0], pt[1]) == b) return pt; }
        return randomSpot(r, 14, Terrain.R - 22, true);
    }

    Mob spawnMob(Enemy def, float x, float z, boolean minion, Variant v) {
        Mob m = new Mob(); m.id = nextId++; m.def = def; m.var = v; m.x = m.homeX = x; m.z = m.homeZ = z; m.minion = minion;
        m.scale = v.scale * (def.boss() || def == Enemy.TOILET_MIMIC ? 1 : .92f + rnd.nextFloat() * .16f);
        m.maxHp = m.hp = Math.round(def.hp * v.hp * DIFF_HP[difficulty]);
        m.y = terrain.height(x, z) + (def.flies ? def.flyHeight : 0); m.cd = new float[def.attacks.length];
        for (int i = 0; i < m.cd.length; i++) m.cd[i] = rnd.nextFloat() * def.attacks[i].cooldown;
        m.yaw = rnd.nextFloat() * 6.28f; m.bob = rnd.nextFloat() * 6;
        mobs.add(m); return m;
    }

    Pickup addPickup(int kind, Weapon w, Ammo a, int count, float x, float z) {
        Pickup k = new Pickup(); k.kind = kind; k.w = w; k.ammo = a; k.count = count; k.x = x; k.z = z; k.y = terrain.height(x, z); k.spin = rnd.nextFloat() * 360;
        pickups.add(k); return k;
    }
    void addJunk(Random r, float x, float z) {
        Mat[] junk = {Mat.BONE, Mat.BONE, Mat.PIPE, Mat.ROPE, Mat.PORCELAIN_SHARD};
        Pickup k = addPickup(K_MAT, null, null, 1 + r.nextInt(2), x, z); k.mat = junk[r.nextInt(junk.length)];
    }

    // ------------------------------------------------------------------ tick
    public void tick(Input in) {
        time += DT; modeT += DT;
        for (int i = 1; i < Items.BUFFS; i++) if (p.buff[i] > 0) p.buff[i] -= DT;
        switch (mode) {
            case FALL: tickFall(in); break;
            case RIDE: tickRide(in); break;
            case PLAY: tickPlay(in); break;
            case DEAD: tickMobs(); tickProjs(); if (modeT > 3f) respawn(); break;
            case VICTORY: break;
        }
        in.clearPresses();
    }

    void tickFall(Input in) {
        float fx = (float) Math.sin(in.camYaw), fz = (float) Math.cos(in.camYaw), rx = -fz, rz = fx;
        float wx = in.moveX * rx + in.moveZ * fx, wz = in.moveX * rz + in.moveZ * fz;
        p.vx += (wx * FALL_STEER - p.vx) * Math.min(1, 6 * DT);
        p.vz += (wz * FALL_STEER - p.vz) * Math.min(1, 6 * DT);
        p.x += p.vx * DT; p.z += p.vz * DT;
        float d = (float) Math.sqrt(p.x * p.x + p.z * p.z);
        if (d > SHAFT_R - .8f) { p.x *= (SHAFT_R - .8f) / d; p.z *= (SHAFT_R - .8f) / d; p.vx *= -.4f; p.vz *= -.4f; }
        float before = fallDepth; fallDepth += FALL_SPEED * (in.sprint ? 1.35f : 1f) * DT;
        p.iframes = Math.max(0, p.iframes - DT); if (p.hurtFlash > 0) p.hurtFlash -= DT;
        p.yaw += DT * 2.4f;
        for (FallThing f : fallThings) {
            if (f.done || f.depth < before || f.depth > fallDepth) continue;
            f.done = true;
            if (dist2(p.x, p.z, f.x, f.z) >= (f.r + .7f) * (f.r + .7f)) continue;
            if (f.kind <= 1) transitHit(f.kind == 0 ? 9 : 5, f.x, f.z);
            else { if (f.kind == 2) p.brews[Brew.JERKY.ordinal()] = Math.min(MAX_BREW, p.brews[Brew.JERKY.ordinal()] + 1); else p.ammo[Ammo.TP.ordinal()] += 4; ev(E_FALL_GRAB, f.kind, p.x, -fallDepth, p.z); }
        }
        if (fallDepth >= fallLen) arrive();
    }

    void tickRide(Input in) {
        // steer across the lanes; jump in the cart
        float target = in.moveX * -LANE;            // camera looks down +z, so screen-right is -x
        if (rideKind == 1) target = p.x + in.moveX * -9 * DT * 4;
        p.vx += ((target - p.x) * (rideKind == 0 ? 7 : 2.5f) - p.vx) * Math.min(1, 8 * DT);
        if (rideKind == 1 && in.pressed(Input.DODGE)) { p.vx += (in.moveX >= 0 ? -1 : 1) * 10; ev(E_DODGE, 0, 0, 0, 0); }
        p.x = Math.max(-LANE, Math.min(LANE, p.x + p.vx * DT));
        if (rideKind == 0) {
            if (in.pressed(Input.JUMP) && p.y <= 0) { p.vy = 9; ev(E_JUMP, 0, 0, 0, 0); }
            p.vy -= GRAVITY * DT; p.y = Math.max(0, p.y + p.vy * DT); if (p.y == 0) p.vy = 0;
        }
        p.iframes = Math.max(0, p.iframes - DT); if (p.hurtFlash > 0) p.hurtFlash -= DT;
        float before = fallDepth; fallDepth += (rideKind == 0 ? 22f : 15f) * (in.sprint ? 1.2f : 1f) * DT;
        for (FallThing f : fallThings) {
            if (f.kind == 22 && !f.done && Math.abs(f.depth - fallDepth) < 6) p.vx += (f.x - p.x) * 1.5f * DT * 4;   // whirlpool pull
            if (f.done || f.depth < before || f.depth > fallDepth) continue;
            f.done = true;
            boolean inLine = Math.abs(p.x - f.x) < f.r + .6f;
            switch (f.kind) {
                case 10: case 12: if (p.y < .8f) transitHit(f.kind == 10 ? 12 : 10, p.x + 1, 0); break;          // beam / gap: had to jump
                case 11: case 21: case 22: if (inLine) transitHit(f.kind == 21 ? 14 : 9, f.x, 0); break;
                case 20: ev(E_LIGHTNING, 0, f.x, 0, 0); if (inLine) transitHit(16, f.x, 0); break;
                case 13: if (inLine) { p.squares += 25; ev(E_SQUARES, 25, p.x, 0, 0); } break;
                case 23: if (inLine) { p.brews[Brew.JERKY.ordinal()] = Math.min(MAX_BREW, p.brews[Brew.JERKY.ordinal()] + 1); ev(E_FALL_GRAB, 2, p.x, 0, 0); } break;
            }
        }
        if (fallDepth >= fallLen) arrive();
    }

    void transitHit(int dmg, float sx, float sz) {
        if (p.iframes > 0) return;
        dmg = Math.round(dmg * DIFF_DMG[difficulty] / .65f);
        p.hp = Math.max(1, p.hp - dmg); p.iframes = .6f; p.hurtFlash = .3f;
        float nx = p.x - sx, nz = p.z - sz, l = (float) Math.sqrt(nx * nx + nz * nz) + .01f;
        p.vx = nx / l * 10; p.vz = nz / l * 10;
        ev(E_FALL_HIT, dmg, p.x, -fallDepth, p.z);
    }

    void arrive() {
        buildLayer();
        mode = Mode.PLAY; modeT = 0;
        if (firstFall && p.melee.w == Weapon.FISTS) { Slot s = new Slot(Weapon.TOILET_SEAT); p.pack.add(s); p.melee = s; }
        ev(E_LAND, 0, p.x, p.y, p.z);
        ev(E_LAYER_ENTER, layer.ordinal(), p.x, p.y, p.z);
        note(layer == Layer.CRUST ? 0 : layer == Layer.LAGOON ? 2 : layer == Layer.MANTLE ? 4 : 5);
    }
    void note(int i) { if (!notes[i]) { notes[i] = true; ev(E_NOTE, i, 0, 0, 0); } }

    void tickPlay(Input in) { tickPlayer(in); tickMobs(); tickProjs(); tickPickups(); }

    // ------------------------------------------------------------------ derived stats from armor and brews
    public int defense() { int d = 0; for (Armor a : p.armor) if (a != null) d += a.def; return d; }
    boolean wearing(Armor a) { return p.armor[a.slot.ordinal()] == a; }
    float moveMult() { float m = 1; if (wearing(Armor.RAPTOR_VEST)) m *= 1.1f; if (wearing(Armor.TANK_LID_PLATE)) m *= .9f; if (wearing(Armor.BEETLE_CARAPACE)) m *= .88f; return m; }
    float dmgMult(Mob target) {
        float m = 1 + .15f * (p.melee == null ? 0 : p.melee.level);
        if (p.buff[4] > 0) m *= 1.35f;
        if (wearing(Armor.RAPTOR_SKULL)) m *= 1.1f;
        if (target != null && target.def == Enemy.PORCELAIN_GOD && jobState[Job.ORACLE.ordinal()] == 2) m *= 1.25f;
        return m;
    }
    float critChance(Weapon w) {
        float c = w == Weapon.RAPTOR_CLAW ? .25f : CRIT_CHANCE;
        if (p.buff[5] > 0) c += .15f; if (wearing(Armor.CRYSTAL_CROWN)) c += .15f; if (wearing(Armor.LUCKY_SLIPPER)) c += .1f;
        return c;
    }
    float fireMult() { float m = 1; if (p.buff[2] > 0) m *= .25f; if (wearing(Armor.RUBBER_BOOTS)) m *= .3f; if (wearing(Armor.BEETLE_CARAPACE)) m *= .5f; if (wearing(Armor.SPORE_MASK)) m *= .8f; return m; }

    void tickPlayer(Input in) {
        Player p = this.p;
        p.stateT += DT;
        if (p.iframes > 0) p.iframes -= DT;
        if (p.hurtFlash > 0) p.hurtFlash -= DT;
        if (p.fireCd > 0) p.fireCd -= DT;
        if (p.comboWindow > 0) p.comboWindow -= DT; else p.combo = 0;
        if (p.wrap > 0) p.wrap -= DT;
        float regen = STAM_REGEN * (p.buff[1] > 0 ? 2 : 1) * (wearing(Armor.BATHMAT_CAPE) ? 1.4f : 1);
        if (p.stamDelay > 0) p.stamDelay -= DT; else p.stamina = Math.min(STAM_MAX, p.stamina + regen * DT);
        if (p.burn > 0) { p.burn -= DT; if ((int) (p.burn * 4) != (int) ((p.burn + DT) * 4)) hurtPlayer(Math.max(1, Math.round(2 * fireMult())), p.x, p.z, 0, true); }

        if (in.selectMelee >= 0) equipIndex(in.selectMelee);
        if (in.selectRanged >= 0) equipIndex(in.selectRanged);
        if (in.pressed(Input.NEXT_MELEE)) cycle(true);
        if (in.pressed(Input.NEXT_RANGED)) cycle(false);
        if (in.pressed(Input.NEXT_BREW)) cycleBrew();

        Mob lock = lockTarget();
        if (in.pressed(Input.LOCK)) {
            if (lock != null) { p.lockId = -1; lock = null; }
            else { lock = findLockTarget(in.camYaw); p.lockId = lock == null ? -1 : lock.id; if (lock != null) ev(E_LOCK, lock.id, lock.x, lock.y, lock.z); }
        }

        float fx = (float) Math.sin(in.camYaw), fz = (float) Math.cos(in.camYaw), rx = -fz, rz = fx;
        float wx = in.moveX * rx + in.moveZ * fx, wz = in.moveX * rz + in.moveZ * fz;
        float wl = (float) Math.sqrt(wx * wx + wz * wz);
        if (wl > 1) { wx /= wl; wz /= wl; wl = 1; }

        boolean busy = p.state != PState.IDLE;
        p.inWater = layer.liquid == 1 && p.y < layer.liquidY - .3f;
        p.inLava = layer.liquid == 2 && p.y < layer.liquidY + .05f && p.grounded;

        if (!busy || p.state == PState.SWING && p.stateT > p.stateLen * .55f) {
            if (in.pressed(Input.DODGE) && p.stamina > 0 && p.grounded) {
                float dx = wl > .1f ? wx : -(float) Math.sin(p.yaw), dz = wl > .1f ? wz : -(float) Math.cos(p.yaw);
                float l = (float) Math.sqrt(dx * dx + dz * dz); dx /= l; dz /= l;
                setState(PState.DODGE, DODGE_TIME);
                p.iframes = Math.max(p.iframes, DODGE_IFRAMES + (wearing(Armor.FUZZY_SOCKS) ? .12f : 0));
                p.vx = dx * DODGE_SPEED; p.vz = dz * DODGE_SPEED; p.yaw = (float) Math.atan2(dx, dz);
                useStamina(DODGE_COST); ev(E_DODGE, 0, p.x, p.y, p.z); busy = true;
            } else if (in.pressed(Input.ATTACK) && p.stamina > 0) { startSwing(wx, wz, wl, lock, false, 0); busy = true; }
            else if (in.pressed(Input.HEAVY) && p.stamina > 0) { setState(PState.CHARGE, 99); p.charge = 0; busy = true; }
        }
        if (!busy) {
            if (in.pressed(Input.JUMP) && p.grounded) { p.vy = JUMP_V; p.grounded = false; ev(E_JUMP, 0, p.x, p.y, p.z); }
            if (in.pressed(Input.EAT)) useBrew();
            if (in.pressed(Input.REPAIR)) repair();
        }
        boolean stream = p.ranged != null && (p.ranged.w == Weapon.AEROSOL_TORCH || p.ranged.w == Weapon.BIDET_BLASTER);
        boolean wantFire = in.pressed(Input.FIRE) || stream && in.aiming && in.attackHeld;
        if (wantFire && !busy && p.ranged != null && p.fireCd <= 0) fire(in, lock);
        if (in.pressed(Input.FIRE) && p.ranged == null) ev(E_NO_AMMO, -1, p.x, p.y, p.z);

        switch (p.state) {
            case SWING: case HEAVY: {
                float act0 = p.stateLen * .35f, act1 = p.stateLen * .62f;
                if (!p.swingHit && p.stateT >= act0 && p.stateT <= act1) meleeHits(p.state == PState.HEAVY);
                if (p.stateT >= p.stateLen) {
                    if (p.state == PState.SWING && in.attackHeld) { setState(PState.CHARGE, 99); p.charge = 0; }
                    else setState(PState.IDLE, 0);
                }
                float drift = p.state == PState.HEAVY ? 3f : 2.2f;
                p.vx = p.swingDirX * drift * (1 - p.stateT / p.stateLen); p.vz = p.swingDirZ * drift * (1 - p.stateT / p.stateLen);
                break;
            }
            case CHARGE: {
                p.charge = Math.min(HEAVY_CHARGE_MAX, p.charge + DT);
                p.vx *= .8f; p.vz *= .8f;
                if (lock != null) p.yaw = (float) Math.atan2(lock.x - p.x, lock.z - p.z); else if (wl > .1f) p.yaw = (float) Math.atan2(wx, wz);
                if (!in.attackHeld && !in.pressed(Input.HEAVY)) {
                    if (p.stamina > 0) { startSwing(wx, wz, wl, lock, true, p.charge); useStamina(HEAVY_COST - SWING_COST); ev(E_HEAVY, 0, p.x, p.y, p.z); }
                    else setState(PState.IDLE, 0);
                }
                break;
            }
            case DODGE: if (p.stateT >= p.stateLen) { setState(PState.IDLE, 0); p.vx *= .3f; p.vz *= .3f; } break;
            case STAGGER: case SIT: p.vx *= .85f; p.vz *= .85f; if (p.stateT >= p.stateLen) setState(PState.IDLE, 0); break;
            case EAT:
                p.vx *= .8f; p.vz *= .8f;
                if (p.stateT >= p.stateLen) {
                    Brew b = p.eating; p.hp = Math.min(MAX_HP, p.hp + b.heal);
                    if (b.buff > 0) p.buff[b.buff] = b.secs;
                    if (b == Brew.CLARITY_MOSS) reveal(p.x, p.z, 45);
                    setState(PState.IDLE, 0); ev(E_EAT, b.ordinal(), p.x, p.y, p.z);
                }
                break;
            default: {
                float max = (p.inWater ? (wearing(Armor.RUBBER_BOOTS) ? SWIM * 1.5f : SWIM) : in.sprint && p.stamina > 0 && wl > .2f ? SPRINT : WALK) * moveMult();
                if (p.wrap > 0) max *= .55f;
                if (in.sprint && wl > .2f && !p.inWater) useStamina(SPRINT_DRAIN * DT);
                float tx = wx * max, tz = wz * max;
                float a = Math.min(1, (p.grounded ? ACCEL : ACCEL * .35f) * DT / Math.max(1, max) * 1.5f);
                p.vx += (tx - p.vx) * a; p.vz += (tz - p.vz) * a;
                if (in.aiming) p.yaw = in.camYaw;
                else if (lock != null) p.yaw = turnToward(p.yaw, (float) Math.atan2(lock.x - p.x, lock.z - p.z), 14 * DT);
                else if (in.faceCamera) p.yaw = turnToward(p.yaw, in.camYaw, 16 * DT);
                else if (wl > .1f) p.yaw = turnToward(p.yaw, (float) Math.atan2(wx, wz), 14 * DT);
            }
        }

        p.vy -= GRAVITY * DT;
        if (p.inWater) p.vy = Math.max(p.vy, -3f);
        moveBody(p.vx * DT, p.vz * DT);
        p.y += p.vy * DT;
        float g = terrain.height(p.x, p.z);
        boolean was = p.grounded;
        if (!was) p.airT += DT;
        if (p.y <= g) {
            if (!was && p.vy < -6) {
                ev(E_LAND, (int) -p.vy, p.x, g, p.z);
                if (wearing(Armor.STOMPERS) && p.airT > .35f) stomp();
            }
            p.y = g; p.vy = 0; p.grounded = true; p.airT = 0;
        } else p.grounded = p.y - g < .05f;
        if (layer.liquid == 1 && p.y < layer.liquidY - .9f) p.y = layer.liquidY - .9f;
        p.speedNow = (float) Math.sqrt(p.vx * p.vx + p.vz * p.vz);

        if (p.inLava) {
            if ((int) (time * 4) != (int) ((time - DT) * 4)) { hurtPlayer(Math.max(1, Math.round(LAVA_DPS / 4 * fireMult())), p.x, p.z, 0, true); ev(E_LAVA, 0, p.x, p.y, p.z); }
            if (!wearing(Armor.RUBBER_BOOTS)) p.burn = Math.max(p.burn, 1.5f);
        }
        if ((int) (time * 4) != (int) ((time - DT) * 4)) reveal(p.x, p.z, 18);
        for (Toilet t : toilets) if (!t.found && dist2(p.x, p.z, t.x, t.z) < 18 * 18) { t.found = true; ev(E_DISCOVER, t.kind, t.x, t.y, t.z); }

        if (in.pressed(Input.INTERACT) && p.state == PState.IDLE) interact();
        if (holeOpen && dist2(p.x, p.z, holeX, holeZ) < 2.4f * 2.4f) {
            if (layer == Layer.CRUST) startRide(Layer.LAGOON, 0);
            else if (layer == Layer.LAGOON) startRide(Layer.MANTLE, 1);
            else if (layer == Layer.MANTLE) startFall(Layer.CORE, false);
        }
    }

    void stomp() {
        ev(E_STOMP, 0, p.x, p.y, p.z);
        for (Mob m : mobs) {
            if (m.state == MState.DEAD) continue;
            float dx = m.x - p.x, dz = m.z - p.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < 4 + m.radius()) damageMob(m, 14, dx / (d + .01f), dz / (d + .01f), 8, false, true);
        }
    }

    public void reveal(float x, float z, float r) {
        int ci = (int) ((x + Terrain.R) / (2 * Terrain.R) * MAP_N), cj = (int) ((z + Terrain.R) / (2 * Terrain.R) * MAP_N);
        int rr = (int) Math.ceil(r / (2 * Terrain.R / MAP_N));
        for (int j = cj - rr; j <= cj + rr; j++) for (int i = ci - rr; i <= ci + rr; i++) {
            if (i < 0 || j < 0 || i >= MAP_N || j >= MAP_N) continue;
            if ((i - ci) * (i - ci) + (j - cj) * (j - cj) <= rr * rr) mapSeen[j * MAP_N + i] = true;
        }
    }

    // ------------------------------------------------------------------ interact: npcs, toilets, weapons, mimics
    public Npc talkingTo;
    void interact() {
        for (Npc n : npcs) if (dist2(p.x, p.z, n.x, n.z) < 3f * 3f) {
            talkingTo = n;
            if (jobState[n.job.ordinal()] == 0) jobState[n.job.ordinal()] = 1;
            ev(E_NPC, n.job.ordinal(), n.x, n.y, n.z);
            return;
        }
        // a disguised mimic looks like a toilet until you try to sit on it
        for (Mob m : mobs) if (m.def == Enemy.TOILET_MIMIC && !m.alerted && m.state != MState.DEAD && dist2(p.x, p.z, m.x, m.z) < 2.6f * 2.6f) {
            m.alerted = true; m.state = MState.WINDUP; m.atk = m.def.attacks[1]; m.t = 0; m.yaw = (float) Math.atan2(p.x - m.x, p.z - m.z);
            ev(E_MIMIC, m.id, m.x, m.y, m.z); seen[m.def.ordinal()]++;
            return;
        }
        Toilet best = null; float bd = 2.6f * 2.6f;
        for (Toilet t : toilets) { float d = dist2(p.x, p.z, t.x, t.z); if (d < bd) { bd = d; best = t; } }
        if (best != null) {
            if (best.kind == T_GOLDEN) { mode = Mode.VICTORY; modeT = 0; p.state = PState.SIT; note(6); ev(E_VICTORY, 0, best.x, best.y, best.z); return; }
            rest(best);
            return;
        }
        Pickup bp = null; bd = 2.2f * 2.2f;
        for (Pickup k : pickups) if (!k.taken && (k.kind == K_WEAPON || k.kind == K_SLIPPER)) { float d = dist2(p.x, p.z, k.x, k.z); if (d < bd) { bd = d; bp = k; } }
        if (bp != null) {
            if (bp.kind == K_SLIPPER) { bp.taken = true; completeJob(Job.SLIPPER); }
            else takeWeapon(bp);
        }
    }

    /** Sitting at a camp toilet: heal, refill the bidet, save point, monsters come back. Screen opens the camp menu. */
    void rest(Toilet t) {
        checkpoint = t; t.used = true; t.found = true; p.hp = MAX_HP; p.burn = 0;
        p.ammo[Ammo.WATER.ordinal()] = Math.max(p.ammo[Ammo.WATER.ordinal()], 80);
        setState(PState.SIT, 1.4f); p.x = t.x; p.z = t.z + .6f;
        resetMobs(false);
        ev(E_SAVE, toilets.indexOf(t), t.x, t.y, t.z);
        ev(E_CAMP, toilets.indexOf(t), t.x, t.y, t.z);
    }

    public boolean canTurnIn(Job j) { return j.want != null && jobState[j.ordinal()] == 1 && p.mats[j.want.ordinal()] >= j.count; }
    public void turnIn(Job j) { if (!canTurnIn(j)) return; p.mats[j.want.ordinal()] -= j.count; completeJob(j); }
    void completeJob(Job j) {
        jobState[j.ordinal()] = 2;
        switch (j) {
            case ELDER: giveArmor(Armor.SPORE_MASK); break;
            case GEOLOGIST: { Slot s = new Slot(Weapon.ROCK_HAMMER); if (p.pack.size() < BACKPACK) p.pack.add(s); java.util.Arrays.fill(mapSeen, true); break; }
            case SLIPPER: giveArmor(Armor.LUCKY_SLIPPER); break;
            case HANK: giveArmor(Armor.RUBBER_BOOTS); break;
            default: break;
        }
        ev(E_JOB_DONE, j.ordinal(), p.x, p.y, p.z);
    }
    void giveArmor(Armor a) { p.owned[a.ordinal()] = true; p.armor[a.slot.ordinal()] = a; }

    void takeWeapon(Pickup k) {
        Slot s = new Slot(k.w);
        if (p.pack.size() >= BACKPACK) {
            Slot out = k.w.melee ? p.melee : p.ranged;
            if (out == null || out.w == Weapon.FISTS) { ev(E_BLOCKED, 0, p.x, p.y, p.z); return; }
            p.pack.remove(out);
            Pickup drop = addPickup(K_WEAPON, out.w, null, 1, p.x + .8f, p.z);
        }
        p.pack.add(s);
        if (k.w.melee) p.melee = s; else { p.ranged = s; p.ammo[k.w.ammo.ordinal()] += 6; }
        k.taken = true;
        ev(E_PICKUP, K_WEAPON * 1000 + k.w.ordinal(), k.x, k.y, k.z);
    }

    // ------------------------------------------------------------------ crafting (camp)
    public boolean unlocked(Recipe r) { return r.unlockJob < 0 || jobState[r.unlockJob] == 2; }
    public boolean canCraft(Recipe r) {
        if (!unlocked(r) || p.squares < r.squares) return false;
        for (int i = 0; i < r.mats.length; i++) if (p.mats[r.mats[i].ordinal()] < r.counts[i]) return false;
        if (r.kind == Items.R_WEAPON && p.pack.size() >= BACKPACK) return false;
        if (r.kind == Items.R_ARMOR && p.owned[r.armor.ordinal()]) return false;
        if (r.kind == Items.R_BREW && p.brews[r.brew.ordinal()] >= MAX_BREW) return false;
        return true;
    }
    public void craft(Recipe r) {
        if (!canCraft(r)) return;
        p.squares -= r.squares;
        for (int i = 0; i < r.mats.length; i++) p.mats[r.mats[i].ordinal()] -= r.counts[i];
        switch (r.kind) {
            case Items.R_BREW: p.brews[r.brew.ordinal()] = Math.min(MAX_BREW, p.brews[r.brew.ordinal()] + r.makes); break;
            case Items.R_WEAPON: { Slot s = new Slot(r.weapon); p.pack.add(s); if (r.weapon.melee) p.melee = s; else { p.ranged = s; p.ammo[r.weapon.ammo.ordinal()] += 10; } break; }
            case Items.R_ARMOR: giveArmor(r.armor); break;
            default: p.ammo[r.ammo.ordinal()] += r.makes;
        }
        ev(E_CRAFT, r.kind, p.x, p.y, p.z);
    }
    public boolean canReinforce(Slot s) {
        if (s == null || s.w == Weapon.FISTS || s.level >= Items.MAX_LEVEL) return false;
        int to = s.level + 1;
        return p.squares >= Items.reinforceSquares(to) && p.mats[Items.reinforceMat(to).ordinal()] >= Items.reinforceCount(to);
    }
    public void reinforce(Slot s) {
        if (!canReinforce(s)) return;
        int to = s.level + 1;
        p.squares -= Items.reinforceSquares(to); p.mats[Items.reinforceMat(to).ordinal()] -= Items.reinforceCount(to);
        s.level = to; s.dur = s.w.durability;
        ev(E_CRAFT, 9, p.x, p.y, p.z);
    }
    public void wear(Armor a) { if (p.owned[a.ordinal()]) { p.armor[a.slot.ordinal()] = a; ev(E_EQUIP, -1, p.x, p.y, p.z); } }

    void useBrew() {
        Brew b = Brew.values()[p.quick];
        if (p.brews[b.ordinal()] <= 0 || b.heal > 0 && p.hp >= MAX_HP) {
            b = null;   // fall back to any healing brew if hurt
            if (p.hp < MAX_HP) for (Brew c : new Brew[]{Brew.JERKY, Brew.HEALING_BREW}) if (p.brews[c.ordinal()] > 0) { b = c; break; }
            if (b == null) return;
        }
        p.brews[b.ordinal()]--; p.eating = b; setState(PState.EAT, .8f);
    }
    void cycleBrew() {
        for (int k = 1; k <= Brew.values().length; k++) { int i = (p.quick + k) % Brew.values().length; if (p.brews[i] > 0) { p.quick = i; ev(E_EQUIP, 1000 + i, p.x, p.y, p.z); return; } }
    }
    void repair() {
        if (p.mats[Mat.DUCT_TAPE.ordinal()] <= 0 || p.melee.w == Weapon.FISTS || p.melee.dur >= p.melee.w.durability) return;
        p.mats[Mat.DUCT_TAPE.ordinal()]--; p.melee.dur = Math.min(p.melee.w.durability, p.melee.dur + p.melee.w.durability / 2);
        ev(E_REPAIR, 0, p.x, p.y, p.z);
    }

    // ------------------------------------------------------------------ fighting
    void startSwing(float wx, float wz, float wl, Mob lock, boolean heavy, float charge) {
        Weapon w = p.melee.w;
        Mob assist = lock != null ? lock : assistTarget(w.reach + 2.5f);
        if (assist != null) p.yaw = (float) Math.atan2(assist.x - p.x, assist.z - p.z);
        else if (wl > .1f) p.yaw = (float) Math.atan2(wx, wz);
        p.swingDirX = (float) Math.sin(p.yaw); p.swingDirZ = (float) Math.cos(p.yaw);
        if (heavy) { setState(PState.HEAVY, w.time * 1.5f); p.charge = charge; p.combo = 0; }
        else {
            p.combo = p.comboWindow > 0 ? (p.combo + 1) % 3 : 0;
            setState(PState.SWING, w.time * (p.combo == 2 ? 1.3f : 1f));
            p.comboWindow = w.time + .45f;
            useStamina(SWING_COST);
        }
        p.swingHit = false; p.hitIds.clear();
        ev(E_SWING, w.ordinal() * 4 + (heavy ? 3 : p.combo), p.x, p.y + 1, p.z);
    }

    void meleeHits(boolean heavy) {
        Weapon w = p.melee.w;
        float reach = w.reach * (heavy ? 1.25f : 1f), half = (float) Math.toRadians((heavy ? w.arc + 40 : w.arc) / 2f);
        boolean any = false;
        for (Mob m : mobs) {
            if (m.state == MState.DEAD || p.hitIds.contains(m.id)) continue;
            if (m.def == Enemy.TOILET_MIMIC && !m.alerted) continue;
            float dx = m.x - p.x, dz = m.z - p.z, dy = (m.y + m.height() * .5f) - (p.y + 1);
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > reach + m.radius() || Math.abs(dy) > 1.6f + m.height() * .5f) continue;
            float ang = Math.abs(angDiff((float) Math.atan2(dx, dz), p.yaw));
            if (ang > half && d > m.radius() + .4f) continue;
            p.hitIds.add(m.id); any = true;
            float mult = heavy ? HEAVY_MULT * (.7f + .3f * p.charge / HEAVY_CHARGE_MAX) : p.combo == 2 ? 1.4f : p.combo == 1 ? 1.1f : 1f;
            boolean isCrit = rnd.nextFloat() < critChance(w);
            int dmg = Math.round(w.dmg * mult * dmgMult(m) * (isCrit ? CRIT_MULT : 1));
            damageMob(m, dmg, dx / (d + .01f), dz / (d + .01f), w.knock * (heavy ? 1.8f : 1f), isCrit, heavy || w.dmg >= 12);
            if (w == Weapon.TIKI_TORCH || w == Weapon.WYRM_FANG) m.burn = 3f;
            if (w == Weapon.PLUNGER && heavy && !m.def.boss() && m.def.hp < 80) { m.vx = -dx * 2.2f; m.vz = -dz * 2.2f; }
            if (m.var == Variant.SPIKY && m.state != MState.DEAD) { hurtPlayer(3, m.x, m.z, 2, true); ev(E_REFLECT, 3, p.x, p.y + 1, p.z); }
        }
        if (any) {
            p.swingHit = true;
            if (w != Weapon.FISTS) {
                p.melee.dur -= heavy ? 2 : 1;
                if (p.melee.dur <= 0) {
                    ev(E_WEAPON_BREAK, w.ordinal(), p.x, p.y + 1, p.z);
                    p.pack.remove(p.melee); broken++;
                    p.melee = null;
                    for (Slot s : p.pack) if (s.w.melee) { p.melee = s; break; }
                    if (p.melee == null) p.melee = new Slot(Weapon.FISTS);
                }
            }
        }
    }

    void fire(Input in, Mob lock) {
        Weapon w = p.ranged.w;
        int ai = w.ammo.ordinal();
        if (p.ammo[ai] <= 0) { p.fireCd = .3f; ev(E_NO_AMMO, w.ordinal(), p.x, p.y, p.z); return; }
        p.ammo[ai]--;
        p.fireCd = w.time;
        float yaw = in.camYaw, pitch = in.aimPitch;
        float sx = p.x + (float) Math.sin(yaw) * .6f, sy = p.y + 1.4f, sz = p.z + (float) Math.cos(yaw) * .6f;
        Mob target = lock != null && !in.aiming ? lock : null;
        if (target == null && !in.aiming) {
            Mob a = assistTarget(30);
            if (a != null && Math.abs(angDiff((float) Math.atan2(a.x - p.x, a.z - p.z), in.camYaw)) < .5f) target = a;
            else pitch = w.gravity > 5 ? .25f : .04f;
        }
        if (target != null) {
            float dx = target.x - sx, dz = target.z - sz, dy = target.y + target.height() * .5f - sy, d = (float) Math.sqrt(dx * dx + dz * dz);
            yaw = (float) Math.atan2(dx, dz); float t = d / w.speed; pitch = (float) Math.atan2(dy + .5f * w.gravity * t * t, d);
        }
        p.yaw = yaw;
        boolean stream = w == Weapon.AEROSOL_TORCH || w == Weapon.BIDET_BLASTER;
        int n = stream ? 2 : 1;
        for (int i = 0; i < n; i++) {
            Proj pr = new Proj();
            float spread = stream ? (rnd.nextFloat() - .5f) * .2f : 0;
            float cy = (float) Math.cos(pitch), sp = w.speed * (stream ? .85f + rnd.nextFloat() * .3f : 1);
            pr.x = sx; pr.y = sy; pr.z = sz;
            pr.vx = (float) Math.sin(yaw + spread) * cy * sp; pr.vz = (float) Math.cos(yaw + spread) * cy * sp; pr.vy = (float) Math.sin(pitch) * sp;
            pr.g = w.gravity; pr.dmg = Math.round(w.dmg * dmgMult(null) / (1 + .15f * (p.melee == null ? 0 : p.melee.level)) * (p.ranged.level * .15f + 1));
            pr.owner = P_PLAYER; pr.kind = w.ordinal();
            pr.life = w == Weapon.AEROSOL_TORCH ? .45f : w == Weapon.BIDET_BLASTER ? .6f : 4f; pr.radius = stream ? .6f : .35f;
            pr.burns = w == Weapon.AEROSOL_TORCH || w == Weapon.MAGMA_SLING; pr.explodes = w == Weapon.EGG_GRENADE; pr.stuns = w == Weapon.PLUNGER_BOW; pr.wraps = w == Weapon.TP_ROLL;
            pr.douses = w == Weapon.BIDET_BLASTER;
            projs.add(pr);
        }
        ev(E_FIRE, w.ordinal(), sx, sy, sz);
    }

    void damageMob(Mob m, int dmg, float nx, float nz, float knock, boolean crit, boolean stagger) {
        if (m.state == MState.DEAD) return;
        dmg = Math.max(1, Math.round(dmg * m.var.taken));
        m.hp -= dmg; m.hurtFlash = .12f;
        float res = m.def.boss() ? .12f : 1f / Math.max(1, m.radius() * 1.2f);
        m.vx += nx * knock * res; m.vz += nz * knock * res;
        if (!m.alerted) { m.alerted = true; seen[m.def.ordinal()]++; if (m.def.boss()) ev(E_BOSS_WAKE, m.def.ordinal(), m.x, m.y, m.z); }
        ev(crit ? E_CRIT : E_HIT, dmg, m.x, m.y + m.height() * .6f, m.z);
        if (m.hp <= 0) { killMob(m); return; }
        if (stagger && !m.def.boss() && m.var != Variant.BRUTE) { m.state = MState.STAGGER; m.t = 0; }
        if (m.def.boss() && !m.phase2 && m.hp < m.maxHp / 2) { m.phase2 = true; ev(E_BOSS_PHASE, m.def.ordinal(), m.x, m.y, m.z); }
    }

    static Mat partOf(Enemy e) {
        switch (e) {
            case CAVE_RAT: return Mat.RAT_TAIL; case MOLE_MAN: return Mat.MOLE_CLAW; case SPORE_SPITTER: return Mat.SPORE_SAC;
            case RAPTOR: return Mat.RAPTOR_HIDE; case PTERODACTYL: return Mat.PTERO_LEATHER; case TRICERATOPS: return Mat.TRIKE_HORN;
            case MAGMA_SALAMANDER: return Mat.SALAMANDER_SCALE; case LAVA_BEETLE: return Mat.BEETLE_SHELL; case FIRE_BAT: return Mat.BAT_WING;
            case CRYSTAL_GOLEM: return Mat.CRYSTAL_SHARD; case FLOATING_JELLY: return Mat.JELLY_GOO; case TOILET_MIMIC: return Mat.MIMIC_TOOTH;
            case MOLE_KING: return Mat.MOLE_CROWN; case BIG_TINA: return Mat.TINA_BOW; case MAGMA_WYRM: return Mat.WYRM_HEART; default: return Mat.PORCELAIN_SHARD;
        }
    }

    void killMob(Mob m) {
        m.state = MState.DEAD; m.deadT = 0; kills++; killed[m.def.ordinal()]++;
        if (p.lockId == m.id) p.lockId = -1;
        ev(E_MOB_DIE, m.def.ordinal(), m.x, m.y, m.z);
        boolean lucky = wearing(Armor.LUCKY_SLIPPER);
        if (!m.minion) {
            int sq = Math.max(2, Math.round(m.maxHp / 6f * (m.var == Variant.GOLDEN ? 3 : 1)));
            Pickup s = addPickup(K_SQUARES, null, null, sq, m.x, m.z);
            float partChance = (m.var == Variant.GOLDEN ? 1f : .55f) + (lucky ? .15f : 0);
            if (m.def.boss() || rnd.nextFloat() < partChance) { Pickup k = addPickup(K_MAT, null, null, m.def.boss() ? 1 : 1 + (m.var == Variant.BRUTE || m.var == Variant.GOLDEN ? 1 : 0), m.x + .8f, m.z); k.mat = partOf(m.def); }
            if (m.def == Enemy.TOILET_MIMIC) { Pickup k = addPickup(K_MAT, null, null, 2, m.x - .8f, m.z); k.mat = Mat.PORCELAIN_SHARD; }
            float r = rnd.nextFloat();
            if (r < .2f) addPickup(K_AMMO, null, layer.ammo[rnd.nextInt(layer.ammo.length)], 3 + rnd.nextInt(4), m.x, m.z + .8f);
            else if (r < .3f) addJunk(rnd, m.x, m.z - .8f);
            else if (r < .36f) { Pickup k = addPickup(K_BREW, null, null, 1, m.x, m.z - .8f); k.brew = Brew.JERKY; }
            else if (r < .39f) { Pickup k = addPickup(K_MAT, null, null, 1, m.x, m.z - .8f); k.mat = Mat.DUCT_TAPE; }
        }
        if (m == boss) {
            bossDead = true; holeOpen = layer != Layer.CORE;
            ev(E_BOSS_DIE, m.def.ordinal(), m.x, m.y, m.z);
            for (Mob o : mobs) if (o.minion && o.state != MState.DEAD) { o.state = MState.DEAD; o.deadT = 0; }
            if (holeOpen) ev(E_HOLE_OPEN, 0, holeX, terrain.height(holeX, holeZ), holeZ);
            else { Toilet t = toilet(T_GOLDEN, holeX, holeZ); t.found = true; ev(E_THRONE, 0, t.x, t.y, t.z); }
            if (layer == Layer.CRUST) note(1); else if (layer == Layer.LAGOON) note(3);
            Pickup k = addPickup(K_BREW, null, null, 2, m.x + 2, m.z - 2); k.brew = Brew.HEALING_BREW;
            Pickup t = addPickup(K_MAT, null, null, 2, m.x - 2, m.z - 2); t.mat = Mat.DUCT_TAPE;
        }
    }

    public void hurtPlayer(int dmg, float sx, float sz, float knock, boolean ignoreIframes) {
        if (mode != Mode.PLAY || p.state == PState.DEAD) return;
        if (!ignoreIframes && p.iframes > 0) return;
        if (!ignoreIframes) {
            float m = DIFF_DMG[difficulty] * (1 - defense() / 100f) * (p.buff[3] > 0 ? .7f : 1);
            dmg = Math.max(1, Math.round(dmg * m));
        }
        p.hp -= dmg; p.hurtFlash = .25f; p.stamDelay = Math.max(p.stamDelay, .2f);
        if (!ignoreIframes) p.iframes = HURT_IFRAMES;
        float nx = p.x - sx, nz = p.z - sz, l = (float) Math.sqrt(nx * nx + nz * nz) + .01f;
        p.vx += nx / l * knock; p.vz += nz / l * knock;
        ev(E_PLAYER_HURT, dmg, sx, p.y, sz);
        if (p.hp <= 0) {
            p.hp = 0; setState(PState.DEAD, 99); mode = Mode.DEAD; modeT = 0; deaths++;
            ev(E_DEATH, 0, p.x, p.y, p.z); note(7);
        } else if (dmg >= 12 && p.state != PState.HEAVY) setState(PState.STAGGER, .3f);
    }

    void respawn() {
        Toilet c = checkpoint;
        p.x = c.x; p.z = c.z + 1; p.y = terrain.height(p.x, p.z); p.vx = p.vz = p.vy = 0;
        p.hp = MAX_HP; p.stamina = STAM_MAX; p.burn = 0; p.wrap = 0; p.lockId = -1;
        setState(PState.SIT, 1.2f);
        mode = Mode.PLAY; modeT = 0; projs.clear();
        resetMobs(true);
        ev(E_RESPAWN, 0, p.x, p.y, p.z);
    }

    void resetMobs(boolean healBoss) {
        mobs.removeIf(m -> m.minion);
        for (Mob m : mobs) {
            if (m == boss) { if (bossDead) continue; if (healBoss) { m.hp = m.maxHp; m.phase2 = false; } }
            else m.hp = m.maxHp;
            m.burn = 0; m.state = MState.IDLE; m.alerted = false; m.x = m.homeX; m.z = m.homeZ; m.vx = m.vz = 0; m.t = 0;
            m.y = terrain.height(m.x, m.z) + (m.def.flies ? m.def.flyHeight : 0);
        }
    }

    // ------------------------------------------------------------------ mobs
    void tickMobs() {
        boolean playerAlive = mode == Mode.PLAY;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.state == MState.DEAD) { m.deadT += DT; continue; }
            m.t += DT; m.bob += DT;
            if (m.hurtFlash > 0) m.hurtFlash -= DT;
            if (m.wrap > 0) m.wrap -= DT;
            float cdRate = (m.phase2 ? 1.6f : 1f) / m.var.cd;
            for (int k = 0; k < m.cd.length; k++) if (m.cd[k] > 0) m.cd[k] -= DT * cdRate;
            if (m.burn > 0) {
                m.burn -= DT; m.tickT += DT;
                if (m.tickT > .5f) { m.tickT = 0; damageMob(m, 3, 0, 0, 0, false, false); ev(E_BURN, 0, m.x, m.y + m.height(), m.z); if (m.state == MState.DEAD) continue; }
            }
            float dx = p.x - m.x, dz = p.z - m.z, dist = (float) Math.sqrt(dx * dx + dz * dz) + .001f;
            float speed = m.def.speed * m.var.speed * (m.phase2 ? 1.25f : 1f) * (m.wrap > 0 ? .45f : 1f);
            if (m.def == Enemy.TOILET_MIMIC && !m.alerted) { m.yaw = 0; continue; }   // pretending
            if (!m.alerted && playerAlive) {
                float aggro = m.def.boss() ? Terrain.ARENA_R : m.def.aggro;
                if (dist < aggro) { m.alerted = true; seen[m.def.ordinal()]++; m.state = MState.CHASE; ev(m.def.boss() ? E_BOSS_WAKE : E_ALERT, m.def.ordinal(), m.x, m.y, m.z); }
            }
            if (m.alerted && !m.def.boss() && m.def != Enemy.TOILET_MIMIC && (dist > m.def.aggro * 2.6f || !playerAlive)) { m.alerted = false; m.state = MState.IDLE; }
            float tvx = 0, tvz = 0;
            switch (m.state) {
                case IDLE: {
                    if (m.def.speed > 0) {
                        float hx = m.homeX + (float) Math.sin(m.bob * .3f + m.id) * 3 - m.x, hz = m.homeZ + (float) Math.cos(m.bob * .23f + m.id) * 3 - m.z;
                        float hl = (float) Math.sqrt(hx * hx + hz * hz);
                        if (hl > .5f) { tvx = hx / hl * speed * .3f; tvz = hz / hl * speed * .3f; }
                    }
                    if (m.alerted) m.state = MState.CHASE;
                    break;
                }
                case CHASE: {
                    m.yaw = turnToward(m.yaw, (float) Math.atan2(dx, dz), 6 * DT);
                    int pick = -1;
                    for (int k = 0; k < m.def.attacks.length; k++) {
                        Attack a = m.def.attacks[k];
                        if (m.cd[k] > 0) continue;
                        if (a.kind == AttackKind.SUMMON && countMinions() > 5) continue;
                        float need = a.kind == AttackKind.SWIPE || a.kind == AttackKind.SLAM ? a.range * .9f : a.range;
                        if (dist <= need + m.radius() && (a.kind != AttackKind.CHARGE || dist > 5)) { pick = k; break; }
                    }
                    if (pick >= 0 && playerAlive) {
                        m.atk = m.def.attacks[pick]; m.cd[pick] = m.atk.cooldown; m.state = MState.WINDUP; m.t = 0;
                        ev(E_WINDUP, m.def.ordinal() * 16 + m.atk.kind.ordinal(), m.x, m.y + m.height(), m.z);
                        break;
                    }
                    boolean ranged = m.def.attacks[0].kind == AttackKind.SPIT;
                    float want = ranged ? 9f : m.radius() + 1.2f;
                    if (m.def.speed > 0) {
                        float dir = dist > want + .5f ? 1 : dist < want - 1.5f && ranged ? -1 : 0;
                        float side = (m.id % 2 == 0 ? 1 : -1) * (dist < 8 ? .45f : .15f);
                        tvx = (dx / dist * dir + (-dz / dist) * side) * speed; tvz = (dz / dist * dir + (dx / dist) * side) * speed;
                    }
                    break;
                }
                case WINDUP: {
                    m.yaw = turnToward(m.yaw, (float) Math.atan2(dx, dz), (m.atk.kind == AttackKind.CHARGE ? 3 : 5) * DT);
                    if (m.t >= m.atk.windup * (m.var == Variant.FERAL ? .8f : 1f)) {
                        m.state = MState.ACTIVE; m.t = 0; m.hitThis = false;
                        m.dirX = (float) Math.sin(m.yaw); m.dirZ = (float) Math.cos(m.yaw);
                        startAttack(m, dist);
                    }
                    break;
                }
                case ACTIVE: {
                    Attack a = m.atk; int ad = Math.round(a.dmg * m.var.dmg);
                    switch (a.kind) {
                        case LUNGE: case CHARGE:
                            tvx = m.dirX * a.power; tvz = m.dirZ * a.power;
                            if (!m.hitThis && dist < m.radius() + .9f && Math.abs(p.y - m.y) < 2.2f) { m.hitThis = true; hurtPlayer(ad, m.x, m.z, a.power * .7f, false); }
                            break;
                        case DIVE:
                            tvx = m.dirX * a.power; tvz = m.dirZ * a.power;
                            if (!m.hitThis && dist < m.radius() + 1f && Math.abs(p.y + 1 - m.y) < 2f) { m.hitThis = true; hurtPlayer(ad, m.x, m.z, 6, false); }
                            break;
                        case VORTEX:
                            if (dist < a.range && playerAlive) {
                                float pull = a.power * (1 - dist / a.range * .5f);
                                p.vx -= dx / dist * pull * DT * 6; p.vz -= dz / dist * pull * DT * 6;
                                m.tickT += DT;
                                if (dist < m.radius() + 1.6f && m.tickT > .4f) { m.tickT = 0; hurtPlayer(ad, m.x, m.z, 4, true); }
                            }
                            break;
                        case BREATH:
                            m.tickT += DT; m.yaw = turnToward(m.yaw, (float) Math.atan2(dx, dz), 1.2f * DT);
                            if (m.tickT > .06f) { m.tickT = 0; spitAt(m, a, (float) Math.sin(m.yaw) * 30 + m.x, m.z + (float) Math.cos(m.yaw) * 30, true); }
                            break;
                        default: break;
                    }
                    if (m.t >= a.active) { m.state = MState.RECOVER; m.t = 0; }
                    break;
                }
                case RECOVER: if (m.t >= m.atk.recover) { m.state = MState.CHASE; m.t = 0; } break;
                case STAGGER: if (m.t >= .35f) { m.state = m.alerted ? MState.CHASE : MState.IDLE; m.t = 0; } break;
                default: break;
            }
            float blend = m.state == MState.ACTIVE ? 1 : Math.min(1, 8 * DT);
            if (m.state == MState.STAGGER || m.state == MState.RECOVER || m.state == MState.WINDUP) { m.vx *= .86f; m.vz *= .86f; }
            else { m.vx += (tvx - m.vx) * blend; m.vz += (tvz - m.vz) * blend; }
            if (Math.abs(m.vx) + Math.abs(m.vz) > .1f && m.state != MState.ACTIVE && m.state != MState.STAGGER && m.state != MState.WINDUP)
                m.yaw = turnToward(m.yaw, (float) Math.atan2(m.vx, m.vz), 8 * DT);
            float nx = m.x + m.vx * DT, nz = m.z + m.vz * DT;
            for (int j = 0; j < mobs.size(); j++) {
                Mob o = mobs.get(j); if (o == m || o.state == MState.DEAD) continue;
                float ox = nx - o.x, oz = nz - o.z, rr = m.radius() + o.radius();
                float d2 = ox * ox + oz * oz;
                if (d2 < rr * rr && d2 > 1e-4f) { float d = (float) Math.sqrt(d2), push = (rr - d) * .5f; nx += ox / d * push; nz += oz / d * push; }
            }
            boolean native2 = m.def == Enemy.MAGMA_SALAMANDER || m.def == Enemy.LAVA_BEETLE || m.def == Enemy.MAGMA_WYRM || m.def.flies;
            float gh = terrain.height(nx, nz), ch = terrain.height(m.x, m.z);
            boolean bad = (!m.def.flies && gh - ch > STEP_UP * 1.4f) || (!native2 && layer.liquid != 0 && terrain.inLiquid(nx, nz) && !terrain.inLiquid(m.x, m.z))
                    || nx * nx + nz * nz > (Terrain.R - 6) * (Terrain.R - 6);
            if (m.def.boss() && dist2(nx, nz, m.homeX, m.homeZ) > (Terrain.ARENA_R + 2) * (Terrain.ARENA_R + 2)) bad = true;
            if (!bad) { m.x = nx; m.z = nz; } else { m.vx *= -.2f; m.vz *= -.2f; }
            float ground = terrain.height(m.x, m.z);
            if (m.def.flies) {
                float target = ground + m.def.flyHeight + (float) Math.sin(m.bob * 2) * .5f;
                if (m.state == MState.ACTIVE && m.atk.kind == AttackKind.DIVE) target = p.y + 1f;
                m.y += (target - m.y) * Math.min(1, 4 * DT);
            } else if (m.def == Enemy.MAGMA_WYRM) m.y = Math.max(ground, layer.liquidY) - (m.state == MState.IDLE ? 2.5f : 0);
            else m.y = ground;
            if (m.def.boss() && dist < m.radius() + .5f && playerAlive && m.state != MState.STAGGER) hurtPlayer(6, m.x, m.z, 8, false);
        }
        mobs.removeIf(m -> m.state == MState.DEAD && m.minion && m.deadT > 3);
    }
    int countMinions() { int n = 0; for (Mob m : mobs) if (m.minion && m.state != MState.DEAD) n++; return n; }

    void startAttack(Mob m, float dist) {
        Attack a = m.atk; int ad = Math.round(a.dmg * m.var.dmg);
        ev(E_MOB_ATTACK, m.def.ordinal() * 16 + a.kind.ordinal(), m.x, m.y + m.height() * .5f, m.z);
        switch (a.kind) {
            case SWIPE: {
                float ang = Math.abs(angDiff((float) Math.atan2(p.x - m.x, p.z - m.z), m.yaw));
                if (dist < a.range * m.scale + m.radius() + .3f && ang < 1.25f && Math.abs(p.y - m.y) < 2.5f) hurtPlayer(ad, m.x, m.z, a.power, false);
                break;
            }
            case SLAM:
                ev(E_SLAM, m.def.ordinal(), m.x, m.y, m.z);
                if (dist < a.range + m.radius() && p.grounded && Math.abs(p.y - m.y) < 2.5f) hurtPlayer(ad, m.x, m.z, a.power, false);
                break;
            case SPIT:
                if (m.def == Enemy.PORCELAIN_GOD || m.def == Enemy.MAGMA_WYRM) for (int k = -2; k <= 2; k++) spitAt(m, a, p.x + k * 2.5f, p.z + k * 1.2f, false);
                else spitAt(m, a, p.x + p.vx * .3f, p.z + p.vz * .3f, false);
                break;
            case SUMMON: {
                Enemy minion = layer.enemies[0] == Enemy.CRYSTAL_GOLEM ? Enemy.FLOATING_JELLY : layer.enemies[0];
                for (int k = 0; k < (int) a.power; k++) {
                    float ang = k * 6.283f / a.power;
                    Mob s = spawnMob(minion, m.x + (float) Math.cos(ang) * 4, m.z + (float) Math.sin(ang) * 4, true, Variant.RUNT);
                    s.alerted = true; s.state = MState.CHASE;
                }
                break;
            }
            default: break;
        }
    }

    void spitAt(Mob m, Attack a, float tx, float tz, boolean breath) {
        Proj pr = new Proj();
        float sx = m.x + m.dirX * m.radius(), sz = m.z + m.dirZ * m.radius(), sy = m.y + m.height() * .7f;
        float dx = tx - sx, dz = tz - sz, d = (float) Math.sqrt(dx * dx + dz * dz) + .01f;
        float sp = a.power, g = breath ? 0 : 9, t = d / sp, dy = (p.y + 1) - sy;
        pr.x = sx; pr.y = sy; pr.z = sz;
        pr.vx = dx / d * sp; pr.vz = dz / d * sp; pr.vy = breath ? 0 : (dy + .5f * g * t * t) / t;
        if (breath) { pr.vx += (rnd.nextFloat() - .5f) * 4; pr.vz += (rnd.nextFloat() - .5f) * 4; }
        pr.g = g; pr.dmg = Math.round(a.dmg * m.var.dmg); pr.owner = P_MOB; pr.kind = 100 + m.def.ordinal(); pr.life = breath ? .9f : 4; pr.radius = breath ? .9f : .45f;
        pr.burns = layer == Layer.MANTLE || breath;
        projs.add(pr);
    }

    // ------------------------------------------------------------------ projectiles
    void tickProjs() {
        for (Proj pr : projs) {
            if (pr.dead) continue;
            pr.life -= DT;
            if (pr.life <= 0) { pr.dead = true; if (pr.explodes) explode(pr); continue; }
            pr.vy -= pr.g * DT;
            pr.x += pr.vx * DT; pr.y += pr.vy * DT; pr.z += pr.vz * DT;
            float gh = terrain == null ? -999 : terrain.height(pr.x, pr.z);
            if (pr.y < gh) { pr.dead = true; if (pr.explodes) explode(pr); else ev(E_PROJ_WORLD, pr.kind, pr.x, gh, pr.z); continue; }
            if (pr.owner == P_PLAYER) {
                for (Mob m : mobs) {
                    if (m.state == MState.DEAD || m.def == Enemy.TOILET_MIMIC && !m.alerted) continue;
                    float dx = m.x - pr.x, dz = m.z - pr.z, dy = (m.y + m.height() * .5f) - pr.y, rr = m.radius() + pr.radius;
                    if (dx * dx + dz * dz < rr * rr && Math.abs(dy) < m.height() * .5f + pr.radius + .3f) {
                        pr.dead = true;
                        if (pr.explodes) { explode(pr); break; }
                        float l = (float) Math.sqrt(pr.vx * pr.vx + pr.vz * pr.vz) + .01f;
                        Weapon w = Weapon.values()[pr.kind];
                        boolean crit = rnd.nextFloat() < critChance(w);
                        damageMob(m, Math.round(pr.dmg * (crit ? CRIT_MULT : 1)), pr.vx / l, pr.vz / l, w.knock, crit, pr.stuns);
                        if (pr.burns) m.burn = Math.max(m.burn, 2.5f);
                        if (pr.douses) m.burn = 0;
                        if (pr.wraps) m.wrap = 2.5f;
                        if (pr.stuns && m.state != MState.DEAD) { m.state = MState.STAGGER; m.t = m.def.boss() ? .05f : -.7f; }
                        break;
                    }
                }
            } else if (mode == Mode.PLAY) {
                float dx = p.x - pr.x, dz = p.z - pr.z, dy = (p.y + 1) - pr.y, rr = .5f + pr.radius;
                if (dx * dx + dz * dz < rr * rr && Math.abs(dy) < 1.2f + pr.radius) {
                    pr.dead = true;
                    if (p.iframes <= 0) {
                        Enemy src = Enemy.values()[pr.kind - 100];
                        boolean spore = src == Enemy.SPORE_SPITTER && wearing(Armor.SPORE_MASK);
                        if (!spore) { hurtPlayer(pr.burns ? Math.max(1, Math.round(pr.dmg * fireMult())) : pr.dmg, pr.x - pr.vx, pr.z - pr.vz, 4, false); if (pr.burns && !wearing(Armor.SPORE_MASK)) p.burn = 2f * fireMult(); }
                    }
                }
            }
        }
        projs.removeIf(pr -> pr.dead);
    }

    void explode(Proj pr) {
        ev(E_EXPLODE, pr.kind, pr.x, pr.y, pr.z);
        float r = 5f;
        for (Mob m : mobs) {
            if (m.state == MState.DEAD) continue;
            float dx = m.x - pr.x, dz = m.z - pr.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < r + m.radius()) damageMob(m, Math.round(pr.dmg * (1 - d / (r + m.radius()) * .5f)), dx / (d + .01f), dz / (d + .01f), 14, false, true);
        }
        if (pr.owner == P_PLAYER && Math.sqrt(dist2(p.x, p.z, pr.x, pr.z)) < 3f) hurtPlayer(8, pr.x, pr.z, 10, false);
    }

    // ------------------------------------------------------------------ pickups
    void tickPickups() {
        for (Pickup k : pickups) {
            if (k.taken) continue;
            k.spin += DT * 90;
            if (k.kind == K_WEAPON || k.kind == K_SLIPPER) continue;
            float pr = k.kind == K_SQUARES ? 2.4f : 1.6f;
            if (dist2(p.x, p.z, k.x, k.z) < pr * pr && Math.abs(p.y - k.y) < 2) {
                if (k.kind == K_BREW && p.brews[k.brew.ordinal()] >= MAX_BREW) continue;
                k.taken = true;
                switch (k.kind) {
                    case K_AMMO: p.ammo[k.ammo.ordinal()] += k.count; ev(E_PICKUP, K_AMMO * 1000 + k.ammo.ordinal(), k.x, k.y, k.z); break;
                    case K_BREW: p.brews[k.brew.ordinal()] = Math.min(MAX_BREW, p.brews[k.brew.ordinal()] + k.count); ev(E_PICKUP, K_BREW * 1000 + k.brew.ordinal(), k.x, k.y, k.z); break;
                    case K_MAT: p.mats[k.mat.ordinal()] += k.count; p.matSeen[k.mat.ordinal()] = true; ev(E_PICKUP, K_MAT * 1000 + k.mat.ordinal(), k.x, k.y, k.z); break;
                    case K_SQUARES: p.squares += k.count; ev(E_SQUARES, k.count, k.x, k.y, k.z); break;
                }
            }
        }
        if (pickups.size() > 600) pickups.removeIf(k -> k.taken);
    }

    /** What Interact would do right now, for the HUD prompt. */
    public String interactHint() {
        if (mode != Mode.PLAY) return null;
        for (Npc n : npcs) if (dist2(p.x, p.z, n.x, n.z) < 9) return "Talk to " + n.job.who;
        for (Mob m : mobs) if (m.def == Enemy.TOILET_MIMIC && !m.alerted && m.state != MState.DEAD && dist2(p.x, p.z, m.x, m.z) < 2.6f * 2.6f) return "Sit (rest at camp)";
        for (Toilet t : toilets) if (dist2(p.x, p.z, t.x, t.z) < 2.6f * 2.6f) return t.kind == T_GOLDEN ? "Sit on the Golden Throne" : "Sit (rest at camp)";
        for (Pickup k : pickups) if (!k.taken && dist2(p.x, p.z, k.x, k.z) < 2.2f * 2.2f) {
            if (k.kind == K_WEAPON) return "Take " + k.w.label;
            if (k.kind == K_SLIPPER) return "Pick up Dale's other slipper";
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers
    void equipIndex(int i) {
        if (i < 0 || i >= p.pack.size()) return;
        Slot s = p.pack.get(i);
        if (s.w.melee) p.melee = s; else p.ranged = s;
        ev(E_EQUIP, s.w.ordinal(), p.x, p.y, p.z);
    }
    void cycle(boolean melee) {
        ArrayList<Slot> list = new ArrayList<>();
        for (Slot s : p.pack) if (s.w.melee == melee) list.add(s);
        if (list.isEmpty()) return;
        Slot cur = melee ? p.melee : p.ranged;
        Slot next = list.get((list.indexOf(cur) + 1) % list.size());
        if (melee) p.melee = next; else p.ranged = next;
        ev(E_EQUIP, next.w.ordinal(), p.x, p.y, p.z);
    }
    void setState(PState s, float len) { p.state = s; p.stateT = 0; p.stateLen = len; }
    void useStamina(float v) { p.stamina = Math.max(0, p.stamina - v); p.stamDelay = STAM_DELAY; }

    public Mob lockTarget() {
        if (p.lockId < 0) return null;
        for (Mob m : mobs) if (m.id == p.lockId && m.state != MState.DEAD) {
            if (dist2(m.x, m.z, p.x, p.z) > 40 * 40) { p.lockId = -1; return null; }
            return m;
        }
        p.lockId = -1; return null;
    }
    Mob findLockTarget(float camYaw) {
        Mob best = null; float bs = 1e9f;
        for (Mob m : mobs) {
            if (m.state == MState.DEAD || m.def == Enemy.TOILET_MIMIC && !m.alerted) continue;
            float dx = m.x - p.x, dz = m.z - p.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > 28) continue;
            float ang = Math.abs(angDiff((float) Math.atan2(dx, dz), camYaw));
            if (ang > 1.1f) continue;
            float score = d + ang * 14;
            if (score < bs) { bs = score; best = m; }
        }
        return best;
    }
    Mob assistTarget(float range) {
        Mob best = null; float bs = 1e9f;
        for (Mob m : mobs) {
            if (m.state == MState.DEAD || m.def == Enemy.TOILET_MIMIC && !m.alerted) continue;
            float dx = m.x - p.x, dz = m.z - p.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > range + m.radius()) continue;
            float ang = Math.abs(angDiff((float) Math.atan2(dx, dz), p.yaw));
            if (ang > 1.2f && d > 2.5f) continue;
            float s = d + ang * 3;
            if (s < bs) { bs = s; best = m; }
        }
        return best;
    }

    void moveBody(float mx, float mz) {
        float footY = Math.max(p.y, terrain.height(p.x, p.z));
        float nx = p.x + mx;
        if (terrain.height(nx, p.z) - footY <= STEP_UP && nx * nx + p.z * p.z < (Terrain.R - 3) * (Terrain.R - 3)) p.x = nx; else p.vx = 0;
        float nz = p.z + mz;
        if (terrain.height(p.x, nz) - footY <= STEP_UP && p.x * p.x + nz * nz < (Terrain.R - 3) * (Terrain.R - 3)) p.z = nz; else p.vz = 0;
        for (Toilet t : toilets) push(t.x, t.z, .7f);
        for (Npc n : npcs) push(n.x, n.z, .5f);
        for (Prop pr : props) if (pr.r > 0 && Math.abs(pr.x - p.x) < 6 && Math.abs(pr.z - p.z) < 6) push(pr.x, pr.z, pr.r);
    }
    void push(float ox, float oz, float r) {
        float dx = p.x - ox, dz = p.z - oz, d2 = dx * dx + dz * dz, rr = r + .4f;
        if (d2 < rr * rr && d2 > 1e-4f) { float d = (float) Math.sqrt(d2); p.x = ox + dx / d * rr; p.z = oz + dz / d * rr; }
    }

    public int depthMeters() {
        if (mode == Mode.FALL || mode == Mode.RIDE) {
            int from = layer.ordinal() == 0 ? 0 : Layer.values()[layer.ordinal() - 1].depthM + 300;
            return from + (int) ((layer.depthM - from) * fallDepth / fallLen);
        }
        float d = (float) Math.sqrt(dist2(p.x, p.z, terrain.spawnX, terrain.spawnZ));
        return layer.depthM + (int) (d * 3);
    }

    public static float dist2(float x, float z, float x2, float z2) { float dx = x - x2, dz = z - z2; return dx * dx + dz * dz; }
    public static float angDiff(float a, float b) { float d = a - b; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI; return d; }
    public static float turnToward(float cur, float target, float maxStep) { float d = angDiff(target, cur); return Math.abs(d) <= maxStep ? target : cur + Math.signum(d) * maxStep; }

    /** Debug/testing: skip straight to a layer's cavern. */
    public void warpTo(Layer l) {
        layer = l; buildLayer(); mode = Mode.PLAY; modeT = 0; firstFall = false;
        if (p.melee.w == Weapon.FISTS) { Slot s = new Slot(Weapon.TOILET_SEAT); p.pack.add(s); p.melee = s; }
        ev(E_LAYER_ENTER, l.ordinal(), p.x, p.y, p.z);
    }

    // ------------------------------------------------------------------ save / load (written at every camp rest)
    static final int SAVE_VERSION = 3;
    public void write(DataOutputStream o) throws IOException {
        o.writeInt(SAVE_VERSION); o.writeLong(seed); o.writeInt(difficulty); o.writeInt(layer.ordinal());
        o.writeInt(toilets.indexOf(checkpoint)); o.writeBoolean(bossDead);
        o.writeInt(p.hp); o.writeInt(p.squares); o.writeInt(p.quick);
        writeInts(o, p.ammo); writeInts(o, p.mats); writeInts(o, p.brews);
        o.writeInt(p.matSeen.length); for (boolean b : p.matSeen) o.writeBoolean(b);
        o.writeInt(p.pack.size());
        for (Slot s : p.pack) { o.writeInt(s.w.ordinal()); o.writeInt(s.dur); o.writeInt(s.level); o.writeBoolean(s == p.melee); o.writeBoolean(s == p.ranged); }
        for (Armor a : p.armor) o.writeInt(a == null ? -1 : a.ordinal());
        o.writeInt(p.owned.length); for (boolean b : p.owned) o.writeBoolean(b);
        writeInts(o, seen); writeInts(o, killed); writeInts(o, jobState);
        o.writeInt(notes.length); for (boolean b : notes) o.writeBoolean(b);
        o.writeInt(mapSeen.length); for (boolean b : mapSeen) o.writeBoolean(b);
        o.writeInt(kills); o.writeInt(broken); o.writeInt(deaths); o.writeFloat(time);
        for (Toilet t : toilets) o.writeBoolean(t.found);
    }
    static void writeInts(DataOutputStream o, int[] a) throws IOException { o.writeInt(a.length); for (int v : a) o.writeInt(v); }
    static void readInts(DataInputStream in, int[] a) throws IOException { int n = in.readInt(); for (int i = 0; i < n; i++) { int v = in.readInt(); if (i < a.length) a[i] = v; } }
    static void readBools(DataInputStream in, boolean[] a) throws IOException { int n = in.readInt(); for (int i = 0; i < n; i++) { boolean v = in.readBoolean(); if (i < a.length) a[i] = v; } }

    public static Game read(DataInputStream in) throws IOException {
        if (in.readInt() != SAVE_VERSION) throw new IOException("old save");
        Game g = new Game(in.readLong());
        g.clearEvents();
        g.difficulty = in.readInt();
        Layer l = Layer.values()[in.readInt()];
        int cp = in.readInt(); boolean bd = in.readBoolean();
        Player p = g.p;
        p.hp = in.readInt(); p.squares = in.readInt(); p.quick = in.readInt();
        readInts(in, p.ammo); readInts(in, p.mats); readInts(in, p.brews); readBools(in, p.matSeen);
        int n = in.readInt(); p.pack.clear(); p.melee = null; p.ranged = null;
        for (int i = 0; i < n; i++) {
            Slot s = new Slot(Weapon.values()[in.readInt()]); s.dur = in.readInt(); s.level = in.readInt();
            if (in.readBoolean()) p.melee = s; if (in.readBoolean()) p.ranged = s; p.pack.add(s);
        }
        if (p.melee == null) p.melee = new Slot(Weapon.FISTS);
        for (int i = 0; i < 3; i++) { int a = in.readInt(); p.armor[i] = a < 0 ? null : Armor.values()[a]; }
        readBools(in, p.owned);
        readInts(in, g.seen); readInts(in, g.killed); readInts(in, g.jobState); readBools(in, g.notes);
        // rebuild the layer exactly (same seed), then restore what changed
        g.layer = l; g.firstFall = false; g.buildLayer(); g.mode = Mode.PLAY; g.modeT = 0;
        readBools(in, g.mapSeen);
        g.kills = in.readInt(); g.broken = in.readInt(); g.deaths = in.readInt(); g.time = in.readFloat();
        for (Toilet t : g.toilets) { if (in.available() > 0) t.found = in.readBoolean(); }
        if (cp >= 0 && cp < g.toilets.size()) g.checkpoint = g.toilets.get(cp);
        if (bd) { g.boss.state = MState.DEAD; g.boss.deadT = 99; g.bossDead = true; g.holeOpen = l != Layer.CORE;
            if (l == Layer.CORE) { Toilet t = g.toilet(T_GOLDEN, g.holeX, g.holeZ); t.found = true; } }
        Toilet c = g.checkpoint; p.x = c.x; p.z = c.z + 1; p.y = g.terrain.height(p.x, p.z);
        g.clearEvents();
        return g;
    }
}
