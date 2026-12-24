"""Sesleri VoxCPM2 ile üretir, sonra konuşmayı yazıya çevirip aslıyla karşılaştırır.
uret.py aday <klasör>                      ses adayları (tariften)
uret.py <ses> <klasör> <parça> <kaç> [ad,ad…]  ses/<ses>.wav + .txt örnek alınarak satırlar"""
import gc, json, os, re, subprocess, sys, time
import librosa, numpy as np, soundfile as sf, torch
sys.path.insert(0, "ses"); from model import yukle
SR = 48000; t0 = time.time(); say = lambda *a: print(f"[{time.time()-t0:6.0f}s]", *a, flush=True)
N = "Kartlar dağıtıldı, çaylar da hazır. Herkes yerini aldıysa, tombalaya başlıyoruz! Bakalım bugün şans kimin yanında."
B = "Merhaba çocuklar, merhaba büyükler! Geyikler park etti, çuval doldu taştı. Ho, ho, ho! Haydi bakalım, başlayalım."
ADAY = {
    "kadin1": ("A warm Turkish woman in her forties, medium-low friendly voice, relaxed and natural, smiling storyteller", N, 11),
    "kadin2": ("A Turkish woman in her thirties, natural conversational voice, warm, playful, medium pitch, clear", N, 12),
    "erkek1": ("A warm Turkish man in his forties, friendly baritone voice, relaxed natural game night host, smiling", N, 13),
    "erkek2": ("A middle-aged Turkish radio host, man, rich warm low voice, playful, expressive and natural", N, 14),
    "noel1": ("An old man with a very deep, low bass voice, slow, warm, hearty and jolly like Santa Claus", B, 15),
    "noel2": ("Santa Claus, elderly man, deep booming low-pitched voice, calm, slow, warm, gentle laugh", B, 16),
    "noel3": ("A big old grandfather, very low rumbling voice, slow, kind, cheerful", B, 17),
}
ses, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True)
adim = int(os.environ.get("ADIM", "7")); tohum = int(os.environ.get("TOHUM", "7"))
m = yukle(tur="bf16" if os.uname().machine == "aarch64" else "8bit"); say("model hazır")
# Örnek ses her cümlede yeniden kodlanmasın
asil, kasa = m.tts_model.build_prompt_cache, {}
def saklayan(*a, **k):
    o = repr((a, sorted(k.items())))
    if o not in kasa: kasa[o] = asil(*a, **k); say("örnek ses kodlandı")
    return kasa[o]
m.tts_model.build_prompt_cache = saklayan

def kirp(w):
    _, (b, e) = librosa.effects.trim(w, top_db=36, frame_length=1024, hop_length=256)
    return w[max(0, b - int(.08*SR)):min(len(w), e + int(.15*SR))]
def yap(ad, metin, tohum, **k):
    torch.manual_seed(tohum); a = time.time()
    w = kirp(np.asarray(m.generate(text=metin, cfg_value=2.0, retry_badcase=False, max_len=min(400, 12 + len(metin)), **k)).squeeze().astype(np.float32))
    sf.write(f"{out}/{ad}.wav", w, SR); say(f"{ad} {len(w)/SR:.1f} sn, {time.time()-a:.0f} sn sürdü")

if ses == "aday": satir = [(ad, v[1]) for ad, v in ADAY.items()]; [yap(ad, f"({t}){x}", s, inference_timesteps=10) for ad, (t, x, s) in ADAY.items()]
else:
    p, n = int(sys.argv[3]), int(sys.argv[4]); sec = sys.argv[5].split(",") if len(sys.argv) > 5 and sys.argv[5] else None
    satir = [tuple(l.split("\t")) for l in subprocess.run([sys.executable, "ses/satirlar.py", "noel" if ses.startswith("noel") else "normal", "0", "1"], capture_output=True, text=True).stdout.splitlines()]
    satir = [x for x in satir if not sec or x[0] in sec][p::n]
    ref = f"ses/{ses}.wav"; r = dict(prompt_wav_path=ref, prompt_text=open(f"ses/{ses}.txt", encoding="utf-8").read().strip(), reference_wav_path=ref)
    hata = 0
    for ad, s in satir:
        if hata > 4: break
        try: yap(ad, s, tohum + sum(map(ord, ad)), inference_timesteps=adim, **r)
        except Exception as e: hata += 1; say(ad, "HATA", repr(e)[:200])
del m; gc.collect()

# Kontrol: kısa kayıtlar yarım dakikalık bantlara dizilir, kelimeler zamanına göre kaydına dağıtılır
from faster_whisper import WhisperModel
kulak = WhisperModel("large-v3-turbo", device="cpu", compute_type="int8"); say("kulak hazır")
bant, yer, sonuc = np.zeros(0, np.float32), [], {}
def dinle():
    global bant, yer
    if not yer: return
    yazi = {ad: "" for ad, _, _ in yer}
    for s in kulak.transcribe(bant, language="tr", beam_size=2, word_timestamps=True, condition_on_previous_text=False)[0]:
        for k in s.words:
            o = (k.start + k.end) / 2; ad = min(yer, key=lambda y: 0 if y[1] - .3 <= o <= y[2] + .3 else min(abs(o - y[1]), abs(o - y[2])))[0]; yazi[ad] += k.word
    for ad, t in yazi.items(): sonuc[ad] = t.strip()
    bant, yer = np.zeros(0, np.float32), []
for ad, s in satir:
    if not os.path.exists(f"{out}/{ad}.wav"): continue
    w = librosa.load(f"{out}/{ad}.wav", sr=16000)[0]
    if len(bant) + len(w) > 28 * 16000: dinle()
    a = len(bant) / 16000 + .5; bant = np.concatenate([bant, np.zeros(8000, np.float32), w, np.zeros(8000, np.float32)]); yer.append((ad, a, a + len(w) / 16000))
dinle(); json.dump({ad: [s, sonuc.get(ad, "")] for ad, s in satir}, open(f"{out}/yazi.json", "w"), ensure_ascii=False, indent=0); say("bitti")
