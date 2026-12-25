"""Bilgi yarışması soru paketini üretir: python3 -I tools/bilgi/paketle.py <milyonist_data.json> <trivia_tr.json> [gözden geçirme çıktısı]
Süzer, konu atar, sıkıştırıp AES-GCM ile şifreler. Depoya yalnız şifreli paket girer; düz metni depoya, günlüğe ya da iş akışı çıktısına koyma.
etiket.json: elle konu verilmiş soruların özeti (soru metni yok)."""
import json,re,sys,os,collections,hashlib,random,zlib,struct
import numpy as np
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
B=os.path.dirname(os.path.abspath(__file__)); OUT=os.path.join(B,'../../app/src/main/assets/bilgi/sorular.bin'); KEY=hashlib.sha256('Çok Bilmiş / TV Oyunları'.encode()).digest()
d=json.load(open(sys.argv[1]))
low=lambda s:s.replace('I','ı').replace('İ','i').lower()
s={};bad=collections.Counter()
for x in d:
    q=re.sub(r'\s+',' ',(x['question'] or '')).strip(); c={k.lower():re.sub(r'\s+',' ',v or '').strip() for k,v in (x['choices'] or {}).items()}
    if x['audio']: bad['ses']+=1;continue
    if len(q)<12 or sorted(c)!=list('abcd') or not all(c.values()) or len({low(v) for v in c.values()})<4: bad['eksik']+=1;continue
    if (x['answer'] or '').lower() not in c: bad['cevap']+=1;continue
    k=re.sub(r'\W','',low(q))
    if k in s: bad['tekrar']+=1;continue
    s[k]=dict(q=q,c=[c[a] for a in 'abcd'],a='abcd'.index(x['answer'].lower()),n=(x['contestant'] or {}).get('nth-question') or 0)
ham=list(s.values())

# Ses ve görüntü isteyenler, zamanla eskiyenler
gor=re.compile(r"dinle(?:diğ|yec|t)|izle(?:diğiniz|yeceğiniz|ttiğimiz|yip)|görsel|fotoğraf(?:ta|ı görülen)|videoda|(?:bu|şu) (?:resim|fotoğraf|video|kayıt)|görüntü(?:de|sü)?(?:ki)? (?:gör|izle)|ekranda|gördüğünüz|görülen (?:bu|kişi|yer)|resimdeki|yukarıdaki|aşağıdaki|dinlet|duyduğunuz|resmi görülen|görmekte olduğunuz|^bu (?:ses|şarkı|eser|melodi|film|sahne|kişi|lider)|bu (?:sesin|şarkıyı|şarkı|melodi|müzik|eser|türkü|parça|sahne|kare)\w* (?:hangi|kim|ne)")
esk=re.compile(r"geçtiğimiz (?:gün|hafta|ay|yıl|sene|mevsim)|geçen (?:hafta|ay|yıl|sene|gün)|bu (?:yıl|sene|ay|hafta|sezon)(?:ki)?\b|son (?:gün|hafta|ay|yıl|zaman|dönem|sezon)(?:lar|ler)?\w*|şu (?:an|sıra|gün|anda)\w*|şimdiki|bugünkü (?:başbakan|başkan|cumhur|bakan|teknik)|günümüzde (?:kaç|tbmm|hangi)|bulunduğumuz (?:yıl|sene|ay)|(?:201[5-9]|202\d)'?\w* .{0,80}açıklayan|halen|hâlen|hala .{0,30}(?:başkan|görev)|yeni (?:başkan|teknik|papa|seçilen|açılan|açılacak)|olacak(?:tır)?\?|yapılacak(?:tır)?\?|açılacak|gelecek (?:yıl|ay|sezon)|önümüzdeki|geçtiğimizde|yakın zamanda|en son (?:hangi|kim|ne|kaç)|son olarak|(?:başbakanı|cumhurbaşkanı|bakanı|genel başkanı|belediye başkanı|teknik direktörü|milli takım antrenörü) kim(?:dir)?|kaç (?:yıldır|üyesi vardır|ülke üye)|bu akşam|dün |yarın |bugün(?:ün|kü)? (?:hangi|gün)|201\d (?:yılında|'de|model).{0,60}(?:olacak|rekor)|yarışmamız|milyoner|kenan|selçuk yöntem|murat yıldırım|kenan işık|tl(?:'lik)? ödül")
def ele(l):
    seen=set(); ok=[]
    for v in l:
        q=low(v['q']).replace('’',"'")
        if gor.search(q) or esk.search(q) or len(v['q'])>190 or max(map(len,v['c']))>42: continue
        k=re.sub(r'\W','',q)[:60]+'|'+low(v['c'][v['a']])
        if k not in seen: seen.add(k); ok.append(v)
    return ok
r=ele(ham); print(len(d),dict(bad),'ele',len(r))
sade=lambda s:s.replace('I','ı').replace('İ','i').lower().replace('’',"'").replace('â','a').replace('î','i').replace('û','u')
K=['Genel Kültür','Tarih ve Coğrafya','Bilim ve Doğa','Edebiyat ve Sanat','Film ve Müzik','Spor']
# Soru metninde aranan kök kalıplar (kelime başı) ve ağırlıkları
L={
1:r"""3 osmanlı|padişah|sultan(?!ahmet)|sadrazam|yeniçeri|savaş(?!an)|antlaşma|cumhurbaşkan|başbakan|atatürk|kurtuluş savaş|imparator|kral(?!iyet)|kraliçe|firavun|haçlı|selçuklu|bizans|roma |hitit|sümer|medeniyet|uygarlı|yüzyıl|tarih(?:te|i|çi)|meclis|tbmm|cumhuriyet|mustafa kemal|devrim|inkılap|fetih|fethed|fatih|kanuni|abdülhamit|cephe|milletvekil|darbe|diktatör|lozan|nutuk|birleşmiş milletler|nato|avrupa birliği
3 başkent|ülke|hangi il|ilimiz|ilçe|şehir|şehr|kıta|nehir|nehr|ırma|göl(?!ge|et)|dağı|dağlar|okyanus|deniz(?!ci|altı|at|yıldız|anas)|ada(?:sı|lar)|körfez|boğaz(?:ı|içi)|köprü|coğraf|harita|bölge|bayrağ|nüfus|komşu|sınır|para birimi|yarımada|antik kent|ören|kale(?:si|leri)|müze(?:si)|semt|meydan|plaka|yöre|piramit|çöl|başşehir|vadisi|yayla|türkiye'n|dünyanın en|avrupa'n|unesco""",
2:r"""3 gezegen|güneş sistem|uydu|yıldız|astronom|uzay|astronot|nasa|atom|element|kimya|fizik|bilim|matematik|geometri|üçgen|açı(?:sı|lar)|sayı(?:sı|lar|nın)? (?:kaç|asal|çift|tek)|asal|kaçtır|toplam|çarp(?!ı[cş])|karekök|metrekare|kilogram|litre|santigrat|derece(?!ce)|hücre|dna|gen(?:etik|ler)|vitamin|virüs|bakteri|hastalı|hasta(?:lar)?|tıp|tıbb|ameliyat|kan (?:grub|bas)|kemi[kğ]|kas(?:lar|ı)|organ|kalp|kalb|beyin|beyn|akciğer|karaciğer|böbre|mide|göz(?:ün|ü ) |hormon|insan vücud|iskelet|diş(?:ler|i )|deri(?:nin|si)|enzim|protein|kalsiyum|demir|oksijen|karbon|hidrojen|gaz(?!ete|i|oz)|asit|metal|maden|elektrik|manyet|mıknatıs|ışık|ses hız|yer çekim|basınç|enerji|bilgisayar|internet|yazılım|teknoloji|mucit|icat|telefon|deprem|volkan|yanardağ|iklim|bulut|yağmur|meteor|fosil|dinozor|evrim|ekvator
3 hayvan|kuş(?!a[kğ]|at|k)|balı[kğ]|böce|böcek|sürüngen|memeli|kedi|köpe[kğ]|aslan|kaplan|fil(?:in|ler)? |zürafa|yılan|kurbağa|arı(?:lar)?|örümce|karınca|penguen|kanguru|deve|inek|ineğ|koyun|keçi|tavşan|kelebe|timsah|yunus|balina|köpekbalı|maymun|ayı(?:lar|nın)? |tilki|kurt(?:lar|un)? |bitki|çiçe[kğ]|ağa[cç]|yapra|tohum|mantar|ahtapot|kaplumba|yumurtl|yavru|soyu tüken|nesli""",
3:r"""3 roman|şair|şiir|yazar|öykü|hikaye|masal|destan|edebiyat|kitab|kitap|dize|mısra|eser|tiyatro|ressam|resim|resm|tablo(?:su|nun)?|heykel|mimar|müze|opera|bale|sanat(?!çı)|shakespeare|dostoyevski|tolstoy|nazım hikmet|orhan veli|orhan pamuk|yaşar kemal|orhan kemal|sait faik|ömer seyfettin|reşat nuri|halide edip|peyami safa|yunus emre|mevlana|karacaoğlan|picasso|van gogh|da vinci|mona lisa|dali|michelangelo|rönesans|nobel edebiyat|hüseyin rahmi|sabahattin ali|cemal süreya|attila ilhan|necip fazıl|mehmet akif|namık kemal|tevfik fikret|don kişot|sefiller|la fontaine|nasreddin|mitoloji|hacivat|karagöz|ebru|hat sanat|minyatür|dede korkut|sherlock|agatha|harry potter|küçük prens|kahraman(?:ı|dır)""",
4:r"""3 film|sinema|dizi(?:si|de|nin|ler)?|yönetmen|oyuncu(?:su)?|oscar|yeşilçam|çizgi|başrol|kemal sunal|şener şen|adile naşit|tarık akan|türkan şoray|cüneyt arkın|hababam|hollywood|karakter|james bond|star wars|yıldız savaş|disney|televizyon|sunucu|şarkı|müzik|müziğ|albüm|besteci|beste|sanatçı|grup|grubu|türkü|enstrüman|çalgı|gitar|piyano|keman|nota|orkestra|senfoni|eurovision|barış manço|cem karaca|sezen aksu|tarkan|ajda pekkan|zeki müren|müslüm|orhan gencebay|ibrahim tatlıses|aşık veysel|neşet ertaş|beatles|mozart|beethoven|konser|pop |rock|rap |caz|arabesk|nakarat|solist|şarkıcı|bağlama|makam|cem yılmaz|recep ivedik|sahne|senaryo|batman|süpermen|örümcek adam|yüzüklerin""",
5:r"""4 futbol|basketbol|voleybol|tenis|hentbol|güreş|boks|atletizm|yüzme|olimpiyat|dünya kupası|şampiyon|galatasaray|fenerbahçe|beşiktaş|trabzonspor|spor(?!ad)|kaleci|gol(?!f s)|penaltı|ofsayt|hakem|korner|maç|teknik direktör|milli takım|futbolcu|sporcu|fifa|uefa|nba|wimbledon|formula|raket|smaç|şut|saha|lig|süper lig|kupa(?:sı)?|satranç|halter|judo|karate|kayak|golf|bisiklet yarış|maraton|jimnastik|eskrim|okçuluk|naim süleymanoğlu|messi|ronaldo|maradona|pele""",
0:r"""3 deyim|atasöz|anlam|söz(?:ü|cü|le)|kelime|denir|ifade|argo|yemek|yemeğ|tatlı|çorba|pilav|kebap|kahve|çay |mutfa[kğ]|pişir|tarif|trafik|araba|araç|ehliyet|düğün|gelin|damat|nişan|bayram|giysi|kıyafet|elbise|ayakkabı|kumaş|moda|makyaj|saç(?:lar|ı)?|para (?:üst|çek)|market|bakkal|manav|kasap|fatura|banka|burç|burcu|akraba|kardeş|teyze|dayı|baldız|genellikle|günlük|halk arasında|ne yap|hitap|selam|şans|batıl|alfabe|harf|yazılış|türkçe|dilimiz|esnaf|meslek|garson|kuaför|oyun(?:u|da)|tavla|okey|iskambil|bilmece|tekerleme|reklam|marka""",
}
lex={}
for k,v in L.items():
    ps=[]
    for ln in v.split('\n'):
        w,rest=ln.split(' ',1); ps.append((int(w),re.compile(r'(?<![\wçğıöşü])(?:'+rest.strip('\n')+')')))
    lex[k]=ps
tok=lambda s:re.findall(r"[a-zçğıöşü0-9]+",sade(s))
def score(v):
    q=sade(v['q'])+' ';c=' '.join(sade(x) for x in v['c'])+' ';s=np.zeros(6)
    for k,ps in lex.items():
        for w,p in ps: s[k]+=w*min(3,len(set(p.findall(q))))+ (0 if k==0 else .7*min(2,len(p.findall(c))))
    if re.search(r'(?<!\w)(?:deyim|atasöz|benzetil|sözde|sözü|söylenir|denilir|tabir|ifade ed|mecaz|anlamına gel|anlamında)',q): s[2]*=.35; s[1]*=.7; s[0]+=2.5
    if re.search(r'(?<!\w)(?:masal|roman|kitab|kitap|şair|şiir|dize)',q): s[3]+=2; s[2]*=.5
    if re.search(r'(?<!\w)(?:film|dizi(?:si|de|nin)|çizgi)',q) and not re.search('kitab|roman',q): s[4]+=2; s[2]*=.5
    return s
S=np.array([score(v) for v in r])
o=np.sort(S,1); top=S.argmax(1); seed=(o[:,-1]>=3)&(o[:,-1]-o[:,-2]>=2.5)
print('tohum',seed.mean(),np.bincount(top[seed]))
def feats(v):
    f=set()
    q=tok(v['q'])
    for w in q: f.add('q'+w[:5]); 
    for w in q: f.add('w'+w[:8])
    for a,b in zip(q,q[1:]): f.add('b'+a[:5]+'_'+b[:5])
    for i,x in enumerate(v['c']):
        for w in tok(x): f.add('c'+w[:5]); f.add('q'+w[:5]) if i==v['a'] else 0
        if x[:1].isupper() and len(x.split())>=2 and all(t[:1].isupper() for t in x.split()): f.add('#AD')
        if re.search(r'\d',x): f.add('#SAYI')
    return f
F=[feats(v) for v in r]; cnt=collections.Counter(x for f in F for x in f); V={x:i for i,x in enumerate(k for k,n in cnt.items() if n>=3)}
rows=[np.array([V[x] for x in f if x in V]) for f in F]; idf=np.array([np.log(len(r)/cnt[k]) for k in V]); print('özellik',len(V))
extra=json.load(open(os.path.join(B,'etiket.json')))
idx=np.concatenate(rows); ptr=np.concatenate([[0],np.cumsum([len(x) for x in rows])]); val=idf[idx]
for i in range(len(rows)): 
    a,b=ptr[i],ptr[i+1]; n=np.sqrt((val[a:b]**2).sum()) or 1; val[a:b]/=n
rowid=np.repeat(np.arange(len(rows)),np.diff(ptr))
def forward(W,b): 
    out=np.zeros((len(rows),6)); 
    for k in range(6): out[:,k]=np.bincount(rowid,val*W[idx,k],len(rows))
    return out+b
def soft(z): z=z-z.max(1,keepdims=True); e=np.exp(z); return e/e.sum(1,keepdims=True)
def train(Y,w,it=120):
    W=np.zeros((len(V),6)); b=np.zeros(6); m=np.zeros_like(W); u=np.zeros_like(W); 
    for t in range(1,it+1):
        P=soft(forward(W,b)); G=(P-Y)*w[:,None]/w.sum()
        g=np.stack([np.bincount(idx,val*G[rowid,k],len(V)) for k in range(6)],1)+2e-5*W; gb=G.sum(0)
        m=.9*m+.1*g; u=.99*u+.01*g*g; W-=.25*(m/(1-.9**t))/(np.sqrt(u/(1-.99**t))+1e-6*1+1e-4); b-=.5*gb
    return soft(forward(W,b))
Y=np.zeros((len(r),6)); Y[np.arange(len(r)),top]=1; w=seed.astype(float)
ozet=lambda s:hashlib.sha1(re.sub(r'\W','',sade(s)).encode()).hexdigest()[:10]; pos={ozet(v['q']):i for i,v in enumerate(r)}
def pin(Y,w):
    for q,k in extra.items():
        i=pos.get(q)
        if i is not None: Y[i]=0; Y[i,k]=1; w[i]=9
pin(Y,w)
P=train(Y,w)
# İkinci tur: güvenli tahminler de öğretir, sözlükle çelişen tohumlar yumuşar
mix=.65*P+.35*soft(S*1.0); conf=mix.max(1); Y=np.zeros_like(mix); Y[np.arange(len(r)),mix.argmax(1)]=1; w=np.where(conf>.6,conf,0); pin(Y,w)
P=train(Y,w); fin=.7*P+.3*soft(S)

for q,k in extra.items():
    i=pos.get(q)
    if i is not None: fin[i]=0; fin[i,k]=1
kat=fin.argmax(1); g=fin.max(1); kat=np.where((g<.5)&(kat!=0),0,kat)
for v,k in zip(r,kat): v['k']=int(k)

# Açık lisanslı ek: gokcank/TriviaQuiz (MIT, licenses/TriviaQuiz-MIT.txt)
TK={'Genel Kültür':0,'Dünya Tarihi':1,'Türk Tarihi':1,'Coğrafya':1,'Bilim & Doğa':2,'Hayvanlar':2,'Teknoloji':2,'Matematik':2,'Edebiyat':3,'Sanat':3,'Film & Dizi':4,'Müzik':4,'Spor':5}
ek=[dict(q=x['question'].strip(),c=[x['correct_answer'],*x['incorrect_answers']],a=0,n={'easy':2,'medium':5,'hard':8}[x['difficulty']],k=TK[x['category']]) for x in json.load(open(sys.argv[2]))]
var={ozet(v['q']) for v in r}; ek=[v for v in ele([v for v in ek if len(v['c'])==4 and len(set(map(low,v['c'])))==4]) if ozet(v['q']) not in var]
for v in ek: i=int(ozet(v['q']),16)%4; v['c'][0],v['c'][i]=v['c'][i],v['c'][0]; v['a']=i # doğru şık hep başta geliyordu
t=r+ek; random.Random(7).shuffle(t)
say=collections.Counter(v['k'] for v in t); print('paket',len(t),'ek',len(ek),{K[k]:say[k] for k in range(6)}); print('zorluk',sorted(collections.Counter(v['n'] for v in t).items()))
tem=lambda x:re.sub(r'[\s\u00ad]+',' ',x).strip()
# Satır: konu, zorluk (1-12), doğru şık, soru, dört şık; sekmeyle ayrılır
duz='\n'.join('\t'.join([str(v['k']),str(max(1,min(12,v['n']))),str(v['a']),tem(v['q']),*map(tem,v['c'])]) for v in t).encode()
z=zlib.compress(duz,9); iv=hashlib.sha256(duz).digest()[:12]
os.makedirs(os.path.dirname(OUT),exist_ok=True); open(OUT,'wb').write(struct.pack('>II',len(t),len(duz))+iv+AESGCM(KEY).encrypt(iv,z,None))
print('bayt',len(duz),'→',os.path.getsize(OUT))
if len(sys.argv)>3: json.dump(t,open(sys.argv[3],'w'),ensure_ascii=False)
