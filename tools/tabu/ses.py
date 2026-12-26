"""TabuTV'nin kendi efektleri: python3 tools/tabu/ses.py. Hepsi sıfırdan sentez; öteki efektler TVuno'nunkilerle ortaktır."""
import numpy as np, subprocess
SR=44100; R=np.random.default_rng(8); OUT='app/src/main/assets/tabu/ses/'
T=lambda s: np.arange(int(SR*s))/SR
def bp(x,lo,hi): f=np.fft.rfft(x); q=np.fft.rfftfreq(len(x),1/SR); return np.fft.irfft(f/(1+(lo/np.maximum(q,1))**4)/(1+(q/hi)**4),len(x))
def mix(s,*p):
    b=np.zeros(int(SR*s))
    for x,at,g in p: i=int(at*SR); n=min(len(x),len(b)-i); b[i:i+n]+=x[:n]*g
    return b
def rev(x,s=.5,w=.18):
    ir=bp(R.standard_normal(int(SR*s))*np.exp(-T(s)/(s/5)),300,7000); ir/=np.sqrt((ir**2).sum()); n=len(x)+len(ir); y=w*np.fft.irfft(np.fft.rfft(x,n)*np.fft.rfft(ir,n),n); y[:len(x)]+=x; return y
def save(n,x,peak=.9,kb=56):
    x=x/np.abs(x).max()*peak; f=int(.02*SR); x[-f:]*=np.linspace(1,0,f)
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','f32le','-ar',str(SR),'-ac','1','-i','-','-c:a','libmp3lame','-b:a',f'{kb}k','-write_xing','0',OUT+n+'.mp3'],input=x.astype(np.float32).tobytes(),check=True)
osc=lambda f: 2*np.pi*np.cumsum(f)/SR
def pluck(m,s=.5): t=T(s); f=440*2**((m-69)/12); return sum(a*np.sin(2*np.pi*f*k*t)*np.exp(-t/(s*d)) for k,a,d in [(1,1,.3),(2,.35,.18),(4,.3,.08),(9.2,.08,.03)])*np.minimum(1,t/.003)
def pea(s):
    """Hakem düdüğü: iki yakın tiz ses, içindeki bilye sesi titretir."""
    t=T(s); w=1+.035*np.sin(2*np.pi*34*t); a=.62+.38*np.sign(np.sin(2*np.pi*34*t))*np.abs(np.sin(2*np.pi*34*t))**.4; e=np.minimum(1,t/.012)*np.minimum(1,(s-t)/.03)
    return (np.sin(osc(2380*w))+.8*np.sin(osc(2790*w))+.12*np.sin(osc(4900*w))+.18*bp(R.standard_normal(len(t)),1800,6000))*a*e
def clap(s,n):
    p=[]
    for a in R.uniform(0,s*.9,n): t=T(.05); p.append((bp(R.standard_normal(len(t)),R.uniform(700,1200),R.uniform(2200,4500))*np.exp(-t/.009),a,R.uniform(.3,1)*np.sin(np.pi*min(1,.12+a/s))**.7))
    return mix(s,*p)
def thump(f): t=T(.22); return np.sin(osc(f+40*np.exp(-t/.02)))*np.exp(-t/.06)
def gong(s): t=T(s); return sum(np.sin(2*np.pi*f*t+k)*np.exp(-t/(s*d))/(k+1)**.6 for k,(f,d) in enumerate([(196,.45),(293,.35),(415,.3),(587,.22),(831,.15),(1244,.1)]))*np.minimum(1,t/.004)
save('duduk',rev(mix(.75,(pea(.16),0,.9),(pea(.44),.21,1.)),.3,.14))
save('bildi',rev(mix(1.3,(pluck(79,.5),0,.9),(pluck(84,.6),.08,1.),(pluck(91,.6),.16,.8),(pluck(96,.5),.24,.5),(clap(1.0,60),.18,.45)),.4))
save('kalp',mix(.6,(thump(58),0,1.),(thump(50),.2,.8)),.9,48)
save('gong',rev(mix(1.7,(gong(1.6),0,1.),(gong(1.3),.28,.8)),.7,.2))
k=np.linspace(0,1,int(2.6*SR)); tk=[]; a=0.; g=.035
while a<2.5: t=T(.03); tk.append((bp(R.standard_normal(len(t)),1500,6000)*np.exp(-t/.004)+.5*np.sin(2*np.pi*1700*t)*np.exp(-t/.006),a,1.)); a+=g; g*=1.075
save('cark',rev(mix(3.0,*tk,(pluck(84,.5),2.55,1.),(pluck(91,.5),2.63,1.)),.3,.12),.85)
