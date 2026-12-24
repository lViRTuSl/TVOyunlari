import time, sys, os, torch, numpy as np, soundfile as sf, gc, subprocess, re, voxcpm
t0 = time.time(); say = lambda *a: print(f"[{time.time()-t0:6.0f}s]", *a, flush=True)
sys.path.insert(0, "ses"); from model import yukle
mem = lambda e: say(e, subprocess.run("free -m | tail -2 | cut -c1-60", shell=True, capture_output=True, text=True).stdout.replace("\n", " | "))
m = yukle(); mem("yüklendi")
print("önbellek", m.tts_model.base_lm.kv_cache.max_length if hasattr(m.tts_model.base_lm.kv_cache, "max_length") else "?")
import traceback
os.makedirs("/tmp/o/dene", exist_ok=True)
def g(ad, metin, **k):
    try:
        torch.manual_seed(7); a = time.time(); w = np.asarray(m.generate(text=metin, cfg_value=2.0, retry_badcase=False, **k)).squeeze(); n = len(w)/48000
        sf.write(f"/tmp/o/dene/{ad}.wav", w, 48000); say(ad, f"{n:.1f} sn ses, {time.time()-a:.0f} sn sürdü, {(time.time()-a)/n:.1f} kat"); mem(ad)
    except Exception: traceback.print_exc()
T = "(A cheerful Turkish woman in her thirties, warm game show host)Kırk yedi. Çaylar hazırsa torba da hazır."
g("a10", T, inference_timesteps=10)
g("noel", "(An old man, Santa Claus, very deep warm hearty bass voice, slow, jolly)Ho ho ho! Geyikler park etti, başlayalım.", inference_timesteps=10)
import cProfile, pstats
kl = dict(prompt_wav_path="/tmp/o/dene/a10.wav", prompt_text="Kırk yedi. Çaylar hazırsa torba da hazır.", reference_wav_path="/tmp/o/dene/a10.wav")
p = cProfile.Profile(); p.enable(); g("klon", "Bu top kimseye uğramadı, yanlış adrese gelmiş.", inference_timesteps=10, **kl); p.disable(); pstats.Stats(p).sort_stats("tottime").print_stats(8)
import model
from torch import nn
def sekiz(mod):
    for ad, c in list(mod.named_children()):
        if isinstance(c, nn.Linear): s = nn.Sequential(c); torch.ao.quantization.quantize_dynamic(s, {nn.Linear: torch.ao.quantization.per_channel_dynamic_qconfig}, inplace=True); setattr(mod, ad, s[0])
        else: sekiz(c)
sekiz(m.tts_model.feat_decoder); gc.collect(); mem("çözücü 8 bit")
g("a10_8", T, inference_timesteps=10); g("klon_8", "Bu top kimseye uğramadı, yanlış adrese gelmiş.", inference_timesteps=10, **kl)
import librosa
from faster_whisper import WhisperModel
k = WhisperModel("large-v3-turbo", device="cpu", compute_type="int8"); mem("kulak")
for f in sorted(os.listdir("/tmp/o/dene")): say(f, " ".join(x.text for x in k.transcribe(librosa.load(f"/tmp/o/dene/{f}", sr=16000)[0], language="tr")[0]))

L = lambda f: librosa.power_to_db(librosa.feature.melspectrogram(y=librosa.load(f"/tmp/o/dene/{f}.wav", sr=24000)[0], sr=24000, n_mels=80))
for a, b in (("a10", "a10_8"), ("klon", "klon_8")):
    x, y = L(a), L(b); n = min(x.shape[1], y.shape[1]); say("fark", a, x.shape, y.shape, f"{np.abs(x[:, :n]-y[:, :n]).mean():.1f} dB")
