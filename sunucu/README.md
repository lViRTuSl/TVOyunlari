# Online oyun sunucusu

TV Oyunları'nda iki evi birbirine bağlayan küçük aktarma sunucusu (Cloudflare Workers + Durable Objects, ücretsiz plan).
Oyunu kuran cihaz yürütür; burada yalnız açık oyunların listesi, 6 haneli kodları ve (1.22 ve öncesi için) parola özeti durur; şifreyi ve içeri alma onayını kuran cihaz denetler, mesajlar saklanmaz. Depoda anahtar yoktur.

Kurulum: Cloudflare panelinde Workers & Pages > Create application > GitHub > bu depo > Save and Deploy. Ad `tvoyunlari` olmalı; ayarlar depo kökündeki `wrangler.jsonc` dosyasında.
Sonra uygulamadaki `ONLINE_URL` (app/build.gradle.kts) sunucunun adresi olur. main'e her itişte sunucu kendiliğinden yenilenir.
