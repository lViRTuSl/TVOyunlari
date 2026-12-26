"""Seslendirilecek satırlar: satirlar.py <normal|noel> <parça> <kaç parça>  →  ad<TAB>cümle"""
import sys
tur, p, n = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]); noel = tur == "noel"
BIR = " bir iki üç dört beş altı yedi sekiz dokuz".split(" "); ON = " on yirmi otuz kırk elli altmış yetmiş seksen doksan".split(" ")
buyuk = lambda s: ("İ" if s[0] == "i" else s[0].upper()) + s[1:]
ho = "Ho ho ho! " if noel else ""
l = [("cinko1", ho + "Birinci çinko!"), ("cinko2", ho + "İkinci çinko!"), ("tam1", ho + "Tombala!"), ("tam2", ho + "İkinci tombala!"), ("tam3", ho + "Üçüncü tombala!"),
     ("yap1", ho + "Bingo!"), ("yap2", ho + "İkinci bingo!"), ("yap3", ho + "Üçüncü bingo!"), ("tebrik", ho + "Tebrikler!")]
for s in open("app/src/main/assets/sakalar.tsv", encoding="utf-8"):
    ad, ekran, *k = s.rstrip("\n").split("\t"); 
    if noel or not ad.startswith("noel_"): l.append((ad, (k[0] if k and k[0] else ekran)))
if not noel: l += [tuple(x.rstrip("\n").split("\t")) for x in open("ses/uno.tsv", encoding="utf-8")]
if not noel: l += [tuple(x.rstrip("\n").split("\t")) for x in open("ses/okey.tsv", encoding="utf-8")]
if not noel: l += [tuple(x.rstrip("\n").split("\t")) for x in open("ses/tabu.tsv", encoding="utf-8")]
l += [(f"s{i}", buyuk(f"{ON[i//10]} {BIR[i%10]}".strip()) + ".") for i in range(1, 91)]
print("\n".join("\t".join(x) for x in l[p::n]))
