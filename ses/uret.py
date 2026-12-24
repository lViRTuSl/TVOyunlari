"""Sesleri VoxCPM2 ile üretir. Ses önce tarifle bir kez kurulur, öbür cümleler o sesi örnek alır; böylece hepsi aynı kişi gibi çıkar.
kullanım: uret.py <ses> <çıktı klasörü> [satır dosyası: ad<TAB>cümle]"""
import inspect, os, sys, time
import numpy as np, soundfile as sf, torch
from voxcpm import VoxCPM

SESLER = {
    "kadin": ("A cheerful Turkish woman in her thirties, lively family game show host, warm, natural and expressive, clear pronunciation, smiling",
              "Herkes yerini aldıysa, çaylar da hazırsa, tombalaya başlıyoruz. Kartlar dağıtıldı, dostluklar kısa süreliğine askıya alındı."),
    "erkek": ("A cheerful Turkish man in his forties, lively family game show host, warm baritone, natural and expressive, clear pronunciation, smiling",
              "Herkes yerini aldıysa, çaylar da hazırsa, tombalaya başlıyoruz. Kartlar dağıtıldı, dostluklar kısa süreliğine askıya alındı."),
    "noel1": ("An old man, Santa Claus, very deep, warm and hearty bass voice, slow, jolly, chuckling",
              "Ho ho ho! Merhaba çocuklar, merhaba büyükler. Geyikler park etti, çuval doldu taştı. Haydi, başlayalım!"),
    "noel2": ("A jolly seventy year old grandfather, deep raspy voice, cozy storyteller, laughing with his belly, warm and playful",
              "Ho ho ho! Merhaba çocuklar, merhaba büyükler. Geyikler park etti, çuval doldu taştı. Haydi, başlayalım!"),
}
ORNEK = {
    "normal": ["Kırk yedi.", "Seksen iki.", "Birinci çinko! Kurdele kesildi, bahaneler de birazdan çıkar.",
               "Bu top kimseye uğramadı, yanlış adrese gelmiş.", "Tombala! Komşular duydu, birazdan kapı çalar."],
    "noel": ["Kırk yedi.", "Seksen iki.", "Ho ho ho! Birinci çinko bacadan girdi.",
             "Çuvalda daha çok top var, sırtım şahit.", "Tombala! Kurabiyeler benden, ho ho ho!"],
}
ses, out = sys.argv[1], sys.argv[2]
tarif, ilk = SESLER[ses]
os.makedirs(out, exist_ok=True); torch.manual_seed(int(os.environ.get("TOHUM", "7"))); torch.set_num_threads(os.cpu_count())
t0 = time.time(); say = lambda *a: print(f"[{time.time()-t0:6.0f}s]", *a, flush=True)
print(inspect.signature(VoxCPM.from_pretrained)); print(inspect.signature(VoxCPM.generate))
kw = {k: v for k, v in {"load_denoiser": False, "optimize": False, "device": "cpu"}.items() if k in str(inspect.signature(VoxCPM.from_pretrained))}
m = VoxCPM.from_pretrained("openbmb/VoxCPM2", **kw); sr = m.tts_model.sample_rate
say("model hazır", sr, next(m.tts_model.parameters()).dtype)

import re, librosa
from faster_whisper import WhisperModel
kulak = WhisperModel("large-v3-turbo", device="cpu", compute_type="int8"); say("kulak hazır")
BIR = " bir iki üç dört beş altı yedi sekiz dokuz".split(" "); ON = " on yirmi otuz kırk elli altmış yetmiş seksen doksan".split(" ")
def sade(t):
    t = t.replace("I", "ı").replace("İ", "i").lower()
    t = re.sub(r"(\d+)\.", lambda m: {"1": "birinci", "2": "ikinci", "3": "üçüncü"}.get(m[1], m[1]), t) if re.match(r"\s*\d+\. \w", t) else t
    t = re.sub(r"\d+", lambda m: f" {ON[int(m[0])//10 % 10]} {BIR[int(m[0]) % 10]} ", t)
    return re.sub(r"[^a-zçğıöşü]", "", t)
def fark(a, b):
    p = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        o = p; p = [i]
        for j, y in enumerate(b, 1): p.append(min(o[j] + 1, p[j-1] + 1, o[j-1] + (x != y)))
    return p[-1] / max(1, len(a))

def kirp(w):
    """Baştaki ve sondaki sessizliği kısaltır."""
    a, (b, e) = librosa.effects.trim(w, top_db=38, frame_length=1024, hop_length=256)
    return w[max(0, b - int(.04*sr)):min(len(w), e + int(.12*sr))]
def olc(w, metin):
    s16 = librosa.resample(w, orig_sr=sr, target_sr=16000)
    yazi = " ".join(x.text for x in kulak.transcribe(np.pad(s16, 4000), language="tr", beam_size=3, condition_on_previous_text=False)[0]).strip()
    f0 = librosa.yin(s16, fmin=55, fmax=420, sr=16000); g = librosa.feature.rms(y=s16)[0]; n = min(len(f0), len(g)); f0 = f0[:n][g[:n] > .15 * g.max()]
    bos, uzun = 0, 0
    for x in g < .02 * g.max(): bos = bos + 1 if x else 0; uzun = max(uzun, bos)
    d = len(w) / sr
    return dict(hata=fark(sade(metin), sade(yazi)), hiz=len(sade(metin)) / d, ses=float(np.median(f0)), oynak=float(np.std(12*np.log2(f0/np.median(f0)))), bosluk=uzun*512/16000, sure=d, yazi=yazi)

ozet = {}
def yap(ad, metin, tarifli="", dene=3, **k):
    en = None
    for t in range(dene):
        torch.manual_seed(int(os.environ.get("TOHUM", "7")) + 1000*t + sum(map(ord, ad))); a = time.time()
        w = kirp(np.asarray(m.generate(text=tarifli + metin, cfg_value=2.0, inference_timesteps=10, **k)).squeeze().astype(np.float32))
        o = olc(w, metin); o["kat"] = (time.time() - a) / o["sure"]
        puan = o["hata"] + (.3 if not 5 < o["hiz"] < 22 else 0) + (.3 if o["bosluk"] > .9 else 0) + (.3 if REF and abs(12*np.log2(o["ses"]/REF)) > 5 else 0)
        if en is None or puan < en[0]: en = (puan, w, o)
        if puan < .08: break
    puan, w, o = en; sf.write(f"{out}/{ad}.wav", w, sr); ozet[ad] = o
    say(f"{ad} deneme={t+1} puan={puan:.2f} " + " ".join(f"{x}={o[x]:.2f}" for x in ("hata", "hiz", "ses", "oynak", "bosluk", "sure", "kat")) + f" | {metin} | {o['yazi']}")
    return o

REF = None; ref = f"ses/{ses}.wav"
if os.path.exists(ref):
    r = {"prompt_wav_path": ref, "prompt_text": ilk, "reference_wav_path": ref}; REF = olc(librosa.load(ref, sr=sr)[0], ilk)["ses"]
else:
    REF = yap("00", ilk, f"({tarif})")["ses"]; p = f"{out}/00.wav"; r = {"prompt_wav_path": p, "prompt_text": ilk, "reference_wav_path": p}
satir = [l.rstrip("\n").split("\t") for l in open(sys.argv[3])] if len(sys.argv) > 3 else [(f"{i+1:02d}", s) for i, s in enumerate(ORNEK["noel" if ses.startswith("noel") else "normal"])]
for ad, s in satir: yap(ad, s, **r)
say("ORTALAMA " + " ".join(f"{x}={np.mean([o[x] for o in ozet.values()]):.2f}" for x in ("hata", "hiz", "ses", "oynak", "sure", "kat")))
