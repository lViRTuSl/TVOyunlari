"""scrubTV sözlüklerini üretir: sozluk.py <hammadde klasörü> <kaynak depoların kökü> <çıktı: app/src/main/assets/scrub> [tr|en]
Hammadde topla.py'den, kaynaklar licenses/SOZLUK-SCRUBTV.txt'te yazılıdır. Çıktı: <dil>.tam/bilinen/ekli (kelime ağı), <dil>.kart, tr.kok."""
import sys, re, gzip, csv, os, struct, collections
HAM, KOK, CIK = sys.argv[1:4]; DIL = sys.argv[4] if len(sys.argv) > 4 else ''
os.makedirs(CIK, exist_ok=True); C = collections.Counter
ABC = {'tr': 'ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ', 'en': 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'}
def ust(w, d): return w.replace('i', 'İ').replace('ı', 'I').upper() if d == 'tr' else w.upper()
SAPKA = str.maketrans('âîûÂÎÛ', 'aiuAİU')
def tas(w, d):
    u = ust(w.translate(SAPKA) if d == 'tr' else w, d); return u if 2 <= len(u) <= 15 and all(c in ABC[d] for c in u) else None
def oku(f): return (l.rstrip('\n').split('\t') for l in gzip.open(os.path.join(HAM, f), 'rt', encoding='utf8'))

def ag(kelimeler, d, dosya):
    """Sıralı listeden en küçük kelime ağı."""
    s = sorted({bytes(ABC[d].index(c) for c in w) for w in kelimeler}); sys.setrecursionlimit(10000)
    reg = {}; e = [64]
    def yap(lo, hi, k):
        if lo < hi and len(s[lo]) == k: lo += 1
        if lo == hi: return 0
        c = []; i = lo
        while i < hi:
            x = s[i][k]; j = i
            while j < hi and s[j][k] == x: j += 1
            c.append((x, len(s[i]) == k + 1, i, j)); i = j
        t = tuple((x, y, yap(a, b, k + 1)) for x, y, a, b in c)
        return reg.setdefault(t, t) if False else dugum(t)
    yer = {}
    def dugum(t):
        if t not in yer: yer[t] = len(dizi) + 1; dizi.append(t)
        return yer[t]
    dizi = []; kok = yap(0, len(s), 0)
    # kök başta, düğümler kenar dizisinde yan yana
    bas = {}; n = 1
    for i in [kok] + [k for k in range(1, len(dizi) + 1) if k != kok]: bas[i] = n; n += len(dizi[i - 1])
    out = [64] + [0] * (n - 1)
    for i, t in enumerate(dizi, 1):
        for k, (x, y, c) in enumerate(t): out[bas[i] + k] = x | (32 if y else 0) | (64 if k == len(t) - 1 else 0) | ((bas[c] if c else 0) << 7)
    open(os.path.join(CIK, dosya), 'wb').write(struct.pack('>%di' % len(out), *out)); print(dosya, len(s), 'kelime', len(out) * 4, 'bayt')
def satir(m, dosya):
    l = sorted((k.encode(), v) for k, v in m.items()); b = b''.join(k + b'\t' + v.encode() + b'\n' for k, v in l); open(os.path.join(CIK, dosya), 'wb').write(b); print(dosya, len(l), len(b))
def kisalt(s, n):
    if len(s) <= n: return s
    s = s[:n]; i = max(s.rfind(', '), s.rfind('; '), s.rfind(' ')); return s[:i].rstrip(' ,;:') + '…'

def turkce():
    Z = KOK + '/ahmetaa/zemberek-nlp/morphology/src/main/resources/tr/'; sik = C()
    for l in open(KOK + '/hermitdave/frequencywords/content/2018/tr/tr_full.txt', encoding='utf8'):
        w, n = l.rsplit(' ', 1); sik[w.replace('İ', 'i').replace('i̇', 'i')] += int(n)
    KABA = set(open(os.path.dirname(os.path.abspath(__file__)) + '/kaba-tr.txt', encoding='utf8').read().split()); kaba = lambda w: any(w.startswith(k) for k in KABA if k[-1] != '.') or w + '.' in KABA
    kok, tam = {}, set()
    def ekle(w):
        t = tas(w, 'tr')
        if t and not kaba(w): tam.add(t)
    for f in ('master-dictionary.dict', 'non-tdk.dict'):
        for l in open(Z + f, encoding='utf8'):
            l = l.split('##')[0].strip(); m = re.match(r'(\S+)\s*(?:\[(.*)\])?$', l)
            if not m: continue
            w, o = m.group(1), m.group(2) or ''; tur = (re.search(r'P:\s*(\w+)', o) or [0, 'Noun'])[1]; oz = re.findall(r'[A-Za-z_]\w+', o.split('A:')[1].split('P:')[0]) if 'A:' in o else []
            w = re.sub(r'_.*', '', w).strip("'")
            if 'Vulgar' in oz or tur in ('Punc', 'Dup', 'Abbrv') or not w or w != w.lower() or not tas(w, 'tr') and not re.fullmatch('[a-zçğıöşüâîû]{1,18}', w): continue
            ekle(w)
            if re.search('m[ae]k$', w) and tur == 'Noun' and len(w) > 4 or w in ('emek', 'demek', 'yemek') and tur == 'Noun':
                g = w[:-3]; fl = 'f'
                if 'Voicing' in oz: fl += 'w'
                if 'LastVowelDrop' in oz: fl += 'e'
                kok[g] = kok.get(g, '') + fl
                if w in ('yemek', 'emek'): kok[w] = 'iv'
                ekle(g + ('ma' if w.endswith('mak') else 'me')); is_ = g + ('y' if g[-1] in 'aeıioöuü' else '') + {'a': 'ı', 'ı': 'ı', 'e': 'i', 'i': 'i', 'o': 'u', 'u': 'u', 'ö': 'ü', 'ü': 'ü'}.get(next((c for c in reversed(g) if c in 'aeıioöuü'), 'e')) + 'ş'
                if sik[is_] >= 15: ekle(is_)
                continue
            if tur in ('Noun', 'Adj', 'Adv', 'Pron', 'Num', 'Postp', 'Det', 'Interj', 'Conj') and 'NoSuffix' not in oz:
                fl = 'i'; hece = sum(c in 'aeıioöuüâîû' for c in w)
                if 'Voicing' in oz or 'NoVoicing' not in oz and w[-1] in 'pçtk' and (hece > 1 or w.endswith('nk')): fl += 'v'
                if 'LastVowelDrop' in oz: fl += 'd'
                if 'Doubling' in oz: fl += 'k'
                if 'InverseHarmony' in oz: fl += 't'
                w2 = w.translate(SAPKA); kok[w2] = kok.get(w2, '') + fl
                if 'Time' in o: kok[w2] += 'z'
                if 'CompoundP3sg' in oz: kok[w2] = 'p'
    kok['di'] = kok['yi'] = 'f'; zem = set(kok) - {'di', 'yi'}
    # Vikisözlük: çekim olmayan, özel ad olmayan maddeler; anlam kartları buradan
    anlam = {}; CEKIM = re.compile(r'çekimi|sözcüğünün|kelimesinin|çoğulu\b|fiilinin|eylemini|biçimi$|hâli$|tekil şahıs|çoğul şahıs|yazım hatası|yanlış yaz|eski yazılışı')
    IYI = {'noun', 'verb', 'adj', 'adv', 'intj', 'pron', 'conj', 'num', 'postp', 'particle', 'det', 'unknown'}
    for r in oku('tr.tsv.gz'):
        if len(r) < 6 or r[0] != 'T' or r[2] not in IYI or r[4] == '1' or r[1] != r[1].lower().replace('i̇', 'i') or not r[5]: continue
        g = [x for x in r[5].split(' | ') if x and not CEKIM.search(x)]
        if not g or 'form-of' in r[6].split(',') if len(r) > 6 else not g: continue
        # Fiil kökü ya da çekimi olarak girilmiş fiil maddeleri atlanır, yalnız mastar alınır
        if r[2] == 'verb' and not re.search('m[ae]k$', r[1]): continue
        t = tas(r[1], 'tr')
        if not t: continue
        ekle(r[1]); x = re.sub(r'\s*[:;]\s*$', '', g[0]); x = re.sub(r'^\((.{1,20})\)\s*', '', x)
        if len(x) > 2 and (t not in anlam or len(anlam[t]) < 8 < len(x)) and not re.search(r'sevişme|cinsel|penis|vajina|fahişe', x): anlam[t] = kisalt(x[0].upper().replace('I', 'İ' if x[0] == 'i' else 'I') + x[1:], 110)
    for r in oku('en.tsv.gz'):
        if r[0] == 't' and r[2] in IYI and r[3] == '0' and r[1] == r[1].lower().replace('i̇', 'i') and (r[2] != 'verb' or re.search('m[ae]k$', r[1])) and not re.search(r'\b(form|spelling|misspelling|abbreviation|initialism) of\b|obsolete|vulgar|Ottoman', r[4]): ekle(r[1])
    # Sık geçen türemiş kelimeler: evli, evsiz, evlik, evci
    for w in zem:
        if 'i' in kok[w] and len(w) > 2:
            for e in 'lı li lu lü sız siz suz süz lık lik luk lük cı ci cu cü çı çi çu çü'.split():
                if sik[w + e] >= 60: ekle(w + e)
    tam = {t for t in tam if len(t) > 2 or t in 'AB AÇ AD AF AĞ AH AK AL AN AR AS AŞ AT AV AY AZ BE BU CE DA DE DO EH EK EL EN ER ES EŞ ET EV EY FA FE HA HE HU İÇ İĞ İL İN İP İŞ İT İZ Kİ LA LE ME Mİ NE OD OF OH OK OL OM ON OT OY ÖÇ ÖD ÖF ÖN ÖZ PH Rİ RE SI Sİ SU SÜ ŞU TA TU UÇ UF UN UR US UT UZ ÜÇ ÜN ÜS ÜT VE YA'.split()}
    say = lambda t: sik[t.replace('I', 'ı').replace('İ', 'i').lower()]
    # Bilinen: altyazılarda sık geçen; mastar az geçtiği için kökün çekimleri de sayılır
    fiil = C()
    for w, n in sik.items():
        for e in ('ma', 'me', 'dı', 'di', 'du', 'dü', 'tı', 'ti', 'tu', 'tü', 'yor', 'mış', 'miş', 'muş', 'müş', 'acak', 'ecek'):
            if w.endswith(e): fiil[w[:-len(e)]] += n
    def bilinir(t):
        a = t.replace('I', 'ı').replace('İ', 'i').lower()
        return sik[a] >= 400 or t in anlam and sik[a] >= 150 or a.endswith(('mak', 'mek')) and fiil[a[:-3]] >= 1500 and sik[a] >= 40
    easy = {t for t in tam if bilinir(t)}
    adlar = {t for t in tam if re.match(r'(kız|erkek|kadın) (ismi|adı)', anlam.get(t, ''), re.I) or 'anlamına gelen isim' in anlam.get(t, '')}; tam -= adlar  # kişi adları
    for t in GIZLI: anlam.pop(t, None)
    easy = {t for t in easy if t in anlam and t not in adlar}  # bilgisayarın ve ipuçlarının kelimesi anlamıyla gösterilir
    ag(tam, 'tr', 'tr.tam'); ag(easy, 'tr', 'tr.bilinen'); satir({t: a for t, a in anlam.items() if t in tam}, 'tr.kart'); satir(kok, 'tr.kok')
    # Ekli aday: sık geçen ama sözlükte olmayanlar; Ekli.kt denetiminden geçenler tr.ekli olur
    with open('/tmp/ekli-aday.txt', 'w') as f:
        for w, n in sik.most_common():
            if n < 25: break
            t = tas(w, 'tr')
            if t and t not in tam and not kaba(w): f.write(f'{w}\t{n}\n')
    print('kart oranı (bilinen):', sum(t in anlam for t in easy), len(easy))

# Oynanır ama bilgisayar önermez, kartı ve testi yoktur (oyunu çocuklar da oynar)
GIZLI = set(open(os.path.dirname(os.path.abspath(__file__)) + '/gizli.txt', encoding='utf8').read().split())
ARP = {'AA': 'ɑː', 'AE': 'æ', 'AH': 'ʌ', 'AO': 'ɔː', 'AW': 'aʊ', 'AY': 'aɪ', 'B': 'b', 'CH': 'tʃ', 'D': 'd', 'DH': 'ð', 'EH': 'e', 'ER': 'ɜːr', 'EY': 'eɪ', 'F': 'f', 'G': 'ɡ', 'HH': 'h', 'IH': 'ɪ', 'IY': 'iː', 'JH': 'dʒ', 'K': 'k', 'L': 'l', 'M': 'm', 'N': 'n', 'NG': 'ŋ', 'OW': 'oʊ', 'OY': 'ɔɪ', 'P': 'p', 'R': 'r', 'S': 's', 'SH': 'ʃ', 'T': 't', 'TH': 'θ', 'UH': 'ʊ', 'UW': 'uː', 'V': 'v', 'W': 'w', 'Y': 'j', 'Z': 'z', 'ZH': 'ʒ'}
OKU = {'AA': 'a', 'AE': 'e', 'AH': 'a', 'AO': 'o', 'AW': 'au', 'AY': 'ay', 'CH': 'ç', 'DH': 'd', 'EH': 'e', 'ER': 'ör', 'EY': 'ey', 'HH': 'h', 'IH': 'i', 'IY': 'ii', 'JH': 'c', 'NG': 'ng', 'OW': 'ou', 'OY': 'oy', 'SH': 'ş', 'TH': 't', 'UH': 'u', 'UW': 'uu', 'W': 'v', 'Y': 'y', 'ZH': 'j'}
BAS = {'P R', 'B R', 'T R', 'D R', 'K R', 'G R', 'F R', 'TH R', 'SH R', 'P L', 'B L', 'K L', 'G L', 'F L', 'S L', 'S P', 'S T', 'S K', 'S M', 'S N', 'S W', 'T W', 'K W', 'D W', 'S F', 'S T R', 'S P R', 'S K R', 'S P L', 'S K W', 'HH Y', 'K Y', 'P Y', 'B Y', 'M Y', 'F Y', 'V Y', 'HH W'}
def ses(p):
    """CMU sesçiklerinden IPA ve Türkçe harflerle okunuş."""
    a = p.split(); v = [i for i, x in enumerate(a) if x[-1].isdigit()]; vur = {}
    for k, i in enumerate(v):
        if a[i][-1] in '12' and len(v) > 1:
            j = i; son = v[k - 1] + 1 if k else 0
            while j > son and (j == i or ' '.join(a[j - 1:i]) in BAS) and a[j - 1] != 'NG': j -= 1
            if k == 0: j = 0
            vur[j] = 'ˈ' if a[i][-1] == '1' else 'ˌ'
    s = o = ''
    for i, x in enumerate(a):
        b = x.rstrip('012'); z = x[-1] == '0'; s += vur.get(i, '')
        s += {'AH': 'ə', 'ER': 'ər', 'IY': 'i'}.get(b, ARP[b]) if z else ARP[b]
        o += {'AH': 'ı', 'IY': 'i', 'UW': 'u', 'ER': 'ır'}.get(b, OKU.get(b, b.lower())) if z else OKU.get(b, b.lower())
    return '/' + s + '/', re.sub(r'(.)\1{2,}', r'\1\1', o).replace('iyi', 'iy').replace('ngg', 'ng').replace('ngk', 'nk')

DUZENSIZ = '''be was were been being am is are;have has had;do does did done;go went gone;say said;get got gotten;make made;know knew known;think thought;take took taken;see saw seen;come came;give gave given;find found;tell told;become became;leave left;feel felt;put;bring brought;begin began begun;keep kept;hold held;write wrote written;stand stood;hear heard;mean meant;meet met;run ran;pay paid;sit sat;speak spoke spoken;lie lay lain;lead led;read;grow grew grown;lose lost;fall fell fallen;send sent;build built;understand understood;draw drew drawn;break broke broken;spend spent;cut;rise rose risen;drive drove driven;buy bought;wear wore worn;choose chose chosen;eat ate eaten;drink drank drunk;sing sang sung;swim swam swum;fly flew flown;throw threw thrown;catch caught;teach taught;sleep slept;win won;sell sold;forget forgot forgotten;ride rode ridden;ring rang rung;shake shook shaken;steal stole stolen;wake woke woken;hide hid hidden;bite bit bitten;blow blew blown;feed fed;fight fought;freeze froze frozen;hang hung;lend lent;shine shone;shoot shot;show showed shown;sink sank sunk;slide slid;stick stuck;sweep swept;swear swore sworn;tear tore torn;wind wound;bend bent;bind bound;dig dug;deal dealt;dream dreamt;burn burnt;learn learnt;smell smelt;spell spelt;spill spilt;lean leant;leap leapt;light lit;seek sought;shrink shrank shrunk;spin spun;spring sprang sprung;strike struck;swing swung;weave wove woven;weep wept;forgive forgave forgiven;child children;man men;woman women;foot feet;tooth teeth;mouse mice;goose geese;person people;wife wives;life lives;knife knives;leaf leaves;half halves;shelf shelves;wolf wolves;thief thieves;loaf loaves;calf calves;self selves;good better best;bad worse worst;far farther farthest further furthest;little less least'''
def bicim(w, turler):
    """Düzenli çekimler: çoğul, geçmiş, -ing, derece."""
    o = set(); s = w[-1]; unlu = 'aeiou'; y = s == 'y' and len(w) > 1 and w[-2] not in unlu; cvc = len(w) > 2 and s not in unlu + 'wxy' and w[-2] in unlu and w[-3] not in unlu and len(re.findall('[aeiouy]+', w)) == 1
    k = w + s if cvc else w[:-1] if s == 'e' else w
    if turler & {'noun', 'verb'}: o.add(w[:-1] + 'ies' if y else w + 'es' if re.search('(s|x|z|ch|sh)$', w) else w + 's'); o |= {w + 'es'} if s == 'o' else set()
    if 'verb' in turler: o |= {w[:-1] + 'ied' if y else k + 'ed', (w[:-2] + 'ying' if w.endswith('ie') else w + 'ing' if re.search('(ee|oe|ye)$', w) else k + 'ing')}
    if 'adjective' in turler and len(re.findall('[aeiouy]+', re.sub('e$', '', w))) <= (2 if y or s == 'e' else 1): b = w[:-1] + 'i' if y else k; o |= {b + 'er', b + 'est'}
    return o

def ingilizce():
    Y = {w for w in gzip.open(KOK + '/bartmassey/wordlists/yawl.txt.gz', 'rt').read().split()}; KABA = set(open(os.path.dirname(os.path.abspath(__file__)) + '/kaba-en.txt').read().split())
    kaba = lambda w: any(w.startswith(k) for k in KABA if k[-1] != '.') or w + '.' in KABA
    tam = {w for w in Y if 2 <= len(w) <= 15 and not kaba(w)}
    sik = C(); [sik.update({a: int(b)}) for a, b in (l.split() for l in open(KOK + '/hermitdave/frequencywords/content/2018/en/en_50k.txt'))]
    sev, tur = {}, collections.defaultdict(set); L = ['A1', 'A2', 'B1', 'B2', 'C1', 'C2']
    for f in ('cefrj-vocabulary-profile-1.5.csv', 'octanove-vocabulary-profile-c1c2-1.0.csv'):
        for r in csv.DictReader(open(KOK + '/openlanguageprofiles/olp-en-cefrj/' + f, encoding='utf-8-sig')):
            for w in r['headword'].split('/'):
                w = w.strip()
                if re.fullmatch('[a-z]{2,15}', w) and w in tam and r['CEFR'] in L: l = L.index(r['CEFR']) + 1; sev[w] = min(l, sev.get(w, 9)); tur[w] |= set(r['pos'].split()[:1])
    cmu = {}
    for l in open(KOK + '/cmusphinx/cmudict/cmudict.dict', encoding='utf8'): w, p = l.split('#')[0].split(None, 1); cmu.setdefault(w, p.strip())
    # Türkçe karşılık adayları: iki Vikisözlükten, sırayla
    aday = collections.defaultdict(list); PM = {'noun': 'noun', 'verb': 'verb', 'adj': 'adjective', 'adv': 'adverb'}
    def temiz(x):
        x = re.sub(r'\(.*?\)|\[.*?\]|“.*?”|".*?"', '', x); x = re.sub(r'\s+', ' ', x).strip(' .,:;!-'); return x if 1 < len(x) <= 26 and x.count(' ') <= 2 and not re.search(r'[0-9/=:+<>]|\b(olan|olarak|bir şey|biri|birini|için|ile ilgili|türü|adı|işi|sözcü|çekim|çoğul)\b', x) and x[0] == x[0].lower() else None
    for r in oku('en.tsv.gz'):
        if r[0] == 'e' and r[1] in tam:
            for z in r[4].split('¦'):
                a, _, k = z.partition('='); x = temiz(k)
                if x and not re.search('archaic|obsolete|vulgar|slang|derogatory', a): aday[r[1]].append((PM.get(r[2], r[2]), x, 1))
    for r in oku('tr.tsv.gz'):
        if r[0] == 'E' and r[1] in tam and r[2] in ('noun', 'verb', 'adj', 'adv', 'pron', 'conj', 'intj', 'num') and r[4] == '0':
            for z in re.split(r' \| |[,;]', r[5]):
                x = temiz(z)
                if x: aday[r[1]].append((PM.get(r[2], r[2]), x, 1))
    # Vikisözlük'ün Türkçe maddelerinden ters arama: açıklaması tam bu İngilizce kelime olan Türkçe kelimeler
    ters = collections.defaultdict(list)
    for r in oku('en.tsv.gz'):
        if r[0] == 't' and r[3] == '0' and r[1] == r[1].lower().replace('i̇', 'i') and len(r[1]) > 1:
            for z in re.split('[,;]', re.sub(r'\(.*?\)', '', r[4])):
                z = re.sub('^(to|a|an|the) ', '', z.strip(' .').lower())
                if z in tam and temiz(r[1]): ters[z].append((PM.get(r[2], r[2]), r[1], 0))
    for w, l in ters.items(): aday[w] += l
    # Elle yazılanlar: iki kaynakta da karşılığı olmayan seviyeli kelimeler
    for l in open(os.path.dirname(os.path.abspath(__file__)) + '/ek-en.txt', encoding='utf8'):
        a = l.strip().split('=')
        if len(a) == 2: aday[a[0]] = [(p, x.strip(), 1) for x in a[1].split(',') for p in (list(tur[a[0]]) or ['noun'])[:1]]
    # Yazım ikizleri (organise/organize) ve sıfattan türeyen zarflar kökünün karşılığını alır
    IKIZ = [('ise', 'ize'), ('ised', 'ized'), ('isation', 'ization'), ('our', 'or'), ('ourable', 'orable'), ('ourful', 'orful'), ('ourably', 'orably'), ('ouring', 'oring'), ('re', 'er'), ('elled', 'eled'), ('elling', 'eling'), ('ogue', 'og'), ('ilful', 'illful'), ('ilfully', 'illfully'), ('mme', 'm'), ('ence', 'ense'), ('ter', 'tre'), ('or', 'our'), ('ize', 'ise'), ('ization', 'isation'), ('l', 'll'), ('gement', 'gment'), ('gment', 'gement'), ('ae', 'e')]
    for w in sorted(sev):
        if aday[w]: continue
        for a, b in IKIZ:
            x = w[:-len(a)] + b
            if w.endswith(a) and aday.get(x): aday[w] = list(aday[x]); break
        if aday[w] or not w.endswith('ly'): continue
        for x in (w[:-2], w[:-3] + 'y', w[:-1] + 'e', w[:-4] if w.endswith('ally') else '', w[:-2] + 'le' if w.endswith('ly') else ''):
            m = [y for p, y, _ in aday.get(x, []) if p == 'adjective']
            if m: aday[w] = [('adverb', y + ' bir şekilde', 1) for y in m[:3] if len(y) < 16]; break
    # Çekimler
    duz = {x for w in sev for x in bicim(w, tur[w])} - set(sev)
    for x in duz: aday.pop(x, None)
    kokler = [w for w in tam if w in sev or w in aday and sik[w] >= 60]; form = {}
    for s in DUZENSIZ.split(';'):
        a = s.split()
        for x in a[1:]:
            if a[0] in kokler and x in tam: form[x] = a[0]
    for w in sorted(kokler, key=lambda w: (sev.get(w, 9), -sik[w])):
        for x in bicim(w, tur[w] or {p for p, _, _ in aday[w]}):
            if x in tam and x not in form and x not in sev and x != w: form.setdefault(x, w)
    # Tatoeba: karşılıkların sırası, cümlelerde birlikte geçme sayısıyla; örnek cümle
    SAKIN = re.compile(r'\b(kill|die[ds]?|dead|death|sex|drunk|beer|wine|alcohol|gun|blood|murder|suicide|drug|shot|hate|naked|virgin|rape|pregnan|hell|damn|stupid|idiot|kiss|bomb|weapon|smok|cigarett|whisk|vodka|god|allah|islam|muslim|christ|jew|israel|algeria|kabyl|terror|nazi|hitler|prison|jail|ugly|fat|divorc|slave|bitch|ass|shit|fuck|bastard|crap)', re.I)
    ist = set(kokler); kac = collections.defaultdict(C); top = C(); orn = collections.defaultdict(list)
    kucuk = lambda s: s.replace('I', 'ı').replace('İ', 'i').lower()
    for en, tr in oku('cumle.tsv.gz'):
        tr = re.sub('[\u200b-\u200f\ufeff]', '', tr).replace('\xa0', ' ')
        k = re.findall(r"[a-z]+(?:'[a-z]+)?", en.lower()); bk = {form.get(x, x) if x not in sev else x for x in k}; t = kucuk(tr); tk = t.split()
        for w in bk:
            if w not in ist or top[w] > 4000: continue
            top[w] += 1; g = set()
            for _, x, _ in aday[w]:
                y = re.sub(r'm[ae]k$', '', x) if x.endswith(('mak', 'mek')) else x
                y = y[:-1] if len(y) > 3 and y[-1] in 'pçtkaeıi' else y
                if y not in g and (any(z.startswith(y) for z in tk) if ' ' not in y else y in t): g.add(y); kac[w][x] += 1
        if 3 <= len(k) <= 9 and not SAKIN.search(en) and en[-1] in '.!?' and '"' not in en:
            for w in set(k):
                if w in ist and len(orn[w]) < 400: orn[w].append((en, tr))
    def zorluk(s): return sum(max(0, sev.get(x, sev.get(form.get(x, ''), 4)) - 1) for x in re.findall('[a-z]+', s.lower()))
    for w in kokler:
        for a, b in IKIZ:
            if w not in cmu and w.endswith(a) and w[:-len(a)] + b in cmu: cmu[w] = cmu[w[:-len(a)] + b]
    kart = {}; bos = []
    for w in kokler:
        a = []; [a.append((p, x)) for p, x, _ in aday[w] if (p, x) not in a]
        if not a: bos.append(w); continue
        t = tur[w]; puan = lambda i: (kac[w][a[i][1]] + 1.0) * (1.0 if i < 3 else 0.6) * (1 if not t or a[i][0] in t else 0.35)
        sira = sorted(range(len(a)), key=lambda i: -puan(i)); m = []
        for i in sira:
            x = a[i][1]
            if any(x == y or kucuk(x)[:5] == kucuk(y)[:5] and len(x) > 4 for y in m): continue
            if m and puan(i) < puan(sira[0]) * 0.12: break
            m.append(x)
            if len(m) == 3: break
        o = min(orn[w], key=lambda s: (zorluk(s[0]) + abs(len(s[0].split()) - 6) * .7 + (2 if re.search(r'\b(Tom|Mary)\b', s[0]) else 0) - (3 if any(kucuk(s[1]).find(re.sub('m[ae]k$', '', y)[:5]) >= 0 for y in m) else 0)), default=None)
        if o and not any(kucuk(o[1]).find(re.sub('m[ae]k$', '', y)[:4]) >= 0 for y in m): o = None if w not in sev else o
        i, s = ses(cmu[w]) if w in cmu else ('', '')
        kart[w.upper()] = '\t'.join([str(sev.get(w, 0)), i, s, ', '.join(x for x in m if x != 'bi'), o[0] if o else '', o[1] if o else '']).rstrip('\t')
    for t in GIZLI: kart.pop(t, None)
    n = len(kart)
    for x, b in form.items():
        if b.upper() in kart and x.upper() not in kart: i, s = ses(cmu[x]) if x in cmu else ('', ''); kart[x.upper()] = f'>{b.upper()}\t{i}\t{s}'.rstrip('\t')
    ikili = {w.upper() for w in tam if len(w) == 2 and sik[w] > 3000}
    easy = {k for k, v in kart.items() if v[0] in '123456' or v[0] == '>' and kart[v[1:].split('\t')[0]][0] in '123456'} | (ikili & set(kart))
    ag({w.upper() for w in tam}, 'en', 'en.tam'); ag(easy, 'en', 'en.bilinen'); satir(kart, 'en.kart')
    open('/tmp/kartsiz.txt', 'w').write('\n'.join(sorted((w for w in bos if w in sev), key=lambda w: (sev[w], w))))
    print('kök kart', n, 'seviyeli', len(sev), 'seviyeli kartsız', len([w for w in bos if w in sev])); print(C(sev[w.lower()] for w in kart if w.lower() in sev), 'örnekli', sum(v.count('\t') >= 4 for v in kart.values()))
if DIL == 'ekli':
    ag({tas(w.strip(), 'tr') for w in open('/tmp/ekli.txt', encoding='utf8')}, 'tr', 'tr.ekli'); sys.exit()
if DIL != 'en': turkce()
if DIL != 'tr': ingilizce()
