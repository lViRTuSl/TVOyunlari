"""Eski WebView'ın yazı tipi denetimi, gliflerdeki "çakışan çizgi" işaretini (0x40) hatalı sayıp dosyayı reddeder. İşaret temizlenir, harfler aynı kalır."""
import struct, sys
for p in sys.argv[1:]:
    d = bytearray(open(p, 'rb').read()); n = struct.unpack('>H', d[4:6])[0]; T = {}
    for i in range(n): t, c, o, l = struct.unpack('>4sIII', d[12+16*i:28+16*i]); T[t.decode()] = (o, l, 12+16*i)
    ng = struct.unpack('>H', d[T['maxp'][0]+4:T['maxp'][0]+6])[0]; lf = struct.unpack('>h', d[T['head'][0]+50:T['head'][0]+52])[0]; lo = T['loca'][0]; g0 = T['glyf'][0]
    loca = [x if lf else 2*x for x in struct.unpack(f'>{ng+1}{"I" if lf else "H"}', d[lo:lo+(ng+1)*(4 if lf else 2)])]; k = 0
    for i in range(ng):
        if loca[i+1] <= loca[i]: continue
        a = g0+loca[i]; nc = struct.unpack('>h', d[a:a+2])[0]
        if nc <= 0: continue
        ends = struct.unpack(f'>{nc}H', d[a+10:a+10+2*nc]); il = struct.unpack('>H', d[a+10+2*nc:a+12+2*nc])[0]; q = a+12+2*nc+il; left = ends[-1]+1
        while left > 0:
            f = d[q]
            if f & 0x40: d[q] = f & ~0x40; k += 1
            left -= 1; q += 1
            if f & 8: left -= d[q]; q += 1
    h = T['head'][0]; d[h+8:h+12] = b'\0'*4; top = lambda b: sum(struct.unpack(f'>{(len(b)+3)//4}I', bytes(b)+b'\0'*(-len(b) % 4))) & 0xFFFFFFFF
    for o, l, r in T.values(): d[r+4:r+8] = struct.pack('>I', top(d[o:o+l]))
    d[h+8:h+12] = struct.pack('>I', (0xB1B0AFBA - top(d)) & 0xFFFFFFFF); open(p, 'wb').write(d); print(p, k, list(T))
