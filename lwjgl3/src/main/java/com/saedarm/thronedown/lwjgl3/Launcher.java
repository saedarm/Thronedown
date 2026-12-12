package com.saedarm.thronedown.lwjgl3;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.saedarm.thronedown.Sim;
import com.saedarm.thronedown.ThroneDown;

/** Desktop entry. Flags: --solo --autoplay --skipintro --layer N --intro-at S --shot file.png S --screen title --sim N --fullscreen */
public class Launcher {
    public static void main(String[] args) {
        for (int i = 0; i < args.length; i++) if (args[i].equals("--sim")) { Sim.main(new String[]{i + 1 < args.length ? args[i + 1] : "20"}); return; }
        ThroneDown.args = args;
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Throne Down");
        c.setHdpiMode(HdpiMode.Pixels);
        c.setForegroundFPS(144);
        c.useVsync(true);
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, 0);
        boolean full = false;
        for (String a : args) if (a.equals("--fullscreen")) full = true;
        if (full) { Graphics.DisplayMode dm = Lwjgl3ApplicationConfiguration.getDisplayMode(); c.setFullscreenMode(dm); }
        else c.setWindowedMode(1280, 720);
        String size = System.getProperty("size");
        if (size != null) { String[] wh = size.split("x"); c.setWindowedMode(Integer.parseInt(wh[0]), Integer.parseInt(wh[1])); }
        new Lwjgl3Application(new ThroneDown(), c);
    }
}
