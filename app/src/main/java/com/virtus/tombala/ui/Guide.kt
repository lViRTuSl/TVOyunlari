package com.virtus.tombala.ui

import com.virtus.tombala.kart.BatakKind
import com.virtus.tombala.kart.PisKind
import com.virtus.tombala.uno.Mode

/** Bir adım ya da bilgi. [card] doluysa simge yerine TVuno kartı, okey ya da scrubTV taşı çizilir. */
class Tip(val icon: Icon, val title: String, val text: String, val card: UnoCard? = null)

/** [steps]: sırayla yapılanlar, numara alır. [art]: solda kart çizimi olan tombala sayfası, [lines] onun yazısıdır. */
class GuidePage(val title: String, val note: String = "", val tips: List<Tip> = emptyList(), val steps: Boolean = false, val art: Int = -1, val lines: List<String> = emptyList())
class Guide(val name: String, val pages: List<GuidePage>)

/** Uygulamadaki bütün kılavuz metni burada durur; oyunun kuralı ya da düğme adı değişirse burası da değişmeli. */
object Guides {
    val TOMBALA = Guide("Tombala", listOf(
        GuidePage("Nasıl oynanır?", "2-20 kişi, yalnız kumandayla, telefon gerekmez", steps = true, tips = listOf(
            Tip(Icon.PEOPLE, "Oyuncuları ekle", "\"Oyunu başlat\"a bas, herkesin adını yaz. Boş bırakırsan \"Oyuncu 1\" olur."),
            Tip(Icon.BALL, "Sayı çek", "\"Çekiliş yap\" her basışta bir sayı çeker. Basılı tutarsan otomatik çekiliş açılır."),
            Tip(Icon.EYE, "Kartını izle", "Ekranda adını taşıyan kart senin. Çıkan sayılar kendiliğinden işaretlenir."),
            Tip(Icon.CUP, "Kazan", "Bir sırasını ilk dolduran çinko, bütün kartını ilk dolduran tombala yapar."),
        )),
        GuidePage("Çinko", art = 2, lines = listOf(
            "Kartta 3 sıra, her sırada 5 sayı vardır.",
            "Bir sırasını ilk dolduran 1. çinkoyu, iki sırasını ilk dolduran 2. çinkoyu yapar.",
            "Aynı sayıyla birlikte tamamlayanlar ödülü paylaşır.",
        )),
        GuidePage("Tombala", art = 3, lines = listOf(
            "15 sayısının hepsi ilk çıkan oyuncu tombala yapar ve birinci olur.",
            "Oyun ikinci ve üçüncü belli olana kadar sürer. İki kişiyle ilk tombalada biter.",
            "Kazananlar istatistiğe yazılır.",
        )),
        GuidePage("Az kaldı!", art = 4, lines = listOf(
            "2 sayısı kalan kart parlar, 1 sayısı kalan kart alev alır.",
            "Alev yerine bomba ya da elektriği Temalar ekranından seçebilirsin.",
            "Arada top yerine havuç ya da tavşan çıkabilir. Şakadır, gerçek top hemen gelir.",
        )),
        GuidePage("Bingo", art = 5, lines = listOf(
            "75 sayı ve 5'e 5 kartla oynanır, ortadaki yıldız bedavadır.",
            "Yatay, dikey ya da çapraz bir sırayı ilk dolduran bingo yapar.",
            "Oyuncu ekleme ekranının üstünden seçilir.",
        )),
    ))

    val MULTIPOLY = Guide("MultiPoly", listOf(
        GuidePage("Nasıl oynanır?", "1-8 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.TV, "Oyunu kur", "MultiPoly'yi televizyonda ya da telefonda aç, oyun hemen kurulur. Kurallar istersen değişir."),
            Tip(Icon.QR, "Telefonla katıl", "QR kodu okut, adını ve avatarını seç. Herkes gelince \"Oyunu başlat\"a basılır."),
            Tip(Icon.DICE, "Zar at, yer al", "Zarı telefonundan at. Sahipsiz yeri satın al, almazsan açık artırmaya çıkar."),
            Tip(Icon.CUP, "Kira topla, kazan", "Senin yerine gelen kira öder. Parası biten iflas eder, son kalan kazanır."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "Tahta da tapuların da telefonunda. \"Yalnız masa\"yı seçersen telefon ortada tahta olur."),
            Tip(Icon.PEOPLE, "Bilgisayar rakip", "Bekleme ekranında artı ve eksiyle kaç rakip istediğini seç. Gücü kolay, orta ya da zor olur."),
            Tip(Icon.SWAP, "Pazarlık et", "Rakiplere teklif ver: kabul eder, geri çevirir ya da karşı teklif yazarlar. Onlar da sana teklif verir."),
            Tip(Icon.MONEY, "Artırma", "Açık artırmaya onlar da girer. İstemiyorsan \"Çekil\"e bas, beklemezsin."),
            Tip(Icon.QR, "Arkadaşlarınla karışık", "QR kodu okutan katılır. Boş kalan yerlere yine bilgisayar ekleyebilirsin."),
            Tip(Icon.CUP, "Oyunun sonu", "Sen iflas edersen oyun biter. Kısa sürsün istersen \"Süreli\"yi seç."),
        )),
        GuidePage("Bilmen gerekenler", tips = listOf(
            Tip(Icon.HOUSE, "Ev ve otel", "Bir rengin bütün yerleri senin olunca kira iki katına çıkar. Tapuna dokunup ev, sonra otel dik."),
            Tip(Icon.SWAP, "Teklif ver", "Oyunculara istediğin an tapu ya da para teklif et. Onlar da karşı teklif verebilir."),
            Tip(Icon.BARS, "Zindan", "Çift zar at, para öde ya da çıkış kartını kullan. Üst üste üç çift atan zindana gider."),
            Tip(Icon.MONEY, "Para bitince", "Yapılarını sat ya da tapunu ipotek et. Yine yetmezse iflas edersin."),
            Tip(Icon.START, "Başlangıç", "Başlangıç karesinden her geçişte para alırsın."),
            Tip(Icon.CLOCK, "Kısa oyun", "Kurarken \"Süreli\"yi seç. Süre dolunca en zengin oyuncu kazanır."),
        )),
    ))

    val BILGI = Guide("Çok Bilmiş", listOf(
        GuidePage("Nasıl oynanır?", "1-20 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.TV, "Konuları seç", "Televizyonda ya da telefonunda konuları ve soru sayısını seç."),
            Tip(Icon.QR, "Telefonla katıl", "QR kodu okut, adını yaz. Herkes gelince \"Oyunu başlat\"a basılır."),
            Tip(Icon.QUESTION, "Cevapla", "20 saniye içinde telefonundan bir şıkka dokun. Verdiğin cevap değişmez."),
            Tip(Icon.CUP, "Hızlı ol, kazan", "Doğru cevap en çok 1000 puan, geciktikçe azalır. Sonunda en çok puanı olan kazanır."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "Çok Bilmiş'i telefonunda aç, oyun hemen kurulur. Sorular da şıklar da telefonunda."),
            Tip(Icon.PEOPLE, "Tek başına", "\"Tek başına başla\"ya bas. İstersen artıyla bilgisayar rakip ekle. Sonunda kaç doğru yaptığın yazar."),
            Tip(Icon.QR, "Arkadaşlarınla", "Kurulumdaki QR kodu okutan katılır, soru herkesin kendi telefonunda açılır."),
            Tip(Icon.BACK, "Menü", "Oyun sürerken adının yanındaki resme bas: arkadaş çağır ya da oyunu bitir."),
        )),
    ))

    val TVUNO = Guide("TVuno", listOf(
        GuidePage("Nasıl oynanır?", "1-10 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.QR, "Kur ve katıl", "Oyun türünü seç. Telefonunla QR kodu okut, adını yaz. Tek kişiysen rakiplerin bilgisayar olur."),
            Tip(Icon.CARDS, "Kart at", "Yerdeki kartla aynı renkten ya da aynı sayıdan bir kart at. Yoksa desteden çek."),
            Tip(Icon.BELL, "TVUNO! de", "Tek kartın kalırken TVUNO! düğmesine bas. Unutup yakalanan 2 kart çeker."),
            Tip(Icon.CUP, "Kazan", "Kartını ilk bitiren eli kazanır, ötekilerin elindeki kartlardan puan alır. 500 puana ilk ulaşan birincidir."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "TVuno'yu telefonunda aç, oyun hemen kurulur. Masa da kartların da telefonunda."),
            Tip(Icon.PEOPLE, "Tek başına", "\"Bilgisayara karşı başla\"ya bas. Üç rakip oturur, süre işlemez, internet gerekmez."),
            Tip(Icon.CARDS, "Rakip sayısı ve gücü", "Bekleme ekranında artı ve eksiyle rakip sayısı, altında kolay, orta, zor seçilir."),
            Tip(Icon.BELL, "Onlar da unutur", "Bilgisayar TVUNO demeyi unutursa yakala. Sen unutursan o da seni yakalayabilir."),
            Tip(Icon.QR, "Arkadaşlarınla", "QR kodu okutan katılır. Oyun sürerken gelen, bir bilgisayarın yerine hemen oturur."),
            Tip(Icon.BACK, "Menü", "Oyun sürerken adının yanındaki resme bas: arkadaş çağır, masadan kalk, kaydet ya da bitir."),
        )),
        GuidePage("Özel kartlar", "Son üçü yalnız bazı türlerde çıkar", listOf(
            Tip(Icon.CARDS, "Pas", "Sıradaki oyuncu bu turu kaçırır.", UnoCard("s", 0)),
            Tip(Icon.CARDS, "Yön değiştir", "Sıra ters yöne döner.", UnoCard("r", 3)),
            Tip(Icon.CARDS, "+2", "Sıradaki 2 kart çeker ve sırasını kaybeder.", UnoCard("d", 2, 2)),
            Tip(Icon.CARDS, "Renk seç", "Her kartın üstüne gider, rengi sen seçersin.", UnoCard("w", -1)),
            Tip(Icon.CARDS, "Renk seç +4", "Sıradaki 4 çeker. Elinde yerdeki renk varken atarsan itiraz edilebilir.", UnoCard("wd", -1, 4)),
            Tip(Icon.CARDS, "Paraşüt", "Elindeki o renkten bütün kartlar birlikte iner.", UnoCard("p", 1)),
            Tip(Icon.CARDS, "Herkesi atla", "Herkes atlanır, sıra yeniden sana gelir.", UnoCard("e", 0)),
            Tip(Icon.CARDS, "Çevir", "Deste, yer ve bütün eller öteki yüze döner.", UnoCard("f", 3)),
        )),
        // Türlerin adı ve açıklaması kurulum ekranıyla aynı yerden gelir
        GuidePage("Oyun türleri", "Kurulumda birini seç, ilk oyun için Klasik iyi başlangıç", Mode.entries.map { m ->
            Tip(Icon.CARDS, m.title, m.info + (if (m.min > 2) ", en az ${m.min} kişi" else "") + (if (m.max < 10) ", en çok ${m.max} kişi" else ""), MODE_CARDS[m.ordinal])
        }),
    ))

    /** Aynı kuralların kısa hâli oyunun kendi ekranında da durur (okey.js HOW ve ALLR), birlikte güncellenir. */
    val OKEY = Guide("Okey", listOf(
        GuidePage("Nasıl oynanır?", "1-4 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.TV, "Oyunu kur", "Televizyonda ya da telefonunda \"Okey\" veya \"101 okey\"i seç. Boş koltuklara bilgisayar oturur."),
            Tip(Icon.QR, "Telefonla katıl", "QR kodu okut, adını yaz. Telefonu yan çevirince iki sıralı büyük ıstaka açılır."),
            Tip(Icon.CARDS, "Taş al, taş at", "Desteden çek ya da soldakinin attığını al. Sonra bir taşı \"At\" alanına sürükle."),
            Tip(Icon.CUP, "Kazan", "Okeyde elini ilk dizen, 101'de taşlarını yere indirip en az ceza alan kazanır."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "Okey'i telefonunda aç, oyun hemen kurulur. Masa da taşların da telefonunda."),
            Tip(Icon.PEOPLE, "Tek başına", "\"Bilgisayara karşı başla\"ya bas. Üç rakibi bilgisayar oynar, süre işlemez, internet gerekmez."),
            Tip(Icon.QR, "Arkadaşlarınla", "Kurulumdaki QR kodu okutan katılır. Onlara uygulama gerekmez, uzaktan da gelebilirler."),
            Tip(Icon.BACK, "Menü", "Oyun sürerken adının yanındaki resme bas: arkadaş çağır, kaydet ya da bitir."),
        )),
        GuidePage("Istaka ve kolay oyun", tips = listOf(
            Tip(Icon.SWAP, "Sürükle ya da dokun", "Taşı parmağınla taşı. İstersen taşa, sonra gideceği yere dokun."),
            Tip(Icon.CARDS, "Kendiliğinden diz", "\"Seri diz\" en iyi grupları, \"Çift diz\" eş taşları yan yana getirir.", UnoCard("okey", 2, 8)),
            Tip(Icon.CARDS, "Taşı çevir", "Taşa basılı tut, arkası döner. Bir daha tutunca yüzü açılır.", UnoCard("okey", -2)),
            Tip(Icon.QUESTION, "Kolay oyun modu", "\"Yardım\" ne yapacağını ve nedenini yazar, \"Yap\" hamleyi senin yerine yapar."),
            Tip(Icon.EYE, "Yalnız sen görürsün", "Istakan ve öneriler televizyonda ya da başkasının telefonunda görünmez."),
            Tip(Icon.WIFI, "Bağlantı koparsa", "Yerin durur. 15 saniye dönmezsen yerine bilgisayar oynar."),
        )),
        GuidePage("Okey", "14 taş dizilir, 15. taş \"Bitir\" alanına bırakılır", listOf(
            Tip(Icon.CARDS, "Seri ve per", "Aynı renkten art arda ya da aynı sayıdan farklı renkte en az 3 taş.", UnoCard("okey", 0, 12)),
            Tip(Icon.CARDS, "Okey", "Göstergenin bir üstüdür, her taşın yerine geçer.", UnoCard("okey", 2, 5)),
            Tip(Icon.CARDS, "Sahte okey", "Yıldızlı taş, o elde okey olan taşın kendisi sayılır.", UnoCard("okey", -1)),
            Tip(Icon.SWAP, "Çifte gitmek", "Yedi çift dizen de biter, söylemesi gerekmez. Puanı iki katıdır."),
            Tip(Icon.MONEY, "Puan", "20 puandan düşülür: normal bitiş 2, okey atarak ya da çiftle 4, ikisi birden 8."),
            Tip(Icon.BELL, "Gösterge", "Eşi sendeyse ilk taşını atmadan göster, ötekilerden 1 puan düşer."),
        )),
        GuidePage("101 okey", "21 taş, toplamı en düşük olan kazanır", listOf(
            Tip(Icon.START, "El aç", "Gruplarının toplamı 101 olunca ya da 5 çiftin varsa \"El aç\"a bas."),
            Tip(Icon.CARDS, "Taş işle", "Açtıktan sonra taşlarını yerdeki gruplara ekle. \"İşle\" hepsini birden koyar.", UnoCard("okey", 1, 9)),
            Tip(Icon.BACK, "Yandan alınca", "Soldan aldığın taşı o tur kullan ya da \"Geri al\"a basıp desteden çek."),
            Tip(Icon.BARS, "101 ceza", "Okey atmak ve yere işlenebilen taşı atmak ceza yazar. Telefon önce sorar."),
            Tip(Icon.CUP, "Bitirmek", "Son taşını atan 101 puan düşer. Okeyle, çiftle ya da elden bitirince ikiye katlanır."),
            Tip(Icon.MONEY, "Elde kalanlar", "Açmayana 202, açana elindeki sayılar, her okey için 101 yazılır."),
        )),
        GuidePage("Seçenekler", "Kurulumdaki hazır ayarlar: Kolay, Kahve usulü, Turnuva", listOf(
            Tip(Icon.PEOPLE, "Eşli", "Karşılıklı oturanlar ortaktır. Yer değiştirmek için kurulumda ada bas."),
            Tip(Icon.DOWN, "Katlamalı", "101'de her açan öncekinden yüksek puanla açar."),
            Tip(Icon.CARDS, "Yerden okey alma", "101'de okeyin yerine gerçek taşı koyan okeyi alır.", UnoCard("okey", 2, 5)),
            Tip(Icon.BELL, "Renkli gösterge", "Okeyde gösterge kırmızı ya da siyahsa puanlar iki katıdır."),
            Tip(Icon.CLOCK, "Süre ve el sayısı", "Hamle 30, 60, 90 saniye ya da sınırsız. 101 okey 3, 7 ya da 11 el sürer."),
            Tip(Icon.HOUSE, "Masa rengi", "Gece, Çuha, Bordo ya da Mor. Bilgisayarın gücü de kurulumda seçilir."),
        )),
    ))

    val TABU = Guide("TabuTV", listOf(
        GuidePage("Nasıl oynanır?", "3-20 kişi, süre ve puan televizyonda, kartlar telefonda", steps = true, tips = listOf(
            Tip(Icon.QR, "Takımını seç", "QR kodu okut, adını yaz, takımını seç. Televizyondan takımlar karıştırılabilir."),
            Tip(Icon.CARDS, "Anlat", "Sıran gelince \"Hazırım\"a bas. Kelimeyi, altındaki yasak kelimeleri söylemeden anlat."),
            Tip(Icon.BELL, "Denetle", "Rakip anlatırken kart sende de açılır. Yasak kelimeyi duyunca üstüne ya da düdüğe bas."),
            Tip(Icon.CUP, "Kazan", "Bilinen kart 1 puan getirir, tabu 1 puan götürür. Herkes anlatınca çok puanlı takım kazanır."),
        )),
        GuidePage("Bilmen gerekenler", tips = listOf(
            Tip(Icon.EYE, "Kart kimde açılır", "Yalnız anlatanda ve denetleyen rakipte. Tahmin eden ve televizyon onu kapanınca görür."),
            Tip(Icon.QUESTION, "Neler yasak", "Yasak kelimeler, kelimenin kendisi ya da parçası, el kol işareti."),
            Tip(Icon.SWAP, "Pas ve geri alma", "Turda 3 pas bedava. Düdüğe yanlış basan rakip, tur bitene kadar geri alabilir."),
            Tip(Icon.CLOCK, "Berabere kalınca", "Takımlar 30 saniyelik altın turda yeniden yarışır."),
            Tip(Icon.PEOPLE, "Üç kişiyseniz", "Takım yerine \"Takımsız\"ı seçin: biri anlatır, biri bilir, biri denetler."),
            Tip(Icon.WIFI, "Bağlantı koparsa", "Anlatan koparsa süre durur. 15 saniyede dönmezse takım arkadaşı sürdürür."),
        )),
        GuidePage("Oyun türleri ve kartlar", tips = listOf(
            Tip(Icon.START, "Klasik", "60 saniye, 5 yasak kelime, 3 pas."),
            Tip(Icon.CLOCK, "Hızlı", "30 saniye, kolay kelimeler, pas yok."),
            Tip(Icon.CUP, "Usta", "45 saniye, zor kelimeler, 7 yasak kelime."),
            Tip(Icon.DICE, "Çılgın", "Her tur çark döner: fısılda, robot gibi konuş ya da iki kat puan kazan."),
            Tip(Icon.CARDS, "Kendi kelimen", "Telefondaki \"Kendi kelimeni ekle\" ile aile kelimelerini yaz, \"Bizim kelimeler\"de çıkar."),
            Tip(Icon.DOWN, "Yeni kartlar", "Kartlar internet varken kendiliğinden yenilenir, uygulamayı güncellemen gerekmez."),
        )),
    ))

    val SCRUB = Guide("scrubTV", listOf(
        GuidePage("Nasıl oynanır?", "1-8 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.QR, "Katıl", "QR kodu okut, adını yaz. Boş yerlere bilgisayar oturur, 5 kişiden sonra takım olunur."),
            Tip(Icon.CARDS, "Kelime kur", "7 taşınla tahtada kelime kur. İlk kelime ortadaki yıldızdan geçer, sonrakiler tahtadakilere değer.", UnoCard("harf", 1, 'K'.code)),
            Tip(Icon.START, "Oyna", "Puanın oynamadan önce telefonunda görünür. Beğenince \"Oyna\"ya bas, taşların tamamlanır."),
            Tip(Icon.CUP, "Kazan", "Taşlar bitince en çok puanı toplayan kazanır. Elde kalan taşların puanı düşülür."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "Oyun hemen kurulur. Tahta da taşların da telefonunda. \"Tahta\" düğmesi büyük masayı açar."),
            Tip(Icon.EYE, "Yalnız masa", "Bunu seçersen ekran ortada durur, herkes kendi telefonundan oynar. \"Ben de oynayayım\" dersen sen de oturursun."),
            Tip(Icon.PEOPLE, "Tek başına", "\"Bilgisayara karşı başla\"ya bas. Rakibin gücü Kolay, Orta ya da Zor. İnternet gerekmez."),
            Tip(Icon.QR, "Arkadaşlarınla", "\"Arkadaşını çağır\"a bas, QR kodu okutan katılır. Onlara uygulama gerekmez, uzaktan da gelebilirler."),
            Tip(Icon.BACK, "Menü", "Oyun sürerken adının yanındaki resme bas: arkadaş çağır, tema değiştir, kaydet ya da bitir."),
        )),
        GuidePage("Telefonda taş dizmek", tips = listOf(
            Tip(Icon.SWAP, "Sürükle ya da dokun", "Taşı tahtaya sürükle. İstersen kareye dokun, sonra taşlara sırayla dokun; ok yönünde dizilir."),
            Tip(Icon.EYE, "Yakınlaştır", "İki parmakla ya da çift dokunarak büyüt, parmağınla kaydır. Taş sürüklerken tahta kendiliğinden yakınlaşır."),
            Tip(Icon.QUESTION, "İpucu", "Kolay oyunda bedavadır ve \"Yerleştir\" kelimeyi koyar. Ötekilerde 2, 3 ve 5 puandır."),
            Tip(Icon.BACK, "Değiştir, pas", "Taşlarını torbadakilerle değiştirebilir ya da pas geçebilirsin. İkisinde de sıran geçer."),
            Tip(Icon.CARDS, "Sözlük", "\"Sözlük\"te kelimeyi ara. Tahtadaki taşa dokununca kelimenin kartı açılır."),
            Tip(Icon.WIFI, "Bağlantı koparsa", "Yerin durur. 15 saniye dönmezsen yerine bilgisayar oynar."),
        )),
        GuidePage("Puan", "Renkli kareler yalnız üstüne yeni taş konunca sayılır", listOf(
            Tip(Icon.CARDS, "Taşın puanı", "Köşesindeki sayıdır. Az kullanılan harfin puanı yüksektir.", UnoCard("harf", 8, 'Ğ'.code)),
            Tip(Icon.CARDS, "Boş taş", "İki tanedir, her harfin yerine geçer. Puanı sıfırdır.", UnoCard("harf", 0)),
            Tip(Icon.BARS, "H×2, H×3", "O karedeki harfin puanı iki ya da üç katı sayılır."),
            Tip(Icon.MONEY, "K×2, K×3", "Bütün kelimenin puanı iki ya da üç katı sayılır."),
            Tip(Icon.CUP, "7'de 7", "Yedi taşını birden oynarsan 50 puan daha alırsın."),
            Tip(Icon.DICE, "Sürpriz kareler", "Açıksa paketin üstüne ilk gelen 5 ile 25 puan arası kazanır."),
        )),
        GuidePage("Seçenekler", "Kurulumdaki hazır ayarlar: Kolay, Klasik, Usta", listOf(
            Tip(Icon.CARDS, "Ekli kelimeler", "Açılırsa evlerde, geldim, kitabı gibi ek almış kelimeler de geçer.", UnoCard("harf", 1, 'E'.code)),
            Tip(Icon.BELL, "Masaya sor", "Sözlükte olmayan kelimeyi ötekiler oylar. Kabul edilirse bu cihazın sözlüğüne girer."),
            Tip(Icon.EYE, "İtiraz", "Açıksa kelimeyi rakipler denetler. Haklı itiraz hamleyi geri alır, boşuna itiraz 10 puan götürür."),
            Tip(Icon.CLOCK, "Süre ve oyun boyu", "Hamle 60, 90, 120, 180 saniye ya da sınırsız. Orta ve kısa oyunda torba küçülür."),
            Tip(Icon.PEOPLE, "Takım", "2, 3 ya da 4 takım. Ortaklar aynı taşları paylaşır, birbirinin dizdiğini görür."),
            Tip(Icon.HOUSE, "Tema", "Neon, Ahşap, Boğaz, Uzay, Şeker ya da Kutup. Oyun sürerken menüden de değişir."),
        )),
        GuidePage("Sözlük nereden geliyor?", "Hepsi uygulamanın içinde, internetsiz çalışır", listOf(
            Tip(Icon.CARDS, "Kelimeler", "61 bin kelime: Zemberek sözlüğü (Apache 2.0) ve Vikisözlük (CC BY-SA)."),
            Tip(Icon.EYE, "Anlamlar", "Vikisözlük'ün Türkçe maddelerinden, CC BY-SA 4.0 lisansıyla."),
            Tip(Icon.DOWN, "Yeni kelimeler", "Eklenen kelimeler internet varken kendiliğinden gelir, uygulamayı güncellemen gerekmez."),
        )),
    ))

    val SCRUB_EN = Guide("scrubTV English", listOf(
        GuidePage("Nasıl oynanır?", "1-8 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.QR, "Katıl", "QR kodu okut, adını yaz. Boş yerlere bilgisayar oturur, 5 kişiden sonra takım olunur."),
            Tip(Icon.CARDS, "Kelime kur", "7 taşınla tahtada kelime kur. İlk kelime ortadaki yıldızdan geçer, sonrakiler tahtadakilere değer.", UnoCard("harf", 1, 'K'.code)),
            Tip(Icon.START, "Oyna", "Puanın oynamadan önce telefonunda görünür. Beğenince \"Oyna\"ya bas, taşların tamamlanır."),
            Tip(Icon.CUP, "Kazan", "Taşlar bitince en çok puanı toplayan kazanır. Elde kalan taşların puanı düşülür."),
        )),
        GuidePage("Televizyonsuz ve tek başına", "Uygulama yüklü bir Android telefon yeter", listOf(
            Tip(Icon.PHONE, "Telefonda aç", "Oyun hemen kurulur. Tahta da taşların da telefonunda. \"Tahta\" düğmesi büyük masayı açar."),
            Tip(Icon.EYE, "Yalnız masa", "Bunu seçersen ekran ortada durur, herkes kendi telefonundan oynar. \"Ben de oynayayım\" dersen sen de oturursun."),
            Tip(Icon.PEOPLE, "Tek başına", "\"Bilgisayara karşı başla\"ya bas. Rakibin gücü Kolay, Orta ya da Zor. İnternet gerekmez."),
            Tip(Icon.QR, "Arkadaşlarınla", "\"Arkadaşını çağır\"a bas, QR kodu okutan katılır. Onlara uygulama gerekmez, uzaktan da gelebilirler."),
            Tip(Icon.BACK, "Menü", "Oyun sürerken adının yanındaki resme bas: arkadaş çağır, tema değiştir, kaydet ya da bitir."),
        )),
        GuidePage("Telefonda taş dizmek", tips = listOf(
            Tip(Icon.SWAP, "Sürükle ya da dokun", "Taşı tahtaya sürükle. İstersen kareye dokun, sonra taşlara sırayla dokun; ok yönünde dizilir."),
            Tip(Icon.EYE, "Yakınlaştır", "İki parmakla ya da çift dokunarak büyüt, parmağınla kaydır. Taş sürüklerken tahta kendiliğinden yakınlaşır."),
            Tip(Icon.QUESTION, "İpucu", "Kolay oyunda bedavadır ve \"Yerleştir\" kelimeyi koyar. Ötekilerde 2, 3 ve 5 puandır."),
            Tip(Icon.BACK, "Değiştir, pas", "Taşlarını torbadakilerle değiştirebilir ya da pas geçebilirsin. İkisinde de sıran geçer."),
            Tip(Icon.CARDS, "Sözlük", "\"Sözlük\"te kelimeyi ara. Tahtadaki taşa dokununca kelimenin kartı açılır."),
            Tip(Icon.WIFI, "Bağlantı koparsa", "Yerin durur. 15 saniye dönmezsen yerine bilgisayar oynar."),
        )),
        GuidePage("Puan", "Renkli kareler yalnız üstüne yeni taş konunca sayılır", listOf(
            Tip(Icon.CARDS, "Taşın puanı", "Köşesindeki sayıdır. Az kullanılan harfin puanı yüksektir.", UnoCard("harf", 8, 'X'.code)),
            Tip(Icon.CARDS, "Boş taş", "İki tanedir, her harfin yerine geçer. Puanı sıfırdır.", UnoCard("harf", 0)),
            Tip(Icon.BARS, "H×2, H×3", "O karedeki harfin puanı iki ya da üç katı sayılır."),
            Tip(Icon.MONEY, "K×2, K×3", "Bütün kelimenin puanı iki ya da üç katı sayılır."),
            Tip(Icon.CUP, "7'de 7", "Yedi taşını birden oynarsan 50 puan daha alırsın."),
            Tip(Icon.DICE, "Sürpriz kareler", "Açıksa paketin üstüne ilk gelen 5 ile 25 puan arası kazanır."),
        )),
        GuidePage("İngilizce öğrenmek", "Oyunun menüleri Türkçe, kelimeler İngilizce", listOf(
            Tip(Icon.BARS, "Seviyeni seç", "Kurarken A1'den C2'ye masanın seviyesi seçilir. Herkes kendi telefonunda değiştirebilir."),
            Tip(Icon.EYE, "Kelime kartı", "Oynanan kelimenin Türkçesi, okunuşu ve örnek cümlesi ekrana gelir, cihaz sesli okur."),
            Tip(Icon.MONEY, "Ek puan", "Kendi seviyenden kelime 5, daha zoru 10 puan daha getirir."),
            Tip(Icon.QUESTION, "Mini test", "Oyun sonunda çıkan kelimelerden sorulur, doğru başına 5 puan."),
            Tip(Icon.CARDS, "Kelime defteri", "Bilemediğin kelimeler defterine girer. Sonraki oyunda önce onlar ipucu olur, kurarsan 10 puan daha."),
            Tip(Icon.CUP, "Bilgisayar rakip", "Kolay ve orta rakip seviyene uygun kelimelerle oynar."),
        )),
        GuidePage("Seçenekler", "Kurulumdaki hazır ayarlar: Kolay, Klasik, Usta", listOf(
            Tip(Icon.CARDS, "Geniş sözlük", "Kelime oyunlarında kullanılan 256 bin İngilizce kelime geçer, çoğullar ve -ing halleri de.", UnoCard("harf", 1, 'A'.code)),
            Tip(Icon.BELL, "Masaya sor", "Sözlükte olmayan kelimeyi ötekiler oylar. Kabul edilirse bu cihazın sözlüğüne girer."),
            Tip(Icon.EYE, "İtiraz", "Açıksa kelimeyi rakipler denetler. Haklı itiraz hamleyi geri alır, boşuna itiraz 10 puan götürür."),
            Tip(Icon.CLOCK, "Süre ve oyun boyu", "Hamle 60, 90, 120, 180 saniye ya da sınırsız. Orta ve kısa oyunda torba küçülür."),
            Tip(Icon.PEOPLE, "Takım", "2, 3 ya da 4 takım. Ortaklar aynı taşları paylaşır, birbirinin dizdiğini görür."),
            Tip(Icon.HOUSE, "Tema", "Neon, Ahşap, Boğaz, Uzay, Şeker ya da Kutup. Oyun sürerken menüden de değişir."),
        )),
        GuidePage("Sözlük nereden geliyor?", "Hepsi uygulamanın içinde, internetsiz çalışır", listOf(
            Tip(Icon.CARDS, "Kelimeler", "YAWL ve ENABLE kelime listeleri, kamu malı."),
            Tip(Icon.BARS, "Seviyeler", "CEFR-J Wordlist (Tono Lab, TUFS) ve Octanove C1/C2 listesi (CC BY-SA 4.0)."),
            Tip(Icon.EYE, "Anlam ve okunuş", "Wiktionary (CC BY-SA 4.0), CMU Pronouncing Dictionary. Örnekler: Tatoeba (CC BY 2.0)."),
            Tip(Icon.DOWN, "Yeni kelimeler", "Eklenen kelimeler internet varken kendiliğinden gelir, uygulamayı güncellemen gerekmez."),
        )),
    ))

    private fun k(s: Int, r: Int) = UnoCard("kagit", s, r)
    val BATAK = Guide("Batak", listOf(
        GuidePage("Nasıl oynanır?", "Televizyonla ya da yalnız telefonla, eksik yerlere robot oturur", steps = true, tips = listOf(
            Tip(Icon.QR, "Kur ve katıl", "Türü seç, QR kodu okut. Tek kişiysen \"Robotlara karşı başla\"ya bas."),
            Tip(Icon.MONEY, "İhale", "Alacağın el sayısını söyle ya da pas de. En çok söyleyen ihaleyi alır."),
            Tip(Icon.CARDS, "Koz", "İhaleyi alan kozu seçer ve eli açar. Koz öteki renkleri yener.", k(0, 14)),
            Tip(Icon.CUP, "Eli al", "Yerdeki renge uy. En büyük kart, koz atıldıysa en büyük koz eli alır. İhalesini tutamayan batar."),
        )),
        GuidePage("Kurallar", "Hepsi kurulumdan açılıp kapanır", listOf(
            Tip(Icon.CARDS, "Büyütme", "Yerdeki kartı geçebiliyorsan geçmek zorundasın.", k(1, 13)),
            Tip(Icon.CARDS, "Koz atma", "İstenen renk elinde yoksa koz atarsın.", k(2, 12)),
            Tip(Icon.CARDS, "Koz açma", "Yere koz düşmeden kozla el başlatılmaz. Elinde yalnız koz kaldıysa serbest.", k(0, 11)),
            Tip(Icon.PEOPLE, "Eşli oyun", "Eli ortağın alıyorsa büyütmek ya da koz atmak zorunda değilsin."),
            Tip(Icon.QUESTION, "Herkes pas derse", "Dağıtan en az ihalenin bir eksiğine alır. İstersen yeniden dağıtılır."),
            Tip(Icon.MONEY, "Puan", "Her el 10 puan. İhaleyi tutamayan ihale × 10 eksi yazar, tek oyunda hiç el alamayan da batar."),
        )),
        GuidePage("Oyun türleri", "Eksik kişi yerine robot oturur, fazla gelen bekler", BatakKind.modes.mapIndexed { i, m -> Tip(Icon.CARDS, m.title, m.info, k(listOf(0, 1, 0, 3, 2, 1, 3)[i], listOf(14, 13, 12, 3, 4, 11, 8)[i])) }),
        GuidePage("Telefonda", "", listOf(
            Tip(Icon.PHONE, "Kart atmak", "Karta dokun, kalksın. Bir daha dokun ya da yukarı it, atılsın. Menüden tek dokunuşu açabilirsin."),
            Tip(Icon.QUESTION, "Öner", "İhalede, koz seçerken ve oynarken iyi hamleyi yeşil çerçeveyle gösterir."),
            Tip(Icon.EYE, "Son el", "Menüdeki \"Son eli göster\" az önce toplanan kartları açar."),
            Tip(Icon.CLOCK, "Süre", "Hamle 20, 45, 90 saniye ya da sınırsız. Oyun 1, 3, 5, 7, 11 ya da 21 el sürer."),
        )),
    ))
    val PIS = Guide("Pis Yedili", listOf(
        GuidePage("Nasıl oynanır?", "2-8 kişi, televizyonla ya da yalnız telefonla", steps = true, tips = listOf(
            Tip(Icon.QR, "Kur ve katıl", "Türü seç, QR kodu okut. Tek kişiysen üç robot karşına oturur."),
            Tip(Icon.CARDS, "Kart at", "Yerdeki kartla aynı renkten ya da aynı sayıdan bir kart at. Yoksa bir kart çek.", k(2, 9)),
            Tip(Icon.BELL, "Tek kart!", "Tek kartın kalırken düğmeye bas. Unutup yakalanan 2 kart çeker."),
            Tip(Icon.CUP, "Kazan", "Kartını bitiren eli kazanır, ötekiler elindekiler kadar ceza alır. En az cezalı olan birincidir."),
        )),
        GuidePage("Özel kartlar", "Klasik türde. Kurulumdan değiştirilebilir", listOf(
            Tip(Icon.CARDS, "Yedili", "Sıradaki 3 kart çeker. Onda da 7 varsa üstüne atar, ceza büyür.", k(0, 7)),
            Tip(Icon.CARDS, "Vale", "Her kartın üstüne gider, rengi sen seçersin. Vale üstüne vale atılmaz.", k(1, 11)),
            Tip(Icon.CARDS, "As", "Atan bir daha oynar.", k(3, 14)),
            Tip(Icon.CARDS, "Sekizli", "Sıradaki oyuncu atlanır.", k(2, 8)),
            Tip(Icon.CARDS, "Onlu", "Oyunun yönü değişir.", k(1, 10)),
            Tip(Icon.CARDS, "Sinek", "\"Sinekle başla\" açıksa yere ilk atılan kart sinek olmalıdır.", k(2, 5)),
        )),
        GuidePage("Türler ve ceza puanı", "", PisKind.modes.mapIndexed { i, m -> Tip(Icon.CARDS, m.title, m.info, k(listOf(0, 1, 3)[i], 7)) } + listOf(
            Tip(Icon.MONEY, "Elde kalanlar", "Vale 25, yedili 20, as 15, papaz, kız ve onlu 10, ötekiler sayısı kadar. Joker 50."),
            Tip(Icon.BALL, "Katlama", "El valeyle biterse cezalar iki, yediliyle biterse üç katı yazılır."),
            Tip(Icon.CLOCK, "Ne zaman biter?", "Tek el, 3, 5, 7 el ya da biri 250 puana ulaşınca. En düşük puan kazanır."),
        )),
        GuidePage("Telefonda", "", listOf(
            Tip(Icon.PHONE, "Kart atmak", "Karta dokun, kalksın. Bir daha dokun ya da yukarı it, atılsın. Menüden tek dokunuşu açabilirsin."),
            Tip(Icon.CARDS, "Renk seçmek", "Vale ya da joker atınca dört renk düğmesi çıkar, elinde kaç tane olduğu yazar."),
            Tip(Icon.QUESTION, "Öner", "İyi hamleyi yeşil çerçeveyle gösterir. Kurulumdan kapatılabilir."),
            Tip(Icon.PEOPLE, "5 kişi ve fazlası", "İki deste kullanılır. En çok 8 kişi oynar, sonra gelen bekler."),
        )),
    ))

    val APP = Guide("TV Oyunları", listOf(
        GuidePage("Uygulama kılavuzu", tips = listOf(
            Tip(Icon.REMOTE, "Kumanda", "Oklarla gez, OK ile seç, Geri ile dön. Telefonda dokunman yeter."),
            Tip(Icon.WIFI, "Telefonla katıl", "Oyundaki QR kodu kamerayla okut, uygulama gerekmez. Adını ve avatarını bir kez seçersin."),
            Tip(Icon.QR, "Uygulamayı indir", "Android telefonla ana ekrandaki kodu okut, inen dosyayı aç. iPhone'a gerekmez."),
            Tip(Icon.CUP, "Hangi oyun?", "Telefonsuz tombala. Telefonlarla MultiPoly, Çok Bilmiş, TVuno, Okey, Batak, Pis Yedili, scrubTV ve takımlarla TabuTV."),
            Tip(Icon.PHONE, "Televizyon yoksa", "Tombala ve TabuTV dışındakiler yalnız telefonla, tek başına da oynanır."),
            Tip(Icon.BACK, "Oyundan çıkmak", "Geri tuşuna bas. Uygulama önce sorar, oyunun saklanır."),
            Tip(Icon.RESUME, "Kaldığın yerden", "Yarım kalan oyun durur. Aynı oyunu yeniden aç, kaldığın yerden sürdür."),
            Tip(Icon.DOWN, "Güncelleme", "Yeni sürüm çıkınca uygulama açılışta sorar. Elle bakmak için: Tombala, Ayarlar, Güncelleme."),
        )),
        GuidePage("Birlikte oynamak", "Aynı evden ya da uzaktan, hep aynı yolla", tips = listOf(
            Tip(Icon.QR, "Davet et", "Bekleme ekranında QR ve 6 haneli kod durur. Telefonda \"Davet gönder\" SMS dahil her yoldan yollar."),
            Tip(Icon.PEOPLE, "Oyuna katıl", "Ana ekrandaki düğme: kodu yaz, QR okut ya da açık oyunlar listesinden seç."),
            Tip(Icon.BELL, "İçeri alma", "Girmek isteyeni oyunu kuran \"Al\" ya da \"Alma\" ile cevaplar. Oyun durmaz, kopan yeniden sorulmaz."),
            Tip(Icon.REMOTE, "Şifre", "İstersen \"Şifre koy\"a bas. Koymazsan şifre sorulmaz, yine sen onaylarsın."),
            Tip(Icon.WIFI, "Bağlantı değişirse", "Wi-Fi'yi kapatsan da açsan da aynı yerden sürer. İnternet yoksa evdekiler oynamaya devam eder."),
            Tip(Icon.PHONE, "Sohbet", "Telefonda mor balona ya da Sohbet sekmesine dokun. Tombalada uzaktakiler yalnız izler."),
        )),
        GuidePage("Masa yönetimi", "MultiPoly, Çok Bilmiş, TVuno, Okey, Batak, Pis Yedili, TabuTV ve scrubTV'de", tips = listOf(
            Tip(Icon.BACK, "Masadan kalk", "Oyun sürerken menüden \"Masadan kalk\"a bas. İki kez sorulur, sonra elin ve puanın robota geçer."),
            Tip(Icon.PEOPLE, "Masadakiler", "Aynı menüde kimin oynadığı, kimin robot olduğu, kimin beklediği görünür."),
            Tip(Icon.REMOTE, "Oyuncu kaldırma", "Oyunu kuran \"Kaldır\"a basar. Oyun durmaz, o kişinin yerine robot oturur."),
            Tip(Icon.BELL, "Bekleyeni oturtma", "Kapıdakini \"Al\" deyince boş robotun yerine geçer. Yer yoksa bekler, sen \"Oturt\"la alırsın."),
            Tip(Icon.RESUME, "Geri dönmek", "Kalkan ya da kaldırılan \"Yeniden katıl\"a basar, kuran onaylarsa robotun yerini alır."),
            Tip(Icon.QUESTION, "TabuTV", "Robot anlatamaz: kalkanın sırası takım arkadaşına geçer, takım boşalırsa oyun biter."),
        )),
    ))

    /** Oyun seçimindeki sırayla; en sonda uygulamanın kendisi. */
    val ALL = listOf(TOMBALA, MULTIPOLY, BILGI, TVUNO, OKEY, BATAK, PIS, TABU, SCRUB, SCRUB_EN, APP)
}

/** Kurulum ekranındaki tür simgeleri (uno.js MICON). */
private val MODE_CARDS get() = listOf(UnoCard("n", 0, 7), UnoCard("x", -1, 10), UnoCard("f", 3), UnoCard("w", -1), UnoCard("hf", -1), UnoCard("m", 2), UnoCard("wf", -1), UnoCard("two", 1))
