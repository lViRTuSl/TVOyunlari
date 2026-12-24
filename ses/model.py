"""VoxCPM2'yi işlemcide makul hızda çalıştırır: dil modellerinin doğrusal katmanları 8 bite iner, kalan kısım float32 olur."""
import gc, os, torch
from torch import nn
from voxcpm import VoxCPM

def yukle():
    torch.set_num_threads(os.cpu_count())
    m = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False, optimize=False, device="cpu"); t = m.tts_model
    torch.backends.quantized.engine = "x86" if "x86" in torch.backends.quantized.supported_engines else "fbgemm"
    def sekiz(mod):
        for ad, c in list(mod.named_children()):
            if isinstance(c, nn.Linear):
                s = nn.Sequential(c.float()); torch.ao.quantization.quantize_dynamic(s, {nn.Linear}, dtype=torch.qint8, inplace=True); setattr(mod, ad, s[0])
            else: sekiz(c)
    for lm in (t.base_lm, t.residual_lm): sekiz(lm); gc.collect()
    t.float(); t.config.dtype = "float32"
    for lm in (t.base_lm, t.residual_lm):
        if getattr(lm, "kv_cache", None) is not None or hasattr(lm, "setup_cache"): lm.setup_cache(1, t.config.max_length, "cpu", torch.float32)
    gc.collect(); return m
