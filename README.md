# TV Oyunları

Android TV, büyük ekran ve telefon için üç oyun: Tombala (90 sayılı tombala, 75 sayılı bingo; tek ekran, 2-20 oyuncu) ve MultiPoly (İstanbul temalı emlak oyunu; oyuncular telefondan katılır) ve Çok Bilmiş (bilgi yarışması; sorular televizyonda, cevaplar telefonda).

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

## Çok Bilmiş

Bilgi yarışması, 1-20 oyuncu. Soruyu gösteren cihaz oyunu yürütür, telefonlar QR ile aynı ağdan katılır; internet gerekmez.

- `quiz/Bank`: şifreli soru paketi ve soru seçimi. `quiz/Quiz`: oyunun akışı, puan, kayıt ve yerel sunucu (Android'siz Kotlin). `assets/bilgi/`: tek sayfa, eski tarayıcılar için ES5.
- `tools/bilgi/paketle.py`: soruları süzer, konu atar ve şifreler. Soruların düz metni depoya konmaz.
- `bilgi` dalına her gönderimde `bilgi.yml` çalışır; commit mesajında `[tv]` varsa sanal televizyonda da oynanır.

Paketteki 424 soru gokcank/TriviaQuiz'dendir (MIT, `licenses/`).
