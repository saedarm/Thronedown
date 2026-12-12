# Throne Down

A third-person desktop action game in libGDX. Dale is on the toilet in his Centerville bathroom when the floor gives out. He rides the toilet down a sinkhole and has to fight his way to the center of the earth through four open caverns, using whatever he finds or builds. His pants stay around his ankles the whole time. It's the Brendan Fraser *Journey to the Center of the Earth* idea played for laughs, with a Dark Souls campfire loop where the campfires are toilets.

Working title. Package `com.saedarm.thronedown`. Desktop only.

## How a run works

1. **Opening cutscene** (15 s, skippable after 1 s). Dale reads the paper, the floor cracks and drops, and he falls with the toilet.
2. **The fall.** About 20 s of steering down the shaft with WASD. Rock ledges and roots hurt you; snacks and toilet paper are worth grabbing.
3. **The Crust.** You land next to your toilet, which becomes your first camp. On the first landing Dale rips the seat off and uses it as a weapon. Each cavern is a 180 × 180 m open bowl: about 15 enemy camps, herbs, junk piles, loot, four camp toilets (one of them a porta-potty), side-job characters, toilet mimics, and a boss sitting on the only way down.
4. **The way down.** Each boss guards the hole to the next layer:
   - Beat the Mole King and you ride an old mine cart line down to the Lagoon.
   - Beat Big Tina and you raft across the lightning sea to the Mantle.
   - Beat the Magma Wyrm and you fall into the Core.
5. **The Core.** Beat the Porcelain God and the Golden Throne rises. Sit on it to trigger the ending.

**Every descent gets a new map.** Props keep their distance from each other, so there's room to walk and see. The run seed decides where you land, where the boss sits (always across the map, never in the same place), the layout of four biome patches per layer, how hilly it is, how much water or lava there is, and where camps, herbs, loot, side-job characters and mimics go. The Crust always has a big giant mushroom forest.

## Camps (toilets)

Sitting on a camp toilet (E / X) does several things at once, Dark Souls style:

- heals you
- saves the run to disk
- refills the Bidet Blaster
- makes it your respawn point
- brings every normal monster back

It also opens the camp menu, which has five tabs:

| Tab | What it does |
|---|---|
| Rest | Leave, open the map or journal, change your quick brew, open settings. |
| Brew | Herbal crafting: Cave Jerky, Healing Brew, Stamina Tea, Iron Gut Tonic, Fire Salve, Rage Pepper, Clarity Moss. |
| Forge | Weapons and ammo from monster parts and junk, including weapons you can only craft: Pipe Wrench, Plunger Flail, Trike Lance, Crown Mace, Wyrm Fang, Porcelain Greatsword, Bidet Blaster. |
| Armor | Craft and wear head, body and feet pieces. |
| Reinforce | Upgrade a weapon from +1 to +5. Each level adds 15% damage and fully repairs it. Costs squares plus bone, porcelain or crystal. |

**Currency.** The currency is **squares** (toilet paper squares). Every monster drops some.

**Materials.** Every material shows where it comes from in the journal.

- **Herbs:** each biome grows its own.
- **Monster parts:** one per enemy type, and Golden variants always drop one.
- **Junk:** bone, pipe, rope, porcelain and duct tape. The old sewer pipes that run through every layer are a big part of this.
- **Boss trophies:** each boss drops one, and the best recipes need them.

**Armor.** Defense adds up across the three pieces, and most pieces have a perk.

| Piece | Slot | Defense | Perk |
|---|---|---|---|
| Shower Cap | head | 4% | |
| Plunger Helm | head | 12% | |
| Raptor Skull | head | 14% | +10% damage |
| Spore Mask | head | 8% | ignores spores and burning |
| Crystal Crown | head | 12% | +15% crit |
| Bathmat Cape | body | 8% | +40% stamina regen |
| Raptor Vest | body | 14% | +10% speed |
| Tank Lid Plate | body | 24% | −10% speed |
| Beetle Carapace | body | 30% | half burn damage |
| Lucky Slipper | feet | 5% | +10% crit, more drops |
| Seat-Cover Socks | feet | 4% | longer dodge invincibility |
| Rubber Boots | feet | 6% | lava hurts 70% less |
| Trike Stompers | feet | 12% | jump landings hurt enemies |

Armor shows on Dale's model.

**Brews.** Brews go on a quick slot: Z uses it and G cycles it (D-pad up and right on a pad). If your quick brew isn't a heal and you're hurt, Z uses a healing brew instead.

## Layers, biomes, enemies

| Layer | Biomes | Enemies | Boss |
|---|---|---|---|
| The Crust | Giant Mushroom Forest, Dirt Caverns, Glow Grotto, Bone Field | Cave Rat, Mole Man, Spore Spitter | The Mole King |
| The Lost Lagoon | Jungle, Mushroom Swamp, Floating Isles, Dino Nests | Raptor, Pterodactyl, Triceratops | Big Tina (T. rex in a bow) |
| The Mantle | Lava Fields, Basalt Forest, Ash Dunes, Rib Graveyard | Magma Salamander, Lava Beetle, Fire Bat | The Magma Wyrm |
| The Core | Crystal Garden, Geode Hollows, Porcelain Ruins, Gravity Garden | Crystal Golem, Floating Jelly, Fire Bat | The Porcelain God |

Each biome has its own ground colours, props, herb and enemy mix. The Porcelain Ruins are old bathroom tile with half-buried giant toilet statues.

**Enemy variants.** Each enemy rolls a variant, and deeper layers roll the rarer ones more often. Body size also varies a little per enemy.

| Variant | What's different |
|---|---|
| Runt | small and fast |
| Brute | big, tanky, hits hard, can't be staggered |
| Armored | takes 45% less damage; wears a toilet tank lid |
| Spiky | hurts you back for 3 when you hit it in melee |
| Feral | red eyes, attacks more often, shorter wind-ups |
| Golden | elite: 2.5× health, triple squares, always drops its part |

**Toilet mimics.** One in the Crust, then one more per layer. They look exactly like a camp toilet until you try to sit. They drop teeth, which the Greatsword needs.

**Toilets everywhere.** Camps are toilets with a tent, a campfire and a TP-roll banner on a pipe. There's also:

- a porta-potty camp in every layer
- sewer pipes in every biome and in the shaft walls
- squares as the currency
- mimics, the Toilet Oracle, and the Porcelain God
- armor made of tank lids and seat covers
- the Bidet Blaster
- a shower-curtain sail on the raft

## Side jobs

| Job | Where | Want | Reward |
|---|---|---|---|
| The Mushroom Elder | Crust, mushroom forest | 6 Glowcap | Spore Mask |
| Rocks for Science (Dr. Gloria Pumice) | Crust, glow grotto | 3 Spore Sac | Rock Hammer + the whole map revealed |
| The Other Slipper | Lagoon, dino nests | find it | Lucky Slipper |
| Hank's Plumbing Problem (hermit plumber since '87) | Mantle, porta-potty camp | 4 Pipe | Rubber Boots + Bidet Blaster recipe |
| The Toilet Oracle | Core, porcelain ruins | 2 Mimic Tooth | +25% damage against the Porcelain God |

People have a floating ! over their heads. Talk with E / X.

## Journal, map, saving

- **Journal (J, or from pause/camp).**
  - Bestiary: lore, health, kill count and home layer for every enemy you've met.
  - Materials: what you've found and where it comes from.
  - Side Jobs.
  - Dale's diary: entries unlock as you go.
- **Map (M / View).** A top-down map of the current layer, revealed as you walk. It shows camps you've found, people, the boss, the hole, and a biome legend. The compass on the HUD shows the same markers.
- **Saving.** The run is written to `~/.thronedown/run.sav` at every camp rest and every time you enter a layer. **Continue** on the title screen loads it. The layer is rebuilt from the same seed, then your stats, gear, materials, armor, jobs, journal and map are restored. Pickups you took respawn ("the cave restocks"). Finishing the game deletes the save.
- **Difficulty** (Settings → Game): Easy / Normal / Hard / Constipated. It scales monster damage (×0.4, ×0.65, ×0.9, ×1.25) and health (×0.8 to ×1.5), and changes apply immediately.

## Camera

The camera is locked behind Dale. Mouse (or the right stick) turns the view, and Dale always faces where you look. W/S walk forward and back, and A/D strafe. Press **V** (View on a pad) to cycle through three modes, or pick one in Settings → Game:

| Mode | What it is |
|---|---|
| Close | Over the right shoulder, 3.4 m back |
| Far | Centred chase view, 7 m back |
| First person | Dale's eyes, with his hand and weapon swinging in view |

The distance only changes when you aim; it doesn't zoom for lock-on or bosses. If a wall or mushroom trunk gets between you and the camera, it pulls in quickly and eases back out slowly, so it never snaps.

## HUD helpers

- **Minimap.** Top right, under the compass. It turns with the camera, so up is always where you're looking. It shows explored ground, camps, people, alerted monsters and the way down.
- **Quest tracker.** Under the objective. It lists open side jobs with progress (for example "Mushroom Elder: Glowcap 3/6") and turns green when a job is ready to turn in.
- **Objective markers.** On-screen diamonds with distance:
  - red: the boss
  - orange: the hole down
  - yellow: the Golden Throne or the nearest side-job person
  
  Off-screen targets pin to the edge of the screen. You can turn them off in Settings → Game.
- **Tutorial hints.** 14 one-time tips that show the first time something comes up: your first wind-up telegraph, first weapon on the ground, first camp, low health, first boss, and so on. They're saved, so each shows once. Turning hints back on in Settings → Game shows them all again.

## Combat

**Melee** (left mouse / RB). Three-hit combo (×1.0, ×1.1, ×1.4). Hold after a swing, or press Q / Y, to charge a heavy hit: up to ×2.2 damage, a wider arc and big knockback. Swings auto-aim at the nearest enemy in front of you, or at your lock-on target. 10% base crit chance (×1.8). Melee weapons wear out; duct tape (X) repairs half.

**Ranged.** Hold right mouse (or LT) to aim over the shoulder, then fire with left mouse (or RT). F fires without aiming and auto-aims. The aerosol torch and Bidet Blaster spray while held.

**Defense.**
- Dodge roll (Ctrl / C / B): 0.3 s of invincibility.
- Jumping clears stomps and slams.
- Every enemy attack is telegraphed by a yellow ! over its head that turns red right before it lands.

**Backpack.** It holds 8 weapons. Hold Tab / LB to open the weapon wheel, pick a slot with the mouse, the stick or 1–8, then release.

## Controls

| Action | Keyboard / mouse | Gamepad |
|---|---|---|
| Move / camera | WASD / mouse | sticks |
| Sprint | Shift | L3 |
| Melee (hold to charge) | left mouse | RB |
| Heavy | Q | Y |
| Aim / fire | right mouse + left mouse | LT + RT |
| Quick fire | F | RT |
| Dodge | Ctrl / C | B |
| Jump | Space | A |
| Interact / sit / talk | E | X |
| Lock on | middle mouse / R | R3 |
| Weapon wheel | hold Tab | hold LB |
| Next melee / ranged | mouse wheel / B | D-pad left |
| Switch camera | V | View |
| Quick brew use / cycle | Z / G | D-pad up / right |
| Duct tape repair | X | D-pad down |
| Map / journal | M / J | pause menu |
| Pause | Esc | Start |
| Pixel size / dither | F12 / F11 | |

**Menus.** Arrows, WASD or the stick move; Enter or A confirms; Esc or B goes back; Q/E or LB/RB switch tabs; R or Y resets a settings tab. The mouse works everywhere.

## UI

These were built to the approved mockups in `mockups/`:

- **Palette:** #18 Endesga 32.
- **Layout:** B, a left list over the live scene. References: Dead Cells and Portal 2.
- **Fonts:** Silkscreen and Pixelify Sans.
- **Signature detail:** the focused item is a crooked, perforated strip of toilet paper.

`Ui.java` is the immediate-mode widget layer: focus, motion, sounds, keyboard, mouse and pad, prompt bar, toasts, modals, tabs and value rows. `Theme.java` holds the colours and type scale. `Menus.java` has every menu screen and `Hud.java` the HUD.

**Screens:**
- title
- pause (objective + run stats)
- settings: Game, Video (window, pixel size, dither, shake, vsync, FPS cap, UI scale), Audio, Controls, Access (toggle aim, reduce motion, prompt style)
- quit and confirm modals (Cancel focused)
- camp
- journal
- map
- weapon wheel
- NPC dialog
- credits

The HUD has:
- objective + biome + depth
- compass with markers
- boss bar
- segmented health with a trailing damage layer, plus stamina
- quick brew, squares and active buffs
- weapon slots with durability, level and ammo
- lock-on bracket, damage numbers, damage direction, interact prompt, toasts

I checked the screens at 1280×720, 1920×1080 and 3840×2160.

## Look: pixel art now, Blender models later

**Pixel look (`Pixel.java`).** The 3D scene renders into a small framebuffer (pixel size 4 by default), then gets scaled up through a 4 × 4 ordered dither. Pixel size, dither and "Off" are in Settings → Video.

**Placeholder art (`Art.java`).** Every model is coloured boxes, posed procedurally. That covers Dale with all his armor, every enemy and variant, the mimic, NPCs, camps, 23 biome prop types and the ride scenes. Static props are merged into one `ModelCache` per layer.

**Blender models (`ModelSwap.java`).** Put `assets/models/<slot>.glb` (or `.gltf`) in, with no code change. It loads with gdx-gltf 2.3.0 and draws with PBR into the same pixel framebuffer. Each model is scaled to its expected height, with its lowest point on the ground. If it has animations named `idle walk run attack heavy dodge hurt die sit`, they play from game state.

There are slots for:
- Dale and every enemy
- the four NPCs (`npc_elder`, `npc_geologist`, `npc_hank`, `npc_oracle`)
- the toilet, porta-potty and Golden Throne
- all 23 weapons (`w_<name>`)
- all 23 prop types (`prop_<kind>`)

I tested it with generated GLBs for a weapon, a prop, an NPC and the toilet.

**[docs/BLENDER_GUIDE.md](docs/BLENDER_GUIDE.md)** is the full guide, organised by asset type. It covers every slot with its height, realistic-quality budgets, the Claude + MCP workflow for one asset, the order to build them in, the code a realistic look still needs, and where to go next.

## Running it

- **Windows:** double-click `Play Throne Down.bat`.
- **Terminal:** `./gradlew lwjgl3:run`
- **Jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/ThroneDown.jar`

Debug flags:

| Flag | Does |
|---|---|
| `--solo` | straight into a new game |
| `--skipintro` | skip the cutscene |
| `--layer N` | warp into layer 0–3 |
| `--boss` | with `--layer`, start at the arena edge |
| `--ride 0/1` | test the mine cart / raft |
| `--cam 0/1/2` | close / far / first-person camera for this run |
| `--autoplay` | a bot plays |
| `--intro-at S` | start the cutscene at S seconds |
| `--screen title/pause/settings/camp/journal/map/wheel/hud/dialog/modal/credits` | open a menu with sample data |
| `--shot file.png S` | screenshot after S seconds, then quit |
| `--fullscreen` | |
| `--sim N` | headless balance run |

Use `JAVA_OPTS=-Dsize=WxH` to set the window size.

**Audio.** `python3 tools/make_sfx.py` writes 67 sounds and 12 music loops as 22050 Hz mono WAV:

- **Music:** menu, intro, fall, crust, lagoon, mantle, core, boss, cart, raft, camp, ending.
- **Sounds:** every weapon, monster type and UI action has its own sound, plus crafting clanks, brewing bubbles, NPC mumbles, mimic chomps, lightning, and a flush for saving.

To replace any of them, drop in a file with the same name.

## Project layout

| File | What it does |
|---|---|
| `Game.java` | All rules, headless, 60 Hz. Player, combat, enemy AI and variants, bosses, camps, crafting, armor, brews, side jobs, mimics, map reveal, fall and ride modes, layer building, save/load. Emits `Event`s and never draws. |
| `Defs.java` | Weapons, ammo, enemies with their attacks, layers. |
| `Items.java` | Materials, brews, armor, recipes, reinforcing, variants, biomes, side jobs, journal text. |
| `Terrain.java` | Per-run heightfield + biome map: spawn and boss placement, biome patches, a dry path across liquid. |
| `Input.java`, `Bot.java`, `Sim.java` | Intent struct, the bot (fights, reads telegraphs, steers around props, crafts at camps, rides), the balance run. |
| `ThroneDown.java` | Screen state machine, input, camera, rendering, events → feel. |
| `Ui.java`, `Theme.java`, `Menus.java`, `Hud.java`, `MapView.java` | UI. |
| `Art.java`, `Cutscene.java`, `Pixel.java`, `ModelSwap.java`, `Particles.java` | Visuals. |
| `Sfx.java`, `Save.java` | Audio; settings + run save. |

## Tuning

- **Feel constants** are at the top of `Game.java`.
- **Difficulty** comes from `DIFF_DMG` and `DIFF_HP`.
- **Weapon and enemy numbers** are in `Defs.java`.
- **Variant odds, recipes and armor** are in `Items.java`.

## Last balance run

`./gradlew core:sim -Pruns=10`. Bots on Normal, 45-minute game-time cap, crafting at camps:

| Bot skill | Crust cleared | Lagoon cleared | Mantle cleared | Deaths in the Mantle / run |
|---|---|---|---|---|
| 0.25 | 7/10 | 3/10 | 0/10 | 16.1 |
| 0.60 | 8/10 | 4/10 | 0/10 | 14.7 |
| 0.90 | 10/10 | 5/10 | 0/10 | 30.6 |

A player who walks straight at the Mole King and never dodges dies in 16 s. The bot is a weak explorer and doesn't dodge lava or fire well, so its numbers undersell a person. But the Mantle is clearly the hardest layer right now and will need a tuning pass once someone plays it. The quick fixes are `LAVA_DPS`, Fire Salve availability, or the Mantle's variant odds.

## Not in this version

- Control rebinding (the Controls tab only lists the bindings)
- Weapon/NPC/prop `.glb` slots
- Persisting which pickups you took (they respawn after you load a save)
- Real voice acting and composed music (everything is synthesized placeholders)
