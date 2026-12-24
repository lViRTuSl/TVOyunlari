"""Piper ile sayı ve duyuru seslerini üretir (OGG)."""
import subprocess, sys
m, out = sys.argv[1:3]
bir = ["", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz"]
on = ["", "on", "yirmi", "otuz", "kırk", "elli", "altmış", "yetmiş", "seksen", "doksan"]
say = {f"n{n:02d}": f"{on[n // 10]} {bir[n % 10]}".strip().capitalize() + "!" for n in range(1, 91)}
say |= {"s_cinko1": "Birinci çinko!", "s_cinko2": "İkinci çinko!", "s_tombala": "Tombala!", "s_bingo": "Bingo!", "s_basla": "Oyun başlıyor, bol şans!"}
for k, t in say.items():
    subprocess.run(["python", "-m", "piper", "-m", m, "-f", "/tmp/a.wav", "--length-scale", "1.05"], input=t.encode(), check=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", "/tmp/a.wav", "-af",
        "silenceremove=start_periods=1:start_threshold=-45dB,areverse,silenceremove=start_periods=1:start_threshold=-45dB,areverse,loudnorm=I=-15:TP=-1.5",
        "-ar", "32000", "-ac", "1", "-c:a", "libvorbis", "-q:a", "3", f"{out}/{k}.ogg"], check=True)
