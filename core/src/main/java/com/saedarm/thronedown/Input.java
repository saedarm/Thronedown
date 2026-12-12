package com.saedarm.thronedown;

/** One tick of player intent. Keyboard/mouse, gamepad and the bot all fill this same struct. */
public final class Input {
    // presses: latched until the next tick reads them
    public static final int ATTACK = 1, HEAVY = 2, FIRE = 4, DODGE = 8, JUMP = 16, INTERACT = 32, LOCK = 64, NEXT_MELEE = 128,
            NEXT_RANGED = 256, REPAIR = 512, EAT = 1024, NEXT_BREW = 2048;
    public float moveX, moveZ;        // -1..1, relative to camYaw (x = strafe right, z = forward)
    public float camYaw;              // radians, direction the camera looks along the ground
    public float aimPitch;            // radians, for ranged shots (+ up)
    public boolean aiming, sprint, attackHeld, faceCamera;
    public int presses;
    public int selectMelee = -1, selectRanged = -1;   // backpack picks (wheel), -1 = none

    public boolean pressed(int bit) { return (presses & bit) != 0; }
    public void clearPresses() { presses = 0; selectMelee = -1; selectRanged = -1; }
}
