"""Synthesizes every sound effect and music loop for Throne Down (22050 Hz mono 16-bit WAV).
Placeholders: drop a real file in with the same name to replace any of them.
  python3 tools/make_sfx.py
"""
import pathlib
import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

SR = 22050
ROOT = pathlib.Path(__file__).resolve().parent.parent / "assets"
rng = np.random.default_rng(7)


def t(d): return np.arange(int(SR * d)) / SR
def env(n, a=.005, r=None, curve=3.0):
    x = np.linspace(0, 1, n)
    e = np.minimum(1, x * n / SR / max(a, 1e-4))
    return e * (1 - x) ** curve if r is None else e * np.exp(-x * n / SR / r)
def sine(f, d): ph = 2 * np.pi * np.cumsum(np.broadcast_to(f, t(d).shape)) / SR; return np.sin(ph)
def square(f, d): return np.sign(sine(f, d))
def saw(f, d): ph = np.cumsum(np.broadcast_to(f, t(d).shape)) / SR; return 2 * (ph % 1) - 1
def noise(d): return rng.uniform(-1, 1, int(SR * d))
def lp(x, a): return lfilter([a], [1, a - 1], x)          # one-pole low-pass, a in (0,1]
def hp(x, a): return x - lp(x, a)
def sweep(f0, f1, d, k=1.0): return f0 + (f1 - f0) * np.linspace(0, 1, int(SR * d)) ** k
def mix(*xs):
    n = max(len(x) for x in xs); o = np.zeros(n)
    for x in xs: o[:len(x)] += x
    return o
def cat(*xs): return np.concatenate(xs)
def pad(x, d): return cat(x, np.zeros(int(SR * d)))
def norm(x, peak): m = np.max(np.abs(x)) or 1; return x / m * peak

def vowel(f0, d, formants=((700, 1220, 2600)), vib=0.0, breath=.1):
    """crude voice: buzzy source through three resonators"""
    n = int(SR * d)
    f = np.broadcast_to(f0, (n,)) * (1 + vib * np.sin(2 * np.pi * 5.5 * np.arange(n) / SR))
    src = saw(f, d) * .8 + noise(d) * breath
    out = np.zeros(n)
    for i, fc in enumerate(formants):
        r = .985 - i * .004; th = 2 * np.pi * fc / SR
        out += lfilter([1 - r], [1, -2 * r * np.cos(th), r * r], src) * (1, .6, .35)[i]
    return out

def write(name, x, peak=.5, folder="sfx"):
    x = norm(np.asarray(x, float), peak)
    p = ROOT / folder / f"{name}.wav"; p.parent.mkdir(parents=True, exist_ok=True)
    wavfile.write(p, SR, (x * 32767).astype(np.int16))
    return name


def sfx():
    S = {}
    def s(n, x, peak=.55): S[n] = write(n, x, peak)
    # --- combat
    S["swing_light"] = write("swing_light", hp(lp(noise(.16), .5), .05) * env(int(SR * .16), .04, None, 2), .35)
    S["swing_heavy"] = write("swing_heavy", lp(noise(.32), .25) * env(int(SR * .32), .1, None, 2) + sine(sweep(160, 70, .32), .32) * env(int(SR * .32), .08) * .3, .45)
    s("hit_soft", mix(lp(noise(.1), .3) * env(int(SR * .1), .001, .02), sine(sweep(220, 90, .12), .12) * env(int(SR * .12), .001, .04)), .55)
    s("hit_hard", mix(lp(noise(.2), .2) * env(int(SR * .2), .001, .04), sine(sweep(140, 45, .25), .25) * env(int(SR * .25), .001, .08) * 1.2), .65)
    s("crit", mix(lp(noise(.2), .3) * env(int(SR * .2), .001, .03), square(sweep(1400, 900, .25), .25) * env(int(SR * .25), .001, .07) * .25,
                  sine(sweep(160, 50, .25), .25) * env(int(SR * .25), .001, .08)), .65)
    s("break", mix(hp(noise(.45), .3) * env(int(SR * .45), .001, .08), cat(*[pad(hp(noise(.03), .4) * env(int(SR * .03), .001), .04) for _ in range(5)])), .6)
    s("throw", hp(lp(noise(.22), .4), .08) * env(int(SR * .22), .05, None, 2), .35)
    s("sling", mix(sine(sweep(900, 300, .12), .12) * env(int(SR * .12), .001, .04), hp(noise(.12), .3) * env(int(SR * .12), .001, .02) * .5), .4)
    s("bow", mix(sine(sweep(220, 180, .3), .3) * env(int(SR * .3), .001, .12), lp(noise(.1), .4) * env(int(SR * .1), .001, .02)), .45)
    s("aerosol", lp(hp(noise(.12), .3), .6) * env(int(SR * .12), .01, None, 1), .3)
    s("explode", mix(lp(noise(1.0), .08) * env(int(SR * 1.0), .002, .25), sine(sweep(90, 30, .8), .8) * env(int(SR * .8), .002, .2) * 1.3), .75)
    s("thud", lp(noise(.12), .15) * env(int(SR * .12), .001, .03), .35)
    s("slam", mix(lp(noise(.6), .06) * env(int(SR * .6), .002, .15), sine(sweep(70, 30, .5), .5) * env(int(SR * .5), .002, .15) * 1.3), .7)
    s("spit", mix(lp(noise(.2), .35) * env(int(SR * .2), .005, .05), sine(sweep(500, 200, .15), .15) * env(int(SR * .15), .001, .04) * .5), .45)
    s("sizzle", hp(noise(.4), .5) * env(int(SR * .4), .01, .15) * (1 + .5 * sine(30, .4)), .3)
    s("burn", hp(noise(.3), .4) * env(int(SR * .3), .05, .1), .2)
    # --- Dale
    s("hurt", vowel(sweep(230, 160, .22), .22, (600, 1000, 2400)) * env(int(SR * .22), .01, .09), .55)
    s("death", vowel(sweep(240, 90, 1.1), 1.1, (650, 1080, 2650), vib=.03) * env(int(SR * 1.1), .02, .5), .55)
    s("huh", vowel(sweep(140, 175, .35), .35, (500, 1500, 2500)) * env(int(SR * .35), .03, .15), .5)
    s("scream", vowel(sweep(380, 520, 1.8, .5), 1.8, (800, 1200, 2700), vib=.06, breath=.2) * env(int(SR * 1.8), .05, 1.4), .6)
    s("grunt", vowel(sweep(120, 90, .25), .25, (500, 900, 2300), breath=.3) * env(int(SR * .25), .01, .1), .5)
    s("dodge", mix(lp(noise(.3), .3) * env(int(SR * .3), .05, None, 2), sine(sweep(100, 60, .2), .2) * env(int(SR * .2), .1) * .3), .35)
    s("jump", mix(sine(sweep(200, 420, .14), .14) * env(int(SR * .14), .002, .05) * .6, lp(noise(.1), .3) * env(int(SR * .1), .001, .02)), .35)
    s("land", lp(noise(.15), .12) * env(int(SR * .15), .001, .04), .4)
    s("eat", cat(*[pad(hp(lp(noise(.06), .5), .1) * env(int(SR * .06), .001, .015), .07) for _ in range(4)]), .45)
    s("tape", hp(noise(.5), .2) * env(int(SR * .5), .02, None, .5) * (1 + .6 * square(38, .5)), .35)
    s("equip", mix(square(sweep(500, 700, .06), .06) * env(int(SR * .06), .001, .02) * .4, lp(noise(.06), .4) * env(int(SR * .06), .001, .01)), .3)
    # --- world
    s("pickup", cat(sine(660, .06) * env(int(SR * .06), .002, .03), sine(990, .1) * env(int(SR * .1), .002, .05)), .35)
    s("pickup_weapon", cat(*[square(f, .07) * env(int(SR * .07), .002, .04) for f in (392, 523, 659, 784)]) * .7, .35)
    flush = mix(lp(noise(1.6), .25) * env(int(SR * 1.6), .3, .6), lp(noise(1.6), .06) * env(int(SR * 1.6), .1, .9),
                sine(sweep(400, 120, 1.4), 1.4) * .15 * env(int(SR * 1.4), .2, .5), cat(np.zeros(int(SR * 1.0)), sine(sweep(500, 1200, .5), .5) * env(int(SR * .5), .02, .2) * .3))
    s("flush", flush, .5)
    s("rumble", lp(noise(2.5), .02) * env(int(SR * 2.5), .6, 1.2) * (1 + .5 * sine(7, 2.5)), .7)
    s("crack", mix(*[cat(np.zeros(int(SR * k * .11)), hp(noise(.08), .5) * env(int(SR * .08), .001, .02)) for k in range(8)]), .6)
    s("crash", mix(lp(noise(1.4), .1) * env(int(SR * 1.4), .002, .4), hp(noise(1.0), .3) * env(int(SR * 1.0), .002, .2) * .6,
                   sine(sweep(80, 30, 1), 1) * env(int(SR * 1), .002, .3)), .8)
    s("wind", lp(noise(3), .05) * env(int(SR * 3), 1, None, .6) * (1 + .4 * sine(.7, 3)), .4)
    s("fall_hit", mix(lp(noise(.25), .2) * env(int(SR * .25), .001, .06), vowel(200, .2, (600, 1000, 2400)) * env(int(SR * .2), .01, .08) * .6), .6)
    s("birds", mix(*[cat(np.zeros(int(SR * (.2 + k * .35))), sine(sweep(2400 + k * 300, 3200, .09), .09) * env(int(SR * .09), .005, .03)) for k in range(6)]), .25)
    s("hole_open", mix(lp(noise(2), .03) * env(int(SR * 2), .2, .8), sine(sweep(60, 30, 2), 2) * env(int(SR * 2), .1, .8)), .7)
    s("throne", mix(*[vowel(f, 2.5, (750, 1150, 2800), vib=.02, breath=.03) * env(int(SR * 2.5), .3, 1.5) for f in (262, 330, 392, 523)]), .5)
    s("title_hit", mix(lp(noise(1.5), .08) * env(int(SR * 1.5), .001, .5), sine(55, 1.5) * env(int(SR * 1.5), .001, .6), square(110, 1.5) * env(int(SR * 1.5), .001, .3) * .2), .7)
    # --- monsters
    s("alert", square(sweep(600, 900, .08), .08) * env(int(SR * .08), .001, .03) * .5, .25)
    s("windup", mix(sine(sweep(300, 600, .3), .3) * env(int(SR * .3), .2, None, .5) * .5, lp(noise(.3), .2) * env(int(SR * .3), .2, None, .5) * .3), .3)
    s("windup_big", lp(saw(sweep(60, 110, .6), .6), .2) * env(int(SR * .6), .4, None, .3), .45)
    s("roar", lp(mix(saw(sweep(90, 70, 1.4) * (1 + .08 * sine(11, 1.4)), 1.4), noise(1.4) * .7), .12) * env(int(SR * 1.4), .1, .6), .7)
    s("dino", lp(mix(saw(sweep(180, 120, .5) * (1 + .1 * sine(17, .5)), .5), noise(.5) * .5), .25) * env(int(SR * .5), .02, .2), .55)
    s("screech", mix(saw(sweep(1500, 900, .35), .35), noise(.35) * .4) * env(int(SR * .35), .01, .12) * .7, .35)
    s("squeak", sine(sweep(2200, 3000, .08), .08) * env(int(SR * .08), .002, .03), .3)
    s("mob_die", mix(lp(noise(.35), .2) * env(int(SR * .35), .001, .1), sine(sweep(300, 60, .35), .35) * env(int(SR * .35), .001, .12)), .5)
    s("boss_die", mix(lp(noise(2.5), .05) * env(int(SR * 2.5), .01, .9), lp(saw(sweep(100, 40, 2.5), 2.5), .1) * env(int(SR * 2.5), .01, 1.0)), .8)
    # --- crafting, camps, people
    s("herb", mix(hp(noise(.12), .4) * env(int(SR * .12), .005, .03), sine(sweep(900, 1300, .1), .1) * env(int(SR * .1), .002, .04) * .4), .3)
    s("squares", cat(*[pad(hp(noise(.03), .5) * env(int(SR * .03), .001, .008), .03) for _ in range(3)]), .3)
    s("craft", cat(*[pad(mix(square(sweep(900, 600, .05), .05) * env(int(SR * .05), .001, .02), lp(noise(.06), .3) * env(int(SR * .06), .001, .02)), .09) for _ in range(3)]), .5)
    s("brew", mix(*[cat(np.zeros(int(SR * k * .07)), sine(sweep(300 + k * 40, 700 + k * 60, .08), .08) * env(int(SR * .08), .005, .03)) for k in range(8)]), .35)
    s("gulp", cat(*[pad(lp(sine(sweep(220, 140, .09), .09), .4) * env(int(SR * .09), .01, .04), .06) for _ in range(3)]), .45)
    s("talk", cat(*[vowel(f, .07, (600 + 200 * (i % 3), 1300, 2500)) * env(int(SR * .07), .01, .03) for i, f in enumerate([180, 210, 160, 230, 190, 170])]), .4)
    s("chomp", mix(lp(noise(.25), .3) * env(int(SR * .25), .001, .05), square(sweep(200, 90, .2), .2) * env(int(SR * .2), .001, .06) * .5,
                   cat(np.zeros(int(SR * .12)), hp(noise(.1), .4) * env(int(SR * .1), .001, .02))), .6)
    s("lightning", mix(hp(noise(1.2), .2) * env(int(SR * 1.2), .001, .15), lp(noise(1.2), .03) * env(int(SR * 1.2), .01, .6) * 1.4), .75)
    s("bidet", lp(hp(noise(.08), .2), .5) * env(int(SR * .08), .005, None, 1) * (1 + .4 * sine(60, .08)), .25)
    s("page", hp(lp(noise(.16), .5), .1) * env(int(SR * .16), .01, .05), .3)

    # --- UI (quiet, around -12 dBFS)
    ui = .25
    s("ui_move", sine(1800, .04) * env(int(SR * .04), .001, .012), ui)
    s("ui_select", cat(sine(660, .05) * env(int(SR * .05), .002, .03), sine(990, .07) * env(int(SR * .07), .002, .04)), ui)
    s("ui_back", cat(sine(800, .045) * env(int(SR * .045), .002, .03), sine(560, .055) * env(int(SR * .055), .002, .03)), ui * .8)
    s("ui_error", cat(square(140, .06) * env(int(SR * .06), .002), np.zeros(int(SR * .03)), square(140, .07) * env(int(SR * .07), .002)), ui)
    s("ui_toggle", mix(hp(noise(.02), .4) * env(int(SR * .02), .001), sine(sweep(700, 900, .06), .06) * env(int(SR * .06), .001, .03)), ui)
    s("ui_slider", sine(800, .025) * env(int(SR * .025), .001, .01), ui * .8)
    s("ui_open", hp(lp(noise(.18), .3), .05) * np.linspace(.2, 1, int(SR * .18)) * env(int(SR * .18), .05, None, 1), ui)
    s("ui_close", hp(lp(noise(.18), .3), .05) * np.linspace(1, .2, int(SR * .18)) * env(int(SR * .18), .01, None, 1), ui)
    s("ui_reward", cat(*[sine(f, .1) * env(int(SR * .1), .002, .08) for f in (523, 659, 784, 1047, 1319)]), ui)
    (ROOT / "sfx" / "index.txt").write_text("\n".join(sorted(S.values())) + "\n")
    return len(S)


# ------------------------------------------------------------------ music
NOTE = lambda m: 440 * 2 ** ((m - 69) / 12)

def kick(d=.25): return sine(sweep(120, 40, d, .3), d) * env(int(SR * d), .001, .08)
def snare(d=.2): return mix(hp(noise(d), .3) * env(int(SR * d), .001, .05), sine(190, d) * env(int(SR * d), .001, .03) * .5)
def hat(d=.05): return hp(noise(d), .6) * env(int(SR * d), .001, .012)
def pluck(f, d, kind="sq"):
    w = square(f, d) * .5 + saw(f, d) * .3 if kind == "sq" else sine(f, d) + .3 * sine(f * 2, d)
    return lp(w, .35) * env(int(SR * d), .003, d * .35)
def padnote(f, d): return lp(saw(f, d) + saw(f * 1.006, d), .08) * env(int(SR * d), .3, None, .5)
def bassnote(f, d): return lp(square(f, d) * .6 + sine(f, d), .12) * env(int(SR * d), .005, d * .6)

def song(name, bpm, root, scale, prog, melody_seed, bars=8, drums="rock", lead="sq", padv=.25, leadv=.32, bassv=.5, drumv=.5, swing=0.0):
    beat = 60 / bpm; bar = beat * 4; n = int(SR * bar * bars); out = np.zeros(n + SR)
    r = np.random.default_rng(melody_seed)
    def put(x, at, v):
        i = int(at * SR); x = x[:len(out) - i]; out[i:i + len(x)] += x * v
    for b in range(bars):
        deg = prog[b % len(prog)]
        chord = [root + scale[(deg + k) % 7] + 12 * ((deg + k) // 7) for k in (0, 2, 4)]
        for c in chord: put(padnote(NOTE(c), bar), b * bar, padv / 3)
        for q in range(8):  # eighth-note bass
            if drums == "none" and q % 2: continue
            put(bassnote(NOTE(chord[0] - 24 + (12 if q % 4 == 3 else 0)), beat / 2), b * bar + q * beat / 2, bassv)
        # drums
        for q in range(16):
            at = b * bar + q * beat / 4 + (swing * beat / 4 if q % 2 else 0)
            if drums == "none": break
            if drums == "rock":
                if q % 8 == 0 or q == 10: put(kick(), at, drumv)
                if q % 8 == 4: put(snare(), at, drumv * .8)
                if q % 2 == 0: put(hat(), at, drumv * .35)
            elif drums == "jungle":
                if q in (0, 6, 10): put(kick(), at, drumv)
                if q in (4, 12, 15): put(snare(.12), at, drumv * .6)
                put(hat(.03), at, drumv * .25)
            elif drums == "march":
                if q % 4 == 0: put(kick(.3), at, drumv)
                if q in (4, 12) or (q == 14 and b % 2): put(snare(), at, drumv * .8)
            elif drums == "half":
                if q == 0: put(kick(.4), at, drumv)
                if q == 8: put(snare(.3), at, drumv * .8)
                if q % 4 == 2: put(hat(), at, drumv * .3)
        # lead: wandering line on chord tones + scale steps
        if lead:
            step = r.integers(0, 7)
            for q in range(8):
                if r.random() < .3: continue
                step = int(np.clip(step + r.integers(-2, 3), 0, 9))
                m = root + 12 + scale[step % 7] + 12 * (step // 7)
                dur = beat / 2 * (2 if r.random() < .25 else 1)
                put(pluck(NOTE(m), dur, lead), b * bar + q * beat / 2, leadv)
    out = out[:n]
    # loop-friendly: tiny fades at the seam
    f = int(SR * .01); out[:f] *= np.linspace(0, 1, f); out[-f:] *= np.linspace(1, 0, f)
    write(name, out, .55, "music")

MINOR = [0, 2, 3, 5, 7, 8, 10]; MAJOR = [0, 2, 4, 5, 7, 9, 11]; PHRYG = [0, 1, 3, 5, 7, 8, 10]; DORIAN = [0, 2, 3, 5, 7, 9, 10]; LYD = [0, 2, 4, 6, 7, 9, 11]; MIXO = [0, 2, 4, 5, 7, 9, 10]

def music():
    song("menu",   92,  50, DORIAN, [0, 3, 5, 4], 1, bars=8, drums="half", lead="sine")
    song("intro",  80,  57, MAJOR,  [0, 4, 5, 3], 2, bars=4, drums="none", lead="sine", padv=.35)          # cheery suburban morning
    song("fall",  150,  45, PHRYG,  [0, 1, 0, 6], 3, bars=8, drums="rock", lead="sq", drumv=.6)
    song("crust", 104,  47, MINOR,  [0, 5, 3, 4], 4, bars=8, drums="half", lead="sq")
    song("lagoon",112,  52, DORIAN, [0, 3, 0, 4], 5, bars=8, drums="jungle", lead="sine", swing=.3)
    song("mantle",124,  40, PHRYG,  [0, 1, 5, 4], 6, bars=8, drums="march", lead="sq", drumv=.6)
    song("core",   96,  54, LYD,    [0, 1, 4, 2], 7, bars=8, drums="half", lead="sine", padv=.35)
    song("boss",  160,  45, MINOR,  [0, 5, 6, 4], 8, bars=8, drums="rock", lead="sq", drumv=.7, leadv=.36)
    song("ending", 84,  48, MAJOR,  [0, 5, 3, 4], 9, bars=8, drums="half", lead="sine", padv=.4)
    song("cart",  168,  43, MIXO,   [0, 6, 3, 0], 10, bars=8, drums="rock", lead="sq", drumv=.65)       # rattling mine-cart surf rock
    song("raft",  132,  50, MINOR,  [0, 5, 6, 4], 11, bars=8, drums="march", lead="sine", padv=.35)
    song("camp",   72,  53, MAJOR,  [0, 3, 4, 0], 12, bars=8, drums="none", lead="sine", padv=.35, bassv=.3) # fireside


if __name__ == "__main__":
    n = sfx(); music()
    print(f"{n} sounds + 12 music loops written to {ROOT}")
