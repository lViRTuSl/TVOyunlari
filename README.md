# Tombala TV

Android TV ve büyük ekranlar için tombala (90 sayı) ve bingo (75 sayı). 2-20 oyuncu, tek ekran, kumanda ya da dokunma.

- `engine/`: kart üretimi, kurallar, kadro, istatistik (saf Kotlin)
- `scene/`: değiştirilebilir görsellik. Yeni konsept için bir `DrawScene` ve kutlama yazıp `CONCEPTS` listesine eklemek yeter.
- `ui/`: ekranlar. `tools/`: simge ve seslerin üretildiği betikler (hepsi özgün).
- `build` işi testleri çalıştırır, APK ve ekran görüntülerini `ci-out` dalına koyar. `tv` işi APK'yı Android TV öykünücüsünde kumanda tuşlarıyla oynatır.

Yazı tipi: Fredoka (SIL OFL, `licenses/`). Ezgiler: "Jingle Bells" (1857) ve "Good Morning to All" (1893), kamu malı, kendi düzenlememiz.
