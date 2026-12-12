package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectLongMap;
import com.badlogic.gdx.utils.ObjectMap;

/** Loads every wav in sfx/ and music/. Distance falloff + pan, repeat throttling, music crossfade. Survives no audio device. */
public final class Sfx implements Disposable {
    private final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    private final ObjectMap<String, Music> music = new ObjectMap<>();
    private final ObjectLongMap<String> last = new ObjectLongMap<>();
    public float master = .9f, sfxVol = .9f, musicVol = .6f, uiVol = .8f;
    public float lx, ly, lz, lyaw;   // listener
    private Music cur, prev; private String curName = ""; private float fade = 1;
    public float duck = 1;
    private final boolean ok;

    public Sfx() {
        boolean good = true;
        try {
            for (String n : list("sfx")) sounds.put(n, Gdx.audio.newSound(file("sfx/" + n + ".wav")));
        } catch (Throwable t) { good = false; Gdx.app.error("Sfx", "no audio: " + t.getMessage()); }
        ok = good;
    }
    // jar resources can't be listed reliably, so the generator also writes an index file
    private String[] list(String dir) {
        FileHandle idx = file(dir + "/index.txt");
        if (!idx.exists()) return new String[0];
        return idx.readString().trim().split("\\s+");
    }
    private static FileHandle file(String p) {
        FileHandle f = Gdx.files.internal(p);
        return f.exists() ? f : Gdx.files.classpath(p);
    }

    public void play(String name) { play(name, 1, 1, 0); }
    public void play(String name, float vol, float pitch, float pan) {
        if (!ok) return;
        Sound s = sounds.get(name);
        if (s == null) return;
        long now = System.currentTimeMillis();
        if (now - last.get(name, 0) < 40) return;
        last.put(name, now);
        float v = vol * master * (name.startsWith("ui_") ? uiVol : sfxVol);
        if (v <= 0.01f) return;
        try { s.play(Math.min(1, v), pitch * MathUtils.random(.96f, 1.04f), pan); } catch (Throwable ignored) {}
    }
    /** positional: quieter with distance, panned by angle to listener */
    public void at(String name, float x, float y, float z, float vol) {
        float dx = x - lx, dz = z - lz, d = (float) Math.sqrt(dx * dx + dz * dz + (y - ly) * (y - ly));
        float fall = 1f / (1 + d * d * .004f);
        if (fall < .03f) return;
        float ang = Game.angDiff(MathUtils.atan2(dx, dz), lyaw);
        play(name, vol * fall, 1, MathUtils.clamp(-MathUtils.sin(ang), -1, 1) * .7f);
    }

    public void music(String name) {
        if (name.equals(curName)) return;
        curName = name;
        if (prev != null) { try { prev.stop(); } catch (Throwable ignored) {} }
        prev = cur; fade = 0;
        cur = music.get(name);
        if (cur == null) {
            try {
                FileHandle f = file("music/" + name + ".wav");
                if (f.exists()) { cur = Gdx.audio.newMusic(f.type() == com.badlogic.gdx.Files.FileType.Classpath ? extract(f, name) : f); cur.setLooping(true); music.put(name, cur); }
            } catch (Throwable t) { cur = null; }
        }
        if (cur != null) { try { cur.setVolume(0); cur.play(); } catch (Throwable ignored) {} }
    }
    // Music can't stream from inside a jar on every backend; copy it out once
    private FileHandle extract(FileHandle f, String name) {
        FileHandle out = Gdx.files.external(".thronedown/music/" + name + ".wav");
        if (!out.exists() || out.length() != f.length()) f.copyTo(out);
        return out;
    }
    public void update(float dt) {
        fade = Math.min(1, fade + dt / 1.2f);
        float v = musicVol * master * duck;
        try {
            if (cur != null) cur.setVolume(v * fade);
            if (prev != null) { prev.setVolume(v * (1 - fade)); if (fade >= 1) { prev.stop(); prev = null; } }
        } catch (Throwable ignored) {}
    }

    @Override public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        for (Music m : music.values()) m.dispose();
    }
}
