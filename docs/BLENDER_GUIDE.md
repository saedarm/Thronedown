# Throne Down: Blender models with Claude + MCP

This guide takes Throne Down from coloured boxes to realistic models, one asset at a time. Each asset drops in as one `.glb` file with no code changes, and the game stays playable after every drop.

It assumes:
- **MCP for Blender** (ahujasid) is running on the Windows PC.
- Claude drives Blender through `execute_blender_code`.
- The `blender-agent-assets-windows` and `blender-to-libgdx` skills are loaded. They hold the house rules: the review loop, freezing accepted parts, bakes, and export settings. This guide adds what is specific to Throne Down.

The last section, **Where to go next**, is the order I'd do things in, art and code together.

---

## 1. How the game picks up a model

1. Save the file as `assets/models/<slot>.glb`.
2. Run the game. The log prints `[ModelSwap] loaded <slot> (N animations)`.
3. Anything with that slot name stops drawing as boxes and draws your model instead.

The game also does three things for you:
- **Scale:** the model is scaled so its height matches what the game expects (table below). You don't have to hit an exact size. Still model at real size (1 unit = 1 m), so proportions and texture density stay right.
- **Origin:** the lowest point of the model is put on the ground, at the object's position. Put the origin at the feet (characters), the base (props), or the bottom of the grip (weapons).
- **Facing:** characters and creatures face **-Y in Blender**, which is forward in the game after the +Y-up export.

**Animations.** Name your actions exactly as below and the game plays them from the character's state. A missing name falls back to `idle`, and a model with no animations just stands still.

| Name | When it plays |
|---|---|
| `idle` | standing |
| `walk`, `run` | moving (run above about 7 m/s) |
| `attack` | wind-up and active part of any attack |
| `heavy` | Dale's charged swing and charge-up |
| `dodge` | Dale's roll |
| `hurt` | staggered |
| `die` | dead (hold the last frame) |
| `sit` | Dale on a camp toilet |

**Switching off the pixel look.** For realistic models, go to Settings → Video and set **Pixel size: Off (1×)** and **Dither: off**. You'll still want the code changes in section 6 before it looks right next to the box terrain.

---

## 2. Slots

**Characters and NPCs**

| Slot | Height (m) | Notes |
|---|---|---|
| `dale` | 1.8 | Needs every animation in section 1. |
| `npc_elder` | 2.3 | |
| `npc_geologist` | 1.85 | |
| `npc_hank` | 1.85 | |
| `npc_oracle` | 3.0 | A giant ancient toilet with eyes. Static is fine. |

**Creatures.** Each is drawn at the height in `Defs.java` × the variant scale.

| Slot | Height (m) | | Slot | Height (m) |
|---|---|---|---|---|
| `cave_rat` | 0.9 | | `magma_salamander` | 1.4 |
| `mole_man` | 2.0 | | `lava_beetle` | 1.6 |
| `spore_spitter` | 1.8 | | `fire_bat` | 0.8 |
| `mole_king` | 4.2 | | `magma_wyrm` | 8.0 |
| `raptor` | 1.9 | | `crystal_golem` | 3.2 |
| `pterodactyl` | 1.4 | | `floating_jelly` | 1.6 |
| `triceratops` | 3.4 | | `toilet_mimic` | 1.3 |
| `big_tina` | 6.5 | | `porcelain_god` | 9.0 |

**Toilets and camps**

| Slot | Height (m) | Notes |
|---|---|---|
| `toilet` | 1.2 | Every camp toilet. The tent, fire and banner stay as boxes for now. |
| `porta_potty` | 2.4 | |
| `golden_throne` | 1.2 | |

**Weapons.** The slot is `w_` plus the weapon name, for example:
- melee: `w_toilet_seat`, `w_plunger`, `w_femur_club`, `w_pipe_wrench`, `w_porcelain_greatsword`, `w_golden_plunger`
- ranged: `w_tp_roll`, `w_slingshot`, `w_bidet_blaster`

All 23 are listed in `Defs.Weapon`. Length is about reach × 0.45 + 0.1 m for melee, 0.6 m for ranged. Model them standing **upright, grip end at the origin, length along +Z**. They show in Dale's hand, on pickups, and in the first-person view.

**Props.** Each is drawn at the height below × the prop's random scale.

| Slot | Height (m) | | Slot | Height (m) |
|---|---|---|---|---|
| `prop_mushroom` | 3.5 | | `prop_lily` | 0.3 |
| `prop_giant_mushroom` | 9 | | `prop_spike` | 3.5 |
| `prop_stalagmite` | 4.5 | | `prop_basalt` | 4 |
| `prop_boulder` | 1.5 | | `prop_vent` | 0.7 |
| `prop_crystals` | 1 | | `prop_big_crystal` | 3 |
| `prop_bones` | 0.5 | | `prop_geode` | 1.5 |
| `prop_ribs` | 3.4 | | `prop_float_crystal` | 2.2 |
| `prop_fern` | 4 | | `prop_spiral` | 4 |
| `prop_rock` | 1.5 | | `prop_toilet_statue` | 3 |
| `prop_nest` | 0.6 | | `prop_pipe` | 0.8 |
| `prop_float_rock` | 2 | | `prop_swamp_shroom` | 2.7 |
| | | | `prop_dune_rock` | 1.2 |

A prop with a model is drawn per frame within 90 m and taken out of the static batch. Floating rocks and crystals are lifted 6–11 m by the game, so model them sitting on their origin.

**Not swappable yet:** terrain, water/lava, the ceiling, camp tents, particles, and Dale's armor pieces. Section 6 covers those.

---

## 3. Quality targets ("realistic" for this engine)

gdx-gltf renders PBR (base colour, normal, roughness/metal, AO, emission) with one sun and an ambient light. "Realistic" here means real proportions, PBR materials baked from a high-poly model, and good animation. It does not mean film assets; the engine has no LOD, so budgets matter.

| Asset type | LOD0 triangles | Textures (BaseColor + ORM + Normal) | Bones | Anims |
|---|---|---|---|---|
| Dale (hero) | 15,000–20,000 | 2048 body + 1024 head | ≤ 45 | all 9 |
| NPCs | 8,000–12,000 | 1024 | ≤ 45 | idle (+ talk if you like) |
| Small creatures (rat, bat, jelly) | 1,500–4,000 | 1024 | ≤ 20 | idle, walk/fly, attack, hurt, die |
| Mid creatures (mole man, raptor, salamander, golem, ptero, beetle) | 5,000–10,000 | 1024 | ≤ 40 | idle, walk, run, attack, hurt, die |
| Big creatures (trike) | 10,000–15,000 | 2048 | ≤ 45 | same |
| Bosses (Mole King, Big Tina, Wyrm, Porcelain God) | 20,000–35,000 | 2048 | ≤ 48 | idle, walk, attack, hurt, die |
| Toilets / porta-potty / throne | 2,000–5,000 | 1024 | none | none |
| Weapons | 800–3,000 | 512–1024 | none | none |
| Common props (mushroom, rock, fern, bones) | 300–2,000 | one shared 2048 atlas per biome | none | none |
| Hero props (giant mushroom, toilet statue, ribs) | 3,000–8,000 | 1024 each | none | none |

These follow the libGDX limits in `blender-to-libgdx`:
- under 50 bones (the shader is set to 48)
- under 64k vertices per mesh
- power-of-two textures, OpenGL normals
- one material per mesh where you can

The bosses are the exception to the 20k "featured object" guideline. Only one is on screen at a time.

**Instance counts.** Props are the thing to watch. A layer has 150–400 solid props, and every swapped prop is a separate draw. Keep common props under 2,000 triangles and share an atlas per biome. If the frame rate drops, the code fix is instancing (section 6).

---

## 4. The workflow for one asset (Claude + MCP)

Use the review loop from `blender-agent-assets-windows` for every step that involves building. In short:

1. **Concept.** Two or three reference images (AI-generated with `generate_image`, or photos), plus one written line on what makes it funny. For example: "the Mole King's crown is bottle caps hot-glued to a hard hat".
2. **Blockout.** Claude writes the model as Python, part by part. Set up review cameras once and render them each round. Freeze parts as you accept them.
3. **High-poly detail.** Sculpt or add modifier detail where it reads at game distance: claws, cloth folds, porcelain chips.
4. **Retopo** to the budget in section 3. QuadriFlow per section, then Shrinkwrap, then Weighted Normal.
5. **UVs and bake:** BaseColor, packed ORM, OpenGL Normal, at the size in the table. Cycles bake on Windows.
6. **Rig.** Humanoids (Dale, NPCs, mole man, golem): Mixamo auto-rig or Rigify, trimmed to ≤ 48 bones. Animals and dinos: hand-built Rigify or a simple custom chain. Use one skeleton per creature family so the raptor's walk can be retargeted to Big Tina.
7. **Animate** with the exact names in section 1. Put each in the NLA as its own action.
8. **Export** with the settings in `blender-to-libgdx`: GLB, +Y up, apply transforms, tangents on, 4 bone influences, force sampling on, Draco off. Write to `assets/models/<slot>.glb`.
9. **Check in game.** Run with the warp and screenshot flags so you can see it without playing:
   ```
   gradlew lwjgl3:installDist
   cd assets
   ..\lwjgl3\build\install\lwjgl3\bin\lwjgl3.bat --layer 0 --cam 1 --shot ..\check.png 5
   ```
   - Use `--layer N --boss` to see a boss.
   - Use `--screen wheel` or `--cam 2` (first person) to see a weapon.
   - Use `--autoplay` to watch it animate.

### Per-category notes

**Dale.**
- Middle-aged suburban dad: bathrobe (soft terry cloth, worn at the cuffs), white undershirt, moustache, slight belly.
- Pants and boxers are bunched around his ankles. That's part of the mesh, not cloth sim.
- Blue fuzzy slippers.
- The walk is a short-step waddle because of the pants. Animate that, since it's the whole joke.
- Make `sit` match the toilet seat height (0.52 m).
- Leave a bone named `hand_r` for future weapon attachment (section 6). The armor pieces will need the head, chest and foot bones.

**Toilets.**
- The `toilet` slot is a save point and the mimic copies it, so build it first. Make it really good: glossy porcelain (roughness about 0.08), a slight blue-white tint, a chrome flush handle, a tank lid.
- `toilet_mimic` should be the same mesh with a hinged lid jaw, teeth, a tongue and stubby legs. Use the same textures so the disguise works.
- `golden_throne` is the same mesh again in gold metal (metallic 1, roughness 0.25) with red gems.

**Dinos.**
- Raptor, Big Tina, trike and pterodactyl share a reptile skin material.
- Big Tina's pink bow is part of the character, not optional.
- Use real anatomy references, not Jurassic Park designs.

**Mantle creatures.** Salamander, beetle, bats and wyrm need an emissive map for the glowing cracks (emission works in gdx-gltf). Don't make the emission strength too high; it blows out once the pixel shader is off.

**Crystal creatures.** For the golem and jellies, fake translucency with emission plus a lighter base colour. gdx-gltf has no real transmission.

**Weapons.** Real objects, aged:
- a real plunger with a scuffed red cup
- a real femur
- a toilet brush with discoloured bristles

The Porcelain Greatsword is six toilet tank lids and some pipe. Model it so you can still tell.

**Props.** Do one biome at a time with a shared atlas. Start with the **Giant Mushroom Forest**:
1. `prop_giant_mushroom`
2. `prop_mushroom`
3. `prop_crystals`

That's the biome players see first and the one you liked.

---

## 5. Order of assets

Most visible first:

1. `toilet` (also proves the pipeline)
2. `dale`
3. `prop_giant_mushroom`, `prop_mushroom`
4. `w_toilet_seat`, `w_plunger`, `w_femur_club`
5. `cave_rat`, `mole_man`, `spore_spitter`
6. `mole_king`
7. `toilet_mimic`
8. The rest of the Crust props: `prop_stalagmite`, `prop_boulder`, `prop_bones`, `prop_pipe`
9. `npc_elder`, `npc_geologist`
10. The Lagoon set:
    - dinos: `raptor`, `pterodactyl`, `triceratops`, `big_tina`
    - props: `prop_fern`, `prop_rock`, `prop_nest`, `prop_float_rock`, `prop_lily`, `prop_swamp_shroom`
11. The Mantle set: `magma_salamander`, `lava_beetle`, `fire_bat`, `magma_wyrm`, `npc_hank`, `porta_potty`, plus Mantle props
12. The Core set: `crystal_golem`, `floating_jelly`, `porcelain_god`, `npc_oracle`, `golden_throne`, plus Core props
13. The remaining weapons

---

## 6. Code that a realistic look still needs

These are game-code jobs, not Blender jobs. Without them, realistic models will sit oddly in the box world.

1. **Terrain material.** Replace the per-cell vertex colours with a tiled PBR ground material per biome: moss, dirt, wet rock, ash, tile. Use one texture array or atlas, blended by the biome map `Terrain` already has. Blender's part is ground texture sets (2048, tileable; ambientCG/Poly Haven CC0 is fine).
2. **One renderer.** Move the whole scene to gdx-gltf's `SceneManager` with a `DirectionalShadowLight` that follows Dale, plus image-based lighting from a dark cave HDRI. That gives real shadows. Right now boxes and swapped models use two different shaders, so they're lit differently.
3. **Lights that matter.** The lantern point light, the campfires and lava glow. The PBR shader is currently set to 0 point lights; raise it to 4–8.
4. **Liquids.** Water and lava as a shader (scrolling normal map, emission for lava, depth tint) instead of a flat box.
5. **Instancing for props.** Draw the many copies of each prop slot in one call, or merge them per chunk.
6. **Attachment slots.** Weapon on the `hand_r` bone and armor pieces on head, chest and feet bones. Add slots `armor_<name>`, so Dale's gear shows on the real model.
7. **Camp pieces.** Add `camp_tent`, `campfire` and `camp_banner` slots.
8. **Particles.** Replace box particles with billboard sprites from a small atlas: smoke, sparks, spores, porcelain shards, splash, lightning bolt.

---

## Where to go next

The order I'd do it in, mixing gameplay and art.

**Playtest and tune first (code)**
- Play the Crust and Lagoon yourself in each camera mode, on Normal.
- Note anything that feels unfair. The bot can't tell you that.
- The Mantle is the known hard spot: the bot dies about 15–30 times there. Start by lowering `LAVA_DPS`, making Fire Salve cheaper, or lowering the Mantle's Brute/Feral odds in `Items.Variant`.
- Control rebinding (the Controls tab only lists the bindings).
- Remember which pickups were taken when you load a save.

**First art milestone: the Crust looks real**
- `toilet`, `dale`, the giant mushroom forest props, three starter weapons, the three Crust enemies, and the Mole King.
- Code jobs 1–3 from section 6, only for the Crust.
- Result: one fully real-looking layer to judge the style by before committing to the other three.

**Second milestone: the other layers**
- The Lagoon, Mantle and Core sets in order (section 5).
- Code jobs 4–8.

**Polish**
- Voice barks for Dale (a few lines each for hurt, land, pick up, sit on toilet), recorded or TTS.
- Real music to replace the synth loops.
- Dale's armor showing on the real model (code job 6).
- A short trailer from `--autoplay` runs with the screenshot flag. The cutscene camera code can be reused for flybys.
