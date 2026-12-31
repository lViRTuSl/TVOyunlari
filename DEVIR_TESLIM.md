# TV Oyunları: devir teslim belgesi

Son güncelleme: 2027-01-01 · Yayıncı: ViRTuS · Yapay zekâ talimatları: `AGENTS.md` · Her iş, §11 **İş günlüğü** bölümüne aynı iş içinde yazılır.

Bu belge, projeyi hiç bilmeyen birinin ya da başka bir yapay zekânın kaldığı yerden sürdürebilmesi için yazıldı. Oyun oyun dosya anlatımı `README.md` içindedir; burada durum, mimari, yayın, kararlar, açık işler ve geçmiş vardır.

## 1. Amaç ve kapsam

Android TV, büyük ekran ve telefon için tek uygulamada on oyun. Asıl fikir: gerçek kart ve taş olmayan ortamda televizyonu açıp kalabalık bir grubun keyifli vakit geçirmesi. Tasarım canlı, renkli, animasyonlu; her şey televizyon kumandasıyla yapılabilir.

| Oyun | Kısaca |
| --- | --- |
| **Tombala** | 90 sayılı tombala ve 75 sayılı bingo, 2-20 oyuncu, **tek ekrandan** oynanır; 5 tema, Yılbaşı (çantasından top çeken Noel Baba) ve Doğum günü konseptleri, şakacı mod, Türkçe seslendirme, istatistik |
| **MultiPoly** | İstanbul temalı emlak oyunu; tahta televizyonda, herkes telefonundan oynar |
| **Çok Bilmiş** | Bilgi yarışması, 1-20 oyuncu; soru televizyonda, cevap telefonda |
| **TVuno** | Renk ve sayı eşlemeli kart oyunu, 2-10 oyuncu, sekiz tür |
| **Okey** | Düz okey ve 101; ıstaka telefonda |
| **Batak** | İhaleli, eşli, koz maça, gömmeli ve 3-5-8; 3 ya da 4 kişi, eksik yere robot |
| **Pis Yedili** | 2-8 oyuncu, üç tür ve ev kuralları |
| **TabuTV** | Takımlarla yasak kelime; kart telefonda, aynı oda ister |
| **scrubTV** / **scrubTV English** | Harf taşlarıyla kelime oyunu, Türkçe ve İngilizce öğreten iki ayrı oyun, 1-8 kişi |

Adlar, çizimler, kartlar ve tahtalar projeye özgüdür; başka markaların adı, logosu, kart ya da tahta çizimi kullanılmaz.

## 2. Şu anki durum

| | |
| --- | --- |
| Yayındaki sürüm | **2.0.0** (versionCode 38, 2026-12-29), GitHub Releases |
| Hazırlanan sürüm | **2.1.0** (versionCode 39), `masa` dalında: Batak, Pis Yedili, masa yönetimi. **Yayınlanmadı, sahibinin onayı bekleniyor**; `main`'e alınmadı |
| Paket | `com.virtus.tombala` (ilk adı TombalaTV'den kalma, değişmez), minSdk 21, targetSdk 35 |
| Online sunucu | Cloudflare Workers, `main`'den kendiliğinden kurulur; son kurulum 2026-12-29'daki 2.0.0 commit'iyle başarılı |
| `online` dalı | `main`'den 1 commit ileride (`d6d640e`): yalnız "canlı sunucudaki sayfalar güncel mi" denetimi, uygulamayı etkilemez |
| 2.0.0'da denenen | Yedi oyun tarayıcıda; TVuno, Okey ve tombala ayrıca sanal televizyon ve sanal telefonda; yayın öncesi 6 Android sürümünde eski sürümün üstüne güncelleme |
| Denenmeyen | Gerçek televizyon ve telefon, iki ayrı ev, SMS davetinin ulaşması, QR'ı kamerayla okutmak |

## 3. Depo haritası

```
app/src/main/java/com/virtus/tombala/
  engine/ scene/ ui/     Tombala: kurallar, değiştirilebilir çizim sahneleri, Compose ekranları (ui/Guide.kt bütün kılavuz metinleri)
  poly/                  MultiPoly + ortak altyapı: Node, Http (yerel sunucu), Party (ortak oyun sunucusu), Door (giriş kapısı),
                         Relay, Online (uzaktan oyun), Room, Engine, Rules, Board, Market, Brain
  quiz/ uno/ okey/ tabu/ scrub/   Öteki oyunlar: kurallar (Engine), masa (Table), bilgisayar oyuncusu (Brain), ekran (Activity)
  kart/                  Batak ve Pis Yedili: ortak kart, ayar ve masa (Kart, Table), iki oyunun kuralları ve robotları (Batak, Pis)
  Update.kt Fetch.kt Roots.kt      Kendini güncelleme, dosya alma, eski Android için sertifika kökleri
  Quality.kt Sharp.kt    Cihaza göre çizim kalitesi, 4K katmanı
app/src/main/assets/     Telefon ve televizyon sayfaları (ES5, eski WebView): poly, bilgi (ortak.js, davet.js), uno, okey, tabu, scrub, ses;
                         iskambil (Batak ve Pis Yedili'nin ortak masası ve kart çizimleri), batak, pis
app/imza/parmakizi.txt   Yayın APK'sında beklenen iki sertifikanın parmak izi (gizli değil)
kartlar/                 tabu.txt, scrub-tr.txt, scrub-en.txt: uygulamalar bunları `main`'den canlı okur
sunucu/, wrangler.jsonc  Online oyun aktarma sunucusu (Cloudflare Workers + Durable Objects)
ses/                     Seslendirme metinleri ve üretim betikleri
tools/                   imzala.sh, guncelleme_dene.sh, oyunların Android'siz çalıştırma ve tarayıcı denemeleri, sözlük ve simge üretimi
licenses/                Yazı tipi, ses, sözlük ve soru paketi lisansları
.github/workflows/       build.yml (derleme + yayın) ve oyun başına deneme akışları
```

## 4. Mimari

- **Kurallar saf Kotlin'dir**, Android'siz çalışır ve test edilir. Oyunu **kuran cihaz yürütür**; bütün hamleler orada denetlenir. Bir oyuncunun eli yalnız kendi telefonuna gönderilir.
- **Telefonlar** uygulamadan ya da tarayıcıdan katılır; ikisi de `assets/` içindeki aynı sayfayı açar. Sayfalar Android 5 WebView'inde de çalışsın diye ES5'tir; yeni sözdizimi ekleme.
- **Giriş (2.0.0):** her oyun açılır açılmaz ekranda QR, 6 haneli kod ve "Davet gönder" (Android paylaşım menüsü: SMS, WhatsApp vb.) durur. Aynı kod evde ve uzakta çalışır; uygulama önce Wi-Fi'yi, sonra interneti dener. Girmek isteyeni kuran onaylar; bir kez alınan kopup dönünce yeniden sorulmaz. Şifre isteğe bağlıdır, kapalı gelir. İsim ve avatar bir kez sorulur.
- **Uzaktan oyun:** `sunucu/` yalnız açık oyun listesini, kodları ve mesaj aktarımını yapar; oyun mesajlarını saklamaz. İnternet yoksa evdekiler QR ile oynamayı sürdürür. TabuTV listede çıkmaz; tombala uzaktan yalnız izlenir.
- **Bilgisayar oyuncuları:** boş yerlere eklenir, sayısı + ve − ile seçilir, avatarı robottur; yalnız o koltuğun görebildiğini kullanır.
- **Masa yönetimi (2.1.0):** oyun sürerken oyuncu iki onayla kalkar, kuran birini kaldırır ya da bekleyeni oturtur; boşalan yere eli ve puanıyla robot geçer (`quit`, `kick`, `sit`; her oyunun `Table`'ındaki `rise` ve `sit`). Tombalada yoktur: tek ekrandan oynanır, telefonla katılan olmaz. TabuTV'de robot yoktur, sıra takım arkadaşına geçer. Eski uygulama yeni sayfayla çalışsın diye düğmeler yalnız durumda `mt` varsa görünür.
- **Dayanıklılık:** kopan oyuncu aynı yere döner; oyunlar kaydedilir ve uygulama kapansa da sürer; zayıf cihazda kalite kendiliğinden iner (1-1,5 GB bellek, Android 5'ten başlayarak).
- **Canlı içerik:** `kartlar/` dosyaları `main`'de değişince uygulamalar yeni sürüm olmadan alır. Bu yüzden orası da canlı yayındır.

## 5. Derleme ve test

- `./gradlew testDebugUnitTest assembleDebug` (JDK 21). Ekran görüntüsü testleri Robolectric ile çalışır ve `app/build/shots`'a yazar.
- Oyun başına Android'siz deneme: `tools/<oyun>/Masa.kt` ve `.mjs` tarayıcı senaryoları.
- GitHub akışları dala göre çalışır: `bilgi`, `tvuno`, `okey`, `tabutv`, `scrubtv`, `multipoly`, `tekbasina`, `online`, `dayan`, `masa` dallarına gönderim kendi denemesini başlatır; commit mesajındaki `[web]`, `[tel]`, `[apk]`, `[tv]`, `[hepsi]` kapsamı seçer, `[skip ci]` hiç başlatmaz. `tv.yml` ve `ses.yml` elle çalışır.
- `main`'e `app/**`, Gradle dosyaları ya da `build.yml` değişikliği gidince test + derleme koşar, **yayın çıkmaz**.
- Çıktı dalları (`*-out`, `*-apk`, `*-a30`, `tv-out*`, `ses-*`, `voice-out`) akışların bıraktığı görüntü, ses ve APK'lardır; kaynak değildir. Buralardaki APK'lar geçici imzalıdır ve yayındaki uygulamanın üstüne kurulmaz.

## 6. Yayın

1. `app/build.gradle.kts` içinde `versionCode` ve `versionName` artırılır, `main`'e alınır.
2. `build.yml` elle, `main` dalında `yayinla=true` ile çalıştırılır: test → iki anahtarla imza → altı Android sürümünde hem son hem ilk sürümün üstüne kurulum denemesi (veriler duruyor mu) → Releases.
3. İki dosya yüklenir: `TVOyunlari-X.apk` ve sabit adlı `TVOyunlari.apk` (ana ekrandaki indirme kodu hep bunu indirir; adını değiştirme).
4. Kurulu uygulamalar yeni sürümü GitHub'dan kendisi bulur, televizyonda yalnız kurulum onaylanır.

**Cloudflare:** depo Cloudflare'a bağlıdır; `main`'e her gönderimde online sunucu yeniden kurulur, öteki dallara gönderimde de bir derleme dener ve bu dal derlemeleri hep başarısız görünür (canlıyı etkilemez). Commit mesajındaki `[skip ci]` Cloudflare'ı da durdurur (2026-12-30'da görüldü: "skipped"). Kod gönderirken oynayan varsa kısa kopma olabilir.

## 7. İmza

Her sürüm iki anahtarla imzalanır (`tools/imzala.sh`): Android 12 ve altı eski, 13 ve üstü yeni anahtarı görür (anahtar döndürme, 1.16.1'den beri). Anahtarlar depoda değil, GitHub gizli değeri `IMZA_PAKETI` içindedir; yedeği depo dışında, sahibinin ortak anahtar yerindedir. Betik, beklenen iki sertifika yoksa durur. **Tek anahtarla imzalı APK yayınlanırsa Android 13+ cihazlar bir daha güncellenemez.** Yayın bu yüzden yalnız GitHub'daki akışla yapılır.

## 8. Sahibinin kararları

**Tombala:** her şey tek ekrandan ve kumandayla, telefondan giriş yok. "Oyunu başlat" kısa animasyonla açılır, oyuncuları sırayla sorar, boş isim "Oyuncu 2" olur, "Emin misin?" ile başlar; sonra oyuncu eklenmez. Her oyuncunun kart rengi ayrı. Çekiliş varsayılan **elle**; düğmeye basılı tutunca otomatik seçenekler. Az kalanın kartı alevlenir (alev, bomba, elektrik ya da kapalı). Orta alanda 1. çinko, 2. çinko ve tombala yapan **herkes** listelenir. Aynı sayıyla kazananlar ödülü paylaşır. Oyun sonunda altın, gümüş, bronz kürsü ve iki kolon sıralama. Geri tuşu çıkmadan sorar; uygulama kaldığı yerden sürer. Konseptler dışarıdan yüklenmez, uygulamaya gömülüdür. Şakalar kırıcı olmaz; şakacı mod kapalı gelir. Sesler gömülü: normalde kadın sesi, Yılbaşı'nda Noel Baba.

**Genel:**
- Her oyun hem evde hem uzaktan oynanır; "online" ayrı bir seçenek değildir. Kuranın onayı her koşulda vardır. Kurulan cihazda ve televizyonda QR mutlaka görünür.
- On avatar, botlarda robot kafası. İsim unutulmaz.
- Tek başına ve televizyonsuz oyun desteklenir.
- Eski ve zayıf Android cihazlar desteklenmeye devam eder; hiçbir kurulu cihaz güncellemesiz kalmaz.
- Çok Bilmiş'in soruları düz metin olarak depoya **konmaz**; pakette şifreli durur.
- Depo herkese açık kalır (uygulama güncellemeyi buradan alır).
- Seslendirme ve görüntüler GitHub derleme süresi harcar; gereksiz üretme.

**Batak ve Pis Yedili (varsayılanlar bu işte seçildi, sahibi değiştirebilir):** Batak ihaleli başlar, en az ihale 5 (eşli ve 3 kişi gömmelide 7), büyütme ve koz atma zorunlu, koz çıkmadan kozla açılmaz, herkes pas derse dağıtan bir eksiğine alır, her el 10 puan, batan ihale × 10 eksi yazar, oyun 5 el. Pis Yedili'de 7 üç çektirir ve üst üste biner, vale renk seçer, as bir daha oynatır, 8 atlatır, 10 yönü çevirir, ilk kart sinek, tek kart uyarısı açık, oyun 5 el. Bahis, çanak ve kozsuz ihale eklenmedi.

## 9. Bilinen sorunlar ve sınırlar

- Tarayıcıdan giren oyuncu, güvenlik kuralı yüzünden ev ağını deneyemez, hep internetten bağlanır.
- Kuran cihazın ağı değişirse herkes kısa süre bekler; uygulaması kapanırsa oyun durur.
- Kuranın yazdığı ad açık oyun listesinde herkese görünür.
- Kural metinleri birden çok yerdedir (`ui/Guide.kt` ve oyunun sayfası); birlikte güncellenmezse çelişir.
- Uygulama adı ve depo adı değişmiştir (TombalaTV → TVOyunlari); eski sürümlerin güncelleme adresi depo numarasıyla çalışır, depoyu silip yeniden açma.
- Bu belge kod, commit'ler ve kayıtlardan yazıldı; bu iş sırasında derleme ya da deneme çalıştırılmadı.

## 10. Açık işler

1. 2.1.0'ın yayını: sahibinin onayı gelince `masa` dalı `main`'e alınır, §6'daki gibi yayınlanır. Batak ve Pis Yedili'nin kendi konuşma kayıtları yok, TVuno'nun genel sesleri kullanılıyor.
2. 2.0.0'ın gerçek televizyon, telefon ve iki ayrı evde denenmesi; çıkan sorunlar.
3. Tombalanın uzaktan oynanması (şimdilik yalnız izlenir).
4. Birleşmiş eski çalışma dallarının ve çıktı dallarının temizliği (sahibinin onayıyla).

## 11. İş günlüğü

En yeni kayıt en üstte: tarih · istek · yapılan ve neden · deneme · denenmeyen · sürüm ve commit.

- **2027-01-01 · 2.1.0 (hazır, yayınlanmadı; `masa` dalı)** · Sahibi oyun sürerken masadan çift onayla kalkmayı, yerine robot girmesini, kuranın oyuncu atıp bekleyeni oturtabilmesini ve Batak ile Pis Yedili'yi istedi. **Yapılan:** tombala dışındaki bütün oyunlara masa yönetimi (§4); iki yeni oyun ortak `kart/` paketi ve `assets/iskambil` masasıyla, tür ve ev kuralları kurulumdan; ana ekran on oyuna göre, kılavuz ve sunucudaki adlar güncel. Oyun sürerken gelen artık sonraki eli beklemez, robot varsa hemen onun yerine oturur; bu yüzden `UnoTest`'in süre sınırı uzatıldı. **Denenen:** birim testler, robotlarla 4.000 el, tarayıcıda iki oyunun telefon (dik, yatay, küçük) ve televizyon ekranları ve birer elin sonu, öteki altı oyunda kalkma, onayla dönme ve kaldırma (`tools/kart/oteki.mjs`). **Denenmeyen:** gerçek televizyon ve telefon, sanal televizyonda kurulum, uzaktan oyun, sesler, titreşim. `tools/tek/ekran.mjs` 2.0.0'daki yeni girişten beri eski ekranı arıyor, bu işte düzeltilmedi.
- **2026-12-30** · Sahibi her projede eksiksiz devir belgesi istedi. Bu belge, `AGENTS.md` ve `CLAUDE.md` onun onayıyla ana dala eklendi; `[skip ci]` ile online sunucu yeniden kurulmadı. Kod, ayar ve iş akışı değişmedi, sürüm çıkmadı.
- **2026-12-29 · 2.0.0** · "Online giriş kafa karıştırıcı" geri bildirimi üzerine bütün oyunların girişi tek düzene alındı: kod, davet, QR, kuran onayı, avatar, bot sayısı. Bekleme ekranı kumandada seçimi kaybediyordu, düzeltildi.
- **2026-12-27 · 1.22.0** · Online oyun, aktarma sunucusu, sohbet. **1.21.0-1.21.1** scrubTV ve scrubTV English, telefonda kuranın da oynaması, yakınlaştırma.
- **2026-12-26 · 1.19.0-1.20.0** · Okey, TabuTV (500 kart), tek başına oyun ve bilgisayar rakipler.
- **2026-12-25 · 1.11.0-1.18.0** · Uygulama adı TV Oyunları oldu; Çok Bilmiş, TVuno, kılavuzlar, indirme kodu, 4K katmanı, 5 sn'lik otomatik çekiliş; 1.16.1'de imza anahtarı döndürme.
- **2026-12-24 · 1.0.0-1.10.0** · Tombala ve bingo, konseptler, sesler, şakacı mod, kendini güncelleme; MultiPoly (gerçek İstanbul piyasası, açık artırma, süreli oyun); Android 5 ve az bellekli cihaz desteği.

## 12. Commit geçmişi (2026-12-30'a kadar `main`'in tamamı)

- 2026-12-29 `c23dc98` Sanal telefon denemesi sayfayı bekler [tv]
- 2026-12-29 `a05e6f1` Televizyonda onay düğmesi seçili kalır [hepsi]
- 2026-12-29 `9212d5d` Sanal cihaz denemesi kumandayla, tombala izleyicisi [tv]
- 2026-12-29 `b9d53db` Sanal televizyon ve telefon denemesi [tv]
- 2026-12-29 `87b76f9` Kadro denemesi kapıya uyarlandı, belgeler
- 2026-12-29 `78b2779` Yatay telefonda sohbet yeri, Çok Bilmiş metni, sanal cihaz denemesi
- 2026-12-29 `0dade27` Bekleme ekranı düzeltmeleri
- 2026-12-29 `3e749d8` Oyuna katıl ekranı, tombala onayı, kılavuz ve denemeler; sürüm 2.0.0
- 2026-12-29 `7366cf6` Oyuna giriş tek düzende: kod, davet, onay, avatar (sayfalar ve sunucu)
- 2026-12-27 `e15e5f7` Online sürüm 1.22.0: main ile birleştirildi [web] [canli]
- 2026-12-27 `d6056d0` Online: sunucu adresi [canli]
- 2026-12-27 `8d4d529` Online: bağlantıda uygulama adı, gerçek sunucuyla deneme seçeneği [skip ci]
- 2026-12-27 `192b669` Online oyun sunucusu eklendi (uygulama değişmedi)
- 2026-12-27 `05916ff` Online: sunucu ayarı kökte, sohbet düğmesi Tahta düğmesinin yanında [web]
- 2026-12-27 `39d10fa` main (scrubTV 1.21.1) online dalıyla birleştirildi [web]
- 2026-12-27 `d3f8dfb` Sohbet düğmesi ekran dönünce hemen yerleşir [skip ci]
- 2026-12-27 `48b319a` Sohbet düğmesi sıra yazısının üstüne binmez [web]
- 2026-12-27 `7f3e12c` scrubTV: telefonda kuran da oynar, iki parmakla yakınlaştırma, seviye kurulumda, 1.21.1 [skip ci]
- 2026-12-27 `4014cd4` scrubTV: tablette kurulum aralığı [skip ci]
- 2026-12-27 `8c8e563` Online: sohbet yerleri, kılavuz, ana ekran düğmesi
- 2026-12-27 `ca67019` scrubTV: kurulum ekranı sığdırıldı [web] [tel]
- 2026-12-27 `ca1452c` scrubTV: yatay kurulum, en yakın boş kare [web] [tel]
- 2026-12-27 `4cf482e` Online oyun: aktarma sunucusu, Online ekranı, sohbet
- 2026-12-27 `43fb562` scrubTV: telefonda kuran da oynar, iki parmakla yakınlaştırma, seviye kurulumda, 1.21.1 [web] [tel]
- 2026-12-27 `80807db` scrubTV ve scrubTV English, 1.21.0 [skip ci]
- 2026-12-27 `2594110` scrubTV: kalabalık kurulum ekranı [web]
- 2026-12-27 `c391ac1` scrubTV: kelime önerileri süzüldü, takım denemesi [web]
- 2026-12-27 `ecaafe2` scrubTV: ana ekran, sonuç ve tema düzeltmeleri [tv]
- 2026-12-27 `261091d` scrubTV: uygulama ekranları, sekiz oyunlu seçim, kılavuz, kelime yenileme, 1.21.0 [tv]
- 2026-12-27 `fa8d9b0` scrubTV: televizyon ve telefon ekranları, tarayıcı denemesi [web]
- 2026-12-27 `0828e1b` scrubTV: sözlükler, kurallar, bilgisayar rakibi, temalar [skip ci]
- 2026-12-27 `d5cb360` scrubTV: sözlük hammaddesi toplama düzeltmesi [sozluk]
- 2026-12-27 `8d787ac` scrubTV: sözlük hammaddesi toplama [sozluk]
- 2026-12-26 `b7baaab` 1.20.0: TVuno, MultiPoly ve Çok Bilmiş tek başına oynanır; Okey çifte bitiş düzeltmesi [skip ci]
- 2026-12-26 `c2e5cea` Ekran denemesi: uçan kısa yazılar taşma sayılmaz
- 2026-12-26 `4bf3def` TVuno TV kurulumunda düğme araları [web]
- 2026-12-26 `cab07ba` Sıra sesi yalnız televizyonsuz oyunda, kılavuz satırı kısaldı [web]
- 2026-12-26 `f7c7694` 1.20.0: tek başına oyun ve Okey düzeltmeleri [tv]
- 2026-12-26 `e6a575a` Merge remote-tracking branch 'origin/okey' into tekbasina
- 2026-12-26 `c6f07af` Merge remote-tracking branch 'origin/main' into tekbasina
- 2026-12-26 `1c06523` Tek başına: kurulum satırı, yatay sonuç ekranı, sanal televizyon denemesi
- 2026-12-26 `10ad7e4` Okey denemesi: taşlar yerine oturunca sürüklenir [web]
- 2026-12-26 `7f540ae` Tek başına oyun: TVuno ve MultiPoly'ye bilgisayar rakipler, TVuno ve Çok Bilmiş televizyonsuz [web]
- 2026-12-26 `3e5d1dc` Okey: çifte gidiş ve yine de at onayları işlenir, ilansız yedi çiftle bitilir, biten elde sorulur [web]
- 2026-12-26 `5347215` TabuTV: 300 yeni kart, toplam 500 [skip ci]
- 2026-12-26 `89a3fc9` 1.19.0: Okey (101 seçenekli, televizyonsuz da oynanır) ve TabuTV [skip ci]
- 2026-12-26 `84a7338` Okey: menü ıstakanın üstünde, küçük düzeltmeler [web]
- 2026-12-26 `9082c86` Okey: televizyonsuz ve tek başına oyun [tv]
- 2026-12-26 `d856599` TabuTV birleştirildi, 1.19.0; iki oyunun ortak denemesi
- 2026-12-26 `e4b78c9` Okey: el sonu ekranı sığdı
- 2026-12-26 `257a11f` TabuTV: pencere şakanın üstünde; sürüm numarası ortak yayına bırakıldı [skip ci]
- 2026-12-26 `3069503` Okey: küçük taşmalar, kısa robot adları, el sonu denemesi
- 2026-12-26 `c11b89c` Okey: ıstakada donma düzeltildi, yerleşim
- 2026-12-26 `717595f` TabuTV: kart dosyası iki adresten, kayıt satırı [tv]
- 2026-12-26 `983c160` Okey: kurulum ekranı sığdı, kumanda sırası, konuşmalar
- 2026-12-26 `5338319` main birleştirildi
- 2026-12-26 `f320c5b` 1.19.0: TabuTV
- 2026-12-26 `fe3bd4d` TabuTV kelime kartları [skip ci]
- 2026-12-26 `ff053f4` TabuTV: konuşmalar, sanal televizyon denemesi [tv]
- 2026-12-26 `dad24c0` Okey: televizyon ve telefon ekranları, ana ekran, kılavuz, denemeler
- 2026-12-26 `ed791ef` TabuTV: ekran düzeltmeleri, sanal televizyon denemesi
- 2026-12-26 `f0c754c` TabuTV: televizyon ve telefon ekranları, ana ekran, kılavuz, denemeler
- 2026-12-26 `d2c1b16` Okey: kurallar, bilgisayar oyuncusu, öneriler ve masa
- 2026-12-26 `b546947` TabuTV: kurallar, 200 kart, kartların GitHub'dan yenilenmesi
- 2026-12-25 `4dd86a2` 1.18.0: ana ekranda uygulama indirme kodu [skip ci]
- 2026-12-25 `de98fe6` İndirme kodu büyüdü, kod ekran görüntüsünden okunarak denetleniyor
- 2026-12-25 `5df1445` Ana ekrana uygulama indirme kodu, sabit adlı APK (1.18.0)
- 2026-12-25 `4bee708` main'i al: eski imza anahtarı depodan kalktı [skip ci]
- 2026-12-25 `7d4f737` Eski imza anahtarı depodan kaldırıldı [skip ci]
- 2026-12-25 `8befb20` Nasıl oynanır kılavuzları; 1.17.0
- 2026-12-25 `c22cdad` Kılavuz: kumanda denemesi
- 2026-12-25 `74e684e` main'i al
- 2026-12-25 `1113593` Kılavuz: kumanda denemesi
- 2026-12-25 `31e8084` 1.16.1: imza yenilendi, oyunlar aynı
- 2026-12-25 `5f0835c` Kılavuz: kumanda denemesi
- 2026-12-25 `4fe7d87` Kılavuz: kumanda denemesi
- 2026-12-25 `3f135e4` Kılavuz: kumanda denemesi
- 2026-12-25 `8159104` Kılavuz: kumanda denemesi
- 2026-12-25 `761617c` Kılavuz denemesi için geçici iş
- 2026-12-25 `285d58b` Kılavuz: ana ekranda her oyunun altında Nasıl oynanır düğmesi ve uygulama kılavuzu [skip ci]
- 2026-12-25 `677704d` Ses sayısı denemesi [skip ci]
- 2026-12-25 `61f0ac9` TVuno sesleri ve konuşmaları, kalabalık masada küçük düzen; 1.16.0
- 2026-12-25 `5a8ffa2` TVuno: telefonda canlı masa, akış satırı, sıra flaşı ve titreşim, yeni sesler
- 2026-12-25 `5aabf9d` TVuno seslendirme satırları
- 2026-12-25 `91d5a70` Deneme çıktısı satırı
- 2026-12-25 `b765634` Seçili seçenek açıkça belli: dolu renk, kalın çerçeve, onay işareti; 1.15.1
- 2026-12-25 `a857cef` Yatay telefonda el düzeni, dönünce ölçü kayması
- 2026-12-25 `558430e` Telefon ekran denemesi
- 2026-12-25 `72f0e0b` Telefonda kurulum ve masa düzeni, oyun ekranları telefonla döner
- 2026-12-25 `765c163` TVuno: kurulum satırı uygulamada da sığıyor, yavaş televizyon geride kalmıyor
- 2026-12-25 `6699e2a` TVuno: sıra parıltısı televizyonu yormaz
- 2026-12-25 `1e79dd7` TVuno: telefonda uyarılar elin üstünü kapatmaz
- 2026-12-25 `aadd86b` Deneme: titreşen düğmeye doğrudan basılır
- 2026-12-25 `8a1f342` 1.15.0: ekranı kısa süre kapanan telefon masadan düşmez [tv]
- 2026-12-25 `071d683` 1.15.0: büyük kart soluk görünmüyor [tv]
- 2026-12-25 `8b5490e` 1.15.0: TVuno [tv]
- 2026-12-25 `97d6fc1` Seçim ekranı: kısa açıklamalar, dar kartta sığan çizim
- 2026-12-25 `b5ba813` TVuno: büyük kart üstte, kalabalık el daha okunur, kurulum sığıyor
- 2026-12-25 `f877672` TVuno: kurulum ekranı sığıyor, yelpaze kenardan taşmıyor
- 2026-12-25 `c8653fb` Görüntü testleri: yalnız seçim ekranı değişti
- 2026-12-25 `7fe85da` Seçim ekranı görüntüsü yeni oyunla
- 2026-12-25 `d2d1b9f` TVuno: denemeler düzeltildi
- 2026-12-25 `b487023` TVuno: seçim ekranı, denemeler ve iş akışı
- 2026-12-25 `ff78057` TVuno: sayfa, kartlar ve efektler; ortak sayfa parçaları
- 2026-12-25 `abd5698` TVuno: kurallar, desteler ve masa
- 2026-12-25 `ef5be99` Çok Bilmiş: 20 kişilik puan şeridi sığıyor
- 2026-12-25 `eb3d578` 1.14.0: Çok Bilmiş, pencere açıkken oyun bekler [tv]
- 2026-12-25 `bfcbf0f` Çok Bilmiş: kalabalık ekranlar sığıyor, sanal televizyon denemesi [tv]
- 2026-12-25 `3c216ae` Çok Bilmiş: telefonla oynanan bilgi yarışması, şifreli soru paketi
- 2026-12-25 `40f5593` Deneme: güncelleme adresi yanıt veriyor mu
- 2026-12-25 `483521a` Kalan adlar TV Oyunları (TVOyunlari) oldu
- 2026-12-25 `44bb232` MultiPoly: köşe etiketleri ayrıldı, yan karelerde evler büyüdü
- 2026-12-25 `1df880a` MultiPoly: geçiş ve kendi yeri uyarıları, iç kenarda sahip simgesi, büyük evler
- 2026-12-25 `19a7626` Tombala: çekilişte ara sıra top yerine komik nesne
- 2026-12-25 `58d6ce3` Uygulamanın adı TV Oyunları; tombalada 5 saniyelik otomatik çekiliş
- 2026-12-25 `31d176a` Sharp: sürüm denetimi yalnız gereken yerde
- 2026-12-25 `c7a2c02` Sharp yalnız Android 8 ve sonrasında
- 2026-12-25 `3f88a96` Kumanda: açılışta açık oyun seçili gelir, odak kaybolsa da OK çalışır
- 2026-12-25 `e0ee86e` 4K katmanı boş kalırsa olağan pencereye dönüş; yazı penceresi ve çökme sonrası denemesi
- 2026-12-25 `859572c` Tombala denemesi oyunu bitirene kadar basar
- 2026-12-25 `2ca5608` poly: uygulamanın bütün kodu denemeyi başlatır
- 2026-12-25 `d51ad39` Sharp: derleme düzeltmesi
- 2026-12-25 `b1adc63` Yüksek çözünürlük: 4K çizim katmanı, tam çözünürlüklü alev, kalite yalnız bellek ya da çökme yüzünden iner
- 2026-12-25 `c777f35` Tombala denemesi yeni menüye göre: 6 oyuncu, 56 çekiliş
- 2026-12-25 `5522b58` Sanal TV denemesi çökmeyen grafik ayarıyla
- 2026-12-25 `a04e275` Dayanıklılık: güncelleme üstüne kurulum ve tombala denemesi
- 2026-12-25 `d82f6d4` Android 5 tarayıcısı: canlandırmalar ve uzun listeler; tombala denemesi
- 2026-12-25 `645d445` Dayanıklılık: kalan cihazlar
- 2026-12-25 `0b1e4b1` Android 5: Set desteği, çizim hatası oyunu dondurmaz, tema renkleri, eski köklerle güncelleme
- 2026-12-25 `b7b0049` Dayanıklılık: güncelleme adreslerinin sertifika kökü
- 2026-12-25 `2b4d5af` Tapu resimleri bütün WebView'lerde görünür, 1,5 GB için ara ayar, deneme betikleri
- 2026-12-25 `2b365b4` Eski WebView: yazı tipi, tapu resimleri; denemede adb anahtarı
- 2026-12-24 `42a4b34` Dayanıklılık: Android 5-14, 1-1,5 GB, iki oyun, yer ölçümü
- 2026-12-24 `e1850a9` Eski sayfa: biçim dosyası tekrar yüklenmez, eski Java çağrısı kalmadı
- 2026-12-24 `9994d90` 1.10.0: eski Android ve az bellekli cihazlar, eski tarayıcı sayfası
- 2026-12-24 `7ae1eae` Dayanıklılık denemesi: öykünücü kapanınca çökme kaydı
- 2026-12-24 `92b6f73` MultiPoly: denemede teklif uyarısı beklenir, öykünücü kapanırsa nedeni kaydedilir [tv]
- 2026-12-24 `d7a008c` MultiPoly: silme denemesi kumanda odağını doğru başlatır [tv]
- 2026-12-24 `fbcea4d` MultiPoly 1.9.0: kuran, oyun listesinden oyunu silebilir [tv]
- 2026-12-24 `66224b8` MultiPoly: başlangıç parası otomatikten bir üst ya da alt değere geçer
- 2026-12-24 `472bc32` MultiPoly: başlangıç parası uyarısı sadeleşti
- 2026-12-24 `ac2ba96` MultiPoly: ayar seçerken sayfa yerinde kalır [tv]
- 2026-12-24 `1cb0eba` MultiPoly: deneme masası gerçek isimlerle [tv]
- 2026-12-24 `a5afc50` MultiPoly: denemeler yeni tutarlara uyarlandı
- 2026-12-24 `1419b87` MultiPoly 1.8.0: gerçek İstanbul piyasası ve piyasa ayarı [tv]
- 2026-12-24 `c123fe8` MultiPoly: gerçekçi para ölçeği, Gerçekçi/Klasik seçeneği [tv]
- 2026-12-24 `8ae6824` MultiPoly: televizyon sade başlar, akıcıysa süslenir [tv]
- 2026-12-24 `3217620` MultiPoly: sayfa geçişi anında
- 2026-12-24 `f0ae38f` MultiPoly 1.7.0: durum denemeleri tamam [tv] [eski]
- 2026-12-24 `2d1f5d3` MultiPoly: son ev artırması, sıra yazısı, ekrandan durum denemeleri
- 2026-12-24 `6632736` main birleştirildi
- 2026-12-24 `36be544` MultiPoly: açık artırmadan sonra sıra düğmesi kaybolmuyor
- 2026-12-24 `5a665f1` MultiPoly 1.6.1: açık artırmadan sonra sıra düğmesi kaybolmuyor
- 2026-12-24 `0600f31` MultiPoly: sayfa geçişi yerine oturur, kürsü renkleri
- 2026-12-24 `0039f0e` MultiPoly: her tarayıcıda aynı görünen zar ve kart, beklemeden süren yarım oyun, süreli oyun denemesi [tv]
- 2026-12-24 `c3b7a90` MultiPoly: karelerde ad ve fiyat düzeni, kart görüntüleri
- 2026-12-24 `02bc62c` MultiPoly: mekân çizimli tahta, süslü tapu ve kartlar
- 2026-12-24 `d9c2c29` MultiPoly 1.6.0: ilk oynanabilir sürüm
- 2026-12-24 `6d8d73c` MultiPoly: Türkçe harfler, kare yazıları, piyon yerleri [tv]
- 2026-12-24 `fa7836a` MultiPoly: uygulama ekranı, arka plan hizmeti, QR okuyucu, oyun seçimi
- 2026-12-24 `bdb7b15` Deneme düzeni
- 2026-12-24 `f2bf5be` MultiPoly: motor, yerel sunucu, sayfa ve denemeleri
- 2026-12-24 `3f9893c` Öykünücüye daha çok işlemci ve bellek
- 2026-12-24 `f18e14d` TV denemesi belli bir sürümle de çalışır
- 2026-12-24 `8d749b3` TV denemesi: oyun sonunu düğmeden tanı
- 2026-12-24 `c520f44` TV denemesi: güncelleme onayı
- 2026-12-24 `dc25afc` Yayın adımı ve deneme çıktıları düzeltildi
- 2026-12-24 `c8f5e0d` Güncelleme metni ve GitHub'dan gerçek güncelleme denemesi
- 2026-12-24 `ba7f747` Uygulama yeni sürümü GitHub'dan kendisi indirip kurar (1.5.0)
- 2026-12-24 `3ae3f75` Orta alanda çinko ve tombala yapan herkes listelenir (1.4.0)
- 2026-12-24 `1789c2d` TV denemesi: Noel Baba sesi düzeltildi
- 2026-12-24 `a25c148` TV denemesi: Noel Baba
- 2026-12-24 `9ff802f` TV denemesi: Noel Baba sesi
- 2026-12-24 `72d10ed` Kesik biten kayıt düzeltildi
- 2026-12-24 `201557a` 1.3.0: gömülü Türkçe seslendirme, Noel Baba sesi
- 2026-12-24 `75ab377` Seçilen iki ses: sıcak kadın sesi ve Noel Baba
- 2026-12-24 `340da76` TV denemesi: şakacı mod ve ses
- 2026-12-24 `8d81f36` Ses adayları ve toplu üretim
- 2026-12-24 `fe5a678` Ses iş akışı: ffmpeg gerekmiyor
- 2026-12-24 `47c0199` Ses üretimi: Arm makinede dene
- 2026-12-24 `22c81ec` Ses üretimi: küçük önbellek
- 2026-12-24 `2954653` Ses üretimi: 8 bit
- 2026-12-24 `bda1404` Ses hızı ölçümü
- 2026-12-24 `bbf3283` Şakacı mod ve gömülü seslendirme
- 2026-12-24 `d5eec2b` Şakacı mod çekirdeği; ses üretiminde ölçüm
- 2026-12-24 `7e8c274` Ses iş akışı: yer aç
- 2026-12-24 `6690bfe` Ses örnekleri: VoxCPM2 ile üretim
- 2026-12-24 `b904991` TV denemesi: oyun sonu
- 2026-12-24 `c952709` Sonuç ekranı: açık temada koyu zemin, paylaşılan sırada çinkolar isimde
- 2026-12-24 `309cac0` TV denemesi: çekiliş, Geri, arka plan, oyun sonu
- 2026-12-24 `e464e8e` Geri tuşu çıkmadan sorar, uygulama kaldığı yerden açılır, oyun sonunda madalyalı kürsü ve iki sütunlu sıralama
- 2026-12-24 `c50dc6b` Ödülü ikiden çok kişi paylaşınca bütün isimler ve toplar görünür
- 2026-12-24 `ed26923` Çekiliş varsayılan olarak elle; basılı tutunca otomatik 10/20/30 sn seçenekleri (1.2.0)
- 2026-12-24 `8cf94c2` TV denemesinde basılı tutma
- 2026-12-24 `9c5d548` Açılış ekranı: Oyunu başlat, tanıtım ve kurallar, toplu geçiş animasyonu
- 2026-12-24 `79c51e5` Açılışta sırayla oyuncu soran döngü ve başlatma onayı (1.1.0)
- 2026-12-24 `690211e` Geri tuşu yazılan ismi kaydeder
- 2026-12-24 `a79dddc` Örnek resmi kutuyu doldursun
- 2026-12-24 `d187b06` Konsept örnekleri tek kare resim olarak hazırlanır
- 2026-12-24 `705eea7` Tema ekranını parçalara bölerek deneme
- 2026-12-24 `4f09017` Menü menü TV denemesi
- 2026-12-24 `93ee6cb` Görsel parçaları TV'de tek tek deneme
- 2026-12-24 `c20eb3b` Zayıf TV kutuları için hazır dokular: kartlar, alev kareleri, 30 karelik karakterler
- 2026-12-24 `87ea948` Oyundan çıkınca süren çekilişi durdur
- 2026-12-24 `27d9fe2` 1.0.0: dar ortada düğmeler, bingo harfleri, sahne boyları
- 2026-12-24 `e9ecd2a` Yılbaşı (Noel Baba) ve doğum günü konseptleri
- 2026-12-24 `54982e7` TV denemesi: disk alanı
- 2026-12-24 `8546a40` İstatistik, sıfırlama ve 75'lik bingo
- 2026-12-24 `c5cc8e4` Konuşma motorunu görünür yap
- 2026-12-24 `4b8f5de` Beş tema, alev/bomba/elektrik efektleri, sesler ve Türkçe sayı okuma
- 2026-12-24 `abd135d` Ses üretme işi
- 2026-12-24 `cfc9e1c` Kart karşıtlığı, düğme genişliği ve TV öykünücü denemesi
- 2026-12-24 `ba34765` Yazı tipleri (Fredoka, OFL)
- 2026-12-24 `3c51298` Oynanabilir ilk sürüm: kadro, kartlar, kurallar, çekiliş
- 2026-12-24 `736218e` Yazı tipleri (Fredoka, OFL)
- 2026-12-24 `f46f7e3` Yazı tipi hazırlama işi
- 2026-12-24 `f2c1ff9` Initial commit
