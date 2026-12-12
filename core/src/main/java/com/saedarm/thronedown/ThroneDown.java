package com.saedarm.thronedown;

import com.badlogic.gdx.*;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.utils.DefaultShaderProvider;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Game.*;
import com.saedarm.thronedown.Items.*;

/** The screen: screens state machine, input, camera, 3D rendering, events -> feel. Menus/HUD live in Menus.java and Hud.java. */
public class ThroneDown extends ApplicationAdapter {
    public static String[] args = {};
    enum Screen { TITLE, INTRO, GAME, PAUSE, SETTINGS, JOURNAL, MAP, CAMP, DIALOG, WHEEL, CREDITS, ENDING }
    Screen screen = Screen.TITLE, settingsFrom = Screen.TITLE, overlayFrom = Screen.GAME;

    boolean solo, autoplay, skipIntro, nearBoss, forceAim; String shotFile, shotScreen; int camOverride = -1; float shotAt = -1, introAt; int warpLayer = -1, rideTest = -1;

    Save save; Sfx sfx; Pixel pixel; Art art; ModelSwap swap; Particles parts = new Particles(); MapView mapView = new MapView();
    ModelBatch batch3d; Environment env; PointLight lantern, glow2; DirectionalLight sun;
    PerspectiveCamera cam; SpriteBatch batch; ExtendViewport hudView; Ui ui; Menus menus; Hud hud;
    TextureRegion previewRegion;

    Game game; Bot bot; final Input in = new Input(); Cutscene cut;
    float acc, time, wall, lastSaveWall = -1;
    float camYaw = 0, camPitch = .32f, camDist = 6.5f, shake, hitstop, flash;
    final Vector3 camTarget = new Vector3(), tmpV = new Vector3();
    boolean aimHeld, aimToggled, attackHeld, sprintHeld; float lastWalk; Layer artLayer;
    boolean padUsed; float wheelAimX, wheelAimY;

    @Override public void create() {
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo": solo = true; break;
                case "--autoplay": autoplay = true; solo = true; break;
                case "--skipintro": skipIntro = true; break;
                case "--shot": shotFile = args[++i]; shotAt = Float.parseFloat(args[++i]); break;
                case "--layer": warpLayer = Integer.parseInt(args[++i]); solo = true; skipIntro = true; break;
                case "--intro-at": introAt = Float.parseFloat(args[++i]); break;
                case "--screen": shotScreen = args[++i]; break;
                case "--boss": nearBoss = true; break;
                case "--cam": camOverride = Integer.parseInt(args[++i]); break;
                case "--aim": forceAim = true; break;
                case "--ride": rideTest = Integer.parseInt(args[++i]); solo = true; skipIntro = true; break;
            }
        }
        save = new Save();
        sfx = new Sfx(); sfx.master = save.master; sfx.musicVol = save.music; sfx.sfxVol = save.sfx; sfx.uiVol = save.ui;
        pixel = new Pixel(); pixel.pixelSize = save.pixelSize; pixel.dither = save.dither;
        art = new Art(); swap = new ModelSwap(); art.swap = swap;
        DefaultShader.Config cfg = new DefaultShader.Config(); cfg.numPointLights = 3; cfg.numDirectionalLights = 1;
        batch3d = new ModelBatch(new DefaultShaderProvider(cfg));
        env = new Environment();
        sun = new DirectionalLight().set(.5f, .5f, .6f, -.3f, -1f, -.2f); env.add(sun);
        lantern = new PointLight().set(1f, .85f, .6f, 0, 0, 0, 26f); env.add(lantern);
        glow2 = new PointLight().set(1f, .4f, .1f, 0, -100, 0, 0f); env.add(glow2);
        cam = new PerspectiveCamera(62, 16, 9);
        batch = new SpriteBatch();
        hudView = new ExtendViewport(1920, 1080);
        ui = new Ui(batch); ui.sfx = sfx;
        menus = new Menus(this); hud = new Hud(this);
        Gdx.input.setInputProcessor(new Keys());
        applyVideo();
        if (camOverride >= 0) save.camMode = camOverride;
        if (shotScreen != null) { shotScreenSetup(); }
        else if (solo) startNewGame();
        if (screen == Screen.TITLE) sfx.music("menu");
    }

    /** --screen name: open a menu for screenshot checks */
    void shotScreenSetup() {
        String s = shotScreen;
        if (!s.equals("title") && !s.equals("credits")) {
            game = new Game(4242); game.difficulty = save.difficulty; game.warpTo(Layer.values()[Math.max(0, warpLayer)]); game.clearEvents();
            Player p = game.p; p.squares = 312; p.brews[Brew.HEALING_BREW.ordinal()] = 2;
            for (Mat m : new Mat[]{Mat.GLOWCAP, Mat.BITTERROOT, Mat.BONE, Mat.PIPE, Mat.ROPE, Mat.MOLE_CLAW, Mat.RAT_TAIL, Mat.DUCT_TAPE, Mat.PORCELAIN_SHARD}) { p.mats[m.ordinal()] = 3; p.matSeen[m.ordinal()] = true; }
            Slot a = new Slot(Weapon.PLUNGER); a.dur = 14; p.pack.add(a); p.melee = a; Slot b = new Slot(Weapon.TP_ROLL); p.pack.add(b); p.ranged = b; p.ammo[Ammo.TP.ordinal()] = 12;
            p.pack.add(new Slot(Weapon.FEMUR_CLUB)); p.pack.add(new Slot(Weapon.SLINGSHOT));
            game.seen[Enemy.CAVE_RAT.ordinal()] = 3; game.killed[Enemy.CAVE_RAT.ordinal()] = 12; game.seen[Enemy.MOLE_MAN.ordinal()] = 2; game.killed[Enemy.MOLE_MAN.ordinal()] = 4;
            game.notes[0] = true; game.jobState[0] = 1; game.reveal(game.p.x, game.p.z, 50);
            game.boss.alerted = s.equals("hud"); if (s.equals("hud")) { game.p.x = game.boss.x - 10; game.p.z = game.boss.z - 6; game.p.y = game.terrain.height(game.p.x, game.p.z); camYaw = MathUtils.atan2(game.boss.x - game.p.x, game.boss.z - game.p.z); }
            game.checkpoint = game.toilets.get(0);
        }
        switch (s) {
            case "title": screen = Screen.TITLE; break;
            case "credits": screen = Screen.CREDITS; break;
            case "pause": screen = Screen.PAUSE; break;
            case "settings": screen = Screen.SETTINGS; settingsFrom = Screen.TITLE; break;
            case "camp": screen = Screen.CAMP; menus.campTab = 2; break;
            case "journal": screen = Screen.JOURNAL; break;
            case "map": overlayFrom = Screen.PAUSE; openMap(); break;
            case "wheel": screen = Screen.WHEEL; menus.wheelSel = 0; break;
            case "dialog": { game.talkingTo = game.npcs.isEmpty() ? null : game.npcs.get(0); screen = game.talkingTo == null ? Screen.GAME : Screen.DIALOG; break; }
            case "modal": screen = Screen.TITLE; menus.quitModal(); break;
            default: screen = Screen.GAME;
        }
        if (s.equals("hud")) hud.banner("THE MOLE KING", Theme.TEXT);
    }

    void applyVideo() {
        try {
            if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            else if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
            Gdx.graphics.setVSync(save.vsync);
            Gdx.graphics.setForegroundFPS(save.fpsCap);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ flow
    void startNewGame() {
        Save.deleteRun();
        game = new Game(System.nanoTime() % 1000000); game.difficulty = save.difficulty;
        bot = autoplay ? new Bot(.8f, 1) : null;
        parts.clear();
        if (warpLayer >= 0) {
            game.warpTo(Layer.values()[warpLayer]); game.clearEvents();
            if (nearBoss) { float bx = game.terrain.bossX, bz = game.terrain.bossZ, l = (float) Math.sqrt(bx * bx + bz * bz);
                game.p.x = bx - bx / l * (Terrain.ARENA_R + 2); game.p.z = bz - bz / l * (Terrain.ARENA_R + 2); game.p.y = game.terrain.height(game.p.x, game.p.z);
                game.mobs.removeIf(m -> m != game.boss && Game.dist2(m.x, m.z, bx, bz) < 900); camYaw = MathUtils.atan2(bx - game.p.x, bz - game.p.z); }
            enterGame(); return;
        }
        if (rideTest >= 0) { game.startRide(rideTest == 0 ? Layer.LAGOON : Layer.MANTLE, rideTest); game.clearEvents(); enterGame(); return; }
        if (skipIntro) { enterGame(); return; }
        cut = new Cutscene(false); cut.t = introAt; screen = Screen.INTRO; sfx.music("intro");
    }
    void continueGame() {
        Game g = Save.readRun();
        if (g == null) { ui.toast("That save is from an older version. Start a new descent.", 1); ui.sfx("ui_error"); return; }
        game = g; game.difficulty = save.difficulty; bot = null; parts.clear(); artLayer = null; lastSaveWall = wall;
        enterGame();
        camYaw = game.p.yaw;
    }
    void enterGame() {
        screen = Screen.GAME;
        if (game.mode == Game.Mode.PLAY) { camYaw = game.p.yaw; camPitch = .25f; }
        Gdx.input.setCursorCatched(!autoplay && shotFile == null);
        sfx.music(game.mode == Game.Mode.FALL ? "fall" : game.mode == Game.Mode.RIDE ? (game.rideKind == 0 ? "cart" : "raft") : game.layer.name().toLowerCase());
    }
    void go(Screen s) { screen = s; }
    void resumeGame() { screen = Screen.GAME; Gdx.input.setCursorCatched(!autoplay); sfx.duck = 1; sfx.play("ui_close"); if (game != null && game.mode == Game.Mode.PLAY) sfx.music(bossMusic() ? "boss" : layerMusic()); }
    boolean bossMusic() { return game.boss != null && game.boss.alerted && !game.bossDead; }
    void pauseGame() { if (game == null || game.mode == Game.Mode.VICTORY) return; screen = Screen.PAUSE; Gdx.input.setCursorCatched(false); sfx.duck = .5f; sfx.play("ui_open"); }
    @Override public void pause() { if (screen == Screen.GAME && shotFile == null) pauseGame(); }
    void quitToTitle() { screen = Screen.TITLE; game = null; sfx.duck = 1; sfx.music("menu"); Gdx.input.setCursorCatched(false); }
    void backToLastToilet() { if (game == null) return; game.respawn(); game.clearEvents(); resumeGame(); }
    void openSettings() { settingsFrom = screen; screen = Screen.SETTINGS; ui.sfx("ui_open"); }
    void closeSettings() { screen = settingsFrom; ui.sfx("ui_back"); }
    void openJournal() { overlayFrom = screen; screen = Screen.JOURNAL; Gdx.input.setCursorCatched(false); ui.sfx("page"); }
    void openMap() { overlayFrom = screen; mapView.build(game); screen = Screen.MAP; Gdx.input.setCursorCatched(false); ui.sfx("page"); }
    void closeOverlay() { screen = overlayFrom; if (screen == Screen.GAME) Gdx.input.setCursorCatched(!autoplay); ui.sfx("ui_back"); }
    String layerMusic() { return game.layer.name().toLowerCase(); }
    boolean usingPad() { return save.promptStyle == 2 || save.promptStyle == 0 && padUsed; }
    String runSummary() { return save.runInfo; }
    String sinceSave() { if (lastSaveWall < 0) return "a while ago"; int m = (int) ((wall - lastSaveWall) / 60); return m < 1 ? "less than a minute ago" : m == 1 ? "1 minute ago" : m + " minutes ago"; }
    void writeRun() {
        if (shotFile != null || autoplay) return;
        Save.writeRun(game); lastSaveWall = wall;
        save.runInfo = game.layer.label + " · " + String.format("%d:%02d", (int) game.time / 3600, (int) game.time / 60 % 60);
        save.flush();
    }

    // ------------------------------------------------------------------ loop
    @Override public void render() {
        float dt = Math.min(1 / 20f, Gdx.graphics.getDeltaTime());
        wall += dt; time += dt; art.lastTime = time;
        pollPad(dt);
        switch (screen) {
            case INTRO: cut.update(dt); introCues(); if (cut.done()) { save.seenIntro = true; save.flush(); enterGame(); } break;
            case ENDING: cut.update(dt); if (cut.cue(.2f)) sfx.music("ending"); if (cut.done() && shotFile == null) { quitToTitle(); } break;
            case GAME:
                if (hitstop > 0) hitstop -= dt;
                else { acc += dt; while (acc >= Game.DT) { acc -= Game.DT; fillInput(); game.tick(in); handleEvents(); if (screen != Screen.GAME) break; } }
                if (screen == Screen.GAME && !autoplay) hintChecks();
                if (game.mode == Game.Mode.VICTORY && game.modeT > 1.5f) { cut = new Cutscene(true); screen = Screen.ENDING; save.wins++; save.flush(); Save.deleteRun(); }
                break;
            default: break;
        }
        if (game != null) { updateCamera(dt); parts.update(dt, game.mode == Game.Mode.PLAY || game.mode == Game.Mode.DEAD ? game.terrain : null); }
        sfx.update(dt);
        shake = Math.max(0, shake - dt * 2.5f); flash = Math.max(0, flash - dt * 3);
        draw(dt);
        if (shotFile != null && wall >= shotAt) { takeShot(); Gdx.app.exit(); }
    }

    void introCues() {
        if (cut.cue(.3f)) sfx.play("birds", .5f, 1, 0);
        if (cut.cue(3.1f)) sfx.play("rumble");
        if (cut.cue(4.4f)) sfx.play("huh");
        if (cut.cue(6.3f)) sfx.play("crack");
        if (cut.cue(7.2f)) sfx.play("rumble");
        if (cut.cue(8.6f)) sfx.play("crash");
        if (cut.cue(9.0f)) sfx.play("scream");
        if (cut.cue(11.6f)) sfx.play("title_hit");
    }

    // ------------------------------------------------------------------ input
    void fillInput() {
        if (bot != null) { bot.fill(game, in); camYaw = lerpAngle(camYaw, in.camYaw, .08f); return; }
        float mx = 0, mz = 0;
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.W)) mz += 1;
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.S)) mz -= 1;
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D)) mx += 1;
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A)) mx -= 1;
        if (padMove[0] * padMove[0] + padMove[1] * padMove[1] > .04f) { mx = padMove[0]; mz = padMove[1]; }
        in.moveX = mx; in.moveZ = mz;
        in.camYaw = game.mode == Game.Mode.PLAY ? camYaw : 0;
        in.aiming = (save.toggleAim ? aimToggled : aimHeld) || padAim || forceAim;
        in.aimPitch = save.camMode == CAM_FIRST ? -camPitch : -camPitch * 1.1f + .18f;
        in.faceCamera = true;   // fixed camera: Dale always faces where you look
        in.sprint = sprintHeld || padSprint;
        in.attackHeld = attackHeld || padAttackHeld || padFireHeld && in.aiming;
    }

    final float[] padMove = new float[2], padLook = new float[2];
    boolean padAim, padSprint, padAttackHeld, padFireHeld; float padRepeat;
    final boolean[] padPrev = new boolean[20];
    void pollPad(float dt) {
        Controller c = null;
        try { c = Controllers.getCurrent(); } catch (Throwable ignored) {}
        if (c == null) { padMove[0] = padMove[1] = padLook[0] = padLook[1] = 0; padAim = padAttackHeld = padFireHeld = false; return; }
        ControllerMapping mp = c.getMapping();
        padMove[0] = dz(c.getAxis(mp.axisLeftX)); padMove[1] = -dz(c.getAxis(mp.axisLeftY));
        padLook[0] = dz(c.getAxis(mp.axisRightX)); padLook[1] = dz(c.getAxis(mp.axisRightY));
        padAim = c.getButton(mp.buttonL2); padFireHeld = c.getButton(mp.buttonR2);
        if (Math.abs(padMove[0]) + Math.abs(padMove[1]) + Math.abs(padLook[0]) > .4f) padUsed = true;
        int[] btn = {mp.buttonA, mp.buttonB, mp.buttonX, mp.buttonY, mp.buttonR1, mp.buttonR2, mp.buttonL1, mp.buttonStart, mp.buttonRightStick, mp.buttonLeftStick,
                mp.buttonDpadUp, mp.buttonDpadDown, mp.buttonDpadLeft, mp.buttonDpadRight, mp.buttonBack};
        for (int i = 0; i < btn.length; i++) {
            boolean now = btn[i] >= 0 && c.getButton(btn[i]);
            if (now && !padPrev[i]) { padUsed = true; ui.in.pad = true; padPress(i); }
            if (!now && padPrev[i]) padRelease(i);
            padPrev[i] = now;
        }
        padAttackHeld = mp.buttonR1 >= 0 && c.getButton(mp.buttonR1);
        if (mp.buttonLeftStick >= 0 && c.getButton(mp.buttonLeftStick)) padSprint = true; else if (Math.abs(padMove[0]) + Math.abs(padMove[1]) < .3f) padSprint = false;
        if (screen == Screen.GAME) {
            camYaw -= padLook[0] * 2.6f * dt * save.sensitivity;
            camPitch = MathUtils.clamp(camPitch + padLook[1] * 1.8f * dt * (save.invertY ? -1 : 1), save.camMode == CAM_FIRST ? -1.3f : -.45f, save.camMode == CAM_FIRST ? 1.3f : 1.1f);
        } else if (screen == Screen.WHEEL) { wheelAimX = -padMove[0]; wheelAimY = padMove[1]; }
        else { // stick navigates menus with repeat
            float sy = padMove[1], sx = padMove[0];
            if (Math.abs(sy) > .5f || Math.abs(sx) > .5f) {
                padRepeat -= dt;
                if (padRepeat <= 0) { if (Math.abs(sy) > Math.abs(sx)) { if (sy > 0) ui.in.up = true; else ui.in.down = true; } else { if (sx > 0) ui.in.right = true; else ui.in.left = true; } padRepeat = padRepeat < -1 ? .35f : .09f; }
            } else padRepeat = -2;
        }
    }
    static float dz(float v) { return Math.abs(v) < .18f ? 0 : v; }
    void padPress(int i) {
        if (screen != Screen.GAME) {
            switch (i) { case 0: ui.in.confirm = true; break; case 1: ui.in.back = true; break; case 3: ui.in.secondary = true; break; case 6: ui.in.tabPrev = true; break; case 4: ui.in.tabNext = true; break;
                case 10: ui.in.up = true; break; case 11: ui.in.down = true; break; case 12: ui.in.left = true; break; case 13: ui.in.right = true; break;
                case 7: if (screen == Screen.PAUSE) resumeGame(); else if (screen == Screen.INTRO && cut.t > 1) cut.t = Cutscene.LEN; break;
                case 2: if (screen == Screen.WHEEL) game.repair(); break; }
            if (screen == Screen.INTRO && i == 0 && cut.t > 1) cut.t = Cutscene.LEN;
            return;
        }
        switch (i) {
            case 0: in.presses |= Input.JUMP; break;
            case 1: in.presses |= Input.DODGE; break;
            case 2: in.presses |= Input.INTERACT; break;
            case 3: in.presses |= Input.HEAVY; break;
            case 4: in.presses |= Input.ATTACK; break;
            case 5: in.presses |= Input.FIRE; break;
            case 6: openWheel(); break;
            case 7: pauseGame(); break;
            case 8: in.presses |= Input.LOCK; break;
            case 10: in.presses |= Input.EAT; break;
            case 11: in.presses |= Input.REPAIR; break;
            case 12: in.presses |= Input.NEXT_RANGED; break;
            case 13: in.presses |= Input.NEXT_BREW; break;
            case 14: cycleCamera(); break;
        }
    }
    void padRelease(int i) { if (i == 6 && screen == Screen.WHEEL) closeWheel(); }
    void openWheel() { if (game == null || game.mode != Game.Mode.PLAY || game.p.pack.isEmpty()) return; screen = Screen.WHEEL; menus.wheelSel = -1; wheelAimX = wheelAimY = 0; sfx.play("ui_open"); }
    void closeWheel() {
        if (menus.wheelSel >= 0 && menus.wheelSel < game.p.pack.size()) { Slot s = game.p.pack.get(menus.wheelSel); if (s.w.melee) in.selectMelee = menus.wheelSel; else in.selectRanged = menus.wheelSel; }
        screen = Screen.GAME; sfx.play("ui_close");
    }

    class Keys extends InputAdapter {
        @Override public boolean keyDown(int k) {
            padUsed = false; ui.in.pad = false;
            boolean menu = screen != Screen.GAME;
            if (screen == Screen.INTRO) { if (cut.t > 1 && (k == com.badlogic.gdx.Input.Keys.ESCAPE || k == com.badlogic.gdx.Input.Keys.ENTER || k == com.badlogic.gdx.Input.Keys.SPACE)) cut.t = Cutscene.LEN; return true; }
            if (screen == Screen.ENDING) { if (cut.t > 3 && k == com.badlogic.gdx.Input.Keys.ESCAPE) cut.t = Cutscene.END_LEN; return true; }
            if (screen == Screen.WHEEL) {
                if (k >= com.badlogic.gdx.Input.Keys.NUM_1 && k <= com.badlogic.gdx.Input.Keys.NUM_8) menus.wheelSel = k - com.badlogic.gdx.Input.Keys.NUM_1;
                if (k == com.badlogic.gdx.Input.Keys.X) game.repair();
                return true;
            }
            if (menu) {
                switch (k) {
                    case com.badlogic.gdx.Input.Keys.UP: case com.badlogic.gdx.Input.Keys.W: ui.in.up = true; break;
                    case com.badlogic.gdx.Input.Keys.DOWN: case com.badlogic.gdx.Input.Keys.S: ui.in.down = true; break;
                    case com.badlogic.gdx.Input.Keys.LEFT: case com.badlogic.gdx.Input.Keys.A: ui.in.left = true; break;
                    case com.badlogic.gdx.Input.Keys.RIGHT: case com.badlogic.gdx.Input.Keys.D: ui.in.right = true; break;
                    case com.badlogic.gdx.Input.Keys.ENTER: case com.badlogic.gdx.Input.Keys.SPACE: ui.in.confirm = true; break;
                    case com.badlogic.gdx.Input.Keys.ESCAPE: case com.badlogic.gdx.Input.Keys.BACKSPACE: ui.in.back = true; break;
                    case com.badlogic.gdx.Input.Keys.Q: ui.in.tabPrev = true; break;
                    case com.badlogic.gdx.Input.Keys.E: ui.in.tabNext = true; break;
                    case com.badlogic.gdx.Input.Keys.R: ui.in.secondary = true; break;
                    case com.badlogic.gdx.Input.Keys.M: if (screen == Screen.MAP) ui.in.back = true; break;
                    case com.badlogic.gdx.Input.Keys.SHIFT_LEFT: ui.in.shift = true; break;
                }
                return true;
            }
            switch (k) {
                case com.badlogic.gdx.Input.Keys.ESCAPE: pauseGame(); break;
                case com.badlogic.gdx.Input.Keys.SPACE: in.presses |= Input.JUMP; break;
                case com.badlogic.gdx.Input.Keys.CONTROL_LEFT: case com.badlogic.gdx.Input.Keys.C: case com.badlogic.gdx.Input.Keys.ALT_LEFT: in.presses |= Input.DODGE; break;
                case com.badlogic.gdx.Input.Keys.E: in.presses |= Input.INTERACT; break;
                case com.badlogic.gdx.Input.Keys.Q: in.presses |= Input.HEAVY; break;
                case com.badlogic.gdx.Input.Keys.F: in.presses |= Input.FIRE; break;
                case com.badlogic.gdx.Input.Keys.R: case com.badlogic.gdx.Input.Keys.T: in.presses |= Input.LOCK; break;
                case com.badlogic.gdx.Input.Keys.Z: in.presses |= Input.EAT; break;
                case com.badlogic.gdx.Input.Keys.G: in.presses |= Input.NEXT_BREW; break;
                case com.badlogic.gdx.Input.Keys.X: in.presses |= Input.REPAIR; break;
                case com.badlogic.gdx.Input.Keys.V: cycleCamera(); break;
                case com.badlogic.gdx.Input.Keys.B: in.presses |= Input.NEXT_RANGED; break;
                case com.badlogic.gdx.Input.Keys.TAB: openWheel(); break;
                case com.badlogic.gdx.Input.Keys.M: if (game.mode == Game.Mode.PLAY) openMap(); break;
                case com.badlogic.gdx.Input.Keys.J: openJournal(); break;
                case com.badlogic.gdx.Input.Keys.SHIFT_LEFT: sprintHeld = true; break;
                case com.badlogic.gdx.Input.Keys.F12: { int[] P = Menus.PIXELS; int i = 0; for (int j = 0; j < P.length; j++) if (P[j] == pixel.pixelSize) i = j; pixel.pixelSize = save.pixelSize = P[(i + 1) % P.length]; save.flush(); ui.toast("Pixel size " + pixel.pixelSize + "×", 0); break; }
                case com.badlogic.gdx.Input.Keys.F11: pixel.dither = save.dither = !pixel.dither; save.flush(); ui.toast("Dither " + (pixel.dither ? "on" : "off"), 0); break;
                default:
                    if (k >= com.badlogic.gdx.Input.Keys.NUM_1 && k <= com.badlogic.gdx.Input.Keys.NUM_8) {
                        int idx = k - com.badlogic.gdx.Input.Keys.NUM_1;
                        if (idx < game.p.pack.size()) { if (game.p.pack.get(idx).w.melee) in.selectMelee = idx; else in.selectRanged = idx; }
                    }
            }
            return true;
        }
        @Override public boolean keyUp(int k) {
            if (k == com.badlogic.gdx.Input.Keys.SHIFT_LEFT) { sprintHeld = false; ui.in.shift = false; }
            if (k == com.badlogic.gdx.Input.Keys.TAB && screen == Screen.WHEEL) closeWheel();
            return true;
        }
        @Override public boolean touchDown(int x, int y, int p, int b) {
            padUsed = false; ui.in.pad = false;
            if (screen != Screen.GAME) { if (b == com.badlogic.gdx.Input.Buttons.LEFT) { mouseToUi(x, y); ui.in.click = true; } if (b == com.badlogic.gdx.Input.Buttons.RIGHT && screen != Screen.WHEEL) ui.in.back = true; return true; }
            if (!Gdx.input.isCursorCatched() && !autoplay) Gdx.input.setCursorCatched(true);
            if (b == com.badlogic.gdx.Input.Buttons.LEFT) { attackHeld = true; in.presses |= (save.toggleAim ? aimToggled : aimHeld) ? Input.FIRE : Input.ATTACK; }
            if (b == com.badlogic.gdx.Input.Buttons.RIGHT) { aimHeld = true; aimToggled = !aimToggled; }
            if (b == com.badlogic.gdx.Input.Buttons.MIDDLE) in.presses |= Input.LOCK;
            if (b == com.badlogic.gdx.Input.Buttons.FORWARD) in.presses |= Input.HEAVY;
            return true;
        }
        @Override public boolean touchUp(int x, int y, int p, int b) {
            if (b == com.badlogic.gdx.Input.Buttons.LEFT) attackHeld = false;
            if (b == com.badlogic.gdx.Input.Buttons.RIGHT) aimHeld = false;
            return true;
        }
        @Override public boolean mouseMoved(int x, int y) { look(x, y); return true; }
        @Override public boolean touchDragged(int x, int y, int p) { look(x, y); return true; }
        @Override public boolean scrolled(float ax, float ay) {
            if (screen == Screen.GAME) in.presses |= Input.NEXT_MELEE;
            else if (ay > 0) ui.in.down = true; else ui.in.up = true;
            return true;
        }
        void look(int x, int y) {
            if (screen == Screen.WHEEL) { wheelAimX += -Gdx.input.getDeltaX() * .02f; wheelAimY += -Gdx.input.getDeltaY() * .02f; float l = (float) Math.sqrt(wheelAimX * wheelAimX + wheelAimY * wheelAimY); if (l > 1) { wheelAimX /= l; wheelAimY /= l; } return; }
            if (screen != Screen.GAME) { mouseToUi(x, y); ui.in.mouseMoved = true; return; }
            if (!Gdx.input.isCursorCatched()) return;
            float s = .0032f * save.sensitivity;
            camYaw -= Gdx.input.getDeltaX() * s;
            camPitch = MathUtils.clamp(camPitch + Gdx.input.getDeltaY() * s * (save.invertY ? -1 : 1), save.camMode == CAM_FIRST ? -1.3f : -.45f, save.camMode == CAM_FIRST ? 1.3f : 1.1f);
        }
    }
    void mouseToUi(int x, int y) { tmpV.set(x, y, 0); hudView.unproject(tmpV); ui.in.mx = tmpV.x; ui.in.my = tmpV.y; }

    // ------------------------------------------------------------------ camera
    void updateCamera(float dt) {
        Player p = game.p;
        if (game.mode == Game.Mode.FALL) {
            cam.position.set(p.x * .5f, 5.8f, p.z * .5f - 2.4f); cam.up.set(0, 1, 0); cam.lookAt(p.x, -4, p.z + .5f);
            cam.near = .1f; cam.far = 90; cam.fieldOfView = 70; cam.update(); listener(cam.position.x, cam.position.y, cam.position.z, 0); return;
        }
        if (game.mode == Game.Mode.RIDE) {
            cam.position.set(p.x * .6f, game.rideKind == 0 ? 4.2f : 5f, -6.5f); cam.up.set(0, 1, 0); cam.lookAt(p.x * .3f, 1, 14);
            cam.near = .1f; cam.far = 100; cam.fieldOfView = 66; cam.update(); listener(p.x, 0, 0, 0); return;
        }
        Mob lock = game.lockTarget();
        boolean aiming = in.aiming && screen == Screen.GAME;
        int mode = save.camMode;
        // lock-on turns the view toward the target, but the player keeps pitch and the distance never changes
        if (lock != null) camYaw = lerpAngle(camYaw, MathUtils.atan2(lock.x - p.x, lock.z - p.z), Math.min(1, 5 * dt));
        // smooth only the height of the follow point, so bumps and steps don't shake the view
        float ty = p.y + (mode == CAM_FIRST ? 1.62f : p.state == PState.DODGE ? 1.2f : 1.6f);
        camSmoothY = Math.abs(camSmoothY - ty) > 4 ? ty : camSmoothY + (ty - camSmoothY) * Math.min(1, 14 * dt);
        float cp = MathUtils.cos(camPitch), sp = MathUtils.sin(camPitch), fx = MathUtils.sin(camYaw), fz = MathUtils.cos(camYaw);
        if (mode == CAM_FIRST) {
            cam.position.set(p.x + fx * .18f, camSmoothY, p.z + fz * .18f);
            cam.direction.set(fx * cp, -sp, fz * cp).nor(); cam.up.set(0, 1, 0);
            cam.near = .05f; cam.far = 115; cam.fieldOfView = aiming ? 55 : 72;
            cam.update(); listener(p.x, p.y, p.z, camYaw); return;
        }
        camTarget.set(p.x, camSmoothY, p.z);
        // fixed rig per mode: distance and shoulder offset only change when you aim
        float want = aiming ? 2.6f : mode == CAM_CLOSE ? 3.4f : 7f;
        float side = aiming ? -.85f : mode == CAM_CLOSE ? -.7f : 0;   // negative = right shoulder
        float rx = -fz * side, rz = fx * side;
        // how far back can the camera go before it hits ground or a trunk?
        float clear = want;
        for (float s = .5f; s <= want; s += .25f) {
            float x = camTarget.x - fx * cp * s + rx, z = camTarget.z - fz * cp * s + rz, y = camTarget.y + sp * s;
            if (game.terrain.height(x, z) + .35f > y) { clear = Math.max(.8f, s - .3f); break; }
        }
        float ex = -fx, ez = -fz;
        for (Prop pr : game.props) {
            if (pr.cr <= 0 || Math.abs(pr.x - p.x) > want + 10 || Math.abs(pr.z - p.z) > want + 10) continue;
            float ox = pr.x - (camTarget.x + rx), oz = pr.z - (camTarget.z + rz);
            float along = ox * ex + oz * ez;
            if (along < .3f || along > clear * cp + pr.cr) continue;
            float px = ox - ex * along, pz = oz - ez * along, rr = pr.cr + .45f;
            if (px * px + pz * pz < rr * rr) clear = Math.max(.9f, Math.min(clear, (along - rr) / Math.max(.2f, cp)));
        }
        // pull in fast when blocked, ease back out slowly: no snapping
        camDist += (clear - camDist) * Math.min(1, (clear < camDist ? 18 : 3) * dt);
        float d = camDist;
        cam.position.set(camTarget.x - fx * cp * d + rx, camTarget.y + sp * d, camTarget.z - fz * cp * d + rz);
        float gh = game.terrain.height(cam.position.x, cam.position.z) + .4f;
        if (cam.position.y < gh) cam.position.y = gh;
        cam.up.set(0, 1, 0);
        tmpV.set(camTarget).add(fx * 8, -sp * 3f + (mode == CAM_CLOSE || aiming ? .25f : 0), fz * 8).add(rx, 0, rz);
        cam.lookAt(tmpV);
        cam.near = .1f; cam.far = 115; cam.fieldOfView = aiming ? 52 : mode == CAM_CLOSE ? 62 : 66;
        cam.update();
        listener(p.x, p.y, p.z, camYaw);
    }
    static final int CAM_CLOSE = 0, CAM_FAR = 1, CAM_FIRST = 2;
    static final String[] CAM_NAMES = {"Close (over the shoulder)", "Far (chase)", "First person"};
    float camSmoothY;
    void cycleCamera() { save.camMode = (save.camMode + 1) % 3; save.flush(); ui.toast("Camera: " + CAM_NAMES[save.camMode], 0); sfx.play("ui_toggle"); }
    void listener(float x, float y, float z, float yaw) { sfx.lx = x; sfx.ly = y; sfx.lz = z; sfx.lyaw = yaw; }
    static float lerpAngle(float a, float b, float t) { return a + Game.angDiff(b, a) * t; }

    // ------------------------------------------------------------------ events -> feel
    void handleEvents() {
        Player p = game.p;
        for (Event e : game.events) {
            switch (e.type) {
                case Game.E_SWING: { Weapon w = Weapon.values()[e.a / 4]; sfx.at(w == Weapon.FISTS ? "swing_light" : e.a % 4 == 3 || w.time > .45f ? "swing_heavy" : "swing_light", e.x, e.y, e.z, .8f); break; }
                case Game.E_HEAVY: sfx.at("swing_heavy", e.x, e.y, e.z, 1); break;
                case Game.E_HIT: case Game.E_CRIT: {
                    boolean crit = e.type == Game.E_CRIT;
                    sfx.at(crit ? "crit" : e.a >= 14 ? "hit_hard" : "hit_soft", e.x, e.y, e.z, 1);
                    parts.burst(e.x, e.y, e.z, crit ? 14 : 7, crit ? Art.YELLOW : Art.WHITE, 6, .12f, .35f, 14, crit);
                    addShake(crit ? .35f : e.a >= 14 ? .25f : .12f);
                    if ((e.a >= 18 || crit) && !save.reduceMotion) hitstop = .05f;
                    if (save.damageNumbers) hud.number(e.x, e.y + .4f, e.z, (crit ? "CRIT " : "") + e.a, crit);
                    break;
                }
                case Game.E_FIRE: sfx.at(fireSound(Weapon.values()[e.a]), e.x, e.y, e.z, .9f); break;
                case Game.E_PLAYER_HURT: sfx.play("hurt", 1, 1, 0); addShake(.45f); parts.burst(p.x, p.y + 1.2f, p.z, 8, Art.RED, 5, .12f, .4f, 14, false); if (!save.reduceMotion) hitstop = .04f; hud.hurt(e.x, e.z); break;
                case Game.E_MOB_DIE: {
                    Enemy d = Enemy.values()[e.a];
                    sfx.at(d.boss() ? "boss_die" : d == Enemy.TOILET_MIMIC ? "break" : "mob_die", e.x, e.y, e.z, 1);
                    parts.burst(e.x, e.y + d.height * .5f, e.z, d.boss() ? 80 : 18, d == Enemy.TOILET_MIMIC ? Art.PORC : d == Enemy.FLOATING_JELLY ? 0xFF77A8 : d == Enemy.CRYSTAL_GOLEM ? Art.CYAN : 0x6B4A30, 8, .22f, .9f, 16, false);
                    addShake(d.boss() ? 1f : .15f);
                    break;
                }
                case Game.E_WEAPON_BREAK: sfx.play("break"); parts.burst(e.x, e.y, e.z, 20, Art.BONE, 7, .15f, .7f, 16, false); ui.toast(Weapon.values()[e.a].label + " broke!", 1); break;
                case Game.E_PICKUP: {
                    int kind = e.a / 1000, v = e.a % 1000;
                    sfx.at(kind == Game.K_WEAPON ? "pickup_weapon" : kind == Game.K_MAT && Mat.values()[v].kind.equals("herb") ? "herb" : "pickup", e.x, e.y, e.z, 1);
                    if (kind == Game.K_WEAPON) { ui.toast("Picked up " + Weapon.values()[v].label, 0); if (!Weapon.values()[v].melee) hud.hint(Hud.H_RANGED); }
                    if (kind == Game.K_MAT) hud.hint(Hud.H_MATS);
                    else if (kind == Game.K_AMMO) ui.toast("+ " + Ammo.values()[v].label, 0);
                    else if (kind == Game.K_BREW) ui.toast("+ " + Brew.values()[v].label, 0);
                    else if (kind == Game.K_MAT) ui.toast("+ " + Mat.values()[v].label + "  (" + p.mats[v] + ")", 0);
                    break;
                }
                case Game.E_SQUARES: sfx.at("squares", e.x, e.y, e.z, .8f); if (save.damageNumbers) hud.number(e.x, e.y + 1, e.z, "+" + e.a + " sq", false); break;
                case Game.E_SAVE: sfx.play("flush"); parts.burst(e.x, e.y + 1, e.z, 25, Art.CYAN, 4, .12f, .8f, -2, true); writeRun(); break;
                case Game.E_CAMP: if (!autoplay) { screen = Screen.CAMP; menus.campTab = 0; Gdx.input.setCursorCatched(false); sfx.music("camp"); ui.setFocus("leave"); } break;
                case Game.E_NPC: if (!autoplay) { screen = Screen.DIALOG; menus.line = 0; Gdx.input.setCursorCatched(false); sfx.play("talk"); } break;
                case Game.E_JOB_DONE: sfx.play("ui_reward"); hud.banner("SIDE JOB DONE", Theme.ACCENT); ui.toast("Reward: " + Job.values()[e.a].reward, 2); break;
                case Game.E_CRAFT: sfx.play(e.a == Items.R_BREW ? "brew" : "craft"); ui.toast(e.a == 9 ? "Reinforced" : "Crafted", 0); break;
                case Game.E_NOTE: if (e.a != 0 || game.time > 5) ui.toast("New journal entry (J)", 2); break;
                case Game.E_DISCOVER: hud.hint(Hud.H_CAMP); ui.toast(e.a == Game.T_PORTA ? "Found a porta-potty camp" : "Found a camp toilet", 2); sfx.play("ui_reward"); break;
                case Game.E_MIMIC: hud.hint(Hud.H_MIMIC); sfx.play("chomp"); hud.banner("IT'S A MIMIC", Theme.DANGER); addShake(.5f); break;
                case Game.E_DEATH: sfx.play("death"); hud.banner("YOU DIED", Theme.DANGER); addShake(.6f); break;
                case Game.E_RESPAWN: sfx.play("flush"); break;
                case Game.E_DODGE: sfx.play("dodge", .8f, 1, 0); break;
                case Game.E_JUMP: sfx.play("jump", .6f, 1, 0); break;
                case Game.E_STOMP: sfx.play("slam"); addShake(.4f); parts.burst(p.x, p.y + .1f, p.z, 24, 0x6B4A30, 8, .2f, .5f, 12, false); break;
                case Game.E_REFLECT: if (save.damageNumbers) hud.number(e.x, e.y, e.z, "OUCH 3", false); break;
                case Game.E_LAND:
                    if (game.mode == Game.Mode.PLAY && game.modeT < .1f) { sfx.play("crash"); addShake(1f); parts.burst(p.x, p.y, p.z, 40, 0x6B4A30, 9, .25f, 1f, 16, false); }
                    else { sfx.play("land", .5f, 1, 0); if (e.a > 10) addShake(.2f); }
                    break;
                case Game.E_LAYER_ENTER: camYaw = p.yaw; camPitch = .25f; if (e.a == 0) { hud.hint(Hud.H_MOVE); hud.hint(Hud.H_CAMERA); hud.hint(Hud.H_SWING); } if (e.a == 2) hud.hint(Hud.H_LAVA); hud.banner(Layer.values()[e.a].label.toUpperCase(), Theme.TEXT); sfx.music(layerMusic()); artLayer = null; writeRun(); break;
                case Game.E_FALL_START: sfx.music("fall"); sfx.play("wind"); parts.clear(); break;
                case Game.E_RIDE_START: sfx.music(e.a == 0 ? "cart" : "raft"); parts.clear(); hud.banner(e.a == 0 ? "THE OLD MINE LINE" : "THE LIGHTNING SEA", Theme.TEXT); break;
                case Game.E_LIGHTNING: sfx.play("lightning"); flash = .6f; addShake(.4f); break;
                case Game.E_FALL_HIT: sfx.play("fall_hit"); addShake(.6f); break;
                case Game.E_FALL_GRAB: sfx.play("pickup"); break;
                case Game.E_BOSS_WAKE: if (Enemy.values()[e.a].boss()) { hud.hint(Hud.H_BOSS); sfx.play("roar"); sfx.music("boss"); addShake(.6f); } break;
                case Game.E_BOSS_PHASE: sfx.play("roar"); ui.toast(Enemy.values()[e.a].label + " is angry now", 1); addShake(.6f); break;
                case Game.E_BOSS_DIE: sfx.music(layerMusic()); hud.banner("VICTORY-ISH", Theme.ACCENT); break;
                case Game.E_HOLE_OPEN: sfx.play("hole_open"); ui.toast("The way down is open. Jump in the hole.", 2); break;
                case Game.E_THRONE: sfx.play("throne"); ui.toast("The Golden Throne. Go sit on it.", 2); break;
                case Game.E_EXPLODE: sfx.at("explode", e.x, e.y, e.z, 1); parts.burst(e.x, e.y, e.z, 40, Art.ORANGE, 10, .3f, .6f, 6, true); parts.burst(e.x, e.y, e.z, 20, Art.BONE, 7, .14f, 1f, 16, false); addShake(.6f); break;
                case Game.E_WINDUP: { Enemy d = Enemy.values()[e.a / 16]; if (Game.dist2(e.x, e.z, p.x, p.z) < 324) hud.hint(Hud.H_TELL); sfx.at(d.boss() ? "windup_big" : "windup", e.x, e.y, e.z, .8f); break; }
                case Game.E_MOB_ATTACK: { Enemy d = Enemy.values()[e.a / 16]; sfx.at(mobSound(d, AttackKind.values()[e.a % 16]), e.x, e.y, e.z, 1); break; }
                case Game.E_SLAM: sfx.at("slam", e.x, e.y, e.z, 1); addShake(.5f); parts.burst(e.x, e.y + .2f, e.z, 30, 0x6B4A30, 10, .25f, .6f, 12, false); break;
                case Game.E_ALERT: sfx.at("alert", e.x, e.y, e.z, .7f); break;
                case Game.E_PROJ_WORLD: parts.burst(e.x, e.y + .1f, e.z, 5, e.a == Weapon.BIDET_BLASTER.ordinal() ? Art.SLIPPER : Art.GREY, 3, .1f, .4f, 12, false); if (e.a != Weapon.BIDET_BLASTER.ordinal() && e.a != Weapon.AEROSOL_TORCH.ordinal()) sfx.at("thud", e.x, e.y, e.z, .5f); break;
                case Game.E_BURN: parts.burst(e.x, e.y, e.z, 3, Art.ORANGE, 2, .12f, .4f, -3, true); break;
                case Game.E_LAVA: sfx.play("sizzle", .8f, 1, 0); parts.burst(p.x, p.y + .2f, p.z, 6, Art.ORANGE, 3, .15f, .5f, -2, true); break;
                case Game.E_EAT: sfx.play(e.a == Brew.JERKY.ordinal() ? "eat" : "gulp"); ui.toast(Brew.values()[e.a].label + ": " + Brew.values()[e.a].blurb, 0); break;
                case Game.E_REPAIR: sfx.play("tape"); ui.toast("Duct taped it back together", 0); break;
                case Game.E_NO_AMMO: sfx.play("ui_error"); ui.toast(e.a < 0 ? "No ranged weapon yet" : "Out of " + Weapon.values()[e.a].ammo.label, 1); break;
                case Game.E_LOCK: sfx.play("ui_toggle"); break;
                case Game.E_EQUIP: sfx.play("equip"); if (e.a >= 1000) ui.toast("Quick brew: " + Brew.values()[e.a - 1000].label, 0); else if (e.a >= 0) ui.toast(Weapon.values()[e.a].label, 0); break;
                case Game.E_BLOCKED: ui.toast("Backpack full: hold the same kind to swap", 1); sfx.play("ui_error"); break;
                case Game.E_VICTORY: sfx.play("throne"); break;
            }
        }
        game.clearEvents();
        if (game.depthMeters() > save.deepest && game.mode == Game.Mode.PLAY) save.deepest = game.depthMeters();
    }
    /** tutorial hints that come from what's around you rather than from one event */
    void hintChecks() {
        if (game.mode != Game.Mode.PLAY || !save.hints) return;
        Player p = game.p;
        String ih = game.interactHint();
        if (ih != null && ih.startsWith("Take")) hud.hint(Hud.H_WEAPON);
        if (ih != null && ih.startsWith("Sit")) hud.hint(Hud.H_CAMP);
        if (p.hp < 45 && (p.brews[Brew.JERKY.ordinal()] + p.brews[Brew.HEALING_BREW.ordinal()]) > 0) hud.hint(Hud.H_HEAL);
        if (game.modeT > 90) hud.hint(Hud.H_MAP);
        for (Npc n : game.npcs) if (Game.dist2(n.x, n.z, p.x, p.z) < 144) hud.hint(Hud.H_NPC);
    }

    static String fireSound(Weapon w) {
        switch (w) { case SLINGSHOT: case MAGMA_SLING: return "sling"; case PLUNGER_BOW: return "bow"; case AEROSOL_TORCH: return "aerosol"; case BIDET_BLASTER: return "bidet"; default: return "throw"; }
    }
    static String mobSound(Enemy d, AttackKind k) {
        if (k == AttackKind.SPIT || k == AttackKind.BREATH) return "spit";
        if (k == AttackKind.SUMMON || k == AttackKind.VORTEX) return "roar";
        switch (d) { case CAVE_RAT: return "squeak"; case RAPTOR: case TRICERATOPS: case BIG_TINA: return "dino"; case PTERODACTYL: case FIRE_BAT: return "screech"; case TOILET_MIMIC: return "chomp"; default: return k == AttackKind.CHARGE ? "dino" : "grunt"; }
    }
    void addShake(float s) { if (save.reduceMotion) return; shake = Math.min(1.2f, Math.max(shake, s * save.shake / .7f)); }

    // ------------------------------------------------------------------ drawing
    void draw(float dt) {
        ScreenUtils.clear(0, 0, 0, 1, true);
        pixel.begin();
        Color fog = fogColor();
        ScreenUtils.clear(fog.r, fog.g, fog.b, 1, true);
        art.begin();
        if (screen == Screen.INTRO || screen == Screen.ENDING) drawCutscene();
        else if (game == null) drawTitleScene();
        else drawWorld();
        pixel.end();
        float sh = shake * shake * 3f;
        pixel.draw(batch, MathUtils.random(-sh, sh), MathUtils.random(-sh, sh));
        if (previewRegion == null && pixel.texture() != null) previewRegion = new TextureRegion(pixel.texture());
        if (previewRegion != null) { previewRegion.setTexture(pixel.texture()); previewRegion.setRegion(0, 0, pixel.width(), pixel.height()); previewRegion.flip(false, true); }
        drawUi(dt);
    }

    Color fogColor() {
        if (screen == Screen.INTRO) return new Color(cut.t > 8.6f ? 0x050308ff : 0x2a2230ff);
        if (screen == Screen.ENDING) return new Color(0x1E1030ff);
        if (game == null) return new Color(0x181425ff);
        if (game.mode == Game.Mode.FALL) return new Color(0x0c0a12ff);
        if (game.mode == Game.Mode.RIDE) return new Color(game.rideKind == 0 ? 0x120e10ff : 0x0a1424ff);
        switch (game.layer) { case LAGOON: return new Color(0x10302cff); case MANTLE: return new Color(0x2A0E0Aff); case CORE: return new Color(0x1E1030ff); default: return new Color(0x1A1626ff); }
    }
    void setMood(float ar, float ag, float ab, int fogRgb) {
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, ar + flash, ag + flash, ab + flash, 1));
        env.set(new ColorAttribute(ColorAttribute.Fog, new Color((fogRgb << 8) | 0xff)));
        swap.setLight(ar + .2f, ag + .2f, ab + .2f);
    }

    void drawCutscene() {
        if (cut.ending) setMood(.45f, .38f, .55f, 0x1E1030); else setMood(.32f, .3f, .3f, cut.t > 8.6f ? 0x050308 : 0x2a2230);
        sun.set(.55f, .5f, .4f, -.4f, -1f, -.6f);
        lantern.set(1f, .9f, .7f, 0, 2.5f, .2f, cut.ending ? 22 : 2.2f);
        glow2.set(1f, .9f, .5f, 1.4f, 2f, -1.8f, cut.ending ? 0 : 1.5f);
        cut.camera(cam);
        float s = save.reduceMotion ? 0 : cut.shake() * save.shake / .7f;
        cam.position.add(MathUtils.random(-s, s) * .04f, MathUtils.random(-s, s) * .04f, 0); cam.update();
        cut.draw(art, time);
        batch3d.begin(cam); batch3d.render(art.drawList, env); batch3d.end();
    }

    void drawTitleScene() {
        setMood(.4f, .38f, .5f, 0x181425);
        cam.position.set(0, 1.8f, -5.2f); cam.up.set(0, 1, 0); cam.lookAt(1.7f, .2f, 0); cam.near = .1f; cam.far = 60; cam.fieldOfView = 60; cam.update();
        lantern.set(1f, .9f, .7f, -1, 3, -2, 18); glow2.set(1, .4f, .1f, 0, -20, 0, 40);
        shaftWalls(time * 10);
        float y = MathUtils.sin(time * .8f) * .25f + .6f;
        art.toilet(0, y, 0, time * .6f, false, false, false);
        art.dale(MathUtils.sin(time * .6f) * .3f, y + .02f, MathUtils.cos(time * .6f) * .3f, time * .6f, PState.SIT, 1, 1, 0, 0, 0, null, null, false, 0, true);
        for (int k = 0; k < 16; k++) { float a = k * 41, r = 1.2f + k % 3, yy = 6 - ((time * 9 + k * 1.7f) % 14);
            mt.idt().translate(MathUtils.cosDeg(a) * r, yy, MathUtils.sinDeg(a) * r).scale(.03f, 1.4f, .03f); art.box(Art.PORC2, mt, true); }
        batch3d.begin(cam); batch3d.render(art.drawList, env); batch3d.end();
    }

    final Matrix4 mt = new Matrix4(), vmFrame = new Matrix4();
    void shaftWalls(float scroll) {
        for (int ring = -3; ring < 12; ring++) {
            float y = -ring * 4 + (scroll % 4);
            for (int k = 0; k < 18; k++) {
                float a = k * 20 + ring * 9, r = Game.SHAFT_R + 1.2f + ((k * 7 + ring * 3) % 5) * .3f;
                mt.idt().translate(MathUtils.cosDeg(a) * r, y, MathUtils.sinDeg(a) * r).rotate(Vector3.Y, -a).scale(1.6f, 4.2f, 3.4f);
                int ri = (int) Math.floor((ring * 4 - scroll) / 4);
                art.box(((k + ri) & 3) == 0 ? 0x4D3528 : ((k + ri) & 1) == 0 ? Art.DKGREY : 0x3A2F3B, mt, false);
                if (((k * 13 + ri * 7) & 15) == 0) { mt.idt().translate(MathUtils.cosDeg(a) * (r - 1.6f), y, MathUtils.sinDeg(a) * (r - 1.6f)).scale(.2f, .2f, .2f); art.box(Art.CYAN, mt, true); }
                if (((k * 5 + ri * 3) & 31) == 1) { mt.idt().translate(MathUtils.cosDeg(a) * (r - 1.2f), y, MathUtils.sinDeg(a) * (r - 1.2f)).rotate(Vector3.Y, -a).scale(.5f, .5f, 3f); art.box(0x6E6E7A, mt, false); } // pipes in the walls
            }
        }
    }

    void drawWorld() {
        Player p = game.p;
        art.wear = p.armor;
        if (game.mode == Game.Mode.FALL) { drawFall(); return; }
        if (game.mode == Game.Mode.RIDE) {
            setMood(game.rideKind == 0 ? .35f : .3f, game.rideKind == 0 ? .3f : .36f, game.rideKind == 0 ? .3f : .5f, game.rideKind == 0 ? 0x120e10 : 0x0a1424);
            sun.set(.4f, .4f, .5f, 0, -1, .3f); lantern.set(1f, .85f, .6f, p.x, 4, 2, 30); glow2.set(.7f, .8f, 1f, 0, 8, 20, flash * 300);
            art.ride(game, time); parts.draw(art);
            batch3d.begin(cam); batch3d.render(art.drawList, env); batch3d.end();
            return;
        }
        if (art.builtFor != game.layer || artLayer != game.layer || art.terrainInst == null) { art.buildLayer(game); artLayer = game.layer; }
        switch (game.layer) {
            case LAGOON: setMood(.28f, .36f, .36f, 0x10302c); sun.set(.3f, .45f, .42f, -.3f, -1f, -.2f); break;
            case MANTLE: setMood(.5f, .3f, .24f, 0x2A0E0A); sun.set(.9f, .4f, .2f, .2f, -1f, .1f); break;
            case CORE: setMood(.44f, .36f, .56f, 0x1E1030); sun.set(.5f, .4f, .8f, -.3f, -1f, .3f); break;
            default: setMood(.36f, .32f, .4f, 0x1A1626); sun.set(.45f, .45f, .6f, -.3f, -1f, -.2f);
        }
        lantern.set(1f, .85f, .6f, p.x, p.y + 2.4f, p.z, 30);
        if (game.boss != null && !game.bossDead && game.boss.alerted) glow2.set(1f, .4f, .2f, game.boss.x, game.boss.y + 4, game.boss.z, 60);
        else if (game.holeOpen) glow2.set(1f, .6f, .2f, game.holeX, 3, game.holeZ, 70);
        else glow2.set(0, 0, 0, 0, -100, 0, 0);

        float dtf = screen == Screen.GAME ? Gdx.graphics.getDeltaTime() : 0;
        float walkPhase = (lastWalk += p.speedNow * dtf * 1.1f);
        boolean flick = p.iframes > 0 && p.state != PState.DODGE && ((int) (time * 20) % 2 == 0);
        Matrix4 root = mt.idt().translate(p.x, p.y, p.z).rotate(Vector3.Y, p.yaw * MathUtils.radDeg);
        boolean firstPerson = save.camMode == CAM_FIRST && game.mode == Game.Mode.PLAY && !(screen == Screen.CAMP || screen == Screen.DIALOG);
        if (firstPerson) {
            Matrix4 cf = vmFrame.idt().translate(cam.position).rotate(Vector3.Y, camYaw * MathUtils.radDeg).rotate(Vector3.X, camPitch * MathUtils.radDeg);
            art.viewModel(cf, p.melee.w, p.ranged == null ? null : p.ranged.w, in.aiming, p.state, p.stateT, p.stateLen, p.combo, p.charge, walkPhase, p.speedNow, p.hurtFlash > .15f);
        } else if (!flick && !swap.draw("dale", 0, root, 1.8f, daleAnim(p), dtf)) {
            art.flashWhite = p.hurtFlash > .15f;
            art.dale(p.x, p.y, p.z, p.yaw, p.state, p.stateT, p.stateLen, walkPhase, p.speedNow, p.combo, p.melee.w, p.ranged == null ? null : p.ranged.w,
                    in.aiming && game.mode == Game.Mode.PLAY && screen == Screen.GAME, p.charge, p.state == PState.SIT);
            art.flashWhite = false;
        }
        art.wear = null;
        for (Mob m : game.mobs) {
            if (Game.dist2(m.x, m.z, cam.position.x, cam.position.z) > 105 * 105) continue;
            if (m.state == MState.DEAD && m.deadT > 2.5f) continue;
            Matrix4 r = mt.idt().translate(m.x, m.y, m.z).rotate(Vector3.Y, m.yaw * MathUtils.radDeg);
            if (!swap.draw(m.def.name().toLowerCase(), m.id, r, m.height(), mobAnim(m), dtf)) art.mob(m, time);
        }
        for (Toilet t : game.toilets) {
            Matrix4 r = mt.idt().translate(t.x, t.y, t.z);
            String ts = t.kind == Game.T_GOLDEN ? "golden_throne" : t.kind == Game.T_PORTA ? "porta_potty" : "toilet";
            if (!swap.draw(ts, -1000 - game.toilets.indexOf(t), r, t.kind == Game.T_PORTA ? 2.4f : 1.2f, "idle", 0)) art.camp(t, t == game.checkpoint, time);
            else if (t.kind == Game.T_CAMP) { art.skipToilet = true; art.camp(t, t == game.checkpoint, time); art.skipToilet = false; }
        }
        for (int i = 0; i < game.npcs.size(); i++) {
            Npc n = game.npcs.get(i);
            Matrix4 r = mt.idt().translate(n.x, n.y, n.z).rotate(Vector3.Y, n.yaw * MathUtils.radDeg);
            float h = n.job == Job.ORACLE ? 3f : n.job == Job.ELDER ? 2.3f : 1.85f;
            if (!swap.draw("npc_" + n.job.name().toLowerCase(), -2000 - i, r, h, "idle", dtf)) art.npc(n, time);
        }
        // props that have a Blender replacement are drawn here (the rest are baked into the static cache)
        if (swap.loaded > 0) for (int i = 0; i < game.props.size(); i++) {
            Prop pr = game.props.get(i);
            String slot = Art.PROP_SLOTS[pr.kind];
            if (!swap.has(slot) || Game.dist2(pr.x, pr.z, p.x, p.z) > 90 * 90) continue;
            Matrix4 r = mt.idt().translate(pr.x, pr.y + Art.propLift(pr.kind, pr.x, pr.z), pr.z).rotate(Vector3.Y, pr.rot);
            swap.draw(slot, -5000 - i, r, Art.PROP_H[pr.kind] * pr.s, "idle", dtf);
        }
        for (Pickup k : game.pickups) if (!k.taken && Game.dist2(k.x, k.z, p.x, p.z) < 70 * 70) art.pickup(k, time);
        for (Proj pr : game.projs) art.proj(pr, time);
        if (game.holeOpen) art.hole(game.holeX, game.terrain.height(game.holeX, game.holeZ), game.holeZ, time);
        Mob lock = game.lockTarget();
        if (lock != null) { mt.idt().translate(lock.x, lock.y + lock.height() + .9f + MathUtils.sin(time * 6) * .1f, lock.z).rotate(Vector3.Y, time * 180); art.b(mt, Art.YELLOW, 0, 0, 0, .3f, .08f, .3f, true); }
        // floating spores in the mushroom forest
        if (game.layer == Layer.CRUST) for (int i = 0; i < 16; i++) {
            float sx = p.x + ((i * 37) % 40 - 20) + MathUtils.sin(time * .3f + i) * 2, sz = p.z + ((i * 53) % 40 - 20) + MathUtils.cos(time * .25f + i) * 2;
            if (game.terrain.biomeAt(sx, sz) != Biome.MUSHROOM_FOREST) continue;
            mt.idt().translate(sx, game.terrain.height(sx, sz) + 1.5f + ((time * .4f + i * .37f) % 6), sz).scale(.08f, .08f, .08f); art.box(i % 3 == 0 ? Art.YELLOW : Art.CYAN, mt, true);
        }
        parts.draw(art);
        batch3d.begin(cam);
        batch3d.render(art.terrainInst, env);
        batch3d.render(art.statics, env);
        batch3d.render(art.drawList, env);
        if (art.liquidInst != null) {
            if (game.layer.liquid == 1) art.liquidInst.transform.setToTranslation(0, game.layer.liquidY - .05f + MathUtils.sin(time) * .04f, 0);
            batch3d.render(art.liquidInst, env);
        }
        batch3d.end();
        swap.render(cam);
    }
    String daleAnim(Player p) {
        switch (p.state) { case SWING: return "attack"; case HEAVY: case CHARGE: return "heavy"; case DODGE: return "dodge"; case STAGGER: return "hurt"; case DEAD: return "die"; case SIT: return "sit";
            default: return p.speedNow > 7 ? "run" : p.speedNow > .5f ? "walk" : "idle"; }
    }
    String mobAnim(Mob m) { switch (m.state) { case WINDUP: case ACTIVE: return "attack"; case STAGGER: return "hurt"; case DEAD: return "die"; default: return Math.abs(m.vx) + Math.abs(m.vz) > .5f ? "walk" : "idle"; } }

    void drawFall() {
        Player p = game.p;
        setMood(.4f, .36f, .46f, 0x0c0a12);
        sun.set(.4f, .4f, .5f, 0, -1, 0);
        lantern.set(1f, .85f, .6f, p.x, 3, p.z, 25);
        glow2.set(1f, .45f, .15f, 0, -60, 0, (game.fallDepth / game.fallLen) * 220);
        shaftWalls(game.fallDepth);
        for (FallThing f : game.fallThings) {
            float y = -(f.depth - game.fallDepth);
            if (y < -70 || y > 12 || f.done && y > 0 && f.kind >= 2) continue;
            mt.idt().translate(f.x, y, f.z);
            if (f.kind == 0) { art.b(mt, Art.DKGREY, 0, 0, 0, f.r * 2, .6f, f.r * 2); art.b(mt, Art.GREY, 0, .35f, 0, f.r * 1.5f, .2f, f.r * 1.5f); }
            else if (f.kind == 1) { art.b(mt, Art.BROWN, 0, 0, 0, f.r * 2.4f, .3f, .3f); art.b(mt, Art.DKGREEN, f.r * .6f, .1f, 0, .4f, .3f, .4f); }
            else if (f.kind == 2) { mt.rotate(Vector3.Y, time * 200); art.b(mt, Art.DKBROWN, 0, 0, 0, .6f, .15f, .3f); art.b(mt, Art.YELLOW, 0, 0, 0, .1f, 1.2f, .1f, true); }
            else { mt.rotate(Vector3.Y, time * 200); art.b(mt, Art.WHITE, 0, 0, 0, .35f, .4f, .35f); art.b(mt, Art.YELLOW, 0, 0, 0, .1f, 1.2f, .1f, true); }
        }
        if (!(p.iframes > 0 && ((int) (time * 20) % 2 == 0))) {
            art.flashWhite = p.hurtFlash > .15f;
            art.toilet(p.x, 0, p.z, p.yaw, false, false, !game.firstFall);
            art.dale(p.x + MathUtils.sin(p.yaw) * .3f, .02f, p.z + MathUtils.cos(p.yaw) * .3f, p.yaw, PState.SIT, 1, 1, 0, 0, 0, null, null, false, 0, true);
            art.flashWhite = false;
        }
        art.wear = null;
        for (int k = 0; k < 14; k++) {
            float a = k * 26 + time * 40, r = 2 + (k % 4), y = ((time * 40 + k * 7) % 30) - 22;
            mt.idt().translate(MathUtils.cosDeg(a) * r, y, MathUtils.sinDeg(a) * r).scale(.04f, 2.2f, .04f);
            art.box(Art.PORC2, mt, true);
        }
        parts.draw(art);
        batch3d.begin(cam); batch3d.render(art.drawList, env); batch3d.end();
    }

    // ------------------------------------------------------------------ UI pass
    void drawUi(float dt) {
        int bw = Gdx.graphics.getBackBufferWidth(), bh = Gdx.graphics.getBackBufferHeight();
        float sc = save.uiScale / 100f;
        hudView.setMinWorldWidth(1920 / sc); hudView.setMinWorldHeight(1080 / sc);
        hudView.update(bw, bh, true);
        ui.fonts(bh, 1);
        ui.W = hudView.getWorldWidth(); ui.H = hudView.getWorldHeight();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        if (save.promptStyle == 1) ui.in.pad = false; else if (save.promptStyle == 2) ui.in.pad = true;
        ui.begin(screen.name(), dt);
        switch (screen) {
            case TITLE: menus.title(); break;
            case INTRO: case ENDING: drawCutsceneUi(); break;
            case GAME: hud.draw(cam, bw, bh); break;
            case PAUSE: menus.pause(); break;
            case SETTINGS: if (game != null && settingsFrom != Screen.TITLE) ui.rect(0, 0, ui.W, ui.H, Theme.BG, .3f); menus.settings(); break;
            case JOURNAL: menus.journal(); break;
            case MAP: menus.map(); break;
            case CAMP: menus.camp(); break;
            case DIALOG: menus.dialog(); break;
            case WHEEL: menus.wheel(); break;
            case CREDITS: menus.credits(); break;
        }
        if (screen != Screen.GAME) ui.drawToasts(ui.H - 64);
        ui.end();
    }
    void drawCutsceneUi() {
        float W = ui.W, H = ui.H;
        ui.rect(0, 0, W, 110, Color.BLACK); ui.rect(0, H - 110, W, 110, Color.BLACK);
        String c = cut.caption();
        if (c != null) ui.text(ui.button, c, W / 2, 180, Theme.TEXT, 1);
        if (cut.showTitle()) {
            float a = cut.titleAlpha();
            ui.text(ui.logo, cut.ending ? "THE END" : "THRONE DOWN", W / 2, H / 2 + 80, Theme.TEXT, 1, a);
            ui.text(ui.body, cut.ending ? "Dale made it. Thanks for playing." : "A journey to the center of the earth, still seated", W / 2, H / 2 - 60, Theme.ACCENT, 1, a);
        }
        if (cut.t > 1 && !cut.ending) ui.text(ui.caption, usingPad() ? "A / Start to skip" : "Enter / Esc to skip", W - 96, 56, Theme.MUTED, 2);
    }

    void takeShot() {
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
        PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, -1, true);
        pm.dispose();
    }

    @Override public void resize(int w, int h) { hudView.update(w, h, true); }
    @Override public void dispose() { save.flush(); art.dispose(); swap.dispose(); pixel.dispose(); batch.dispose(); batch3d.dispose(); sfx.dispose(); ui.dispose(); mapView.dispose(); }
}
