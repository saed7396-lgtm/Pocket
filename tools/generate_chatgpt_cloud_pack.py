#!/usr/bin/env python3
"""Reproducibly generate the ChatGPT Cloud SpecialCharacter sprite pack."""
from __future__ import annotations
import io, json, math
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "docs/art/source-packs/special/ChatGPTCloud.zip"
SCALE = 2
W = H = 200
ANIMATIONS = [
    ("idle",8,7,True),("idle_variation",4,5,True),("walk",8,10,True),("run",8,13,True),
    ("jump",6,9,False),("fall",4,8,True),("land",4,10,False),("sleep",8,3,True),
    ("wake_up",6,7,False),("happy",8,9,False),("shy",6,6,False),("curious",6,6,True),
    ("confused",6,6,False),("surprise",6,10,False),("laugh",8,10,False),("angry",6,8,False),
    ("wave",8,8,False),("interact",6,8,False),("special_ability",8,9,False),("dance",8,9,True),
    ("play",8,10,True),("eat",6,5,False),("groom",6,6,False),("sad",6,5,True),
    ("climb",6,8,True),("ceiling_crawl",6,8,True),("bounce",6,10,False),("pet",6,7,False),
    ("tickle",6,11,False),("music_groove",6,8,True),
]
assert len(ANIMATIONS) == 30 and sum(x[1] for x in ANIMATIONS) == 194
GRADIENT = Image.new("RGBA",(W*SCALE,H*SCALE))
gd = ImageDraw.Draw(GRADIENT)
for yy in range(H*SCALE):
    f=yy/(H*SCALE-1)
    c=tuple(round(a*(1-f)+b*f) for a,b in zip((255,255,255),(205,221,255)))
    gd.line((0,yy,W*SCALE,yy),fill=(*c,255))

def frame(action,t,index,count):
    z=SCALE; size=(W*z,H*z); canvas=Image.new("RGBA",size,(0,0,0,0))
    d=ImageDraw.Draw(canvas)
    p=2*math.pi*t; wave=math.sin(p); bounce=(1-math.cos(p))/2
    y=0.; sx=sy=1.; al=ar=fl=fr=0.; gx=gy=0.
    eyes="open"; mouth="smile"; blush=False; sparkle=False
    if action in ("idle","idle_variation"):
        y=-2*bounce; sx=1+.012*wave; sy=1-.01*wave; al,ar=-3*wave,3*wave
        if action=="idle_variation": gx=3*wave; eyes="blink" if index==2 else "open"
    elif action in ("walk","run","climb","ceiling_crawl"):
        speed=1.7 if action=="run" else 1.
        al,ar=16*math.sin(p*speed),-16*math.sin(p*speed)
        fl,fr=8*math.sin(p*speed),-8*math.sin(p*speed); y=-2*abs(math.sin(p*speed))
        if action=="run": sx,sy=1-.025*abs(wave),1+.04*abs(wave)
        if action=="climb": al,ar=18*wave,-18*wave; gy=-3
        if action=="ceiling_crawl": al,ar=-18*wave,18*wave; y=2*wave
    elif action=="jump":
        y=-17*math.sin(math.pi*t); sx,sy=1-.045*math.sin(math.pi*t),1+.075*math.sin(math.pi*t)
        al=ar=-22*math.sin(math.pi*t); fl,fr=-6,6; eyes="happy" if t>.35 else "open"
    elif action=="fall":
        y=7*bounce; sx,sy=1+.025*bounce,1-.04*bounce; al,ar=-26*wave,26*wave; eyes="wide"; mouth="o"
    elif action=="land":
        q=math.sin(math.pi*t); y=7*q; sx,sy=1+.11*q,1-.14*q; eyes="blink" if .25<t<.8 else "open"
    elif action=="sleep": y=1.5*wave; eyes="closed"; mouth="tiny"
    elif action=="wake_up":
        eyes="closed" if t<.25 else ("blink" if t<.48 else "open")
        y=-3*math.sin(math.pi*t); mouth="tiny" if t<.5 else "smile"
    elif action in ("happy","laugh","tickle"):
        y=-5*bounce; sx,sy=1+.025*wave,1-.02*wave; eyes="happy"
        mouth="open" if action!="happy" else "smile"; blush=True; al,ar=-18*wave,18*wave
        if action=="tickle": sx,sy=1+.04*wave,1-.04*wave
    elif action=="shy": gx,gy=9*abs(wave),5; eyes="side"; blush=True; al=ar=13
    elif action=="curious": gx,gy=5*wave,-2; eyes="curious"; mouth="tiny"; ar=-12
    elif action=="confused": gx=4*wave; eyes="uneven"; mouth="wavy"; ar=-10
    elif action=="surprise": eyes="wide"; mouth="o"; sx,sy=1-.04*bounce,1+.06*bounce; al=ar=-22
    elif action=="angry": eyes="angry"; mouth="flat"; sx,sy=1.02,.98; al,ar=9,-9
    elif action=="wave": ar=-55+8*wave; al=5; eyes="happy" if index%4==3 else "open"
    elif action in ("interact","pet"):
        al,ar=-20+4*wave,-20-4*wave
        eyes="happy" if action=="pet" and index in (3,4) else "open"; blush=action=="pet"
    elif action=="special_ability":
        y=-4*bounce; sx,sy=1-.03*bounce,1+.04*bounce; al=ar=-35*bounce; eyes="wide"; sparkle=True
    elif action in ("dance","music_groove"):
        y=-5*abs(wave); sx=1+.025*wave; al,ar=26*wave,-26*wave; fl,fr=5*wave,-5*wave
        eyes="happy" if index%4==2 else "open"; blush=True
    elif action=="play":
        y=-8*bounce; sx,sy=1+.035*wave,1-.035*wave; al,ar=-25*wave,25*wave
        eyes="happy" if index%3==0 else "open"
    elif action=="eat": mouth="o" if index%2 else "open"; eyes="happy"; ar=-12
    elif action=="groom": ar=-32; eyes="closed" if index%3==1 else "open"; blush=True
    elif action=="sad": eyes="sad"; mouth="frown"; y=3*bounce
    elif action=="bounce":
        q=math.sin(math.pi*t); y=-13*bounce+6*q; sx,sy=1+.10*q,1-.12*q
        eyes="wide" if t<.5 else "happy"; al=ar=-18

    def oval(x,yy,rx,ry):
        return ((x-rx)*z,(yy-ry)*z,(x+rx)*z,(yy+ry)*z)
    def rect(x1,y1,x2,y2):
        return (x1*z,y1*z,x2*z,y2*z)

    # Tiny puff arms and feet sit behind the cloud body.
    for side in (-1,1):
        arm=al if side==-1 else ar
        ax=100+side*82; ay=132+y*.65+arm*.45
        if side==1 and action=="wave": ay-=22
        if action=="interact": ax=100+side*45; ay-=5
        d.ellipse(oval(ax,ay,10,8),fill=(224,237,255,255),outline=(117,157,226,210),width=2*z)
        d.ellipse(oval(ax-2,ay-2,3,2),fill=(255,255,255,210))
        fx=100+side*25+(fl if side==-1 else fr)
        d.ellipse(oval(fx,179+y*.45,13,10),fill=(226,238,255,255),outline=(124,158,221,210),width=2*z)

    mask=Image.new("L",size,0); md=ImageDraw.Draw(mask)
    def cloud_oval(box): md.ellipse(tuple(int(v*z) for v in box),fill=255)
    cloud_oval((31,73+y,169,169+y)); cloud_oval((48,50+y,103,119+y))
    cloud_oval((91,34+y,145,111+y)); cloud_oval((124,58+y,176,126+y))
    cloud_oval((22,91+y,75,147+y)); cloud_oval((43,126+y,91,176+y))
    cloud_oval((111,126+y,160,176+y))
    if sx!=1 or sy!=1:
        b=mask.getbbox(); crop=mask.crop(b)
        nw,nh=max(1,int(crop.width*sx)),max(1,int(crop.height*sy))
        crop=crop.resize((nw,nh),Image.Resampling.LANCZOS)
        moved=Image.new("L",size,0)
        moved.paste(crop,(int((size[0]-nw)/2),max(0,min(size[1]-nh,int(105*z+(b[1]-105*z)*sy)))))
        mask=moved

    shadow=Image.new("RGBA",size,(69,104,180,0))
    shadow.putalpha(mask.filter(ImageFilter.GaussianBlur(5*z)).point(lambda a:int(a*.28)))
    canvas.alpha_composite(shadow,(0,3*z))
    k=9*z if (9*z)%2 else 9*z+1
    border=mask.filter(ImageFilter.MaxFilter(k))
    outline=Image.new("RGBA",size,(106,145,224,0)); outline.putalpha(border)
    canvas.alpha_composite(outline)
    grad=GRADIENT.copy(); grad.putalpha(mask); canvas.alpha_composite(grad)

    shine=Image.new("RGBA",size,(0,0,0,0)); sd=ImageDraw.Draw(shine)
    sd.ellipse(oval(60,69+y,25,8),fill=(255,255,255,175))
    sd.ellipse(oval(142,84+y,11,5),fill=(255,255,255,100))
    shine.putalpha(Image.composite(shine.getchannel("A"),Image.new("L",size,0),mask))
    canvas.alpha_composite(shine)

    d=ImageDraw.Draw(canvas)
    ey=108+y+gy
    for idx,ex in enumerate((78+gx,122+gx)):
        ew,eh=8.,12.
        if eyes in ("closed","happy"):
            d.arc(rect(ex-ew,ey-4,ex+ew,ey+5),195,345,fill=(29,38,74,255),width=3*z); continue
        if eyes=="blink" and index%3==1:
            d.line((int((ex-7)*z),int(ey*z),int((ex+7)*z),int(ey*z)),fill=(29,38,74,255),width=3*z); continue
        if eyes=="angry": eh=8.5
        if eyes=="sad": eh=9.5
        if eyes=="wide": ew,eh=8.5,14.
        if eyes=="uneven" and idx==1: eh=8.
        if eyes=="curious" and idx==1: eh=13.5
        d.ellipse(rect(ex-ew,ey-eh,ex+ew,ey+eh),fill=(22,30,60,255))
        d.ellipse(oval(ex-.85,ey-eh+5.75,2.35,2.25),fill=(255,255,255,255))
        d.ellipse(oval(ex+3.5,ey+eh-4.5,1.5,1.5),fill=(99,145,218,220))
        if eyes=="sad": d.arc(rect(ex-8,ey-10,ex+8,ey+8),15,155,fill=(80,105,159,210),width=2*z)
    if blush:
        d.ellipse(oval(58,124+y,8,4),fill=(255,166,190,85))
        d.ellipse(oval(142,124+y,8,4),fill=(255,166,190,85))
    my=132+y
    if mouth=="o": d.ellipse(oval(100,my,4.2,5.5),fill=(37,43,74,255))
    elif mouth=="tiny": d.arc(rect(96,128+y,104,136+y),15,160,fill=(37,43,74,255),width=2*z)
    elif mouth=="flat": d.line((94*z,my*z,106*z,my*z),fill=(37,43,74,255),width=2*z)
    elif mouth=="wavy": d.arc(rect(95,129+y,105,136+y),185,350,fill=(37,43,74,255),width=2*z)
    elif mouth=="frown": d.arc(rect(94,135+y,106,144+y),205,335,fill=(37,43,74,255),width=2*z)
    elif mouth=="open": d.ellipse(rect(95,128+y,105,140+y),fill=(37,43,74,255))
    else: d.arc(rect(92,126+y,108,140+y),15,165,fill=(37,43,74,255),width=3*z)
    if sparkle:
        for x,yy,r in ((35,73,5),(165,79,4),(42,145,3),(158,145,4)):
            xx,yy,rr=x*z,(yy+y)*z,r*z
            d.line((xx-rr,yy,xx+rr,yy),fill=(126,166,255,220),width=2*z)
            d.line((xx,yy-rr,xx,yy+rr),fill=(126,166,255,220),width=2*z)
    return canvas.resize((W,H),Image.Resampling.LANCZOS)

def generate_pack():
    OUTPUT.parent.mkdir(parents=True,exist_ok=True)
    manifest={
        "category":"SpecialCharacter","character_name":"chatgpt_cloud","display_name":"ChatGPT Cloud",
        "description":"A curious, affectionate cloud familiar with playful expressions and soft floating movement.",
        "frame_width":200,"frame_height":200,"animations":{},"supported_categories":[],
        "avatar_source":{"type":"animation","animation":"idle","frame":0},
        "personality":{"idle_behavior_weights":{"idle":5,"idle_variation":2}},
        "music_performance_style":"playful",
        "music_animation_order":["dance","music_groove","happy","wave","play"],
        "music_animation_roles":{"dance":"GROOVE","music_groove":"GROOVE","happy":"ACCENT","wave":"PLAYFUL","play":"PLAYFUL"},
        "behaviors":{"autonomous_high_jump":False},
    }
    with ZipFile(OUTPUT,"w",ZIP_DEFLATED,compresslevel=9) as archive:
        for name,count,fps,loop in ANIMATIONS:
            strip=Image.new("RGBA",(W*count,H),(0,0,0,0))
            for i in range(count): strip.alpha_composite(frame(name,i/count,i,count),(i*W,0))
            buffer=io.BytesIO(); strip.save(buffer,format="PNG",optimize=False,compress_level=6)
            archive.writestr(name+".png",buffer.getvalue())
            manifest["animations"][name]={"file":name+".png","frame_count":count,
                "frame_width":200,"frame_height":200,"fps":fps,"loop":loop}
            manifest["supported_categories"].append(name)
        archive.writestr("manifest.json",json.dumps(manifest,indent=2,ensure_ascii=False)+"\n")
    return OUTPUT

if __name__=="__main__":
    result=generate_pack()
    print(f"Generated {result} ({result.stat().st_size} bytes)")
