# TV Oyunları

Android TV, büyük ekran ve telefon için iki oyun: Tombala (90 sayılı tombala, 75 sayılı bingo; tek ekran, 2-20 oyuncu) ve MultiPoly (İstanbul temalı emlak oyunu; oyuncular telefondan katılır).

- `engine/`: kart üretimi, kurallar, kadro, istatistik (saf Kotlin)
- `scene/`: değiştirilebilir görsellik. Yeni konsept için bir `DrawScene` ve kutlama yazıp `CONCEPTS` listesine eklemek yeter.
- `ui/`: ekranlar. `tools/`: simge ve seslerin üretildiği betikler (hepsi özgün).
- `build` işi testleri çalıştırır, APK ve ekran görüntülerini `ci-out` dalına koyar. `tv` işi APK'yı Android TV öykünücüsünde kumanda tuşlarıyla oynatır.

Yazı tipi: Fredoka (SIL OFL, `licenses/`). Ezgiler: "Jingle Bells" (1857) ve "Good Morning to All" (1893), kamu malı, kendi düzenlememiz.

## MultiPoly

İstanbul temalı emlak oyunu. Tahta televizyonda durur, herkes aynı ağdaki telefonundan (tarayıcı ya da uygulama) oynar.

- `poly/Engine, Rules, Board`: kurallar ve kartlar. `poly/Room`: oturum, kopma ve geri dönüş. `poly/Node, Http`: yerel sunucu, ağda bulma, yedek ve devralma (hepsi Android'siz Kotlin).
- `assets/poly/`: bütün cihazların kullandığı tek sayfa. Uygulama bu sayfayı `PolyActivity` içinde açar; `PolyService` oyunu arka planda yaşatır.
- `tools/poly/`: Android'siz çalıştırma (`Masa.kt`), ağ, tarayıcı ve sanal televizyon denemeleri. `multipoly` dalına her gönderimde `poly.yml` çalışır.
