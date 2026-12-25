"""Uygulama simgesi ve Android TV afişi (özgün çizim)."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
R='app/src/main/res/'; F=R+'font/fredoka_bold.ttf'
def sh(c,f): return tuple(int(v*f) if f<1 else int(v+(255-v)*(f-1)) for v in c)
def ball(sz,col,txt,fs=.62):
    S=sz*4; im=Image.new('RGBA',(S,S)); d=ImageDraw.Draw(im); N=60
    for i in range(N):
        k=i/N; r=S/2*(1-k); cx=S/2-S*.13*k; cy=S/2-S*.16*k
        d.ellipse([cx-r,cy-r,cx+r,cy+r],fill=sh(col,.62+.85*k)+(255,))
    r=S*.32; d.ellipse([S/2-r,S/2-r,S/2+r,S/2+r],fill=(255,255,255,255),outline=sh(col,.7)+(255,),width=int(S*.025))
    f=ImageFont.truetype(F,int(S*fs*.7)); d.text((S/2,S/2),txt,font=f,fill=(36,27,75,255),anchor='mm')
    g=Image.new('RGBA',(S,S)); ImageDraw.Draw(g).ellipse([S*.22,S*.05,S*.6,S*.24],fill=(255,255,255,150)); im.alpha_composite(g)
    return im.resize((sz,sz),Image.LANCZOS)
def bg(w,h):
    im=Image.new('RGBA',(w,h)); p=im.load()
    for y in range(h):
        for x in range(w):
            k=y/h; q=max(0,1-((x-w*.15)**2+(y-h*.1)**2)**.5/(w*.6)); s=max(0,1-((x-w*.9)**2+(y-h)**2)**.5/(w*.6))
            p[x,y]=(min(255,int(27-18*k+110*q)),min(255,int(20-13*k+10*q+80*s)),min(255,int(100-60*k+100*q+110*s)),255)
    return im
C=[(255,82,82),(255,214,0),(29,211,197),(124,92,255),(255,92,158),(255,152,0),(76,217,100)]
b=bg(320,180)
for i,ch in enumerate('TV'): b.alpha_composite(ball(66,C[i*3],ch),(92+i*70,14+(4 if i else 0)))
for i,ch in enumerate('OYUNLARI'): b.alpha_composite(ball(40,C[(i+1)%7],ch),(2+i*39+(1 if i else 0),106+(6 if i%2 else -4)))
b.convert('RGB').save(R+'drawable-xhdpi/tv_banner.png')
fg=Image.new('RGBA',(432,432)); fg.alpha_composite(ball(150,C[2],'7'),(96,108)); fg.alpha_composite(ball(196,C[0],'90'),(150,150)); fg.save(R+'mipmap-xxxhdpi/ic_fore.png')
ic=bg(432,432); ic.alpha_composite(fg); m=Image.new('L',(432,432)); ImageDraw.Draw(m).rounded_rectangle([66,66,366,366],60,fill=255)
ic.putalpha(m); ic.crop((66,66,366,366)).resize((192,192),Image.LANCZOS).save(R+'mipmap-xxxhdpi/ic_launcher.png')
