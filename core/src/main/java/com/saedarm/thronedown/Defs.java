package com.saedarm.thronedown;

/** Data tables: weapons, ammo, enemies, attacks, layers. Plain Java, no gdx. Tune feel here. */
public final class Defs {
    private Defs() {}

    // ---------------------------------------------------------------- ammo
    public enum Ammo {
        NONE("-"), TP("TP rolls"), PEBBLE("Pebbles"), BOLT("Plunger bolts"), AEROSOL("Aerosol"), EGG("Dino eggs"), MAGMA("Magma rocks"), WATER("Bidet water");
        public final String label;
        Ammo(String l) { label = l; }
    }

    // ---------------------------------------------------------------- weapons
    /** melee: dmg per hit, swing time (s), reach, arc (deg), durability, knockback. ranged: dmg, cooldown, speed, gravity, ammo. */
    public enum Weapon {
        //            name             melee  dmg  time  reach arc  dur  knock  ammo        speed grav  special
        FISTS        ("Fists",          true,   4, .30f, 1.6f,  80,   0,  2f,  Ammo.NONE,     0,   0, ""),
        TOILET_SEAT  ("Toilet Seat",    true,   7, .40f, 2.0f, 110,  40,  5f,  Ammo.NONE,     0,   0, "Ripped off the throne. Wide swing."),
        TOILET_BRUSH ("Toilet Brush",   true,   6, .26f, 2.0f,  80,  45,  3f,  Ammo.NONE,     0,   0, "Very fast. Nobody likes this."),
        FEMUR_CLUB   ("Femur Club",     true,  14, .50f, 2.4f, 100,  30,  8f,  Ammo.NONE,     0,   0, "Big bone. Big bonk."),
        PLUNGER      ("Plunger",        true,   9, .32f, 2.3f,  80,  35,  4f,  Ammo.NONE,     0,   0, "Heavy hit yanks small things toward you."),
        RAPTOR_CLAW  ("Raptor Claw",    true,  12, .30f, 2.0f,  90,  30,  4f,  Ammo.NONE,     0,   0, "Fast, 25% crit chance."),
        TIKI_TORCH   ("Tiki Torch",     true,  10, .42f, 2.8f,  90,  25,  5f,  Ammo.NONE,     0,   0, "Sets things on fire."),
        STALAGMITE   ("Stalagmite",     true,  24, .80f, 3.0f, 130,  20, 14f,  Ammo.NONE,     0,   0, "Slow. Sends things flying."),
        GOLDEN_PLUNGER("Golden Plunger",true,  20, .32f, 2.6f, 100,  80,  8f,  Ammo.NONE,     0,   0, "Found at the center of the earth. Of course."),
        TP_ROLL      ("Toilet Paper",   false,  5, .35f, 0,      0,   0,  3f,  Ammo.TP,      22,  14, "Lobbed. Wraps the target (slow)."),
        SLINGSHOT    ("Slingshot",      false,  8, .45f, 0,      0,   0,  3f,  Ammo.PEBBLE,  48,   4, "Straight and fast."),
        PLUNGER_BOW  ("Plunger Bow",    false, 18, .90f, 0,      0,   0,  6f,  Ammo.BOLT,    38,   6, "Sticks. Stuns for a second."),
        AEROSOL_TORCH("Aerosol Torch",  false,  3, .07f, 0,      0,   0,  .5f, Ammo.AEROSOL, 16,  -2, "Hairspray and a lighter. Burns."),
        EGG_GRENADE  ("Egg Grenade",    false, 30, 1.0f, 0,      0,   0, 16f,  Ammo.EGG,     18,  20, "Explodes. Mama is upset."),
        MAGMA_SLING  ("Magma Sling",    false, 20, .60f, 0,      0,   0,  8f,  Ammo.MAGMA,   34,  10, "Hot rocks. Burns and splashes."),
        // crafted at camps
        PIPE_WRENCH  ("Pipe Wrench",    true,  16, .45f, 2.3f,  90,  50,  7f,  Ammo.NONE,     0,   0, "A plumber's best friend. Reliable."),
        ROCK_HAMMER  ("Rock Hammer",    true,  15, .42f, 2.2f,  90,  60,  6f,  Ammo.NONE,     0,   0, "Dr. Pumice's spare. Science hurts."),
        PLUNGER_FLAIL("Plunger Flail",  true,  18, .55f, 3.0f, 160,  40,  6f,  Ammo.NONE,     0,   0, "Plunger on a rope. Hits everything around you."),
        TRIKE_LANCE  ("Trike Lance",    true,  22, .50f, 3.6f,  50,  35,  9f,  Ammo.NONE,     0,   0, "Long reach, narrow poke."),
        CROWN_MACE   ("Crown Mace",     true,  26, .50f, 2.5f, 100,  60, 10f,  Ammo.NONE,     0,   0, "The Mole King's crown on a pipe. Fit for a king."),
        WYRM_FANG    ("Wyrm Fang",      true,  28, .48f, 2.7f, 100,  55,  8f,  Ammo.NONE,     0,   0, "Still warm. Sets things on fire."),
        PORCELAIN_GREATSWORD("Porcelain Greatsword", true, 34, .85f, 3.3f, 130, 45, 15f, Ammo.NONE, 0, 0, "Six toilets died for this."),
        BIDET_BLASTER("Bidet Blaster",  false,  4, .06f, 0,      0,   0,  7f,  Ammo.WATER,   26,   3, "A stream of righteous water. Puts out fires. Refills at camp.");

        public final String label, blurb;
        public final boolean melee;
        public final int dmg, durability;
        public final float time, reach, arc, knock, speed, gravity;
        public final Ammo ammo;
        Weapon(String l, boolean m, int d, float t, float r, float a, int dur, float k, Ammo am, float sp, float g, String b) {
            label = l; melee = m; dmg = d; time = t; reach = r; arc = a; durability = dur; knock = k; ammo = am; speed = sp; gravity = g; blurb = b;
        }
    }

    // ---------------------------------------------------------------- enemy attacks
    public enum AttackKind { SWIPE, LUNGE, CHARGE, SPIT, DIVE, SLAM, SUMMON, VORTEX, BREATH }

    /** One attack an enemy can do. windup is the telegraph the player reads before dodging. */
    public static final class Attack {
        public final AttackKind kind; public final float range, windup, active, recover, cooldown; public final int dmg; public final float power;
        public Attack(AttackKind k, float range, float windup, float active, float recover, float cooldown, int dmg, float power) {
            kind = k; this.range = range; this.windup = windup; this.active = active; this.recover = recover; this.cooldown = cooldown; this.dmg = dmg; this.power = power;
        }
    }
    static Attack a(AttackKind k, float range, float windup, float active, float recover, float cd, int dmg, float power) {
        return new Attack(k, range, windup, active, recover, cd, dmg, power);
    }

    // ---------------------------------------------------------------- enemies
    public enum Enemy {
        CAVE_RAT        ("Cave Rat",          12, 7.5f, 0.5f,  .9f, false, 0, 10, new Attack[]{ a(AttackKind.LUNGE, 1.6f, .35f, .25f, .4f, .9f, 5, 9) }),
        MOLE_MAN        ("Mole Man",          45, 4.2f, 0.8f, 2.0f, false, 0, 12, new Attack[]{ a(AttackKind.SWIPE, 2.2f, .55f, .2f, .6f, 1.2f, 12, 6) }),
        SPORE_SPITTER   ("Spore Spitter",     28, 0.0f, 0.9f, 1.8f, false, 0, 16, new Attack[]{ a(AttackKind.SPIT, 18f, .8f, .1f, .5f, 2.2f, 10, 18) }),
        MOLE_KING       ("The Mole King",    420, 5.0f, 1.6f, 4.2f, false, 0, 26, new Attack[]{
                            a(AttackKind.SWIPE, 3.4f, .6f, .25f, .7f, 1.0f, 18, 10), a(AttackKind.CHARGE, 22f, .9f, 1.1f, 1.2f, 5f, 22, 18),
                            a(AttackKind.SUMMON, 30f, 1.0f, .1f, 1.0f, 12f, 0, 4) }),
        RAPTOR          ("Raptor",            40, 7.0f, 0.8f, 1.9f, false, 0, 18, new Attack[]{ a(AttackKind.LUNGE, 5.5f, .55f, .35f, .7f, 2.6f, 10, 15), a(AttackKind.SWIPE, 2.0f, .45f, .2f, .6f, 1.4f, 7, 5) }),
        PTERODACTYL     ("Pterodactyl",       30, 7.0f, 0.7f, 1.4f, true,  7, 20, new Attack[]{ a(AttackKind.DIVE, 14f, .8f, .9f, 1.0f, 3.6f, 9, 20) }),
        TRICERATOPS     ("Triceratops",      150, 5.5f, 1.4f, 3.4f, false, 0,  8, new Attack[]{ a(AttackKind.CHARGE, 18f, 1.0f, 1.3f, 1.4f, 4f, 26, 20) }),
        BIG_TINA        ("Big Tina",         600, 5.2f, 2.2f, 6.5f, false, 0, 34, new Attack[]{
                            a(AttackKind.SWIPE, 4.4f, .85f, .3f, 1.0f, 2.0f, 20, 12), a(AttackKind.CHARGE, 26f, 1.2f, 1.4f, 1.8f, 7.5f, 24, 20),
                            a(AttackKind.SLAM, 7f, 1.3f, .3f, 1.4f, 8f, 18, 12) }),
        MAGMA_SALAMANDER("Magma Salamander",  55, 4.5f, 0.7f, 1.4f, false, 0, 18, new Attack[]{ a(AttackKind.SPIT, 16f, .8f, .1f, .6f, 3.0f, 9, 18), a(AttackKind.SWIPE, 2.0f, .5f, .2f, .5f, 1.2f, 8, 5) }),
        LAVA_BEETLE     ("Lava Beetle",       85, 3.5f, 1.0f, 1.6f, false, 0, 14, new Attack[]{ a(AttackKind.CHARGE, 14f, 1.0f, 1.0f, 1.6f, 4.5f, 15, 15) }),
        FIRE_BAT        ("Fire Bat",          16, 8.5f, 0.4f, 0.8f, true,  4, 18, new Attack[]{ a(AttackKind.DIVE, 8f, .55f, .6f, .7f, 2.6f, 5, 16) }),
        MAGMA_WYRM      ("The Magma Wyrm",   780, 4.0f, 2.4f, 8.0f, false, 0, 40, new Attack[]{
                            a(AttackKind.BREATH, 14f, 1.0f, 1.6f, 1.0f, 5f, 4, 16), a(AttackKind.SLAM, 8f, 1.3f, .3f, 1.3f, 4f, 28, 14),
                            a(AttackKind.SPIT, 40f, 1.0f, .1f, .9f, 3.8f, 14, 26) }),
        CRYSTAL_GOLEM   ("Crystal Golem",    130, 3.2f, 1.3f, 3.2f, false, 0, 12, new Attack[]{ a(AttackKind.SLAM, 4.5f, 1.0f, .3f, 1.0f, 2.6f, 24, 10) }),
        FLOATING_JELLY  ("Floating Jelly",    36, 3.0f, 0.8f, 1.6f, true,  3, 20, new Attack[]{ a(AttackKind.SPIT, 14f, .7f, .1f, .5f, 2.6f, 8, 14) }),
        TOILET_MIMIC    ("Toilet Mimic",     160, 5.5f, 0.8f, 1.3f, false, 0,  3, new Attack[]{ a(AttackKind.LUNGE, 4.5f, .35f, .3f, .9f, 1.8f, 22, 14), a(AttackKind.SWIPE, 2.0f, .3f, .2f, .5f, 1.0f, 14, 6) }),
        PORCELAIN_GOD   ("The Porcelain God",1200, 2.6f, 3.0f, 9.0f, false, 0, 50, new Attack[]{
                            a(AttackKind.VORTEX, 26f, 1.1f, 2.6f, 1.4f, 11f, 4, 7), a(AttackKind.SLAM, 8f, 1.3f, .3f, 1.5f, 4.5f, 22, 14),
                            a(AttackKind.SPIT, 40f, .8f, .1f, .8f, 2.2f, 11, 22), a(AttackKind.SUMMON, 30f, 1.0f, .1f, 1.2f, 18f, 0, 2) });

        public final String label; public final int hp; public final float speed, radius, height; public final boolean flies; public final float flyHeight; public final float aggro; public final Attack[] attacks;
        Enemy(String l, int hp, float speed, float radius, float height, boolean flies, float flyH, float aggro, Attack[] at) {
            label = l; this.hp = hp; this.speed = speed; this.radius = radius; this.height = height; this.flies = flies; this.flyHeight = flyH; this.aggro = aggro; attacks = at;
        }
        public boolean boss() { return this == MOLE_KING || this == BIG_TINA || this == MAGMA_WYRM || this == PORCELAIN_GOD; }
    }

    // ---------------------------------------------------------------- layers
    public enum Layer {
        //       name               depthM  rough  hills  liquid  liquidY  enemies                                                       boss                 weapons on the ground
        CRUST   ("The Crust",          40,  1.0f,  6f,   0,     -99f, new Enemy[]{Enemy.CAVE_RAT, Enemy.MOLE_MAN, Enemy.SPORE_SPITTER}, Enemy.MOLE_KING,
                 new Weapon[]{Weapon.TOILET_BRUSH, Weapon.FEMUR_CLUB, Weapon.SLINGSHOT, Weapon.TP_ROLL}, new Ammo[]{Ammo.TP, Ammo.PEBBLE}),
        LAGOON  ("The Lost Lagoon",  1200,  0.8f,  7f,   1,     -1.5f, new Enemy[]{Enemy.RAPTOR, Enemy.PTERODACTYL, Enemy.TRICERATOPS}, Enemy.BIG_TINA,
                 new Weapon[]{Weapon.PLUNGER, Weapon.RAPTOR_CLAW, Weapon.PLUNGER_BOW, Weapon.EGG_GRENADE}, new Ammo[]{Ammo.BOLT, Ammo.EGG, Ammo.PEBBLE, Ammo.TP}),
        MANTLE  ("The Mantle",      35000,  1.3f,  9f,   2,     -2.0f, new Enemy[]{Enemy.MAGMA_SALAMANDER, Enemy.LAVA_BEETLE, Enemy.FIRE_BAT}, Enemy.MAGMA_WYRM,
                 new Weapon[]{Weapon.TIKI_TORCH, Weapon.STALAGMITE, Weapon.AEROSOL_TORCH, Weapon.MAGMA_SLING}, new Ammo[]{Ammo.AEROSOL, Ammo.MAGMA, Ammo.EGG, Ammo.BOLT}),
        CORE    ("The Core",      5100000,  0.6f,  5f,   0,     -99f, new Enemy[]{Enemy.CRYSTAL_GOLEM, Enemy.FLOATING_JELLY, Enemy.FIRE_BAT}, Enemy.PORCELAIN_GOD,
                 new Weapon[]{Weapon.GOLDEN_PLUNGER, Weapon.STALAGMITE, Weapon.EGG_GRENADE, Weapon.MAGMA_SLING}, new Ammo[]{Ammo.MAGMA, Ammo.EGG, Ammo.AEROSOL, Ammo.BOLT, Ammo.TP});

        public final String label; public final int depthM; public final float rough, hills, liquidY; public final int liquid; // 0 none, 1 water, 2 lava
        public final Enemy[] enemies; public final Enemy boss; public final Weapon[] weapons; public final Ammo[] ammo;
        Layer(String l, int d, float r, float h, int liq, float ly, Enemy[] e, Enemy b, Weapon[] w, Ammo[] am) {
            label = l; depthM = d; rough = r; hills = h; liquid = liq; liquidY = ly; enemies = e; boss = b; weapons = w; ammo = am;
        }
    }
}
