#!/usr/bin/env python3
"""Generate the deterministic Split Golem sprite strips used by the regular runtime."""
from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import math

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
SIZE = 200
SCALE = 3

def rounded(draw, box, radius, fill, outline=(48, 57, 66, 255), width=3):
    draw.rounded_rectangle(tuple(int(v) for v in box), radius=radius, fill=fill, outline=outline, width=width)

def polygon(draw, points, fill, outline=(48, 57, 66, 255), width=3):
    pts = [(int(x), int(y)) for x, y in points]
    draw.polygon(pts, fill=fill)
    draw.line(pts + [pts[0]], fill=outline, width=width, joint="curve")

def draw_golem(frame: int, action: str) -> Image.Image:
    im = Image.new("RGBA", (SIZE*SCALE, SIZE*SCALE), (0,0,0,0))
    d = ImageDraw.Draw(im)
    phase = frame / 3 * math.tau
    bob = int(round(math.sin(phase) * (2 if action in ("idle", "happy") else 1)))
    stride = math.sin(phase) if action in ("walk", "run") else 0
    jump = int(round(math.sin(frame/3*math.pi) * 8)) if action == "jump" else 0
    fall = 5 if action == "fall" else 0
    dy = bob - jump + fall
    stone = (117, 132, 139, 255)
    light = (166, 180, 181, 255)
    shade = (75, 91, 101, 255)
    teal = (65, 235, 210, 255)
    dark = (34, 47, 55, 255)
    # Ground shadow is deliberately soft and stays inside every cell.
    d.ellipse((48*SCALE, 174*SCALE, 152*SCALE, 186*SCALE), fill=(25,35,40,48))
    # Legs with simple jointed stone plates.
    leg_shift = int(stride * (8 if action == "run" else 5))
    for x, shift in ((78, leg_shift), (116, -leg_shift)):
        rounded(d, ((x-10)*SCALE, (139+dy+shift)*SCALE, (x+10)*SCALE, (170+dy+shift)*SCALE), 7*SCALE, shade)
        rounded(d, ((x-13)*SCALE, (163+dy+shift)*SCALE, (x+13)*SCALE, (174+dy+shift)*SCALE), 5*SCALE, stone)
        d.line(((x-4)*SCALE,(145+dy+shift)*SCALE,(x+2)*SCALE,(155+dy+shift)*SCALE), fill=light, width=2*SCALE)
    # Left arm remains attached; shoulder and elbow seams sell the stone construction.
    rounded(d, (48*SCALE,(91+dy)*SCALE,69*SCALE,(132+dy)*SCALE), 8*SCALE, shade)
    rounded(d, (43*SCALE,(122+dy)*SCALE,66*SCALE,(143+dy)*SCALE), 7*SCALE, stone)
    # Main torso, layered stone plates and teal rune.
    rounded(d, (62*SCALE,(82+dy)*SCALE,138*SCALE,(148+dy)*SCALE), 17*SCALE, stone, width=4*SCALE)
    polygon(d, [(70*SCALE,(91+dy)*SCALE),(100*SCALE,(84+dy)*SCALE),(130*SCALE,(94+dy)*SCALE),(126*SCALE,(111+dy)*SCALE),(75*SCALE,(112+dy)*SCALE)], light, width=2*SCALE)
    d.line(((100*SCALE,(111+dy)*SCALE),(92*SCALE,(124+dy)*SCALE),(101*SCALE,(132+dy)*SCALE),(111*SCALE,(123+dy)*SCALE)), fill=teal, width=3*SCALE)
    # Right shoulder/arm detaches only in the signature animation.
    detached = action == "special"
    if detached:
        orbit = frame * math.pi/2
        ax = 150 + int(math.cos(orbit)*5)
        ay = 101 + int(math.sin(orbit)*7) + dy
        d.ellipse(((ax-12)*SCALE,(ay-12)*SCALE,(ax+12)*SCALE,(ay+12)*SCALE), fill=(65,235,210,45))
        rounded(d, ((ax-9)*SCALE,(ay-9)*SCALE,(ax+9)*SCALE,(ay+9)*SCALE), 6*SCALE, light)
        rounded(d, ((ax-7)*SCALE,(ay+5)*SCALE,(ax+8)*SCALE,(ay+29)*SCALE), 6*SCALE, stone)
        d.arc((124*SCALE,76*SCALE,177*SCALE,145*SCALE), 205, 330, fill=teal, width=2*SCALE)
        d.ellipse((132*SCALE,101*SCALE,137*SCALE,106*SCALE), fill=teal)
    else:
        shoulder_y = 89 + dy + (2 if action == "happy" and frame % 2 else 0)
        rounded(d, (131*SCALE,shoulder_y*SCALE,153*SCALE,(shoulder_y+24)*SCALE), 9*SCALE, light)
        rounded(d, (137*SCALE,(shoulder_y+19)*SCALE,155*SCALE,(shoulder_y+49)*SCALE), 7*SCALE, stone)
        rounded(d, (134*SCALE,(shoulder_y+42)*SCALE,158*SCALE,(shoulder_y+57)*SCALE), 6*SCALE, shade)
        d.line((143*SCALE,(shoulder_y+7)*SCALE,150*SCALE,(shoulder_y+15)*SCALE), fill=dark, width=2*SCALE)
    # Head: squat carved boulder with glowing eyes and expressive brow.
    head_y = 39 + dy
    rounded(d, (66*SCALE,head_y*SCALE,134*SCALE,(head_y+55)*SCALE), 17*SCALE, light, width=4*SCALE)
    polygon(d, [(72*SCALE,(head_y+12)*SCALE),(86*SCALE,(head_y+2)*SCALE),(119*SCALE,(head_y+7)*SCALE),(130*SCALE,(head_y+21)*SCALE),(125*SCALE,(head_y+27)*SCALE),(76*SCALE,(head_y+26)*SCALE)], stone, width=2*SCALE)
    eye_y = head_y + 31
    blink = action == "sleep" or (action == "idle" and frame == 3)
    for ex in (86, 113):
        if blink:
            d.line(((ex-5)*SCALE,eye_y*SCALE,(ex+5)*SCALE,eye_y*SCALE), fill=dark, width=3*SCALE)
        else:
            d.ellipse(((ex-5)*SCALE,(eye_y-6)*SCALE,(ex+5)*SCALE,(eye_y+6)*SCALE), fill=dark)
            d.ellipse(((ex-2)*SCALE,(eye_y-4)*SCALE,(ex+2)*SCALE,(eye_y+1)*SCALE), fill=teal)
    mouth_y = head_y + 43
    d.arc((93*SCALE,(mouth_y-3)*SCALE,108*SCALE,(mouth_y+5)*SCALE), 5, 175, fill=dark, width=2*SCALE)
    # Small stone chips and cheek plates make the silhouette readable at phone scale.
    d.ellipse((70*SCALE,(head_y+30)*SCALE,76*SCALE,(head_y+36)*SCALE), fill=shade)
    d.ellipse((124*SCALE,(head_y+36)*SCALE,129*SCALE,(head_y+41)*SCALE), fill=shade)
    # Detachment seam glows briefly in the special action.
    if detached:
        d.line((137*SCALE,92*SCALE,130*SCALE,100*SCALE), fill=teal, width=3*SCALE)
    im = im.resize((SIZE,SIZE), Image.Resampling.LANCZOS)
    return im

def generate(destination: Path = DEST):
    destination.mkdir(parents=True, exist_ok=True)
    specs = {
        "idle": (4, 300), "walk": (4, 145), "run": (4, 110),
        "jump_land": (4, 135), "special": (4, 180), "happy": (4, 220), "sleep": (2, 850),
    }
    for name, (count, _) in specs.items():
        frames = []
        action = "jump" if name == "jump_land" else name
        for i in range(count):
            frames.append(draw_golem(i if count > 1 else 0, action))
        strip = Image.new("RGBA", (SIZE*count, SIZE), (0,0,0,0))
        for i, frame in enumerate(frames):
            strip.alpha_composite(frame, (i*SIZE, 0))
        strip.save(destination / f"split_golem_anim_{name}.png", optimize=True)
    draw_golem(0, "idle").save(destination / "split_golem_preview.png", optimize=True)
    print("SUCCESS: generated 7 Split Golem animation strips and its idle portrait.")

def main():
    generate()

if __name__ == "__main__":
    main()
