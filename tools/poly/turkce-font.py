"""Fredoka'nın bu alt kümesinde ş, Ş, ğ, Ğ, İ hazır harf olarak yok; tarayıcı işareti yanlış yere koyuyor. Hazır harfleri birleşik glif olarak ekler."""
import struct, sys
def oku(f):
    d = open(f, 'rb').read(); n = struct.unpack('>H', d[4:6])[0]; T = {}
    for i in range(n): t, _, o, l = struct.unpack('>4sIII', d[12+16*i:28+16*i]); T[t.decode()] = d[o:o+l]
    return d[:4], T
def harita(c):
    n = struct.unpack('>H', c[2:4])[0]; s = next(struct.unpack('>I', c[8+8*i:12+8*i])[0] for i in range(n) if c[4+8*i:8+8*i] == b'\0\3\0\1'); c = c[s:]
    k = struct.unpack('>H', c[6:8])[0] // 2; v = lambda o, t='H': struct.unpack(f'>{k}{t}', c[o:o+2*k]); en, st, de, ro = v(14), v(16+2*k), v(16+4*k), v(16+6*k); m = {}
    for i in range(k):
        for ch in range(st[i], en[i]+1):
            if ch == 0xFFFF: continue
            g = (ch + de[i]) & 0xFFFF if ro[i] == 0 else struct.unpack('>H', c[16+6*k+2*i+ro[i]+2*(ch-st[i]):][:2])[0]
            if ro[i] and g: g = (g + de[i]) & 0xFFFF
            if g: m[ch] = g
    return m
def cmap(m):
    ks = sorted(m); seg = []
    for c in ks:
        if seg and c == seg[-1][1]+1 and m[c]-c == seg[-1][2]: seg[-1][1] = c
        else: seg.append([c, c, m[c]-c])
    seg.append([0xFFFF, 0xFFFF, 1]); k = len(seg); e = 1
    while e*2 <= k: e *= 2
    import math
    b = struct.pack('>HHHH', 2*k, 2*e, int(math.log2(e)), 2*(k-e)) + b''.join(struct.pack('>H', s[1]) for s in seg) + b'\0\0' + b''.join(struct.pack('>H', s[0]) for s in seg) + b''.join(struct.pack('>H', s[2] & 0xFFFF) for s in seg) + b'\0\0'*k
    t = struct.pack('>HHH', 4, 6+len(b), 0) + b
    return struct.pack('>HHHHIHHI', 0, 2, 0, 3, 20, 3, 1, 20) + t
def yap(src, dst):
    tag, T = oku(src); m = harita(T['cmap']); ng = struct.unpack('>H', T['maxp'][4:6])[0]; lf = struct.unpack('>h', T['head'][50:52])[0]; nh = struct.unpack('>H', T['hhea'][34:36])[0]
    loca = list(struct.unpack(f'>{ng+1}{"I" if lf else "H"}', T['loca'][:(ng+1)*(4 if lf else 2)])); loca = loca if lf else [2*x for x in loca]; glyf = bytearray(T['glyf'][:loca[-1]])
    box = lambda g: struct.unpack('>4h', glyf[loca[g]+2:loca[g]+10]); adv = lambda g: struct.unpack('>H', T['hmtx'][4*min(g, nh-1):][:2])[0]
    hm = [(adv(g), struct.unpack('>h', T['hmtx'][4*g+2:4*g+4] if g < nh else T['hmtx'][4*nh+2*(g-nh):][:2])[0]) for g in range(ng)]
    eksik = []
    for ch, a, i in (('ş', 's', 0x327), ('Ş', 'S', 0x327), ('ğ', 'g', 0x306), ('Ğ', 'G', 0x306), ('İ', 'I', 0x307)):
        if ord(ch) in m: continue
        if i not in m or ord(a) not in m: eksik.append(ch); continue
        A, I = m[ord(a)], m[i]; x0, y0, x1, y1 = box(A); u0, v0, u1, v1 = box(I); dx = round((x0+x1)/2 - (u0+u1)/2)
        # Üstteki işaret, aynı fontta hazır duran harflerdeki boşlukla oturur
        ref = {0x327: ('ç', 'c'), 0x306: ('ö', 'o'), 0x307: ('ö', 'o')}[i]; R, r = box(m[ord(ref[0])]), box(m[ord(ref[1])])
        dy = (R[1] - v0 if i == 0x327 else y1 + (68 if a == 'I' else 40) * struct.unpack('>H', T['head'][18:20])[0] // 1000 - v0)
        g = struct.pack('>h4h', -1, min(x0, u0+dx), min(y0, v0+dy), max(x1, u1+dx), max(y1, v1+dy)) + struct.pack('>HHhh', 0x0023 | 0x0200, A, 0, 0) + struct.pack('>HHhh', 0x0003, I, dx, dy)
        g += b'\0' * (-len(g) % 4); glyf += g; loca.append(len(glyf)); m[ord(ch)] = ng; hm.append((adv(A), min(x0, u0+dx))); ng += 1
    T['glyf'] = bytes(glyf); T['loca'] = struct.pack(f'>{ng+1}I', *loca); T['cmap'] = cmap(m); T['hmtx'] = b''.join(struct.pack('>Hh', *x) for x in hm)
    h = bytearray(T['head']); h[50:52] = b'\0\1'; h[8:12] = b'\0'*4; T['head'] = bytes(h); h = bytearray(T['hhea']); h[34:36] = struct.pack('>H', ng); T['hhea'] = bytes(h); h = bytearray(T['maxp']); h[4:6] = struct.pack('>H', ng)
    h[28:30] = struct.pack('>H', max(2, struct.unpack('>H', h[28:30])[0])); h[30:32] = struct.pack('>H', max(1, struct.unpack('>H', h[30:32])[0])); T['maxp'] = bytes(h)
    T['post'] = struct.pack('>I', 0x30000) + T['post'][4:32]
    for k in ('prep', 'gasp'): T.pop(k, None)
    ks = sorted(T); e = 1
    while e*2 <= len(ks): e *= 2
    import math
    sm = lambda b: sum(struct.unpack(f'>{len(b)//4}I', b)) & 0xFFFFFFFF
    out = tag + struct.pack('>HHHH', len(ks), 16*e, int(math.log2(e)), 16*(len(ks)-e)); off = 12 + 16*len(ks); body = b''
    for k in ks: b = T[k] + b'\0' * (-len(T[k]) % 4); out += struct.pack('>4sIII', k.encode(), sm(b), off, len(T[k])); body += b; off += len(b)
    f = bytearray(out + body); adj = (0xB1B0AFBA - sm(bytes(f))) & 0xFFFFFFFF; i = next(struct.unpack('>I', f[12+16*j+8:12+16*j+12])[0] for j in range(len(ks)) if ks[j] == 'head'); f[i+8:i+12] = struct.pack('>I', adj)
    open(dst, 'wb').write(f); print(dst, len(f), 'eksik', eksik)
for w in ('bold', 'medium'): yap(f'app/src/main/res/font/fredoka_{w}.ttf', f'app/src/main/assets/poly/fredoka_{w}.ttf')
