package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and progression in libGDX Preferences (~/.prefs/ThroneDown on desktop). */
public final class Save {
    private final Preferences p = Gdx.app.getPreferences("ThroneDown");
    public float master, music, sfx, ui, sensitivity, shake;
    public boolean fullscreen, dither, invertY, seenIntro, vsync, damageNumbers, toggleAim, reduceMotion;
    public int pixelSize, fpsCap, deepest, wins, difficulty, uiScale, promptStyle, camMode;
    public boolean hints, markers; public long hintsSeen;
    public String runInfo = "";

    public Save() {
        master = p.getFloat("master", .9f); music = p.getFloat("music", .6f); sfx = p.getFloat("sfx", .9f); ui = p.getFloat("ui", .8f);
        sensitivity = p.getFloat("sens", 1f); shake = p.getFloat("shake", .7f);
        fullscreen = p.getBoolean("fullscreen", false); dither = p.getBoolean("dither", true); invertY = p.getBoolean("invertY", false);
        seenIntro = p.getBoolean("seenIntro", false); vsync = p.getBoolean("vsync", true); damageNumbers = p.getBoolean("dmgNums", true);
        toggleAim = p.getBoolean("toggleAim", false); reduceMotion = p.getBoolean("reduceMotion", false);
        difficulty = p.getInteger("difficulty", 1); camMode = p.getInteger("camMode", 0); hints = p.getBoolean("hints", true); markers = p.getBoolean("markers", true); hintsSeen = p.getLong("hintsSeen", 0); runInfo = p.getString("runInfo", ""); uiScale = p.getInteger("uiScale", 100); promptStyle = p.getInteger("prompts", 0);
        pixelSize = p.getInteger("pixel", 4); fpsCap = p.getInteger("fps", 144); deepest = p.getInteger("deepest", 0); wins = p.getInteger("wins", 0);
    }
    /** the run in progress, written at every camp rest */
    public static final String RUN_FILE = ".thronedown/run.sav";
    public static boolean hasRun() { try { return Gdx.files.external(RUN_FILE).exists(); } catch (Throwable t) { return false; } }
    public static void writeRun(Game g) {
        try { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); java.io.DataOutputStream o = new java.io.DataOutputStream(bo); g.write(o); o.flush();
              Gdx.files.external(RUN_FILE).writeBytes(bo.toByteArray(), false); } catch (Throwable t) { Gdx.app.error("Save", "could not save run: " + t); }
    }
    public static Game readRun() {
        try { return Game.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(Gdx.files.external(RUN_FILE).readBytes()))); }
        catch (Throwable t) { Gdx.app.error("Save", "could not load run: " + t); return null; }
    }
    public static void deleteRun() { try { Gdx.files.external(RUN_FILE).delete(); } catch (Throwable ignored) {} }

    public void flush() {
        p.putFloat("master", master); p.putFloat("music", music); p.putFloat("sfx", sfx); p.putFloat("ui", ui);
        p.putFloat("sens", sensitivity); p.putFloat("shake", shake);
        p.putBoolean("fullscreen", fullscreen); p.putBoolean("dither", dither); p.putBoolean("invertY", invertY); p.putBoolean("seenIntro", seenIntro);
        p.putBoolean("vsync", vsync); p.putBoolean("dmgNums", damageNumbers); p.putBoolean("toggleAim", toggleAim); p.putBoolean("reduceMotion", reduceMotion);
        p.putInteger("difficulty", difficulty); p.putInteger("camMode", camMode); p.putBoolean("hints", hints); p.putBoolean("markers", markers); p.putLong("hintsSeen", hintsSeen); p.putString("runInfo", runInfo); p.putInteger("uiScale", uiScale); p.putInteger("prompts", promptStyle);
        p.putInteger("pixel", pixelSize); p.putInteger("fps", fpsCap); p.putInteger("deepest", deepest); p.putInteger("wins", wins);
        p.flush();
    }
}
