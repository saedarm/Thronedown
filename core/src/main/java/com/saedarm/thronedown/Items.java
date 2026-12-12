package com.saedarm.thronedown;

import com.saedarm.thronedown.Defs.*;

/** Crafting, armor, enemy variants, biomes, side jobs and journal text. Plain data, no gdx. */
public final class Items {
    private Items() {}

    // ---------------------------------------------------------------- materials
    public enum Mat {
        // herbs (picked up off the ground in their biome)
        GLOWCAP("Glowcap", "herb", "Glowing mushroom cap. Mushroom forests."),
        BITTERROOT("Bitterroot", "herb", "Tastes like a penny. Dirt caverns."),
        FERN_FROND("Fern Frond", "herb", "Lagoon jungle."),
        SWAMP_LILY("Swamp Lily", "herb", "Smells like a bath bomb. Lagoon swamps."),
        LAVA_PEPPER("Lava Pepper", "herb", "Do not rub your eyes. Lava fields."),
        ASH_SAGE("Ash Sage", "herb", "Ash dunes in the Mantle."),
        CRYSTAL_MOSS("Crystal Moss", "herb", "Crunchy. Core gardens."),
        PORCELAIN_LICHEN("Porcelain Lichen", "herb", "Grows on ancient toilets. Porcelain ruins."),
        // monster parts
        RAT_TAIL("Rat Tail", "part", "Cave rats."), MOLE_CLAW("Mole Claw", "part", "Mole men."), SPORE_SAC("Spore Sac", "part", "Spore spitters."),
        RAPTOR_HIDE("Raptor Hide", "part", "Raptors."), PTERO_LEATHER("Ptero Leather", "part", "Pterodactyls."), TRIKE_HORN("Trike Horn", "part", "Triceratops."),
        SALAMANDER_SCALE("Salamander Scale", "part", "Magma salamanders."), BEETLE_SHELL("Beetle Shell", "part", "Lava beetles."), BAT_WING("Bat Wing", "part", "Fire bats."),
        CRYSTAL_SHARD("Crystal Shard", "part", "Crystal golems."), JELLY_GOO("Jelly Goo", "part", "Floating jellies."), MIMIC_TOOTH("Mimic Tooth", "part", "Toilets that bite back."),
        // junk (camps, ruins, drops)
        BONE("Bone", "junk", "Everywhere, unfortunately."), PIPE("Pipe", "junk", "Old sewer lines run through every layer. Nobody knows who laid them."),
        PORCELAIN_SHARD("Porcelain Shard", "junk", "From broken toilets and mimics."), ROPE("Rope", "junk", "Camps and dead explorers."),
        DUCT_TAPE("Duct Tape", "junk", "Repairs the weapon in your hand by half."),
        // boss trophies
        MOLE_CROWN("Mole Crown", "boss", "The Mole King's bottle-cap crown."), TINA_BOW("Tina's Bow", "boss", "Big Tina's pink bow. Still fragrant."),
        WYRM_HEART("Wyrm Heart", "boss", "Hot to the touch. Beating, a little.");
        public final String label, kind, where;
        Mat(String l, String k, String w) { label = l; kind = k; where = w; }
    }

    // ---------------------------------------------------------------- brews (consumables)
    public enum Brew {
        JERKY("Cave Jerky", "Heals 35.", 35, 0, 0),
        HEALING_BREW("Healing Brew", "Heals 70.", 70, 0, 0),
        STAMINA_TEA("Stamina Tea", "Stamina comes back twice as fast for 60 s.", 0, 1, 60),
        FIRE_SALVE("Fire Salve", "Lava and burning hurt 75% less for 90 s.", 0, 2, 90),
        IRON_GUT("Iron Gut Tonic", "Take 30% less damage for 60 s.", 0, 3, 60),
        RAGE_PEPPER("Rage Pepper", "Deal 35% more damage for 45 s.", 0, 4, 45),
        CLARITY_MOSS("Clarity Moss", "+15% crit for 60 s and reveals the map around you.", 0, 5, 60);
        public final String label, blurb; public final int heal, buff; public final float secs;
        Brew(String l, String b, int heal, int buff, float secs) { label = l; blurb = b; this.heal = heal; this.buff = buff; this.secs = secs; }
    }
    public static final int BUFFS = 6; // index 0 unused

    // ---------------------------------------------------------------- armor
    public enum ArmorSlot { HEAD, BODY, FEET }
    public enum Armor {
        SHOWER_CAP(ArmorSlot.HEAD, "Shower Cap", 4, "Floral. Waterproof. That's it."),
        PLUNGER_HELM(ArmorSlot.HEAD, "Plunger Helm", 12, "A plunger cup, worn proudly."),
        RAPTOR_SKULL(ArmorSlot.HEAD, "Raptor Skull", 14, "+10% damage."),
        SPORE_MASK(ArmorSlot.HEAD, "Spore Mask", 8, "Spores and burning do nothing. From the Mushroom Elder."),
        CRYSTAL_CROWN(ArmorSlot.HEAD, "Crystal Crown", 12, "+15% crit chance."),
        BATHROBE(ArmorSlot.BODY, "Bathrobe", 0, "What he was wearing."),
        BATHMAT_CAPE(ArmorSlot.BODY, "Bathmat Cape", 8, "+40% stamina regen. Absorbent."),
        RAPTOR_VEST(ArmorSlot.BODY, "Raptor Vest", 14, "+10% move speed."),
        TANK_LID_PLATE(ArmorSlot.BODY, "Tank Lid Plate", 24, "Two toilet tank lids and some rope. -10% move speed."),
        BEETLE_CARAPACE(ArmorSlot.BODY, "Beetle Carapace", 30, "Burning hurts half as much. -12% move speed."),
        SLIPPERS(ArmorSlot.FEET, "Slippers", 0, "Blue. Fuzzy. Brave."),
        LUCKY_SLIPPER(ArmorSlot.FEET, "Lucky Slipper", 5, "His other slipper. +10% crit, more drops."),
        FUZZY_SOCKS(ArmorSlot.FEET, "Seat-Cover Socks", 4, "Made from fuzzy toilet seat covers. Longer dodge invincibility."),
        RUBBER_BOOTS(ArmorSlot.FEET, "Rubber Boots", 6, "Lava hurts 70% less. Swim faster. From Hank."),
        STOMPERS(ArmorSlot.FEET, "Trike Stompers", 12, "Jump landings hurt nearby enemies.");
        public final ArmorSlot slot; public final String label, blurb; public final int def;
        Armor(ArmorSlot s, String l, int d, String b) { slot = s; label = l; def = d; blurb = b; }
    }

    // ---------------------------------------------------------------- recipes
    public static final int R_BREW = 0, R_WEAPON = 1, R_ARMOR = 2, R_AMMO = 3;
    public static final class Recipe {
        public final int kind; public final Brew brew; public final Weapon weapon; public final Armor armor; public final Ammo ammo;
        public final int makes, squares; public final Mat[] mats; public final int[] counts; public final int unlockJob; // -1 always available
        Recipe(int kind, Brew b, Weapon w, Armor a, Ammo am, int makes, int squares, int unlockJob, Object... matCounts) {
            this.kind = kind; brew = b; weapon = w; armor = a; ammo = am; this.makes = makes; this.squares = squares; this.unlockJob = unlockJob;
            mats = new Mat[matCounts.length / 2]; counts = new int[matCounts.length / 2];
            for (int i = 0; i < mats.length; i++) { mats[i] = (Mat) matCounts[i * 2]; counts[i] = (Integer) matCounts[i * 2 + 1]; }
        }
        public String label() {
            switch (kind) { case R_BREW: return brew.label + (makes > 1 ? " x" + makes : ""); case R_WEAPON: return weapon.label; case R_ARMOR: return armor.label; default: return ammo.label + " x" + makes; }
        }
        public String blurb() {
            switch (kind) { case R_BREW: return brew.blurb; case R_WEAPON: return weapon.blurb; case R_ARMOR: return armor.slot.name().charAt(0) + armor.slot.name().substring(1).toLowerCase() + ", " + armor.def + "% defense. " + armor.blurb; default: return "Ammo."; }
        }
    }
    static Recipe brew(Brew b, int makes, Object... m) { return new Recipe(R_BREW, b, null, null, null, makes, 0, -1, m); }
    static Recipe weapon(Weapon w, int sq, int job, Object... m) { return new Recipe(R_WEAPON, null, w, null, null, 1, sq, job, m); }
    static Recipe armor(Armor a, int sq, Object... m) { return new Recipe(R_ARMOR, null, null, a, null, 1, sq, -1, m); }
    static Recipe ammo(Ammo a, int makes, int sq, Object... m) { return new Recipe(R_AMMO, null, null, null, a, makes, sq, -1, m); }

    public static final Recipe[] RECIPES = {
            brew(Brew.JERKY, 2, Mat.RAT_TAIL, 1, Mat.BITTERROOT, 1),
            brew(Brew.HEALING_BREW, 1, Mat.GLOWCAP, 2, Mat.BITTERROOT, 1),
            brew(Brew.STAMINA_TEA, 1, Mat.FERN_FROND, 2, Mat.SWAMP_LILY, 1),
            brew(Brew.IRON_GUT, 1, Mat.BITTERROOT, 2, Mat.MOLE_CLAW, 1),
            brew(Brew.FIRE_SALVE, 1, Mat.ASH_SAGE, 1, Mat.SWAMP_LILY, 1),
            brew(Brew.RAGE_PEPPER, 1, Mat.LAVA_PEPPER, 2, Mat.SPORE_SAC, 1),
            brew(Brew.CLARITY_MOSS, 1, Mat.CRYSTAL_MOSS, 2, Mat.PORCELAIN_LICHEN, 1),
            weapon(Weapon.FEMUR_CLUB, 10, -1, Mat.BONE, 3),
            weapon(Weapon.TOILET_BRUSH, 5, -1, Mat.BONE, 1, Mat.RAT_TAIL, 2),
            weapon(Weapon.SLINGSHOT, 10, -1, Mat.BONE, 1, Mat.ROPE, 1),
            weapon(Weapon.PLUNGER, 20, -1, Mat.PIPE, 1, Mat.ROPE, 1),
            weapon(Weapon.PIPE_WRENCH, 30, -1, Mat.PIPE, 2, Mat.PORCELAIN_SHARD, 1),
            weapon(Weapon.PLUNGER_FLAIL, 40, -1, Mat.PIPE, 1, Mat.ROPE, 2, Mat.MOLE_CLAW, 1),
            weapon(Weapon.RAPTOR_CLAW, 40, -1, Mat.RAPTOR_HIDE, 2, Mat.BONE, 1),
            weapon(Weapon.PLUNGER_BOW, 50, -1, Mat.PIPE, 2, Mat.ROPE, 2, Mat.PTERO_LEATHER, 1),
            weapon(Weapon.TRIKE_LANCE, 60, -1, Mat.TRIKE_HORN, 2, Mat.PIPE, 1),
            weapon(Weapon.TIKI_TORCH, 30, -1, Mat.BONE, 1, Mat.ROPE, 1, Mat.LAVA_PEPPER, 1),
            weapon(Weapon.CROWN_MACE, 80, -1, Mat.MOLE_CROWN, 1, Mat.PIPE, 1, Mat.BONE, 2),
            weapon(Weapon.WYRM_FANG, 120, -1, Mat.WYRM_HEART, 1, Mat.BEETLE_SHELL, 2),
            weapon(Weapon.PORCELAIN_GREATSWORD, 150, -1, Mat.PORCELAIN_SHARD, 6, Mat.PIPE, 1, Mat.MIMIC_TOOTH, 1),
            weapon(Weapon.BIDET_BLASTER, 60, 3, Mat.PIPE, 3, Mat.PORCELAIN_SHARD, 2),
            ammo(Ammo.TP, 6, 8),
            ammo(Ammo.PEBBLE, 10, 5, Mat.BONE, 1),
            ammo(Ammo.BOLT, 5, 15, Mat.PIPE, 1),
            ammo(Ammo.EGG, 2, 20, Mat.SPORE_SAC, 1),
            ammo(Ammo.AEROSOL, 40, 20, Mat.SWAMP_LILY, 1),
            ammo(Ammo.MAGMA, 6, 15, Mat.LAVA_PEPPER, 1),
            armor(Armor.SHOWER_CAP, 5, Mat.SWAMP_LILY, 1),
            armor(Armor.PLUNGER_HELM, 25, Mat.PIPE, 1, Mat.MOLE_CLAW, 2),
            armor(Armor.RAPTOR_SKULL, 50, Mat.RAPTOR_HIDE, 1, Mat.BONE, 3),
            armor(Armor.CRYSTAL_CROWN, 80, Mat.CRYSTAL_SHARD, 4, Mat.MOLE_CROWN, 1),
            armor(Armor.BATHMAT_CAPE, 20, Mat.ROPE, 2, Mat.RAT_TAIL, 3),
            armor(Armor.RAPTOR_VEST, 45, Mat.RAPTOR_HIDE, 3),
            armor(Armor.TANK_LID_PLATE, 40, Mat.PORCELAIN_SHARD, 4, Mat.ROPE, 1),
            armor(Armor.BEETLE_CARAPACE, 70, Mat.BEETLE_SHELL, 3, Mat.ROPE, 1),
            armor(Armor.FUZZY_SOCKS, 20, Mat.BAT_WING, 2, Mat.TINA_BOW, 1),
            armor(Armor.STOMPERS, 50, Mat.TRIKE_HORN, 1, Mat.BEETLE_SHELL, 1),
    };

    /** Reinforcing a weapon at camp: level 0..5, +15% damage each, full repair. */
    public static final int MAX_LEVEL = 5;
    public static int reinforceSquares(int toLevel) { return 30 * toLevel; }
    public static Mat reinforceMat(int toLevel) { return toLevel <= 2 ? Mat.BONE : toLevel <= 4 ? Mat.PORCELAIN_SHARD : Mat.CRYSTAL_SHARD; }
    public static int reinforceCount(int toLevel) { return toLevel <= 2 ? 2 : toLevel <= 4 ? 2 : 3; }

    // ---------------------------------------------------------------- enemy variants
    public enum Variant {
        //            label       hp    dmg   speed scale  cdMul  dmgTaken  weight(by layer 0..3)
        NORMAL  ("",          1f,   1f,   1f,   1f,    1f,    1f,   new float[]{70, 55, 45, 40}),
        RUNT    ("Runt",      .6f,  .7f,  1.3f, .72f,  .85f,  1f,   new float[]{12, 12, 10, 8}),
        BRUTE   ("Brute",     1.9f, 1.4f, .85f, 1.35f, 1.1f,  1f,   new float[]{6, 9, 12, 14}),
        ARMORED ("Armored",   1.2f, 1f,   .95f, 1.05f, 1f,    .55f, new float[]{4, 8, 10, 12}),
        SPIKY   ("Spiky",     1.1f, 1f,   1f,   1f,    1f,    1f,   new float[]{3, 6, 8, 9}),
        FERAL   ("Feral",     1f,   1.15f,1.25f,1f,    .6f,   1f,   new float[]{2, 5, 9, 10}),
        GOLDEN  ("Golden",    2.5f, 1.3f, 1.05f,1.15f, .9f,   .9f,  new float[]{1, 2, 4, 6});
        public final String label; public final float hp, dmg, speed, scale, cd, taken; public final float[] weight;
        Variant(String l, float hp, float dmg, float sp, float sc, float cd, float tk, float[] w) { label = l; this.hp = hp; this.dmg = dmg; speed = sp; scale = sc; this.cd = cd; taken = tk; weight = w; }
    }

    // ---------------------------------------------------------------- biomes
    public enum Biome {
        MUSHROOM_FOREST("Giant Mushroom Forest", 0), DIRT_CAVERN("Dirt Caverns", 0), GLOW_GROTTO("Glow Grotto", 0), BONE_FIELD("Bone Field", 0),
        JUNGLE("Jungle", 1), SWAMP("Mushroom Swamp", 1), FLOATING_ISLES("Floating Isles", 1), DINO_NESTS("Dino Nests", 1),
        LAVA_FIELDS("Lava Fields", 2), BASALT_FOREST("Basalt Forest", 2), ASH_DUNES("Ash Dunes", 2), RIB_GRAVEYARD("Rib Graveyard", 2),
        CRYSTAL_GARDEN("Crystal Garden", 3), GEODE_HOLLOWS("Geode Hollows", 3), PORCELAIN_RUINS("Porcelain Ruins", 3), GRAVITY_GARDEN("Gravity Garden", 3);
        public final String label; public final int layer;
        Biome(String l, int layer) { this.label = l; this.layer = layer; }
        public static Biome[] of(Layer l) { Biome[] all = values(); Biome[] o = new Biome[4]; int k = 0; for (Biome b : all) if (b.layer == l.ordinal()) o[k++] = b; return o; }
        public Mat herb() {
            switch (this) {
                case MUSHROOM_FOREST: case GLOW_GROTTO: return Mat.GLOWCAP; case DIRT_CAVERN: case BONE_FIELD: return Mat.BITTERROOT;
                case JUNGLE: case DINO_NESTS: case FLOATING_ISLES: return Mat.FERN_FROND; case SWAMP: return Mat.SWAMP_LILY;
                case LAVA_FIELDS: case BASALT_FOREST: return Mat.LAVA_PEPPER; case ASH_DUNES: case RIB_GRAVEYARD: return Mat.ASH_SAGE;
                case PORCELAIN_RUINS: return Mat.PORCELAIN_LICHEN; default: return Mat.CRYSTAL_MOSS;
            }
        }
    }

    // ---------------------------------------------------------------- side jobs
    public enum Job {
        //        name                     layer  who                      want                      count  reward text
        ELDER    ("The Mushroom Elder",       0, "Mushroom Elder",        Mat.GLOWCAP,              6, "Spore Mask"),
        GEOLOGIST("Rocks for Science",        0, "Dr. Gloria Pumice",     Mat.SPORE_SAC,            3, "Rock Hammer + whole-layer maps"),
        SLIPPER  ("The Other Slipper",        1, "Dale's left slipper",   null,                     0, "Lucky Slipper"),
        HANK     ("Hank's Plumbing Problem",  2, "Hank the Hermit Plumber", Mat.PIPE,               4, "Rubber Boots + Bidet Blaster recipe"),
        ORACLE   ("The Toilet Oracle",        3, "The Toilet Oracle",     Mat.MIMIC_TOOTH,          2, "+25% damage against the Porcelain God");
        public final String label, who, reward; public final int layer, count; public final Mat want;
        Job(String l, int layer, String who, Mat want, int count, String reward) { label = l; this.layer = layer; this.who = who; this.want = want; this.count = count; this.reward = reward; }
        public String[] lines(int state) {
            switch (this) {
                case ELDER: return state == 0 ? new String[]{"Ah. A surface dweller. In a bathrobe.", "The forest is hungry, child. Bring me six Glowcaps.", "I will not explain why a mushroom needs mushrooms."}
                        : new String[]{"The forest thanks you. Wear this mask. Breathe easy."};
                case GEOLOGIST: return state == 0 ? new String[]{"Dr. Gloria Pumice, geology, Ohio State. Don't touch the samples.", "I need three spore sacs. For science. Mostly for science.", "Bring them and I'll trade you my hammer and my survey maps."}
                        : new String[]{"Fascinating. Disgusting. Here's my hammer, and every map I've drawn."};
                case SLIPPER: return new String[]{"It's his left slipper. It came down the hole before he did.", "It smells like home."};
                case HANK: return state == 0 ? new String[]{"Name's Hank. Plumber. Came down for a clog in '87.", "Somebody's been stealin' my pipes. Bring me four.", "I'll make it worth your while. I got boots. I got blueprints."}
                        : new String[]{"Beautiful pipe. Here's the boots. And the plans for my Bidet Blaster. Use it wisely."};
                default: return state == 0 ? new String[]{"I AM THE ORACLE. I HAVE SEEN EVERY... BOTTOM.", "BRING ME TWO TEETH FROM MY FALSE BRETHREN, THE MIMICS.", "AND I SHALL REVEAL THE WEAKNESS OF THE PORCELAIN GOD."}
                        : new String[]{"HIS WEAKNESS IS... THE SAME AS ALL TOILETS. HIT HIM HARDER. GO."};
            }
        }
    }

    // ---------------------------------------------------------------- journal
    public static String lore(Enemy e) {
        switch (e) {
            case CAVE_RAT: return "Rats, but in a cave. They come in groups and they bite ankles, which is a problem when your pants are around yours.";
            case MOLE_MAN: return "Blind miners who wear sunglasses anyway. Wind up a big two-claw swipe. Roll through it.";
            case SPORE_SPITTER: return "A mushroom that hates you. Its cap swells before it spits. Doesn't move.";
            case MOLE_KING: return "Rules the Crust from a throne of bottle caps. Charges in a straight line and calls rats when he's losing.";
            case RAPTOR: return "Fast, smart, and rude. The lunge has a long tell; step sideways.";
            case PTERODACTYL: return "Flies out of reach, then dives. Shoot it or wait for the dive and swing.";
            case TRICERATOPS: return "Peaceful until it isn't. Lowers its head before a charge. Its horns make a great lance.";
            case BIG_TINA: return "Twelve meters of T. rex in a pink bow. Nobody knows who put the bow on her. Nobody asks.";
            case MAGMA_SALAMANDER: return "Spits magma. Lives in lava. Glows when it's about to spit.";
            case LAVA_BEETLE: return "Armored roller. Gets dizzy after a charge. That's your window.";
            case FIRE_BAT: return "On fire. Somehow not bothered by it.";
            case MAGMA_WYRM: return "A worm the size of an apartment building. Breathes fire in a sweep, so don't stand in front of it.";
            case CRYSTAL_GOLEM: return "Slow. Hits like a truck. The overhead slam leaves it open.";
            case FLOATING_JELLY: return "A glowing jelly that floats and zaps. Squishy.";
            case TOILET_MIMIC: return "Looks exactly like a save toilet. It is not a save toilet. Drops teeth.";
            default: return "The thing that waits at the center of the earth. A toilet. A god. A toilet god. It pulls you in.";
        }
    }
    public static final String[] NOTES = {
            "Day 1. Fell through my own bathroom floor. Still holding the sports section. There's a whole world down here and it smells like mushrooms.",
            "The Mole King is dead. I took his crown. Down the hole again, this time onto an old mine cart line. Who built rails down here?",
            "Dinosaurs. Actual dinosaurs. One of them is wearing a bow. I lost my left slipper somewhere around here.",
            "Big Tina is down. I'm on a raft in a lightning storm, underground, in a bathrobe. My HOA would have opinions.",
            "It's hot. Everything is lava. A plumber named Hank lives here. He says he came down for a clog in 1987.",
            "The Core. Everything is crystal and porcelain. Someone built toilets down here before anyone built them up there.",
            "I made it. The Golden Throne. Some privacy at last.",
            "I died. Then I woke up on a toilet. I'm choosing not to think about it.",
    };
}
