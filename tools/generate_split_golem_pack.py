#!/usr/bin/env python3
"""Generate the illustrated Split Golem sprite strips for Pocket Familiar."""
from __future__ import annotations
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import math

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
SIZE, SCALE = 200, 3
INK = (28, 37, 43, 255)
STONE = (83, 103, 111, 255)
MID = (119, 145, 151, 255)
LIT = (174, 195, 192, 255)
PALE = (213, 222, 209, 255)
DARK = (42, 57, 65, 255)
GLOW = (78, 246, 211, 255)
GOLD = (190, 151, 83, 255)

def poly(d, pts, fill, outline=INK, w=3):
    pts = [(int(x*SCALE), int(y*SCALE)) for x,y in pts]
    d.polygon(pts, fill=fill)
    if outline:
        d.line(pts+[pts[0]], fill=outline, width=w*SCALE, joint="curve")

def line(d, pts, fill, w=1):
    d.line([(int(x*SCALE),int(y*SCALE)) for x,y in pts], fill=fill, width=max(1,w*SCALE), joint="curve")

def ellipse(d, box, fill, outline=None, w=1):
    b=tuple(int(v*SCALE) for v in box)
    d.ellipse(b, fill=fill, outline=outline, width=w*SCALE if outline else 1)

def rounded(d, box, r, fill, outline=INK, w=3):
    d.rounded_rectangle(tuple(int(v*SCALE) for v in box), radius=r*SCALE,
                        fill=fill, outline=outline, width=w*SCALE if outline else 1)

def draw(frame: int, action: str) -> Image.Image:
    im=Image.new("RGBA",(SIZE*SCALE,SIZE*SCALE),(0,0,0,0))
    d=ImageDraw.Draw(im)
    phase=frame*math.tau/4
    bob=round(math.sin(phase)*(2 if action in ("idle","happy") else 1))
    stride=math.sin(phase) if action in ("walk","run") else 0
    jump=round(math.sin(frame*math.pi/3)*8) if action=="jump" else 0
    dy=bob-jump+(4 if action=="fall" else 0)
    # Grounding shadow and a few drifting motes.
    ellipse(d,(43,174,157,187),(14,24,30,65))
    for x,y,r in ((43,77,1.5),(157,64,1),(151,143,1.2)):
        ellipse(d,(x-r,y-r,x+r,y+r),(78,246,211,95))
    # Legs: broad, articulated greaves with angular feet.
    for x,sgn in ((78,1),(119,-1)):
        sh=round(stride*(8 if action=="run" else 5))*sgn
        poly(d,[(x-10,137+dy+sh),(x+8,137+dy+sh),(x+12,164+dy+sh),(x+7,171+dy+sh),(x-12,168+dy+sh),(x-14,159+dy+sh)],DARK)
        poly(d,[(x-8,141+dy+sh),(x+6,141+dy+sh),(x+8,161+dy+sh),(x-9,162+dy+sh)],MID)
        line(d,[(x-5,145+dy+sh),(x-2,155+dy+sh),(x+3,158+dy+sh)],LIT,2)
        poly(d,[(x-14,163+dy+sh),(x+10,163+dy+sh),(x+17,173+dy+sh),(x+12,178+dy+sh),(x-15,177+dy+sh),(x-19,171+dy+sh)],STONE)
        line(d,[(x-10,169+dy+sh),(x+8,169+dy+sh)],LIT,1)
        ellipse(d,(x-3,151+dy+sh,x+2,156+dy+sh),GLOW)
    # Left arm, shoulder layered like a carved pauldron.
    poly(d,[(51,91+dy),(67,85+dy),(77,100+dy),(70,128+dy),(57,137+dy),(46,124+dy)],DARK)
    poly(d,[(53,94+dy),(67,91+dy),(72,104+dy),(65,124+dy),(55,128+dy),(49,117+dy)],MID)
    line(d,[(54,101+dy),(64,107+dy),(59,119+dy)],LIT,2)
    # Torso silhouette and overlapping breastplate.
    poly(d,[(70,83+dy),(88,75+dy),(119,77+dy),(137,91+dy),(133,137+dy),(119,151+dy),(79,148+dy),(64,132+dy)],DARK,w=4)
    poly(d,[(72,86+dy),(91,81+dy),(116,82+dy),(131,94+dy),(127,131+dy),(115,143+dy),(82,141+dy),(70,128+dy)],STONE)
    poly(d,[(76,91+dy),(94,84+dy),(116,87+dy),(126,98+dy),(118,112+dy),(83,111+dy)],LIT,w=2)
    poly(d,[(81,112+dy),(119,112+dy),(124,132+dy),(112,140+dy),(84,137+dy),(74,127+dy)],MID,w=2)
    # Central ancient rune, set into a dark inset.
    poly(d,[(100,105+dy),(116,119+dy),(100,136+dy),(84,119+dy)],DARK,w=2)
    line(d,[(100,110+dy),(100,130+dy)],GLOW,2)
    line(d,[(91,119+dy),(100,112+dy),(109,119+dy),(100,127+dy),(91,119+dy)],GLOW,2)
    ellipse(d,(96,115+dy,104,123+dy),(78,246,211,85))
    # Right shoulder is the detachable component in the signature move.
    if action=="special":
        a=frame*math.pi/2
        ax=151+math.cos(a)*7
        ay=98+math.sin(a)*9+dy
        ellipse(d,(ax-19,ay-19,ax+19,ay+19),(78,246,211,38))
        poly(d,[(ax-9,ay-13),(ax+8,ay-11),(ax+13,ay+4),(ax+5,ay+14),(ax-11,ay+10),(ax-15,ay-2)],LIT)
        poly(d,[(ax-6,ay+9),(ax+8,ay+7),(ax+12,ay+27),(ax-5,ay+31),(ax-12,ay+21)],MID)
        line(d,[(135,92+dy),(128,99+dy),(137,105+dy)],GLOW,2)
        ellipse(d,(125,91+dy,132,98+dy),GLOW)
    else:
        poly(d,[(126,87+dy),(145,88+dy),(155,103+dy),(150,126+dy),(137,137+dy),(126,124+dy)],DARK)
        poly(d,[(130,91+dy),(144,93+dy),(150,105+dy),(145,122+dy),(136,128+dy),(129,118+dy)],MID)
        poly(d,[(134,96+dy),(146,101+dy),(143,113+dy),(133,110+dy)],LIT,w=2)
        line(d,[(139,114+dy),(145,121+dy)],GOLD,2)
    # Head: crowned basalt helm with broken, asymmetrical crest.
    hy=35+dy
    poly(d,[(67,55+hy-35),(78,39+hy-35),(91,43+hy-35),(101,30+hy-35),(111,42+hy-35),(127,39+hy-35),(137,57+hy-35),(132,82+hy-35),(118,94+hy-35),(82,92+hy-35),(66,76+hy-35)],DARK,w=4)
    # Above expression simplifies to a 68x65 helm anchored at y=35.
    poly(d,[(68,53+dy),(78,38+dy),(91,43+dy),(101,29+dy),(111,42+dy),(126,39+dy),(137,56+dy),(132,78+dy),(118,91+dy),(82,90+dy),(66,75+dy)],MID,w=3)
    poly(d,[(73,55+dy),(83,45+dy),(97,48+dy),(103,39+dy),(112,49+dy),(126,47+dy),(132,60+dy),(126,69+dy),(79,69+dy)],LIT,w=2)
    # Brow ridge and glowing eyes.
    poly(d,[(77,63+dy),(94,59+dy),(100,65+dy),(107,59+dy),(127,64+dy),(122,72+dy),(106,70+dy),(100,75+dy),(93,70+dy),(80,73+dy)],STONE,w=2)
    for ex in (88,113):
        rounded(d,(ex-5,67+dy,ex+5,77+dy),4,DARK,outline=None)
        ellipse(d,(ex-2,69+dy,ex+2,75+dy),GLOW)
        ellipse(d,(ex-1,69+dy,ex+0.5,71+dy),PALE)
    # Mouth vent and cheek runes.
    line(d,[(96,82+dy),(100,85+dy),(104,82+dy)],INK,2)
    line(d,[(75,76+dy),(81,81+dy),(78,85+dy)],GOLD,1)
    line(d,[(125,77+dy),(119,82+dy),(122,86+dy)],GOLD,1)
    # Crown rune and fine fracture lines.
    line(d,[(101,34+dy),(101,45+dy),(96,50+dy)],GLOW,2)
    line(d,[(70,59+dy),(77,64+dy),(74,71+dy)],DARK,1)
    line(d,[(129,54+dy),(123,59+dy),(127,65+dy)],DARK,1)
    # Shoulder and torso engraved trim.
    line(d,[(71,119+dy),(77,126+dy),(75,133+dy)],GOLD,1)
    line(d,[(128,117+dy),(122,126+dy),(125,133+dy)],GOLD,1)
    # Upscale antialiasing, retaining crisp transparent edges.
    return im.resize((SIZE,SIZE),Image.Resampling.LANCZOS)

def generate(destination: Path=DEST):
    destination.mkdir(parents=True,exist_ok=True)
    specs={"idle":(4,300),"walk":(4,145),"run":(4,110),"jump_land":(4,135),
           "special":(4,180),"happy":(4,220),"sleep":(2,850)}
    for name,(count,_) in specs.items():
        action="jump" if name=="jump_land" else name
        frames=[draw(i,action) for i in range(count)]
        strip=Image.new("RGBA",(SIZE*count,SIZE),(0,0,0,0))
        for i,frame in enumerate(frames): strip.alpha_composite(frame,(i*SIZE,0))
        strip.save(destination/f"split_golem_anim_{name}.png",optimize=True)
    draw(0,"idle").save(destination/"split_golem_preview.png",optimize=True)
    print("SUCCESS: generated 7 illustrated Split Golem animation strips and idle portrait.")

if __name__=="__main__": generate()
