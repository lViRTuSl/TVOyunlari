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

def yap(ad, metin, **k):
    a = time.time(); w = np.asarray(m.generate(text=metin, cfg_value=2.0, inference_timesteps=10, **k)).squeeze()
    sf.write(f"{out}/{ad}.wav", w, sr); d = len(w) / sr; say(f"{ad}: {d:.1f} sn ses, {(time.time()-a)/d:.1f} kat süre | {metin}")

ref = f"ses/{ses}.wav"
if os.path.exists(ref): r = {"prompt_wav_path": ref, "prompt_text": ilk, "reference_wav_path": ref}
else:
    yap("00", f"({tarif}){ilk}"); p = f"{out}/00.wav"; r = {"prompt_wav_path": p, "prompt_text": ilk, "reference_wav_path": p}
satir = [l.rstrip("\n").split("\t") for l in open(sys.argv[3])] if len(sys.argv) > 3 else [(f"{i+1:02d}", s) for i, s in enumerate(ORNEK["noel" if ses.startswith("noel") else "normal"])]
for ad, s in satir: yap(ad, s, **r)
