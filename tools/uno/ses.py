"""TVuno seslerini üretir: python3 tools/uno/ses.py. Kenney'nin CC0 kayıtları (tools/uno/kenney) + kendi sentezimiz."""
import numpy as np, subprocess, glob
SR=44100; R=np.random.default_rng(5); OUT='app/src/main/assets/uno/ses/'
T=lambda s: np.arange(int(SR*s))/SR
def bp(x,lo,hi):
    f=np.fft.rfft(x); q=np.fft.rfftfreq(len(x),1/SR); return np.fft.irfft(f/(1+(lo/np.maximum(q,1))**4)/(1+(q/hi)**4),len(x))
def mix(s,*p):
    b=np.zeros(int(SR*s))
    for x,at,g in p: i=int(at*SR); n=min(len(x),len(b)-i); b[i:i+n]+=x[:n]*g
    return b
def rev(x,s=.5,w=.2):
    ir=bp(R.standard_normal(int(SR*s))*np.exp(-T(s)/(s/5)),300,7000); ir/=np.sqrt((ir**2).sum()); n=len(x)+len(ir); y=np.fft.irfft(np.fft.rfft(x,n)*np.fft.rfft(ir,n),n); y=w*y; y[:len(x)]+=x; return y
def ken(n):
    r=subprocess.run(['ffmpeg','-loglevel','error','-i',f'tools/uno/kenney/{n}.ogg','-ac','1','-ar',str(SR),'-f','f32le','-'],capture_output=True,check=True).stdout; x=np.frombuffer(r,np.float32).astype(float); return x/np.abs(x).max()
def save(n,x,peak=.9,kb=56):
    x=x/np.abs(x).max()*peak; f=int(.02*SR); x[-f:]*=np.linspace(1,0,f)
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','f32le','-ar',str(SR),'-ac','1','-i','-','-c:a','libmp3lame','-b:a',f'{kb}k','-write_xing','0',OUT+n+'.mp3'],input=x.astype(np.float32).tobytes(),check=True)
def osc(f,vib=0,vr=7): t=np.arange(len(f))/SR; return 2*np.pi*np.cumsum(f*(1+vib*np.sin(2*np.pi*vr*t)))/SR
def whistle(f,vib=.012): p=osc(f,vib); n=len(f); return (np.sin(p)+.12*np.sin(2*p)+.04*R.standard_normal(n))*np.minimum(1,np.arange(n)/(.02*SR))*np.minimum(1,(n-np.arange(n))/(.05*SR))
def pluck(m,s=.5): t=T(s); f=440*2**((m-69)/12); return sum(a*np.sin(2*np.pi*f*k*t)*np.exp(-t/(s*d)) for k,a,d in [(1,1,.3),(2,.35,.18),(4,.3,.08),(9.2,.08,.03)])*np.minimum(1,t/.003)
def brass(m,s):
    t=T(s); p=osc(np.full(len(t),440*2**((m-69)/12)),.004,5.5); return sum(np.sin(k*p)/k**1.15 for k in range(1,10))*np.minimum(1,t/.02)*np.minimum(1,(s-t)/.08)
def whoosh(s,c,w,lo=500,hi=6000):
    t=T(s); x=R.standard_normal(len(t)); a=bp(x,lo,hi*.45); b=bp(x,lo*2.5,hi); k=np.clip(t/s,0,1); return (a*k+b*(1-k))*np.exp(-((t-c)/w)**2)
def clap(s,n):
    p=[]
    for a in R.uniform(0,s*.9,n): t=T(.05); p.append((bp(R.standard_normal(len(t)),R.uniform(700,1200),R.uniform(2200,4500))*np.exp(-t/.009),a,R.uniform(.3,1)*np.sin(np.pi*min(1,.12+a/s))**.7))
    return mix(s,*p)
def boom(s=1.5):
    t=T(s); sub=np.sin(osc(38+95*np.exp(-t/.07)))*np.exp(-t/.33); n=bp(R.standard_normal(len(t)),40,1400)*np.exp(-t/.28); cr=bp(R.standard_normal(len(t)),900,9000)*np.exp(-t/.05); return np.tanh(1.8*(sub*1.2+n*.8+cr*.6))
# Kart uçar ve masaya konar; üç çeşit, hep aynı duyulmasın
for i,k in enumerate(['placement-a','placement-b','placement-c']): t=T(.05); save(f'ucus{i+1}',mix(.62,(whoosh(.4,.2+.02*i,.09,600+150*i,7000+900*i),0,1.),(ken(k),.36,.75),(bp(R.standard_normal(len(t)),1500,8000)*np.exp(-t/.006),.37,.5)))
t=T(.16); save('cek',mix(.2,(bp(R.standard_normal(len(t)),1200,9000)*np.sin(np.pi*t/.16)**2*(1+.5*np.sin(2*np.pi*70*t)),0,1.),(bp(R.standard_normal(int(.03*SR)),1500,7000)*np.exp(-T(.03)/.005),.13,.9)),.6)
# Bomba: önce kısa düşme ıslığı, sonra patlama ve dökülen parçalar
fall=whistle(np.linspace(1900,520,int(.42*SR)),.004)*np.linspace(.3,1,int(.42*SR)); save('bomba',rev(mix(2.1,(fall,0,.3),(boom(),.42,1.),(ken('enemy_destroy'),.42,.55),(ken('break'),.6,.3)),.8,.22),.98,72)
save('patla',rev(mix(1.1,(boom(1.0),0,1.),(ken('enemy_destroy'),0,.6)),.5,.18),.95,64)
# Paraşüt: kayarak inen ıslık ve bez hışırtısı
n=int(1.5*SR); k=np.linspace(0,1,n); fl=bp(R.standard_normal(n),250,1800)*(.5+.5*np.sin(2*np.pi*13*k*1.5))*np.sin(np.pi*k)**.6; save('parasut',rev(mix(1.9,(whistle(1750*2**(-1.7*k),.02),0,.8),(fl,0,.35),(ken('placement-b'),1.5,.8)),.5,.2))
# Yay: pas ve boş atış
t=T(.75); save('yay',mix(.8,(np.sin(osc(230+190*np.exp(-t/.25)*np.sin(2*np.pi*(9+7*t)*t)+60*t))*np.exp(-t/.26),0,1.),(ken('jump_a'),0,.45)))
# Yön: yukarı aşağı ıslık
k=np.linspace(0,1,int(.7*SR)); save('yon',rev(mix(.8,(whistle(700+900*np.sin(np.pi*k)**1.3),0,.9),(ken('weapon_change'),.05,.4)),.35,.15))
save('renk',rev(mix(1.2,*[(pluck(m,.6),i*.055,.7+.04*i) for i,m in enumerate([72,76,79,84,88,91,96])],(ken('coin'),.4,.35)),.7,.3))
save('sira',rev(mix(.9,(pluck(76,.5),0,.9),(pluck(83,.7),.13,1.),(pluck(88,.6),.26,.6)),.4,.18))
save('tek',rev(mix(1.1,*[(pluck(m,.35),i*.1,1.) for i,m in enumerate([84,84,88,91])],(brass(72,.3),.42,.35),(brass(76,.3),.42,.35)),.5,.2))
save('degis',mix(.95,(whoosh(.45,.2,.1,500,6000),0,.8),(whoosh(.45,.22,.1,900,9000),.3,.9),(whistle(np.linspace(600,1300,int(.25*SR))),.08,.35),(whistle(np.linspace(1300,600,int(.25*SR))),.42,.35)))
def wah(m,s,vib): t=T(s); x=brass(m,s) if not vib else sum(np.sin(q*osc(440*2**((m-69)/12)*(1-.06*t/s),.02,6))/q for q in range(1,9))*np.minimum(1,t/.03)*np.minimum(1,(s-t)/.15); f=.5+.5*np.sin(2*np.pi*t/s*1-np.pi/2); return bp(x,100,900)*(1-f)+bp(x,300,3000)*f
save('eyvah',rev(mix(1.75,(wah(62,.3,0),0,1.),(wah(61,.3,0),.32,1.),(wah(60,.3,0),.64,1.),(wah(59,.75,1),.96,1.1)),.4,.15),.8)
t=T(1.5); save('karanlik',rev(mix(1.7,*[(np.sin(osc(np.linspace(f,f*1.06,len(t)),.02,5))*np.sin(np.pi*t/1.5),0,.5) for f in (110,131,156,185,370)],(whoosh(1.2,.8,.3,300,4000),0,.6)),.8,.3),.8)
A=[(m,at,s) for at,s,ms in [(0,.13,[67,72]),(.14,.13,[67,72]),(.28,.13,[72,76]),(.42,.36,[76,79,84]),(.84,.2,[74,79,83]),(1.06,1.15,[72,76,79,84,60])] for m in ms]
save('kazan',rev(mix(3.0,*[(brass(m,s),at,.4) for m,at,s in A],*[(pluck(m+12,.5),1.06+.07*i,.5) for i,m in enumerate([72,76,79,84,88,91])],(boom(.5),1.06,.3),(clap(2.0,170),.95,.55)),.8,.2),.92,72)
save('basla',rev(mix(1.1,*[(ken(['placement-a','placement-b','placement-c'][i%3]),i*.07,.7) for i in range(9)],*[(pluck(m,.4),.62+.09*i,.6) for i,m in enumerate([72,79,84])]),.4,.15))
