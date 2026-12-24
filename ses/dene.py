import time, sys, os, torch, numpy as np, soundfile as sf, gc, subprocess, re, voxcpm
t0 = time.time(); say = lambda *a: print(f"[{time.time()-t0:6.0f}s]", *a, flush=True)
d = os.path.dirname(voxcpm.__file__)
print(subprocess.run(f"grep -n 'dtype\\|setup_cache\\|bfloat16' {d}/model/voxcpm2.py | cut -c1-170 | head -60; grep -n 'def setup_cache' -A12 {d}/modules/minicpm4/model.py", shell=True, capture_output=True, text=True).stdout)
sys.path.insert(0, "ses"); from model import yukle
mem = lambda e: say(e, subprocess.run("free -m | tail -2 | cut -c1-60", shell=True, capture_output=True, text=True).stdout.replace("\n", " | "))
m = yukle(); mem("yüklendi")
import traceback
os.makedirs("/tmp/o/dene", exist_ok=True)
def g(ad, metin, **k):
    try:
        torch.manual_seed(7); a = time.time(); w = np.asarray(m.generate(text=metin, cfg_value=2.0, retry_badcase=False, **k)).squeeze(); n = len(w)/48000
        sf.write(f"/tmp/o/dene/{ad}.wav", w, 48000); say(ad, f"{n:.1f} sn ses, {time.time()-a:.0f} sn sürdü, {(time.time()-a)/n:.1f} kat"); mem(ad)
    except Exception: traceback.print_exc()
T = "(A cheerful Turkish woman in her thirties, warm game show host)Kırk yedi. Çaylar hazırsa torba da hazır."
g("a10", T, inference_timesteps=10); g("a6", T, inference_timesteps=6)
g("noel", "(An old man, Santa Claus, very deep warm hearty bass voice, slow, jolly)Ho ho ho! Geyikler park etti, başlayalım.", inference_timesteps=10)
g("klon", "Seksen iki.", inference_timesteps=10, prompt_wav_path="/tmp/o/dene/a10.wav", prompt_text="Kırk yedi. Çaylar hazırsa torba da hazır.", reference_wav_path="/tmp/o/dene/a10.wav")
from faster_whisper import WhisperModel
k = WhisperModel("large-v3-turbo", device="cpu", compute_type="int8"); mem("kulak")
for f in sorted(os.listdir("/tmp/o/dene")): say(f, " ".join(x.text for x in k.transcribe(f"/tmp/o/dene/{f}", language="tr")[0]))
