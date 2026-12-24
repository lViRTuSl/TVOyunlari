"""VoxCPM2'yi işlemcide makul hızda çalıştırır: dil modellerinin doğrusal katmanları 8 bite iner, kalan kısım float32 olur."""
import gc, os, torch
from torch import nn
from voxcpm import VoxCPM

def yukle(boy=700, cozucu8=False, tur="8bit"):
    torch.set_num_threads(os.cpu_count())
    m = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False, optimize=False, device="cpu"); t = m.tts_model
    if tur == "bf16":  # bf16 komutu olan işlemciler (Arm Neoverse N2)
        t.config.max_length = boy
        for lm in (t.base_lm, t.residual_lm): lm.setup_cache(1, boy, "cpu", torch.bfloat16)
        gc.collect(); return m
    torch.backends.quantized.engine = "x86" if "x86" in torch.backends.quantized.supported_engines else "fbgemm"
    def sekiz(mod):
        for ad, c in list(mod.named_children()):
            if isinstance(c, nn.Linear):
                s = nn.Sequential(c.float()); torch.ao.quantization.quantize_dynamic(s, {nn.Linear: torch.ao.quantization.per_channel_dynamic_qconfig}, inplace=True); setattr(mod, ad, s[0])
            else: sekiz(c)
    # Önbellek 8192 adımlık geliyor; cümlelerimiz kısa, küçülünce hem bellek hem süre düşer
    t.config.max_length = boy
    for lm in (t.base_lm, t.residual_lm): lm.setup_cache(1, boy, "cpu", torch.float32); sekiz(lm); gc.collect()
    if cozucu8: sekiz(t.feat_decoder)
    t.float(); t.config.dtype = "float32"
    gc.collect(); return m
