# TV Oyunları

Android TV, büyük ekran ve telefon için on oyun: Tombala (90 sayılı tombala, 75 sayılı bingo; tek ekran, 2-20 oyuncu) ve MultiPoly (İstanbul temalı emlak oyunu; oyuncular telefondan katılır) ve Çok Bilmiş (bilgi yarışması; sorular televizyonda, cevaplar telefonda) ve TVuno (renk ve sayı eşlemeli kart oyunu; eller telefonda, masa televizyonda) ve Okey (düz okey ve 101; ıstaka telefonda, masa televizyonda) ve Batak (ihale ve koz, yedi tür) ve Pis Yedili (iki iskambil oyunu; eller telefonda, masa televizyonda) ve TabuTV (takımlarla yasak kelime oyunu; kart telefonda, süre ve puan televizyonda) ve scrubTV (harf taşlarıyla kelime oyunu; Türkçe ve İngilizce öğreten iki ayrı oyun, taşlar telefonda, tahta televizyonda).

**TabuTV kelime kartları** `kartlar/tabu.txt` dosyasındadır. Main dalında bu dosya değişince uygulamalar kartları kendiliğinden alır, yeni sürüm gerekmez. scrubTV'ye kelime eklemek ya da çıkarmak için aynı yolla `kartlar/scrub-tr.txt` ve `kartlar/scrub-en.txt` kullanılır.

- `engine/`: kart üretimi, kurallar, kadro, istatistik (saf Kotlin)
- `scene/`: değiştirilebilir görsellik. Yeni konsept için bir `DrawScene` ve kutlama yazıp `CONCEPTS` listesine eklemek yeter.
- `ui/`: ekranlar. Kılavuz metinlerinin hepsi `ui/Guide.kt` içinde; kural ya da düğme adı değişince orası da güncellenir. `tools/`: simge ve seslerin üretildiği betikler (hepsi özgün).
- `build` işi testleri çalıştırır, APK ve ekran görüntülerini `ci-out` dalına koyar. `tv` işi APK'yı Android TV öykünücüsünde kumanda tuşlarıyla oynatır.

Yazı tipi: Fredoka (SIL OFL, `licenses/`). Ezgiler: "Jingle Bells" (1857) ve "Good Morning to All" (1893), kamu malı, kendi düzenlememiz. TVuno sesleri: Kenney (CC0) ve kendi üretimimiz (`licenses/SESLER-TVUNO.txt`).

İmza: her sürüm iki anahtarla imzalanır (`tools/imzala.sh`): Android 12 ve altı eski anahtarı, 13 ve üstü yeni anahtarı görür. Anahtarlar depoda değil, GitHub Actions gizli değeri `IMZA_PAKETI` içindedir. Sürüm yalnız `main` dalındaki `build.yml` ile (`yayinla=true`) çıkar; tek anahtarla imzalı APK yayınlanırsa Android 13+ cihazlar bir daha güncellenemez. Yan dalların deneme APK'ları geçici imzalıdır, yayındaki sürümün üstüne kurulmaz.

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

## Tek başına ve televizyonsuz
TVuno, MultiPoly ve Okey'de boş yerlere bilgisayar oturur (`uno/Brain.kt`, `poly/Brain.kt`, `okey/Brain.kt`); Çok Bilmiş tek kişiyle de sürer. Üçünde uygulamadaki "Bu telefonda oyna" masayı telefonda yürütür (`ortak.js` `own`, sunucuda `hosts`), MultiPoly'de "Oyuncu + tahta" aynı işi görür. `tekbasina` dalına gönderince `tekbasina.yml` dener; `[web]` yalnız tarayıcı, `[tv]` sanal televizyon da.

## TVuno

Renk ve sayı eşlemeli kart oyunu, 2-10 oyuncu, sekiz tür ve ev kuralları. Kartlar, simgeler ve ad bu projeye özgüdür; başka bir markayla ilgisi yoktur.

- `uno/Deck`: türler, seçenekler ve desteler. `uno/Engine`: kurallar (saf Kotlin, her hamle denetlenir). `uno/Table`: masa, kopma ve geri dönüş, kayıtlı oyunlar. Bir oyuncunun eli yalnız kendi telefonuna gider.
- `poly/Party`: televizyonun yürüttüğü oyunların ortak sunucusu. `assets/bilgi/ortak.js`: ortak sayfa parçaları. `assets/uno/kart.js`: kart çizimleri, `uno.js`: ekranlar.
- `tvuno` dalına her gönderimde `tvuno.yml` çalışır; commit mesajında `[tv]` varsa sanal televizyonda da oynanır.

Paketteki 424 soru gokcank/TriviaQuiz'dendir (MIT, `licenses/`).

## Okey

- `okey/Tiles`: taşlar, en iyi dizilişi bulan arama, seçenekler. `okey/Engine`: düz okey ve 101 kuralları (saf Kotlin). `okey/Brain`: öneri ve bilgisayar oyuncusu, yalnız o koltuğun görebildiğini kullanır. `okey/Table`: masa, kopma ve geri dönüş, kayıtlı oyunlar.
- `assets/okey/tas.js`: taş çizimleri, `okey.js`: ekranlar. Kural metni üç yerde durur, birlikte güncellenir: `okey.js` (HOW, ALLR) ve `ui/Guide.kt`.
- `okey` dalına her gönderimde `okey.yml` Okey ve TabuTV'yi dener; commit mesajında `[tv]` varsa sanal televizyonda da oynanır.

## Batak ve Pis Yedili

İki oyun aynı masayı kullanır; fark yalnız kurallarda ve masanın ortasındadır. Kartlar bu projede çizilir.

- `kart/Kart`: kartlar, tür ve ayar tanımı (`Kind`, `Opt`, `Rules`), `Engine` arayüzü. `kart/Batak`: ihale, gömme, koz, el alma, puan ve bilgisayar oyuncusu (kapı 8850). `kart/Pis`: özel kartlar, ceza, tek kart uyarısı ve bilgisayar oyuncusu (kapı 8860). `kart/Table`: ortak masa, kayıt, robotlar, masa yönetimi. `kart/KartActivity`: iki ekran.
- `assets/iskambil/kagit.js`: kart çizimleri, `masa.js` ve `masa.css`: kurulum, masa, el ve canlandırmalar. `assets/batak/batak.js` ve `assets/pis/pis.js`: oyuna özgü orta alan, düğmeler ve olaylar. Ortak biçimlerin bir bölümü `uno/uno.css`'ten, sesler `uno/ses`'ten gelir.
- Yeni bir ayar `Kind` listesine eklenir; kurulum ekranı kendiliğinden gösterir. Kural değişince `ui/Guide.kt` da güncellenir.
- `masa` dalına her gönderimde `masa.yml` dener: `[web]` yalnız tarayıcı, `[uyg]` yalnız uygulama, `[oteki]` yalnız öteki oyunlarda masadan kalkma.

## Masa yönetimi

Tombala dışındaki oyunlarda oyun sürerken: oyuncu iki onayla masadan kalkar (`quit`), kuran birini kaldırır (`kick`) ya da bekleyeni oturtur (`sit`). Yerine oturan robot eli, puanı, rengi ve sırayı aynen alır; gelen de robotun yerini öyle alır. Kapı (`poly/Door`) kalkanı unutur, dönmek için kuranın onayı gerekir. Pencereler `bilgi/davet.js` içindedir (`Davet.table`, `Davet.rise`); durumdaki `mt` alanı yoksa (eski uygulama) düğmeler görünmez. TabuTV'de robot anlatamayacağı için kalkanın sırası takım arkadaşına geçer.

## scrubTV

15x15 tahtada harf taşlarıyla kelime oyunu, 1-8 kişi. Tahtanın dizilişi, taşlar, temalar ve ad bu projeye özgüdür; başka bir markayla ilgisi yoktur. İki oyun aynı kodu kullanır: Türkçe (kapı 8830) ve İngilizce öğreten sürüm (kapı 8840).

- `scrub/Words`: taş dağılımı, sıkıştırılmış sözlük, kelime kartları. `scrub/Suffix`: ekli Türkçe kelime denetimi. `scrub/Engine`: kurallar ve seçenekler (saf Kotlin). `scrub/Brain`: hamle arama, bilgisayar oyuncusu ve ipucu. `scrub/Table`: masa, oylama, itiraz, mini test, kelime defteri, kopma ve kayıtlı oyunlar.
- `assets/scrub/tema.js`: altı tema, taş ve tahta çizimi. `scrub.js`: ekranlar. Kural metni `scrub.js` (how, allr) ve `ui/Guide.kt` içindedir, birlikte güncellenir.
- Sözlük dosyaları `tools/scrub/sozluk.py` ile üretilir; hammaddeyi commit mesajında `[sozluk]` olan gönderim `scrubtv-ham` dalına toplar. Kaynaklar ve lisanslar: `licenses/SOZLUK-SCRUBTV.txt`.
- `scrubtv` dalına her gönderimde `scrubtv.yml` dener: `[web]` yalnız tarayıcı, `[tv]` sanal televizyon da.

## Oyuna giriş

Her oyun açılır açılmaz ekranda QR, 6 haneli kod ve "Davet gönder" durur; aynı kod evden ve uzaktan çalışır, uygulama önce Wi-Fi'yi sonra interneti dener. Girmek isteyeni kuran onaylar, isterse şifre de koyar. Boş yerlere bilgisayar oyuncusu eklenir. Kapı `poly/Door.kt`, davet ve avatar parçaları `assets/bilgi/davet.js`. İnternet yoksa evdekiler QR ile oynamayı sürdürür. Deneme: `online` dalına itmek (`[web]`, `[apk]`, `[tv]`).
