"""Stand-in pixel scenes for the menu mockups (480x270, scaled 4x in the HTML).
Replace with real --shot screenshots once the game renders.
  python3 mockups/make_scene.py
"""
import random
from PIL import Image, ImageDraw

W, H = 480, 270
BG = (24, 20, 37)
ROCK1, ROCK2, ROCK3 = (38, 43, 68), (58, 68, 102), (90, 105, 136)
LAVA, LAVA2, GLOW = (247, 118, 34), (228, 59, 68), (254, 231, 97)
MOSS, MUSH, MUSH2 = (62, 137, 72), (181, 80, 136), (232, 183, 150)
PORC, PORC2, BLUE = (255, 255, 255), (192, 203, 220), (0, 153, 219)
SKIN, ROBE = (232, 183, 150), (181, 80, 136)


def gradient(d, top, bot):
    for y in range(H):
        t = y / H
        d.line([(0, y), (W, y)], fill=tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)))


def stalactites(d, rnd, col, n, maxlen):
    for _ in range(n):
        x = rnd.randint(0, W); w = rnd.randint(4, 14); l = rnd.randint(8, maxlen)
        d.polygon([(x - w, 0), (x + w, 0), (x, l)], fill=col)


def toilet(d, x, y, tilt=0):
    # tank, seat, bowl, base: chunky pixels
    d.rectangle([x - 6, y - 16, x + 6, y - 6], fill=PORC)          # tank
    d.rectangle([x - 6, y - 16, x + 6, y - 15], fill=PORC2)
    d.rectangle([x - 2, y - 18, x + 2, y - 17], fill=PORC2)        # lid knob
    d.rectangle([x - 9, y - 6, x + 9, y - 3], fill=PORC)           # seat
    d.rectangle([x - 7, y - 3, x + 7, y + 3], fill=PORC2)          # bowl
    d.rectangle([x - 4, y + 3, x + 4, y + 7], fill=PORC)           # base


def dale_on_toilet(d, x, y):
    toilet(d, x, y)
    d.rectangle([x - 4, y - 14, x + 4, y - 5], fill=ROBE)          # torso (bathrobe)
    d.rectangle([x - 3, y - 20, x + 3, y - 14], fill=SKIN)         # head
    d.rectangle([x - 3, y - 21, x + 3, y - 20], fill=(77, 53, 40))  # hair
    d.rectangle([x - 9, y - 22, x - 6, y - 12], fill=SKIN)         # arm up, flailing
    d.rectangle([x + 6, y - 12, x + 12, y - 9], fill=(255, 255, 255))  # newspaper
    d.rectangle([x - 5, y - 4, x + 5, y - 1], fill=(38, 92, 66))   # pants at ankles


def raptor(d, x, y, col=(62, 137, 72)):
    d.rectangle([x, y - 8, x + 14, y - 3], fill=col)               # body
    d.rectangle([x + 12, y - 13, x + 20, y - 8], fill=col)         # neck/head
    d.rectangle([x + 18, y - 11, x + 22, y - 9], fill=col)
    d.point((x + 17, y - 12), fill=GLOW)
    d.rectangle([x - 10, y - 7, x, y - 5], fill=col)               # tail
    d.rectangle([x + 3, y - 3, x + 5, y + 3], fill=col)            # legs
    d.rectangle([x + 9, y - 3, x + 11, y + 3], fill=col)


def mushroom(d, x, y, s):
    d.rectangle([x - s // 6, y - s, x + s // 6, y], fill=MUSH2)
    d.ellipse([x - s // 2, y - s - s // 3, x + s // 2, y - s + s // 6], fill=MUSH)
    for i in range(3):
        d.rectangle([x - s // 4 + i * s // 5, y - s - s // 5, x - s // 4 + i * s // 5 + 1, y - s - s // 5 + 1], fill=PORC)


def menu_scene():
    rnd = random.Random(7)
    im = Image.new("RGB", (W, H), BG); d = ImageDraw.Draw(im)
    gradient(d, (30, 26, 48), (40, 22, 30))
    # light shaft from the sinkhole above
    for i in range(70):
        a = 1 - i / 70
        c = tuple(int(BG[k] + (v - BG[k]) * 0.22 * a) for k, v in enumerate((192, 203, 220)))
        d.polygon([(318 - 20 - i, 0), (318 + 20 + i, 0), (330 + 30 + i * 2, H), (330 - 30 - i * 2, H)], fill=c) if i % 6 == 0 else None
    d.polygon([(296, 0), (340, 0), (372, H), (290, H)], fill=(52, 54, 82))
    # far rock walls
    for x in range(0, W, 6):
        h1 = 60 + int(40 * abs(((x * 7) % 97) / 97 - .5))
        d.rectangle([x, H - h1 - 30, x + 6, H], fill=ROCK1)
    stalactites(d, rnd, ROCK1, 26, 50)
    stalactites(d, rnd, ROCK2, 12, 36)
    # lava river
    d.rectangle([0, H - 26, W, H], fill=LAVA2)
    for x in range(0, W, 3):
        y = H - 24 + int(3 * ((x * 13) % 7) / 7)
        d.rectangle([x, y, x + 2, y + 2], fill=LAVA)
    for x in range(0, W, 17):
        d.rectangle([x, H - 22, x + 3, H - 21], fill=GLOW)
    # ledge foreground left & right
    d.polygon([(0, H - 70), (120, H - 58), (160, H - 34), (0, H - 34)], fill=ROCK2)
    d.polygon([(380, H - 50), (480, H - 80), (480, H - 34), (360, H - 34)], fill=ROCK2)
    mushroom(d, 420, H - 70, 34); mushroom(d, 452, H - 74, 22)
    raptor(d, 395, H - 78 + 4)
    # falling debris + toilet
    for _ in range(40):
        x = rnd.randint(290, 380); y = rnd.randint(0, 200); s = rnd.choice([1, 1, 2, 3])
        d.rectangle([x, y, x + s, y + s], fill=rnd.choice([ROCK3, ROCK2, PORC2]))
    dale_on_toilet(d, 332, 120)
    for k in range(4):  # speed lines
        d.line([(320 + k * 7, 70 - k * 3), (320 + k * 7, 92 - k * 3)], fill=PORC2)
    return im


def game_scene():
    rnd = random.Random(3)
    im = Image.new("RGB", (W, H), BG); d = ImageDraw.Draw(im)
    gradient(d, (22, 26, 44), (34, 46, 52))
    stalactites(d, rnd, ROCK1, 30, 60)
    # glowing ceiling crystals
    for _ in range(18):
        x, y = rnd.randint(0, W), rnd.randint(4, 40)
        d.rectangle([x, y, x + 1, y + 1], fill=(44, 232, 245))
    # far hills
    for x in range(0, W, 4):
        h1 = 70 + int(30 * ((x * 31) % 53) / 53)
        d.rectangle([x, H - h1 - 40, x + 4, H], fill=ROCK1)
    # ground plane with checker
    for y in range(H - 110, H, 2):
        t = (y - (H - 110)) / 110
        c = tuple(int(a + (b - a) * t) for a, b in zip((38, 60, 54), (62, 100, 72)))
        d.rectangle([0, y, W, y + 2], fill=c)
    for i in range(60):
        x = rnd.randint(0, W); y = rnd.randint(H - 100, H)
        d.rectangle([x, y, x + 2, y + 1], fill=(99, 199, 77))
    mushroom(d, 70, H - 90, 60); mushroom(d, 130, H - 100, 36); mushroom(d, 400, H - 100, 48)
    # enemies
    raptor(d, 290, H - 92); raptor(d, 330, H - 98, (38, 92, 66))
    # dale from behind (third person) holding plunger
    x, y = 220, H - 30
    d.rectangle([x - 12, y - 36, x + 12, y - 4], fill=ROBE)
    d.rectangle([x - 8, y - 50, x + 8, y - 36], fill=(77, 53, 40))
    d.rectangle([x - 12, y - 4, x - 4, y + 12], fill=SKIN)
    d.rectangle([x + 4, y - 4, x + 12, y + 12], fill=SKIN)
    d.rectangle([x - 14, y + 4, x + 14, y + 8], fill=(38, 92, 66))  # pants at ankles
    d.rectangle([x + 12, y - 40, x + 15, y - 8], fill=(133, 76, 48))  # plunger stick
    d.rectangle([x + 8, y - 46, x + 19, y - 40], fill=LAVA2)          # cup
    return im


if __name__ == "__main__":
    import pathlib
    here = pathlib.Path(__file__).parent
    menu_scene().save(here / "scene_menu.png")
    game_scene().save(here / "scene_game.png")
    print("ok")
