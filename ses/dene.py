import time, torch, numpy as np, soundfile as sf, os, gc, inspect, subprocess, cProfile, pstats
from voxcpm import VoxCPM
t0 = time.time(); say = lambda *a: print(f"[{time.time()-t0:6.0f}s]", *a, flush=True)
mem = lambda e: say(e, subprocess.run("free -m | tail -2; grep -E 'VmRSS|VmSwap' /proc/%d/status" % os.getpid(), shell=True, capture_output=True, text=True).stdout.replace("\n", " | "))
print(inspect.signature(VoxCPM.generate)); print(torch.__config__.parallel_info()[:400]); torch.set_num_threads(2)
m = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False, optimize=False, device="cpu"); gc.collect(); mem("yüklendi")
for n, c in m.tts_model.named_children(): say(n, sum(p.numel() for p in c.parameters())/1e6, "M", next(c.parameters(), torch.zeros(1)).dtype)
def g(ad, **k):
    a = time.time(); w = np.asarray(m.generate(text="(A cheerful Turkish woman, warm voice)Kırk yedi. Çaylar hazırsa torba da hazır.", retry_badcase=False, **k)).squeeze(); d = len(w)/48000
    say(ad, f"{d:.1f} sn ses, {time.time()-a:.0f} sn sürdü, {(time.time()-a)/d:.1f} kat"); mem(ad)
g("10 adım", cfg_value=2.0, inference_timesteps=10)
p = cProfile.Profile(); p.enable(); g("5 adım", cfg_value=2.0, inference_timesteps=5); p.disable(); pstats.Stats(p).sort_stats("tottime").print_stats(14)
