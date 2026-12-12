package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.utils.AnimationController;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.ObjectMap;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.loaders.gltf.GLTFLoader;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.lights.DirectionalLightEx;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

/**
 * Blender models drop-in. Put assets/models/<slot>.glb (or .gltf) in and that thing stops being boxes.
 * Slots: dale, toilet, golden_throne, every enemy by lowercase name (cave_rat, big_tina, porcelain_god...),
 * every weapon as w_<name> (w_plunger, w_femur_club...). Height is normalised to what the game expects,
 * feet at the origin, facing +Z. Animations named idle / walk / run / attack / heavy / dodge / hurt / die / sit are played when present.
 */
public final class ModelSwap implements Disposable {
    private final ObjectMap<String, SceneAsset> assets = new ObjectMap<>();
    private final ObjectMap<String, float[]> norm = new ObjectMap<>();   // scale, -minY
    private final IntMap<Inst> live = new IntMap<>();
    private final Array<ModelInstance> drawList = new Array<>();
    private ModelBatch batch;
    private Environment env;
    private DirectionalLightEx sun;
    public int loaded;

    static final class Inst { ModelInstance mi; AnimationController ac; String anim = ""; String slot; boolean seen; }

    public ModelSwap() {
        FileHandle dir = Gdx.files.internal("models");
        String[] names = {};
        FileHandle idx = Gdx.files.internal("models/index.txt");
        if (idx.exists()) names = idx.readString().trim().split("\\s+");
        Array<FileHandle> files = new Array<>();
        if (dir.exists() && dir.isDirectory()) for (FileHandle f : dir.list()) files.add(f);
        for (String n : names) if (!n.isEmpty()) files.add(Gdx.files.classpath("models/" + n));
        for (FileHandle f : files) {
            String ext = f.extension().toLowerCase();
            if (!ext.equals("glb") && !ext.equals("gltf")) continue;
            String slot = f.nameWithoutExtension().toLowerCase();
            if (assets.containsKey(slot)) continue;
            try {
                SceneAsset a = ext.equals("glb") ? new GLBLoader().load(f) : new GLTFLoader().load(f);
                assets.put(slot, a);
                BoundingBox bb = new BoundingBox(); new ModelInstance(a.scene.model).calculateBoundingBox(bb);
                norm.put(slot, new float[]{bb.getHeight() > 0 ? bb.getHeight() : 1, bb.min.y});
                loaded++;
                Gdx.app.log("ModelSwap", "loaded " + slot + " (" + a.animations.size + " animations)");
            } catch (Throwable t) { Gdx.app.error("ModelSwap", "could not load " + f.path() + ": " + t.getMessage()); }
        }
        if (loaded > 0) {
            PBRShaderConfig cfg = PBRShaderProvider.createDefaultConfig();
            cfg.numBones = 48; cfg.numDirectionalLights = 1; cfg.numPointLights = 0; cfg.numSpotLights = 0;
            batch = new ModelBatch(PBRShaderProvider.createDefault(cfg));
            env = new Environment();
            env.set(new ColorAttribute(ColorAttribute.AmbientLight, .55f, .5f, .6f, 1));
            sun = new DirectionalLightEx(); sun.set(Color.WHITE, -.3f, -1f, -.2f); sun.intensity = 2.2f;
            env.add(sun);
        }
    }

    public boolean has(String slot) { return assets.containsKey(slot); }

    /**
     * Queue a swapped model. key: stable id per thing on screen. height: game-unit height it should stand.
     * Returns false if no model for this slot (draw the boxes instead).
     */
    public boolean draw(String slot, int key, Matrix4 root, float height, String anim, float dt) {
        SceneAsset a = assets.get(slot);
        if (a == null) return false;
        Inst in = live.get(key);
        if (in == null || !slot.equals(in.slot)) {
            in = new Inst(); in.slot = slot; in.mi = new ModelInstance(a.scene.model);
            if (a.animations.size > 0) in.ac = new AnimationController(in.mi);
            live.put(key, in);
        }
        in.seen = true;
        float[] n = norm.get(slot);
        float s = height / n[0];
        in.mi.transform.set(root).scale(s, s, s).translate(0, -n[1], 0);
        if (in.ac != null) {
            if (!anim.equals(in.anim)) {
                Animation found = null;
                for (Animation an : in.mi.animations) if (an.id.equalsIgnoreCase(anim)) found = an;
                if (found == null) for (Animation an : in.mi.animations) if (an.id.equalsIgnoreCase("idle")) found = an;
                if (found != null) in.ac.animate(found.id, -1, 1f, null, .15f);
                in.anim = anim;
            }
            in.ac.update(dt);
        }
        drawList.add(in.mi);
        return true;
    }

    public void render(com.badlogic.gdx.graphics.Camera cam) {
        if (batch == null || drawList.size == 0) { drawList.clear(); return; }
        batch.begin(cam); batch.render(drawList, env); batch.end();
        drawList.clear();
        // forget things not drawn this frame (dead mobs, other layers)
        IntMap.Entries<Inst> it = live.entries();
        while (it.hasNext()) { IntMap.Entry<Inst> e = it.next(); if (!e.value.seen) it.remove(); else e.value.seen = false; }
    }
    public void setLight(float r, float g, float b) { if (env != null) env.set(new ColorAttribute(ColorAttribute.AmbientLight, r, g, b, 1)); }

    @Override public void dispose() { for (SceneAsset a : assets.values()) a.dispose(); if (batch != null) batch.dispose(); }

    @SuppressWarnings("unused") private static final Class<?> KEEP = PBRColorAttribute.class;
}
