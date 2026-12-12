package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.saedarm.thronedown.Defs.*;
import com.saedarm.thronedown.Game.*;
import com.saedarm.thronedown.Items.*;

import java.util.ArrayList;

/** Every menu screen, built to the approved mockups (palette #18, layout B, TP-strip focus). */
public final class Menus {
    final ThroneDown td; final Ui ui;
    Menus(ThroneDown td) { this.td = td; this.ui = td.ui; }

    // ------------------------------------------------------------------ modal
    String mTitle, mBody, mCancel, mConfirm; boolean mDanger; Runnable mDo; float mOpen;
    void modal(String title, String body, String cancel, String confirm, boolean danger, Runnable onConfirm) {
        mTitle = title; mBody = body; mCancel = cancel; mConfirm = confirm; mDanger = danger; mDo = onConfirm; mOpen = 0;
        ui.setFocus("m_cancel"); ui.sfx("ui_open"); td.sfx.duck = .7f;
    }
    boolean modalOpen() { return mTitle != null; }
    void closeModal() { mTitle = null; td.sfx.duck = 1; ui.sfx("ui_close"); }
    /** call after a screen drew its widgets with ui.inert = true */
    void drawModal() {
        mOpen = Math.min(1, mOpen + ui.dt / .18f);
        float s = new com.badlogic.gdx.math.Interpolation.SwingOut(1.2f).apply(.92f, 1f, mOpen);
        ui.rect(0, 0, ui.W, ui.H, Theme.BG, .65f * mOpen);
        float w = 800 * s, h = 352 * s, x = ui.W / 2 - w / 2, y = ui.H / 2 - h / 2;
        ui.panel(x, y, w, h, 1);
        ui.text(ui.h2, mTitle.toUpperCase(), x + 48, y + h - 72, Theme.TEXT, 0);
        ui.wrap(ui.body, mBody, x + 48, y + h - 120, w - 96, Theme.MUTED);
        ui.inert = false;
        if (ui.in.back) { closeModal(); return; }
        if (ui.row("m_cancel", mCancel, null, x + w - 48 - 256 - 16 - 256, y + 48, 256, 64, Ui.S_GHOST)) { closeModal(); return; }
        if (ui.row("m_ok", mConfirm, null, x + w - 48 - 256, y + 48, 256, 64, mDanger ? Ui.S_DANGER : Ui.S_HERO)) { Runnable r = mDo; closeModal(); r.run(); }
        if (ui.in.left || ui.in.right) ui.setFocus(ui.focused("m_cancel") ? "m_ok" : "m_cancel");
    }

    // ------------------------------------------------------------------ title (main.png)
    void title() {
        ui.inert = modalOpen();
        float W = ui.W, H = ui.H;
        ui.rect(0, 0, W * .6f, H, Theme.BG, .0f);
        shade();
        float bob = td.save.reduceMotion ? 0 : MathUtils.sin(td.time * 1.3f) * 4;
        float x0 = Theme.MARGIN_X + 16;
        float lx = x0; String[] l1 = {"THR", "O", "NE"};
        for (int i = 0; i < 3; i++) lx += ui.text(ui.logo, l1[i], lx, H - 147 + bob, i == 1 ? Theme.SECONDARY : Theme.TEXT, 0) + (i < 2 ? 12 : 0);
        ui.text(ui.logo, "DOWN", x0, H - 265 + bob, Theme.TEXT, 0);
        ui.text(ui.caption, "A JOURNEY TO THE CENTER OF THE EARTH, STILL SEATED", Theme.MARGIN_X, H - 360, Theme.ACCENT, 0);
        boolean hasRun = Save.hasRun();
        float y = H - 440, x = Theme.MARGIN_X, w = 560;
        if (hasRun) { y -= Theme.HERO_H; if (ui.row("continue", "Continue", td.runSummary(), x, y, w, Theme.HERO_H, Ui.S_HERO)) td.continueGame(); y -= Theme.GAP; }
        y -= hasRun ? Theme.ROW_H : Theme.HERO_H;
        if (ui.row("new", "New Descent", null, x, y, w, hasRun ? Theme.ROW_H : Theme.HERO_H, hasRun ? Ui.S_PLAIN : Ui.S_HERO)) {
            if (hasRun) modal("Start a new descent?", "Your current descent will be flushed. This can't be undone.", "Cancel", "Start Over", true, td::startNewGame);
            else td.startNewGame();
        }
        if (hasRun) { y -= Theme.GAP + Theme.ROW_H; if (ui.row("journal", "Journal", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openJournal(); }
        y -= Theme.GROUP + Theme.ROW_H; if (ui.row("settings", "Settings", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openSettings();
        y -= Theme.GAP + Theme.ROW_H; if (ui.row("credits", "Credits", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.go(ThroneDown.Screen.CREDITS);
        y -= Theme.GROUP + Theme.ROW_H; if (ui.row("quit", "Quit", null, x, y, w, Theme.ROW_H, Ui.S_QUIT)) quitModal();
        if (!modalOpen() && ui.in.back) quitModal();
        // deepest panel
        float pw = 560, ph = 260, px = W - Theme.MARGIN_X - pw, py = 160;
        ui.panel(px, py, pw, ph, .9f);
        ui.text(ui.caption, "DEEPEST SO FAR", px + 32, py + ph - 48, Theme.MUTED, 0);
        ui.text(ui.h2, String.format("%,d M", td.save.deepest), px + 32, py + ph - 100, Theme.TEXT, 0);
        String sub = td.save.wins > 0 ? "Reached the Golden Throne " + td.save.wins + (td.save.wins == 1 ? " time." : " times.") + " Dale still hasn't stood up."
                : "6,371 km to the center. Dale has not stood up once.";
        ui.wrap(ui.body, sub, px + 32, py + ph - 136, pw - 64, Theme.MUTED);
        float f = MathUtils.clamp(td.save.deepest / 5100000f, .02f, 1);
        ui.rect(px + 32, py + 32, pw - 64, 16, Theme.BG); ui.rect(px + 32, py + 32, (pw - 64) * (float) Math.sqrt(f), 16, Theme.SECONDARY);
        ui.rect(Theme.MARGIN_X, Theme.MARGIN_Y, 128, 56, Theme.BG, .85f);
        ui.text(ui.caption, "v0.2.0", Theme.MARGIN_X + 24, Theme.MARGIN_Y + 28, Theme.MUTED, 0, .7f);
        ui.prompts("A", "Enter", "Select", "B", "Esc", "Back");
        if (modalOpen()) drawModal();
    }
    void quitModal() { modal("Quit to desktop?", Save.hasRun() ? "Dale last sat on a camp toilet " + td.sinceSave() + ". Anything since then goes down the drain." : "Dale will wait. He's not going anywhere.", "Cancel", "Quit Game", true, () -> Gdx.app.exit()); }
    void shade() {
        float W = ui.W, H = ui.H;
        int n = 96; float sw = W * .6f / n; for (int i = 0; i < n; i++) { float f = (i + .5f) / n; float a = f < .6f ? .92f - (.92f - .72f) * (f / .6f) : .72f * (1 - (f - .6f) / .4f); ui.rect((float) Math.floor(i * sw), 0, (float) Math.floor((i + 1) * sw) - (float) Math.floor(i * sw), H, Theme.BG, a); }
    }

    // ------------------------------------------------------------------ pause (pause.png)
    void pause() {
        ui.inert = modalOpen();
        Game g = td.game; float W = ui.W, H = ui.H;
        shade();
        ui.text(ui.h1, "PAUSED", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        float x = Theme.MARGIN_X, w = 528, y = H - 240 - Theme.HERO_H;
        if (ui.row("resume", "Resume", null, x, y, w, Theme.HERO_H, Ui.S_HERO)) td.resumeGame();
        y -= Theme.GAP + Theme.ROW_H; if (ui.row("map", "Map", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openMap();
        y -= Theme.GAP + Theme.ROW_H; if (ui.row("journal", "Journal", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openJournal();
        y -= Theme.GAP + Theme.ROW_H; if (ui.row("settings", "Settings", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openSettings();
        y -= Theme.GROUP + Theme.ROW_H; if (ui.row("toilet", "Back to Last Toilet", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN))
            modal("Back to the last toilet?", "Dale walks back to camp. Monsters come back too.", "Cancel", "Go Back", false, td::backToLastToilet);
        y -= Theme.GAP + Theme.ROW_H; if (ui.row("quitmenu", "Quit to Menu", null, x, y, w, Theme.ROW_H, Ui.S_QUIT))
            modal("Quit to the menu?", "Your descent was saved at your last camp " + td.sinceSave() + ". Anything since then is lost.", "Cancel", "Quit to Menu", true, td::quitToTitle);
        if (!modalOpen() && ui.in.back) td.resumeGame();
        float pw = 600, px = W - Theme.MARGIN_X - pw;
        ui.panel(px, H - 240 - 250, pw, 250, .9f);
        ui.text(ui.caption, "OBJECTIVE", px + 32, H - 240 - 48, Theme.MUTED, 0);
        ui.text(ui.h2, td.hud.objective().toUpperCase(), px + 32, H - 240 - 96, Theme.TEXT, 0);
        ui.wrap(ui.body, td.hud.objectiveLong(), px + 32, H - 240 - 128, pw - 64, Theme.MUTED);
        ui.panel(px, H - 568 - 260, pw, 260, .9f);
        ui.text(ui.caption, "THIS DESCENT", px + 32, H - 568 - 48, Theme.MUTED, 0);
        String[][] rows = {{"Depth", String.format("%,d m", g.depthMeters())}, {"Things bonked", "" + g.kills}, {"Weapons broken", "" + g.broken},
                {"Deaths", "" + g.deaths}, {"Time", String.format("%d:%02d", (int) g.time / 60, (int) g.time % 60)}};
        for (int i = 0; i < rows.length; i++) { float ry = H - 568 - 96 - i * 34; ui.text(ui.body, rows[i][0], px + 32, ry, Theme.TEXT, 0); ui.text(ui.body, rows[i][1], px + pw - 32, ry, Theme.TEXT, 2); }
        ui.prompts("A", "Enter", "Select", "B", "Esc", "Resume");
        if (modalOpen()) drawModal();
    }

    // ------------------------------------------------------------------ settings (settings.png)
    int setTab = 1;
    static final String[] PIXEL_NAMES = {"Off (1×)", "Fine (2×)", "Classic (3×)", "Chunky (4×)", "Huge (6×)"}; static final int[] PIXELS = {1, 2, 3, 4, 6};
    static final String[] FPS_NAMES = {"60", "120", "144", "Unlimited"}; static final int[] FPS = {60, 120, 144, 0};
    static final int[] UISCALES = {80, 90, 100, 110, 125, 150};
    String help = "";
    void settings() {
        ui.inert = modalOpen();
        Save s = td.save; float W = ui.W, H = ui.H;
        ui.rect(0, 0, W, H, Theme.BG, .65f);
        ui.text(ui.h1, "SETTINGS", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        setTab = ui.tabs(new String[]{"Game", "Video", "Audio", "Controls", "Access"}, setTab, Theme.MARGIN_X, H - 176 - 56);
        float x = Theme.MARGIN_X, w = 1160; float[] y = {H - 280 - 72};
        help = "";
        int d;
        switch (setTab) {
            case 0:
                if ((d = vrow("diff", "Difficulty", x, y, w, "How hard monsters hit and how tough they are. Changes apply right away.")) != 0) { s.difficulty = (s.difficulty + d + 4) % 4; if (td.game != null) td.game.difficulty = s.difficulty; }
                ui.stepperValue("diff", Game.DIFF_NAMES[s.difficulty], x, y[0] + 80, w);
                if ((d = vrow("sens", "Mouse / stick sensitivity", x, y, w, "How fast the camera turns.")) != 0) s.sensitivity = MathUtils.clamp(s.sensitivity + d * (ui.in.shift ? .01f : .05f), .2f, 3f);
                ui.sliderValue("sens", s.sensitivity / 3f, x, y[0] + 80, w);
                if ((d = vrow("inv", "Invert camera Y", x, y, w, "Flip up and down on the camera.")) != 0) s.invertY = !s.invertY;
                ui.toggleValue("inv", s.invertY, x, y[0] + 80, w);
                if ((d = vrow("nums", "Damage numbers", x, y, w, "Numbers that pop off things you hit.")) != 0) s.damageNumbers = !s.damageNumbers;
                ui.toggleValue("nums", s.damageNumbers, x, y[0] + 80, w);
                if ((d = vrow("cam", "Camera", x, y, w, "Close over-the-shoulder, far chase, or first person. V (or View on a pad) switches in game.")) != 0) s.camMode = (s.camMode + d + 3) % 3;
                ui.stepperValue("cam", ThroneDown.CAM_NAMES[s.camMode].split(" \\(")[0], x, y[0] + 80, w);
                if ((d = vrow("hints", "Tutorial hints", x, y, w, "Short tips the first time something comes up. Turning this on again shows them all again.")) != 0) { s.hints = !s.hints; if (s.hints) s.hintsSeen = 0; }
                ui.toggleValue("hints", s.hints, x, y[0] + 80, w);
                if ((d = vrow("marks", "Objective markers", x, y, w, "On-screen markers for the boss, the way down and your tracked side job.")) != 0) s.markers = !s.markers;
                ui.toggleValue("marks", s.markers, x, y[0] + 80, w);
                break;
            case 1:
                if ((d = vrow("win", "Window mode", x, y, w, "Fullscreen uses your desktop resolution.")) != 0) { s.fullscreen = !s.fullscreen; td.applyVideo(); }
                ui.stepperValue("win", s.fullscreen ? "Fullscreen" : "Windowed", x, y[0] + 80, w);
                int pi = 0; for (int i = 0; i < PIXELS.length; i++) if (PIXELS[i] == s.pixelSize) pi = i;
                if ((d = vrow("pix", "Pixel size", x, y, w, "How big each game pixel is. Bigger is chunkier and faster. Off is for real models.")) != 0) { pi = (pi + d + PIXELS.length) % PIXELS.length; s.pixelSize = PIXELS[pi]; td.pixel.pixelSize = s.pixelSize; }
                ui.stepperValue("pix", PIXEL_NAMES[pi], x, y[0] + 80, w);
                if ((d = vrow("dither", "Dither", x, y, w, "The crunchy colour steps. Off for smooth colour.")) != 0) { s.dither = !s.dither; td.pixel.dither = s.dither; }
                ui.toggleValue("dither", s.dither, x, y[0] + 80, w);
                if ((d = vrow("shake", "Screen shake", x, y, w, "How hard the camera shakes on hits.")) != 0) s.shake = MathUtils.clamp(s.shake + d * (ui.in.shift ? .01f : .05f), 0, 1);
                ui.sliderValue("shake", s.shake, x, y[0] + 80, w);
                if ((d = vrow("vsync", "VSync", x, y, w, "Stops tearing. Turn off for lowest input lag.")) != 0) { s.vsync = !s.vsync; td.applyVideo(); }
                ui.toggleValue("vsync", s.vsync, x, y[0] + 80, w);
                int fi = 0; for (int i = 0; i < FPS.length; i++) if (FPS[i] == s.fpsCap) fi = i;
                if ((d = vrow("fps", "FPS cap", x, y, w, "Frame rate limit.")) != 0) { fi = (fi + d + FPS.length) % FPS.length; s.fpsCap = FPS[fi]; td.applyVideo(); }
                ui.stepperValue("fps", FPS_NAMES[fi], x, y[0] + 80, w);
                int ui0 = 2; for (int i = 0; i < UISCALES.length; i++) if (UISCALES[i] == s.uiScale) ui0 = i;
                if ((d = vrow("uis", "UI scale", x, y, w, "Size of all menus and the HUD.")) != 0) { ui0 = MathUtils.clamp(ui0 + d, 0, UISCALES.length - 1); s.uiScale = UISCALES[ui0]; }
                ui.stepperValue("uis", s.uiScale + "%", x, y[0] + 80, w);
                previewPanel();
                break;
            case 2:
                if ((d = vrow("master", "Master", x, y, w, "Everything.")) != 0) s.master = step(s.master, d);
                ui.sliderValue("master", s.master, x, y[0] + 80, w);
                if ((d = vrow("music", "Music", x, y, w, "The synth loops.")) != 0) s.music = step(s.music, d);
                ui.sliderValue("music", s.music, x, y[0] + 80, w);
                if ((d = vrow("sfx", "Effects", x, y, w, "Bonks, flushes, roars.")) != 0) s.sfx = step(s.sfx, d);
                ui.sliderValue("sfx", s.sfx, x, y[0] + 80, w);
                if ((d = vrow("uivol", "Menu sounds", x, y, w, "Blips and clicks in menus.")) != 0) s.ui = step(s.ui, d);
                ui.sliderValue("uivol", s.ui, x, y[0] + 80, w);
                td.sfx.master = s.master; td.sfx.musicVol = s.music; td.sfx.sfxVol = s.sfx; td.sfx.uiVol = s.ui;
                break;
            case 3: {
                String[][] b = {{"Move / camera", "WASD + mouse", "Left / right stick"}, {"Melee (hold to charge)", "Left mouse", "RB"}, {"Heavy", "Q", "Y"},
                        {"Aim / fire", "Right mouse + left", "LT + RT"}, {"Quick fire", "F", "RT"}, {"Dodge roll", "Ctrl / C", "B"}, {"Jump", "Space", "A"},
                        {"Interact / sit", "E", "X"}, {"Lock on", "Middle mouse / R", "R3"}, {"Backpack wheel", "Hold Tab", "Hold LB"},
                        {"Quick brew: use / next", "Z / G", "D-pad up / right"}, {"Duct tape repair", "X", "D-pad down"}, {"Next ranged weapon", "B", "D-pad left"}, {"Switch camera", "V", "View"}, {"Map / journal", "M / J", "Pause menu"}, {"Pause", "Esc", "Start"}};
                ui.text(ui.caption, "KEYBOARD", x + 620, y[0] + 30, Theme.MUTED, 0); ui.text(ui.caption, "GAMEPAD", x + 920, y[0] + 30, Theme.MUTED, 0);
                for (int i = 0; i < b.length; i++) {
                    float ry = y[0] - i * 38;
                    ui.text(ui.body, b[i][0], x + 32, ry, Theme.TEXT, 0); ui.text(ui.body, b[i][1], x + 620, ry, Theme.MUTED, 0); ui.text(ui.body, b[i][2], x + 920, ry, Theme.MUTED, 0);
                }
                help = "Rebinding comes later. Keyboard and Xbox/PlayStation pads work out of the box.";
                if (vrow("ctrl_dummy", "", -2000, y, 10, help) != 0) {}
                break;
            }
            default:
                if ((d = vrow("taim", "Toggle aim", x, y, w, "Tap aim instead of holding it.")) != 0) s.toggleAim = !s.toggleAim;
                ui.toggleValue("taim", s.toggleAim, x, y[0] + 80, w);
                if ((d = vrow("rmot", "Reduce motion", x, y, w, "No screen shake, freeze frames or menu bobbing.")) != 0) s.reduceMotion = !s.reduceMotion;
                ui.toggleValue("rmot", s.reduceMotion, x, y[0] + 80, w);
                String[] ps = {"Auto", "Keyboard", "Gamepad"};
                if ((d = vrow("prm", "Button prompts", x, y, w, "Which glyphs the prompt bar shows.")) != 0) s.promptStyle = (s.promptStyle + d + 3) % 3;
                ui.stepperValue("prm", ps[s.promptStyle], x, y[0] + 80, w);
        }
        if (ui.in.secondary) { resetTab(s); ui.sfx("ui_toggle"); }
        if (setTab != 3) { ui.rect(Theme.MARGIN_X, 136, W - 2 * Theme.MARGIN_X, 72, Theme.SURFACE, .9f); ui.text(ui.body, help, Theme.MARGIN_X + 32, 172, Theme.MUTED, 0); }
        ui.prompts("<>", "<>", "Change", "Y", "R", "Reset tab", "B", "Esc", "Back");
        if (!modalOpen() && ui.in.back) { s.flush(); td.closeSettings(); }
        if (modalOpen()) drawModal();
    }
    float step(float v, int d) { return MathUtils.clamp(v + d * (ui.in.shift ? .01f : .05f), 0, 1); }
    int vrow(String id, String label, float x, float[] y, float w, String helpText) {
        int d = label.isEmpty() ? 0 : ui.valueRow(id, label, x, y[0], w);
        if (ui.focused(id)) help = helpText;
        y[0] -= 80;
        return d;
    }
    void resetTab(Save s) {
        switch (setTab) {
            case 0: s.difficulty = 1; s.sensitivity = 1; s.invertY = false; s.damageNumbers = true; break;
            case 1: s.pixelSize = 4; s.dither = true; s.shake = .7f; s.uiScale = 100; td.pixel.pixelSize = 4; td.pixel.dither = true; break;
            case 2: s.master = .9f; s.music = .6f; s.sfx = .9f; s.ui = .8f; break;
            case 4: s.toggleAim = false; s.reduceMotion = false; s.promptStyle = 0; break;
        }
    }
    void previewPanel() {
        float pw = 464, ph = 261, px = ui.W - Theme.MARGIN_X - pw, py = ui.H - 280 - ph;
        ui.rect(px - 4, py - 4, pw + 8, ph + 8, Theme.SURFACE);
        if (td.previewRegion != null) { ui.batch.setColor(Color.WHITE); ui.batch.draw(td.previewRegion, px, py, pw, ph); }
        ui.wrap(ui.caption, "Preview at " + PIXEL_NAMES[java.util.Arrays.binarySearch(PIXELS, td.save.pixelSize) < 0 ? 3 : java.util.Arrays.binarySearch(PIXELS, td.save.pixelSize)] + ". Off renders at full resolution for when real models go in.", px, py - 16, pw, Theme.MUTED);
    }

    // ------------------------------------------------------------------ camp (rest + crafting)
    int campTab = 0;
    void camp() {
        Game g = td.game; Player p = g.p; float W = ui.W, H = ui.H;
        ui.inert = false;
        shade();
        Toilet t = g.checkpoint;
        ui.text(ui.h1, t.kind == Game.T_PORTA ? "PORTA CAMP" : "THRONE CAMP", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        String[] tabs = {"Rest", "Brew", "Forge", "Armor", "Reinforce"};
        campTab = ui.tabs(tabs, campTab, Theme.MARGIN_X, H - 176 - 56);
        float x = Theme.MARGIN_X, w = 720, y = H - 280 - Theme.ROW_H;
        ArrayList<Recipe> list = new ArrayList<>();
        Recipe sel = null; Slot selSlot = null; Armor selArmor = null;
        switch (campTab) {
            case 0:
                if (ui.row("leave", "Leave camp", null, x, y, w, Theme.HERO_H, Ui.S_HERO)) td.resumeGame();
                y -= Theme.GAP + Theme.ROW_H; if (ui.row("cmap", "Map", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openMap();
                y -= Theme.GAP + Theme.ROW_H; if (ui.row("cjournal", "Journal", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openJournal();
                y -= Theme.GAP + Theme.ROW_H;
                Brew q = Brew.values()[p.quick];
                if (ui.row("quick", "Quick brew", q.label + " ×" + p.brews[q.ordinal()], x, y, w, Theme.ROW_H, Ui.S_PLAIN)) g.cycleBrew();
                y -= Theme.GAP + Theme.ROW_H; if (ui.row("csettings", "Settings", null, x, y, w, Theme.ROW_H, Ui.S_PLAIN)) td.openSettings();
                float px = W - Theme.MARGIN_X - 680;
                ui.panel(px, H - 280 - 300, 680, 300, .9f);
                ui.text(ui.caption, "RESTED", px + 32, H - 280 - 48, Theme.MUTED, 0);
                ui.text(ui.h2, "SAVED. HEALED.", px + 32, H - 280 - 96, Theme.TEXT, 0);
                ui.wrap(ui.body, "The bidet is full again. Every monster in " + g.layer.label + " got back up, because that's how camps work down here. Craft with what you've gathered, then get back out there.", px + 32, H - 280 - 132, 616, Theme.MUTED);
                break;
            case 1: case 2: {
                for (Recipe r : Items.RECIPES) {
                    boolean want = campTab == 1 ? r.kind == Items.R_BREW : r.kind == Items.R_WEAPON || r.kind == Items.R_AMMO;
                    if (want && g.unlocked(r)) list.add(r);
                }
                sel = recipeList(g, list, x, y, w);
                break;
            }
            case 3: {
                int i = 0; float yy = y;
                for (Armor a : Armor.values()) {
                    Recipe r = null; for (Recipe rr : Items.RECIPES) if (rr.armor == a) r = rr;
                    boolean owned = p.owned[a.ordinal()], wearing = p.armor[a.slot.ordinal()] == a;
                    if (!owned && r == null) continue;
                    if (visible("armor", "ar" + a.ordinal(), i, 10)) {
                        yy = rowY("armor", y, i, 64);
                        String sub = wearing ? "Wearing" : owned ? "Wear" : g.canCraft(r) ? "Craft" : "Need parts";
                        if (ui.row("ar" + a.ordinal(), a.label, sub, x, yy, w, 56, owned || g.canCraft(r) ? Ui.S_PLAIN : Ui.S_DISABLED)) {
                            if (owned) g.wear(a); else g.craft(r);
                        }
                        if (ui.focused("ar" + a.ordinal())) { selArmor = a; sel = owned ? null : r; }
                    }
                    i++;
                }
                scrollTo(i);
                break;
            }
            default: {
                int i = 0; float yy = y;
                for (Slot s : p.pack) {
                    String sub = s.level >= Items.MAX_LEVEL ? "MAX" : "+" + s.level + " → +" + (s.level + 1);
                    if (ui.row("rf" + i, s.w.label + (s.level > 0 ? " +" + s.level : ""), sub, x, yy, w, 56, g.canReinforce(s) ? Ui.S_PLAIN : Ui.S_DISABLED)) g.reinforce(s);
                    if (ui.focused("rf" + i)) selSlot = s;
                    yy -= 64; i++;
                }
                if (p.pack.isEmpty()) ui.text(ui.body, "Nothing to reinforce yet.", x + 32, yy + 32, Theme.MUTED, 0);
            }
        }
        if (campTab > 0) detailPanel(g, sel, selSlot, selArmor);
        pockets(g);
        ui.prompts("A", "Enter", campTab == 0 ? "Select" : "Craft", "LB RB", "Q E", "Tabs", "B", "Esc", "Leave");
        if (ui.in.back) td.resumeGame();
    }
    int scroll;
    void scrollTo(int count) {}
    final com.badlogic.gdx.utils.ObjectIntMap<String> first = new com.badlogic.gdx.utils.ObjectIntMap<>();
    /** is row i of list `key` inside the visible window of `rows`? keeps the focused row in view */
    boolean visible(String key, String id, int i, int rows) {
        int f = first.get(key, 0);
        if (ui.focused(id)) { if (i < f) first.put(key, i); else if (i >= f + rows) first.put(key, i - rows + 1); }
        f = first.get(key, 0);
        if (i < f || i >= f + rows) { ui.skip(id); return false; }
        return true;
    }
    float rowY(String key, float top, int i, float step) { return top - (i - first.get(key, 0)) * step; }
    Recipe recipeList(Game g, ArrayList<Recipe> list, float x, float y, float w) {
        Recipe sel = null; float top = y;
        String key = "rl" + campTab;
        for (int i = 0; i < list.size(); i++) {
            Recipe r = list.get(i);
            if (!visible(key, "rc" + i, i, 11)) continue;
            y = rowY(key, top, i, 58);
            int have = r.kind == Items.R_BREW ? g.p.brews[r.brew.ordinal()] : r.kind == Items.R_AMMO ? g.p.ammo[r.ammo.ordinal()] : -1;
            String sub = r.squares > 0 ? r.squares + " sq" : "";
            if (have >= 0) sub = "have " + have + (sub.isEmpty() ? "" : "  ·  " + sub);
            if (ui.row("rc" + i, r.label(), sub, x, y, w, 52, g.canCraft(r) ? Ui.S_PLAIN : Ui.S_DISABLED)) g.craft(r);
            if (ui.focused("rc" + i)) sel = r;
        }
        if (list.size() > 11) ui.text(ui.caption, (first.get(key, 0) + 1) + "-" + Math.min(list.size(), first.get(key, 0) + 11) + " of " + list.size(), x + 32, top - 11 * 58 + 20, Theme.MUTED, 0);
        return sel;
    }
    void detailPanel(Game g, Recipe r, Slot s, Armor a) {
        float pw = 560, px = ui.W - Theme.MARGIN_X - pw - 0, py = ui.H - 280 - 420;
        ui.panel(px, py, pw, 420, .92f);
        float ty = py + 420 - 48;
        if (s != null) {
            ui.text(ui.caption, "REINFORCE", px + 32, ty, Theme.MUTED, 0);
            ui.text(ui.h2, (s.w.label + (s.level > 0 ? " +" + s.level : "")).toUpperCase(), px + 32, ty - 48, Theme.TEXT, 0);
            ui.wrap(ui.body, "+15% damage per level and a full repair. " + s.w.blurb, px + 32, ty - 84, pw - 64, Theme.MUTED);
            if (s.level < Items.MAX_LEVEL) {
                int to = s.level + 1;
                need(px, ty - 220, "Squares", g.p.squares, Items.reinforceSquares(to));
                need(px, ty - 256, Items.reinforceMat(to).label, g.p.mats[Items.reinforceMat(to).ordinal()], Items.reinforceCount(to));
            }
            return;
        }
        if (r == null && a != null) {
            ui.text(ui.caption, a.slot.name(), px + 32, ty, Theme.MUTED, 0);
            ui.text(ui.h2, a.label.toUpperCase(), px + 32, ty - 48, Theme.TEXT, 0);
            ui.wrap(ui.body, a.def + "% defense. " + a.blurb, px + 32, ty - 84, pw - 64, Theme.MUTED);
            ui.text(ui.body, "Total defense: " + g.defense() + "%", px + 32, py + 40, Theme.ACCENT, 0);
            return;
        }
        if (r == null) { ui.text(ui.body, "Nothing to craft here yet.", px + 32, ty, Theme.MUTED, 0); return; }
        ui.text(ui.caption, r.kind == Items.R_BREW ? "BREW" : r.kind == Items.R_WEAPON ? "WEAPON" : r.kind == Items.R_ARMOR ? "ARMOR" : "AMMO", px + 32, ty, Theme.MUTED, 0);
        ui.text(ui.h2, r.label().toUpperCase(), px + 32, ty - 48, Theme.TEXT, 0);
        float hgt = ui.wrap(ui.body, r.blurb(), px + 32, ty - 84, pw - 64, Theme.MUTED);
        if (r.kind == Items.R_WEAPON) ui.text(ui.caption, r.weapon.melee ? "Damage " + r.weapon.dmg + "   Durability " + r.weapon.durability : "Damage " + r.weapon.dmg + "   Ammo: " + r.weapon.ammo.label, px + 32, ty - 100 - hgt, Theme.TEXT, 0);
        float ny = ty - 170 - hgt;
        ui.text(ui.caption, "NEEDS", px + 32, ny, Theme.MUTED, 0); ny -= 36;
        if (r.squares > 0) { need(px, ny, "Squares", g.p.squares, r.squares); ny -= 36; }
        for (int i = 0; i < r.mats.length; i++) { need(px, ny, r.mats[i].label, g.p.mats[r.mats[i].ordinal()], r.counts[i]); ny -= 36; }
        if (r.kind == Items.R_WEAPON && g.p.pack.size() >= Game.BACKPACK) ui.text(ui.caption, "Backpack is full.", px + 32, py + 32, Theme.DANGER, 0);
    }
    void need(float px, float y, String label, int have, int want) {
        ui.text(ui.body, label, px + 32, y, Theme.TEXT, 0);
        ui.text(ui.body, have + " / " + want, px + 528, y, have >= want ? Theme.SUCCESS : Theme.DANGER, 2);
    }
    void pockets(Game g) {
        float x = ui.W - Theme.MARGIN_X - 560, y = 160, h = 104;
        ui.panel(x, y, 560, h, .9f);
        ui.text(ui.caption, "SQUARES", x + 32, y + h - 32, Theme.MUTED, 0);
        ui.text(ui.h2, String.valueOf(g.p.squares), x + 32, y + 36, Theme.TEXT, 0);
        ui.text(ui.caption, "DEFENSE " + g.defense() + "%", x + 528, y + h - 32, Theme.MUTED, 2);
        ui.text(ui.caption, "Backpack " + g.p.pack.size() + "/" + Game.BACKPACK, x + 528, y + 36, Theme.MUTED, 2);
    }

    // ------------------------------------------------------------------ journal
    int jTab = 0;
    void journal() {
        Game g = td.game; float W = ui.W, H = ui.H;
        ui.inert = false;
        ui.rect(0, 0, W, H, Theme.BG, .8f);
        ui.text(ui.h1, "JOURNAL", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        jTab = ui.tabs(new String[]{"Bestiary", "Materials", "Side Jobs", "Notes"}, jTab, Theme.MARGIN_X, H - 176 - 56);
        float x = Theme.MARGIN_X, w = 640, y = H - 280 - 52;
        String title = null, body = null, extra = null;
        if (g == null) { ui.text(ui.body, "Start a descent to fill the journal.", x + 32, y, Theme.MUTED, 0); }
        else switch (jTab) {
            case 0: {
                int i = 0;
                for (Enemy e : Enemy.values()) {
                    boolean known = g.seen[e.ordinal()] > 0 || g.killed[e.ordinal()] > 0;
                    if (!visible("be", "be" + i, i, 13)) { i++; continue; }
                    y = rowY("be", H - 280 - 52, i, 52);
                    if (ui.row("be" + i, known ? e.label : "???", known ? "×" + g.killed[e.ordinal()] : null, x, y, w, 48, known ? Ui.S_PLAIN : Ui.S_DISABLED)) {}
                    if (ui.focused("be" + i)) { title = known ? e.label : "???"; body = known ? Items.lore(e) : "Haven't met this one yet."; extra = known ? "Health " + e.hp + "   ·   Bonked " + g.killed[e.ordinal()] + "   ·   " + (e.boss() ? "Boss" : layerOf(e)) : null; }
                    i++;
                }
                break;
            }
            case 1: {
                int i = 0;
                for (Mat m : Mat.values()) {
                    boolean known = g.p.matSeen[m.ordinal()];
                    if (!known) continue;
                    if (!visible("ma", "ma" + i, i, 13)) { i++; continue; }
                    y = rowY("ma", H - 280 - 52, i, 52);
                    ui.row("ma" + i, m.label, "×" + g.p.mats[m.ordinal()], x, y, w, 48, Ui.S_PLAIN);
                    if (ui.focused("ma" + i)) { title = m.label; body = m.where; extra = m.kind.equals("herb") ? "Herb. Used for brews." : m.kind.equals("part") ? "Monster part." : m.kind.equals("boss") ? "Boss trophy. Used in the best recipes." : "Junk. Used for weapons, armor and reinforcing."; }
                    i++;
                }
                if (i == 0) ui.text(ui.body, "Pick up herbs, parts and junk to fill this in.", x + 32, y, Theme.MUTED, 0);
                break;
            }
            case 2: {
                int i = 0;
                for (Job j : Job.values()) {
                    int st = g.jobState[j.ordinal()];
                    String sub = st == 2 ? "Done" : st == 1 ? "Open" : "Not found";
                    ui.row("jb" + i, st == 0 ? "???" : j.label, sub, x, y, w, 52, st == 0 ? Ui.S_DISABLED : Ui.S_PLAIN);
                    if (ui.focused("jb" + i)) {
                        title = st == 0 ? "???" : j.label;
                        body = st == 0 ? "Somebody in " + Layer.values()[j.layer].label + " needs help." : j.who + (j.want != null ? " wants " + j.count + " " + j.want.label + " (you have " + g.p.mats[j.want.ordinal()] + ")." : ": find it in the dino nests.");
                        extra = "Reward: " + j.reward;
                    }
                    y -= 58; i++;
                }
                break;
            }
            default: {
                int i = 0;
                for (int n = 0; n < Items.NOTES.length; n++) {
                    if (!g.notes[n]) continue;
                    ui.row("nt" + n, "Entry " + (i + 1), null, x, y, w, 52, Ui.S_PLAIN);
                    if (ui.focused("nt" + n)) { title = "DALE'S DIARY"; body = Items.NOTES[n]; }
                    y -= 58; i++;
                }
                if (i == 0) ui.text(ui.body, "Nothing written yet.", x + 32, y, Theme.MUTED, 0);
            }
        }
        float pw = 680, px = W - Theme.MARGIN_X - pw, py = 200, ph = H - 280 - 200;
        ui.panel(px, py, pw, ph, .92f);
        if (title != null) {
            ui.text(ui.h2, title.toUpperCase(), px + 32, py + ph - 56, Theme.TEXT, 0);
            float hh = ui.wrap(ui.body, body, px + 32, py + ph - 96, pw - 64, Theme.MUTED);
            if (extra != null) ui.wrap(ui.caption, extra, px + 32, py + ph - 120 - hh, pw - 64, Theme.ACCENT);
        }
        ui.prompts("LB RB", "Q E", "Tabs", "B", "Esc", "Back");
        if (ui.in.back) td.closeOverlay();
    }
    static String layerOf(Enemy e) { for (Layer l : Layer.values()) for (Enemy x : l.enemies) if (x == e) return l.label; return "Every layer"; }

    // ------------------------------------------------------------------ map
    void map() {
        Game g = td.game; float W = ui.W, H = ui.H;
        ui.inert = false;
        ui.rect(0, 0, W, H, Theme.BG, .9f);
        ui.text(ui.h1, g.layer.label.toUpperCase(), Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        ui.text(ui.body, String.format("%,d m down", g.depthMeters()), Theme.MARGIN_X, H - 170, Theme.MUTED, 0);
        float size = Math.min(H - 260, 820), mx = W / 2 - size / 2, my = 140;
        ui.rect(mx - 8, my - 8, size + 16, size + 16, Theme.SURFACE);
        td.mapView.draw(ui, g, mx, my, size, td.time);
        float lx = mx + size + 64, ly = my + size - 24;
        String[] names = {"Dale", "Camp toilet (big = last rest)", "Someone to talk to", "Boss", "The way down"};
        Color[] cols = {Theme.SECONDARY, Theme.PRIMARY, Theme.ACCENT, Theme.DANGER, Theme.SECONDARY};
        for (int i = 0; i < names.length; i++) { if (i == 4 && !g.holeOpen) continue; ui.rect(lx, ly - i * 44 - 10, 20, 20, cols[i]); ui.text(ui.body, names[i], lx + 36, ly - i * 44, Theme.TEXT, 0); }
        ui.text(ui.caption, "BIOMES", lx, ly - 250, Theme.MUTED, 0);
        int k = 0;
        for (Biome b : g.terrain.biomes) {
            Color c = new Color((MapView.biomeColor(b) << 8) | 0xff);
            ui.rect(lx, ly - 290 - k * 40 - 10, 20, 20, c); ui.text(ui.body, b.label, lx + 36, ly - 290 - k * 40, Theme.MUTED, 0); k++;
        }
        int seen = 0; for (boolean b : g.mapSeen) if (b) seen++;
        ui.text(ui.caption, "Explored " + (seen * 100 / g.mapSeen.length) + "%", lx, my + 16, Theme.MUTED, 0);
        ui.prompts("B", "Esc / M", "Close");
        if (ui.in.back) td.closeOverlay();
    }

    // ------------------------------------------------------------------ backpack wheel (wheel.png)
    int wheelSel = -1;
    void wheel() {
        Game g = td.game; Player p = g.p; float W = ui.W, H = ui.H;
        ui.inert = false;
        ui.rect(0, 0, W, H, Theme.BG, .35f);
        ui.text(ui.h1, "BACKPACK", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        float cx = W / 2, cy = H / 2, R = 360;
        // ring as a filled circle of rects
        for (int i = -36; i <= 36; i++) { float yy = i * 10f, hw = (float) Math.sqrt(Math.max(0, R * R - yy * yy)); ui.rect(cx - hw, cy + yy - 5, hw * 2, 10, Theme.SURFACE, .88f); }
        // choose with stick / mouse direction
        float dx = td.wheelAimX, dy = td.wheelAimY;
        if (dx * dx + dy * dy > .2f) { int s = Math.round((float) Math.atan2(dx, dy) / (MathUtils.PI2 / 8)); wheelSel = (s + 8) % 8; }
        for (int i = 0; i < 8; i++) {
            float a = i * MathUtils.PI2 / 8, sx = cx + MathUtils.sin(a) * 290, sy = cy + MathUtils.cos(a) * 290;
            Slot s = i < p.pack.size() ? p.pack.get(i) : null;
            boolean on = i == wheelSel;
            float ea = ui.ease("wh" + i, on, .09f, .12f);
            if (ea > .01f) ui.tpStrip(sx - 88, sy - 60, 176, 120, Theme.TEXT, ea);
            Color ic = s == null ? Theme.BG : new Color((weaponColor(s.w) << 8) | 0xff);
            ui.rect(sx - 28, sy - 4, 56, 56, ic);
            boolean eq = s != null && (s == p.melee || s == p.ranged);
            if (eq) ui.rect(sx - 34, sy + 58, 68, 4, Theme.ACCENT);
            ui.text(ui.caption, s == null ? "Empty" : s.w.label + (s.level > 0 ? " +" + s.level : ""), sx, sy - 30, on ? Theme.ON_PRIMARY : s == null ? Theme.MUTED : Theme.TEXT, 1, s == null ? .5f : 1);
        }
        Slot s = wheelSel >= 0 && wheelSel < p.pack.size() ? p.pack.get(wheelSel) : p.melee;
        if (s != null) {
            ui.text(ui.h2, s.w.label.toUpperCase(), cx, cy + 110, Theme.TEXT, 1);
            ui.gl.setText(ui.caption, s.w.blurb, Theme.MUTED, 300, com.badlogic.gdx.utils.Align.center, true);
            ui.caption.draw(ui.batch, ui.gl, cx - 150, cy + 70);
            stat(cx, cy - 40, "Damage", "" + Math.round(s.w.dmg * (1 + .15f * s.level)));
            stat(cx, cy - 76, s.w.melee ? "Speed" : "Ammo", s.w.melee ? (s.w.time < .35f ? "Fast" : s.w.time < .55f ? "Medium" : "Slow") : "" + p.ammo[s.w.ammo.ordinal()]);
            stat(cx, cy - 112, s.w.melee ? "Durability" : "Type", s.w.melee ? s.dur + " / " + s.w.durability : s.w.ammo.label);
        }
        float px = W - Theme.MARGIN_X - 420, ph = 380, py = H - 240 - ph;
        ui.panel(px, py, 420, ph, .9f);
        ui.text(ui.caption, "POCKETS", px + 32, py + ph - 48, Theme.MUTED, 0);
        int r = 0;
        for (Ammo a : Ammo.values()) { if (a == Ammo.NONE || p.ammo[a.ordinal()] == 0) continue; ui.text(ui.body, a.label, px + 32, py + ph - 96 - r * 36, Theme.TEXT, 0); ui.text(ui.body, "" + p.ammo[a.ordinal()], px + 388, py + ph - 96 - r * 36, Theme.TEXT, 2); r++; }
        ui.text(ui.body, "Duct tape", px + 32, py + ph - 96 - r * 36, Theme.TEXT, 0); ui.text(ui.body, "" + p.mats[Mat.DUCT_TAPE.ordinal()], px + 388, py + ph - 96 - r * 36, Theme.TEXT, 2);
        ui.wrap(ui.caption, "Duct tape repairs the weapon in your hand.", px + 32, py + 64, 356, Theme.MUTED);
        ui.prompts("Stick", "Mouse / 1-8", "Choose", "X", "X", "Repair", "LB", "Tab", "Release");
    }
    void stat(float cx, float y, String l, String v) { ui.text(ui.caption, l, cx - 150, y, Theme.MUTED, 0); ui.text(ui.caption, v, cx + 150, y, Theme.TEXT, 2); }
    static int weaponColor(Weapon w) {
        switch (w) { case PLUNGER: case PLUNGER_BOW: case PLUNGER_FLAIL: return 0xE43B44; case FEMUR_CLUB: case EGG_GRENADE: return 0xC0CBDC; case TIKI_TORCH: case MAGMA_SLING: case WYRM_FANG: return 0xF77622;
            case TP_ROLL: case TOILET_SEAT: case TOILET_BRUSH: case PORCELAIN_GREATSWORD: return 0xFFFFFF; case AEROSOL_TORCH: case BIDET_BLASTER: return 0x0099DB; case RAPTOR_CLAW: case TRIKE_LANCE: return 0x63C74D;
            case GOLDEN_PLUNGER: case CROWN_MACE: return 0xFEAE34; case SLINGSHOT: case ROCK_HAMMER: return 0x8B5A2B; default: return 0x5A6988; }
    }

    // ------------------------------------------------------------------ npc dialog
    int line;
    void dialog() {
        Game g = td.game; Npc n = g.talkingTo; float W = ui.W;
        ui.inert = false;
        if (n == null) { td.closeOverlay(); return; }
        Job j = n.job; int st = g.jobState[j.ordinal()];
        String[] lines = j.lines(st == 2 ? 1 : 0);
        float pw = 1200, ph = 300, px = W / 2 - pw / 2, py = 120;
        ui.panel(px, py, pw, ph, .95f);
        ui.text(ui.dispSmall, j.who.toUpperCase(), px + 40, py + ph - 44, Theme.ACCENT, 0);
        int shown = Math.min(line, lines.length - 1);
        ui.wrap(ui.button, lines[shown], px + 40, py + ph - 80, pw - 80, Theme.TEXT);
        if (line < lines.length - 1) {
            if (ui.row("next", "…", null, px + pw - 40 - 160, py + 32, 160, 56, Ui.S_PLAIN)) { line++; ui.sfx("talk"); }
        } else {
            float bx = px + 40;
            if (st == 1 && j.want != null) {
                String give = "Give " + j.count + " " + j.want.label + " (have " + g.p.mats[j.want.ordinal()] + ")";
                if (ui.row("give", give, null, bx, py + 32, 640, 56, g.canTurnIn(j) ? Ui.S_HERO : Ui.S_DISABLED)) { g.turnIn(j); line = 0; }
                bx += 656;
            }
            if (ui.row("bye", "Leave", null, bx, py + 32, 240, 56, Ui.S_PLAIN)) { line = 0; td.closeOverlay(); }
        }
        ui.prompts("A", "Enter", "Next", "B", "Esc", "Leave");
        if (ui.in.back) { line = 0; td.closeOverlay(); }
    }

    // ------------------------------------------------------------------ credits
    void credits() {
        float W = ui.W, H = ui.H;
        ui.inert = false;
        shade();
        ui.text(ui.h1, "CREDITS", Theme.MARGIN_X, H - 112, Theme.TEXT, 0);
        String[] c = {"A game by Sam (saedarm)", "Built with libGDX, gdx-gltf and gdx-controllers", "Fonts: Silkscreen and Pixelify Sans (SIL Open Font License)",
                "Palette: Endesga 32", "Every sound and song synthesized by a Python script", "Inspired by a bathroom floor that held, so far", "", "No toilets were harmed. Several were fought."};
        for (int i = 0; i < c.length; i++) ui.text(ui.button, c[i], Theme.MARGIN_X, H - 260 - i * 56, i == 0 ? Theme.ACCENT : Theme.TEXT, 0);
        if (ui.row("back", "Back", null, Theme.MARGIN_X, 160, 400, Theme.ROW_H, Ui.S_PLAIN) || ui.in.back) td.go(ThroneDown.Screen.TITLE);
        ui.prompts("B", "Esc", "Back");
    }
}
