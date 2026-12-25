"""Bütün oyun seslerini sıfırdan sentezler (özgün; örnek ya da kayıt içermez)."""
import numpy as np, subprocess, wave
SR=32000; R=np.random.default_rng(3); OUT='app/src/main/res/raw/'
def T(s): return np.arange(int(SR*s))/SR
def env(t,a,d): return np.minimum(t/a,1)*np.exp(-np.maximum(t-a,0)/d)
def put(buf,x,at,g=1.):
    i=int(at*SR); n=min(len(x),len(buf)-i)
    if n>0: buf[i:i+n]+=x[:n]*g
def bp(x,lo,hi):
    f=np.fft.rfft(x); q=np.fft.rfftfreq(len(x),1/SR); f*=1/(1+(lo/np.maximum(q,1))**4)/(1+(q/hi)**4); return np.fft.irfft(f,len(x))
def rev(x,s=.9,w=.25):
    ir=R.standard_normal(int(SR*s))*np.exp(-T(s)[:int(SR*s)]/(s/5)); ir=bp(ir,200,6000); ir/=np.sqrt((ir**2).sum())
    n=len(x)+len(ir); y=np.fft.irfft(np.fft.rfft(x,n)*np.fft.rfft(ir,n),n); z=np.zeros(n); z[:len(x)]=x; return z+w*y
def save(n,x,peak=.85):
    x=np.concatenate([x,np.zeros(200)]); x=x/np.abs(x).max()*peak; f=int(.03*SR); x[-f:]*=np.linspace(1,0,f)
    w=wave.open('/tmp/s.wav','wb'); w.setparams((1,2,SR,0,'NONE','')); w.writeframes((x*32767).astype(np.int16).tobytes()); w.close()
    subprocess.run(['ffmpeg','-y','-loglevel','error','-i','/tmp/s.wav','-c:a','libvorbis','-q:a','4',OUT+n+'.ogg'],check=True)
def knock(f,d=.018):
    t=T(.09); return (np.sin(2*np.pi*f*t)+.5*np.sin(2*np.pi*f*2.31*t)+.25*np.sin(2*np.pi*f*3.7*t))*np.exp(-t/d)
def brass(f,s,g=1.):
    t=T(s); v=1+.004*np.sin(2*np.pi*5.5*t)*np.minimum(t/.25,1); ph=2*np.pi*np.cumsum(f*v)/SR
    br=np.minimum(t/.05,1)*np.exp(-t/(s*1.4)); x=sum(np.sin(k*ph)/k**(1.1+.9*(1-br)) for k in range(1,12))
    return g*x*np.minimum(t/.018,1)*np.minimum((s-t)/.07,1).clip(0,1)
def bell(f,s=1.2):
    t=T(s); return sum(a*np.sin(2*np.pi*f*r*t)*np.exp(-t/(s*d)) for r,a,d in [(1,1,.32),(2,.5,.2),(3.01,.28,.13),(4.2,.16,.08),(5.43,.1,.05)])
def kick():
    t=T(.35); return np.sin(2*np.pi*(48*t+9*(1-np.exp(-t/.03))))*np.exp(-t/.11)
def crash(s=1.4): t=T(s); return bp(R.standard_normal(len(t)),2500,14000)*np.exp(-t/(s*.28))
def clap(s,n):
    b=np.zeros(int(SR*s))
    for a in R.uniform(0,s*.92,n):
        t=T(.05); c=bp(R.standard_normal(len(t)),R.uniform(700,1200),R.uniform(2200,4200))*np.exp(-t/.009); put(b,c,a,R.uniform(.3,1)*np.sin(np.pi*min(1,.12+a/s))**.7)
    return b
N=lambda m:440*2**((m-69)/12)
# Kürede karışan toplar
b=np.zeros(int(SR*1.5))
for a in np.sort(R.beta(1.3,1.5,95)*1.32): put(b,knock(R.uniform(900,2300),R.uniform(.007,.018)),a,R.uniform(.15,1)*np.sin(np.pi*min(1,(a+.05)/1.4)))
t=T(1.5); b+=bp(R.standard_normal(len(t)),300,1500)*.18*np.sin(np.pi*t/1.5); save('karisma',b,.6)
# Topun çıkışı
t=T(.5); w=bp(R.standard_normal(len(t)),500,5000)*np.exp(-((t-.12)/.07)**2)*.5; p=np.sin(2*np.pi*np.cumsum(260+900*np.minimum(t/.16,1)**2)/SR)*env(t,.01,.07); b=w+p; put(b,bell(N(84),.45),.17,.5); save('cikis',rev(b,.4,.12),.7)
# Karta konma
b=np.zeros(int(SR*.6)); put(b,knock(1500,.02),0,.8); put(b,bell(N(88),.5),.0,.5); put(b,bell(N(95),.5),.06,.45); save('konma',b,.6)
# Isınma: tek sayı kala alevlenme
t=T(1.0); f=bp(R.standard_normal(len(t)),150,1800)*(1-np.exp(-t/.05))*np.exp(-t/.3); c=np.zeros(len(t))
for a in R.uniform(.05,.85,26): put(c,knock(R.uniform(2500,5000),.004),a,R.uniform(.1,.5))
save('alev',f+c*.8,.6)
def fan(notes,total,drums,roll=0,cl=None):
    b=np.zeros(int(SR*total))
    if roll:
        for a in np.arange(0,roll,.045): put(b,bp(R.standard_normal(int(.06*SR)),300,5000)*np.exp(-T(.06)/.018),a,.15+.5*a/roll)
    for at,ms,s,g in notes:
        for m in ms: put(b,brass(N(m),s),at,g/len(ms)**.6)
    for a in drums: put(b,kick(),a,1.1); put(b,crash(.9),a,.35)
    b=rev(b,1.1,.22)
    if cl: put(b,clap(*cl[1:]),cl[0],.35)
    return b
E8=.14
save('cinko',fan([(0,[67],E8,.7),(E8,[72],E8,.7),(2*E8,[76],E8,.7),(3*E8,[67,72,76,79],1.0,1.),(3*E8,[48,55],1.0,.8)],2.0,[3*E8],0,(.45,1.5,130)))
o=.75
save('tombala',fan([(o,[67,72],E8,.7),(o+E8,[67,72],E8,.7),(o+2*E8,[67,72],E8,.7),(o+3*E8,[72,76,79],.42,.9),(o+3*E8,[48],.42,.8),(o+6*E8,[70,74,77],.28,.8),(o+6*E8,[46],.28,.8),(o+8*E8,[72,77,81],.28,.9),(o+8*E8,[53],.28,.8),(o+10*E8,[72,76,79,84],1.9,1.1),(o+10*E8,[36,48,55],1.9,.9)],5.0,[o+3*E8,o+6*E8,o+8*E8,o+10*E8],o,(o+.4,4.3,650)))
# Çekiliş şakası: yay gibi sıçrayan "boing" ve minik korna
t=T(1.1); f0=150+150*np.exp(-t/.5)+70*np.sin(2*np.pi*9*t)*np.exp(-t/.35); ph=2*np.pi*np.cumsum(f0)/SR
b=sum(np.sin(k*ph)/k for k in (1,2,3,5))*np.exp(-t/.3)*np.minimum(t/.004,1)
for at,f in ((.5,392),(.68,311)):
    q=T(.15); put(b,sum(np.sin(2*np.pi*f*k*q*(1-.25*q))/k for k in range(1,9))*np.sin(np.pi*q/.15)**.4,at,.55)
save('komik',rev(b,.4,.1),.75)
# Oyun başlangıcı
b=np.zeros(int(SR*1.4))
for i,m in enumerate([72,76,79,84]): put(b,bell(N(m),.9),i*.1,.8)
save('basla',rev(b,.7,.2),.6)

# Yılbaşı: çıngırak
b=np.zeros(int(SR*1.6))
for i,a in enumerate(np.arange(0,1.4,.155)):
    for f in (5200,6100,7350,8400): t=T(.16); put(b,np.sin(2*np.pi*f*R.uniform(.98,1.02)*t)*np.exp(-t/.035),a+R.uniform(0,.012),.5+.4*(i%2==0))
save('zil',b,.45)
def tune(notes,beat,bass,total,cl):
    b=np.zeros(int(SR*total)); at=0
    for m,l in notes:
        put(b,brass(N(m),l*beat*.94),at,.55); put(b,bell(N(m+12),min(1.4,l*beat+.5)),at,.5); put(b,brass(N(m-5) if m-5 else 0,l*beat*.9),at,.16); at+=l*beat
    for a,m in bass: put(b,brass(N(m),beat*1.6),a*beat,.5); put(b,kick(),a*beat,.8)
    b=rev(b,1.,.2); put(b,clap(*cl[1:]),cl[0],.3); return b
# "Jingle Bells" nakaratı (J. Pierpont, 1857, kamu malı), kendi düzenlememiz
save('yilbasi',tune([(76,1),(76,1),(76,2),(76,1),(76,1),(76,2),(76,1),(79,1),(72,1.5),(74,.5),(76,4),(77,1),(77,1),(77,1.5),(77,.5),(77,1),(76,1),(76,1),(76,.5),(76,.5),(79,1),(79,1),(77,1),(74,1),(72,4)],.235,[(0,48),(2,48),(4,48),(6,48),(8,48),(10,48),(12,48),(14,52),(16,53),(18,53),(20,48),(22,48),(24,55),(26,55),(28,48),(30,36)],8.2,(.6,7.0,900)))
# "Good Morning to All" ezgisi (Hill kardeşler, 1893, kamu malı), kendi düzenlememiz
save('dogumgunu',tune([(67,.75),(67,.25),(69,1),(67,1),(72,1),(71,2),(67,.75),(67,.25),(69,1),(67,1),(74,1),(72,2),(67,.75),(67,.25),(79,1),(76,1),(72,1),(71,1),(69,1),(77,.75),(77,.25),(76,1),(72,1),(74,1),(72,3)],.33,[(1,48),(4,55),(7,55),(10,48),(13,48),(16,53),(19,48),(21,55),(22,48)],8.9,(.6,7.6,900)))
