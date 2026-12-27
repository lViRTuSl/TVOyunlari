// Okey ekranları. Ortak parçalar bilgi/ortak.js'de, taşlar tas.js'dedir; kurallar sunucudadır (okey/Engine.kt).
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır.
(function () {
'use strict'
var LOGO = App.logo, weak = !!(N && N.weak && N.weak()), endAt = 0, frozen = -1, lastQ = -1, lastStep = '', lastRound = 0, lastId = '', showAt = 0
// Sesler: taş sesi burada üretilir, ötekiler TVuno'nun kayıtlarıdır. Masanın sesi televizyondan, kendi taşının sesi telefondan çıkar
var nz = null
function clack(v, at) { try { if (!ctx() || ac.state && ac.state != 'running') return; var i, d, s = ac.createBufferSource(), g = ac.createGain(), f = ac.createBiquadFilter(), t = ac.currentTime + (at || 0); if (!nz) { nz = ac.createBuffer(1, 2600, 44100); d = nz.getChannelData(0); for (i = 0; i < 2600; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / 2600, 6) } s.buffer = nz; f.type = 'bandpass'; f.frequency.value = 2100 + Math.random() * 500; f.Q.value = 1.200; g.gain.value = (v || 1) * 1.600; s.connect(f); f.connect(g); g.connect(ac.destination); s.start(t); tone(980 + Math.random() * 140, at || 0, .045, .1 * (v || 1), 'sine') } catch (e) { } }
var REC = { turn: 'sira', bad: 'eyvah', win: 'kazan', good: 'tek', steal: 'degis', deal: 'basla' }, TONE = { turn: [659, 880], bad: [220, 165], win: [523, 659, 784, 1047], good: [784, 1047], steal: [523, 440, 659], deal: [392, 523] }
function snd(k, v) { return sample(REC[k], v || .8) || tune(TONE[k], .1, .2) }
var VOICE = ['k_kazan', 'k_el', 'k_ceza2', 'k_ceza3', 'k_okey_basla', 'k_okey_gosterge', 'k_okey_acti', 'k_okey_cift', 'k_okey_okey', 'k_okey_bitti', 'k_okey_ceza'], said = 0
function talk(l, at, big) { var t = Date.now(); if (!(board || own) || !big && t - said < 6000) return; l = l.split(' '); if (sample(l[Math.floor(Math.random() * l.length)], 1, at)) said = t + 1000 * (at || 0) }
function loadAll() { if (loadAll.ok) return; loadAll.ok = true; var l = [], k; for (k in REC) l.push(REC[k]); load(board ? l.concat(VOICE) : own ? l.concat(VOICE, ['k_sira']) : l.concat(['k_sira'])) }
function pulse() { try { if (N) (N.pulse ? N.pulse() : N.buzz()); else if (navigator.vibrate) navigator.vibrate([90, 70, 170]) } catch (e) { } }
function tick1() { try { if (N) N.buzz(); else if (navigator.vibrate) navigator.vibrate(12) } catch (e) { } }

function big() { return V.rules.yuzbir }
function seat(at) { for (var i = 0; V && i < V.players.length; i++) if (V.players[i].at === at) return V.players[i]; return { name: '?', color: 0 } }
function nm(at) { return esc(seat(at).name) }
function sg(n) { return (n < 0 ? '−' : '') + dots(Math.abs(n)) }
var ROBOT = '<svg viewBox="0 0 24 24"><g fill="#fff"><rect x="3" y="7" width="18" height="13" rx="4"/><rect x="11" y="2" width="2" height="5"/><circle cx="12" cy="2.500" r="2"/></g><circle cx="8.500" cy="13" r="2" fill="#4A6184"/><circle cx="15.500" cy="13" r="2" fill="#4A6184"/></svg>'
function pic(p) { return p.bot ? '<span class="rb">' + ROBOT + '</span>' : av(p) }
function mini(id) { var k = Tas.kind(id); return '<i class="fdt ' + (k == 52 ? 'cf' : 'c' + Tas.col(k)) + '">' + (k == 52 ? 'sahte okey' : Tas.name(k)) + '</i>' }
function qs(s) { return document.querySelector(s) }
function at(x, y) { return 'left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;' }

// Durum
App.view = function (m) {
  var i, ev = [], same = V && lastId == m.id && lastRound == m.round, fresh = !V || lastStep != m.step || !same
  if (m.g) { Tas.set(m.g.okey); if (!same) { lastQ = -1; feed = [] } for (i = 0; i < m.g.ev.length; i++) if (m.g.ev[i].q > lastQ) { if (same && lastQ >= 0) ev.push(m.g.ev[i]) } if (m.g.ev.length) lastQ = Math.max(lastQ, m.g.ev[m.g.ev.length - 1].q) } else lastQ = -1
  var old = V, was = lastStep; V = m; W = null; lastStep = m.step; lastRound = m.round; lastId = m.id; sent = -1
  endAt = Date.now() + m.left; frozen = m.paused || m.left < 0 ? m.left : -1; loadAll()
  if (!same && m.g) for (i = 0; i < m.g.ev.length; i++) note(m.g.ev[i]); else ev.forEach(note)
  // El bitince son taş yerine otursun, sonra sonuç açılsın
  if (fresh) { $('fx').innerHTML = ''; if (m.step == 'PLAY') { if (sheet) closeSheet(); showAt = 0; if (was && was != 'PLAY') { snd('deal'); talk('k_okey_basla', .7, true); for (i = 0; i < 9; i++) clack(.5, .15 + i * .07) } } else if (was == 'PLAY' && same && m.step != 'LOBBY') { showAt = Date.now() + (ev.length ? 2800 : 0); clearTimeout(App.view.t); App.view.t = setTimeout(function () { showAt = 0; if (sheet) closeSheet(); draw(); cheer(); if (TV) focusMain() }, ev.length ? 2850 : 30) } if (small()) size() }
  if (ev.length && !document.hidden) { var from = ev.map(before); draw(); ev.forEach(function (e, i) { setTimeout(function () { try { stage(e, from[i]) } catch (x) { setTimeout(function () { throw x }) } }, i * 330) }) } else draw()
  if (fresh && TV) focusMain()
}
function cheer() { snd('win'); talk(V.step == 'OVER' ? 'k_kazan' : 'k_el', .9, true); if (V.step == 'OVER' || V.g && V.g.winner >= 0) confetti() }
function live() { return V.step == 'PLAY' || V.g && Date.now() < showAt }
window.draw = function () {
  if (ask) return askPage()
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  document.body.className = 'th' + (V ? V.rules.theme : 0) + (board ? ' brd' : ' phn') + (weak ? ' weak' : '')
  if (W) return drawWho()
  if (!board && !(own && V.step == 'LOBBY')) return phone()
  if (V.step == 'LOBBY') lobby(); else if (live()) table(); else ends()
}

/** Telefonun ilk ekranı: televizyonsuz oyna, televizyondaki oyuna katıl ya da masa ol. */
function askPage() {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>')
  put('pg', '<div class="mid" style="margin:1.600em 0 1.200em">' + LOGO + '</div>' + btn('own', 'Bu telefonda oyna', 'p w') + '<p class="dim sm mid" style="margin-top:.6em">Televizyon gerekmez. Tek başına bilgisayara karşı ya da arkadaşlarınla: herkes masayı ve taşlarını kendi telefonunda görür.</p>' + (N.canScan() ? btn('scan', 'Televizyondaki oyuna katıl', 'w') + '<p class="dim sm mid" style="margin-top:.6em">Televizyonda çıkan QR kodu okutursun.</p>' : '') + btn('host', App.host, 'w') + '<p class="dim sm mid" style="margin-top:.6em">Tablet ya da telefon ortada durur, ötekiler QR ile katılır.</p>' + btn('exit', 'Oyun seçimi', 's w'))
}

// Kurulum
var PRE = ['Kolay', 'Kahve usulü', 'Turnuva']
function seg(a, l, on, f) { var h = '', i; for (i = 0; i < l.length; i++) h += '<button class="f' + (l[i] === on ? ' on' : '') + '" data-a="' + a + '" data-v="' + l[i] + '" data-k="' + a + i + '">' + f(l[i], i) + '</button>'; return '<div class="seg">' + h + '</div>' }
function trio(l) { return '<span class="tl">' + l.map(function (k) { return Tas.face(k * 2) }).join('') + '</span>' }
function lobby() {
  Tas.set(-1); var i, r = V.rules, s = V.spec, b = r.yuzbir, w = '', p = '', q, h
  var kinds = '<div class="vrs"><div class="vr"><button class="f' + (b ? '' : ' on') + '" data-a="kind" data-v="0" data-k="k0">' + trio([8, 34, 21]) + '<span class="grow"><b class="t">Okey</b><small>14 taş, elini ilk dizen biter.<br>' + r.start + ' puandan düşülür.</small></span></button></div><div class="vr"><button class="f' + (b ? ' on' : '') + '" data-a="kind" data-v="1" data-k="k1">' + trio([9, 10, 11]) + '<span class="grow"><b class="t">101 okey</b><small>21 taş, 101 puanla el açılır.<br>En az ceza alan kazanır.</small></span></button></div></div>'
  for (i = 0; i < s.sw.length; i++) { q = s.sw[i]; if (q.g >= 0 && q.g != (b ? 1 : 0)) continue; w += '<div class="sw"><button class="f' + (r[q.k] ? ' on' : '') + '" data-a="sw" data-v="' + q.k + '" data-k="s' + q.k + '"><i></i><span class="grow"><b>' + q.t + '</b><small>' + q.x + '</small></span></button></div>' }
  var pre = seg('preset', [0, 1, 2, -1], V.preset, function (v) { return v < 0 ? 'Kendi ayarım' : PRE[v] }), rnd = b ? ['El sayısı', seg('rounds', s.rounds, r.rounds, function (v) { return v || 'Sınırsız' })] : ['Puan', seg('from', s.starts, r.start, function (v) { return v })], lim = seg('limit', s.limits, r.limit, function (v) { return v ? v + ' sn' : 'Sınırsız' }), lev = seg('level', [0, 1, 2], r.level, function (v) { return s.levels[v] }), th = ''
  for (i = 0; i < 4; i++) th += '<button class="f t' + i + (r.theme == i ? ' on' : '') + '" data-a="theme" data-v="' + i + '" data-k="t' + i + '">' + s.themes[i] + '</button>'; th = '<div class="thm">' + th + '</div>'
  for (i = 0; i < V.players.length || i < 4; i++) { q = V.players[i]; h = r.team && i < 4 ? i % 2 ? ' tb' : ' ta' : ''; p += q ? '<button class="se f' + h + (q.on ? '' : ' off') + '" data-a="move" data-v="' + q.id + '" data-k="p' + q.id + '">' + av(q) + '<b class="grow cut">' + esc(q.name) + '</b><small>' + (!q.on ? 'Koptu' : i > 3 ? 'İzler' : 'Hazır') + '</small></button>' : '<div class="se no' + h + '"><span class="rb">' + ROBOT + '</span><b class="grow">' + (r.bots ? 'Bilgisayar' : 'Boş') + '</b><small>' + (r.bots ? s.levels[r.level] : '') + '</small></div>' }
  p = '<div class="seats1">' + p + (V.players.length > 1 ? '<p class="dim sm" style="margin-top:.5em">Yer değiştirmek için ada bas</p>' : '') + '</div>'
  var head = LOGO + '<div class="grow"></div>' + (V.saved.length ? btn('shelf', 'Kayıtlı oyunlar (' + V.saved.length + ')', 's') + ' &nbsp;' : '') + (N ? btn('exit', 'Oyun seçimi', 's') : ''), go = btn('start', V.blocked || (own && V.players.length < 2 ? 'Bilgisayara karşı başla' : 'Oyunu başlat'), V.blocked ? '' : 'p', V.blocked ? 'data-off="1"' : ''), more = btn('how', 'Nasıl oynanır', '') + btn('rule', 'Tüm kurallar', '')
  var side = Sohbet.card() + (V.url ? QR.svg(V.url) + '<p style="margin-top:.5em;font-weight:700">' + (own ? 'Arkadaşların okutup katılır' : 'Telefonunla okut, katıl') + '</p><p class="gold" style="font-weight:700">' + (guest ? '' : esc(V.url.replace(/^http:\/\/|\/$/g, ''))) + '</p>' : '<div class="card" style="padding:1.200em">' + (own ? 'Ev ağı yok, tek başına oynayabilirsin. Arkadaşların için Wi-Fi\'yi aç.' : 'Cihaz ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.') + '</div>') + p
  if (small()) smallLobby(head, side, '<h3>Oyun türü</h3>' + kinds + '<h3>Hazır ayar</h3>' + pre + '<h3>Kurallar</h3><div class="sws">' + w + '</div><h3>' + rnd[0] + '</h3>' + rnd[1] + '<h3>Hamle süresi</h3>' + lim + '<h3>Bilgisayar</h3>' + lev + '<h3>Masa</h3>' + th + '<div class="xt">' + more + '</div>', go)
  else { frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>'); put('ll', '<div class="row">' + head + '</div>' + kinds + '<div class="row ln"><h3>Hazır ayar</h3>' + pre + '</div><div class="sws">' + w + '</div><div class="row ln"><div class="half"><h3>' + rnd[0] + '</h3>' + rnd[1] + '</div><div class="half"><h3>Hamle süresi</h3>' + lim + '</div></div><div class="row ln"><div class="half"><h3>Masa</h3>' + th + '</div><div class="half"><h3>Bilgisayar</h3>' + lev + '</div></div><div class="go">' + go + more + '</div>'); put('lr', side) }
  if (sheet == 'shelf') shelf()
}
function ago(t) { var d = Math.max(0, Date.now() - t) / 60000; return d < 60 ? Math.round(d) + ' dk önce' : d < 1440 ? Math.round(d / 60) + ' saat önce' : Math.round(d / 1440) + ' gün önce' }
function shelf() {
  var h = '', i; for (i = 0; i < V.saved.length && i < 5; i++) { var s = V.saved[i]; h += '<div class="sv row"><div class="grow"><b>' + (s.yuzbir ? '101 okey' : 'Okey') + (s.over ? ', bitti' : ', ' + s.round + '. el') + '</b><small class="cut">' + esc(s.names.join(', ')) + ' · ' + ago(s.at) + '</small></div>' + (s.over ? '' : btn('load', 'Sürdür', 's p', 'data-v="' + s.id + '"')) + ' &nbsp;' + btn('del', 'Sil', 's bad', 'data-v="' + s.id + '"') + '</div>' }
  if (!h) return closeSheet(); openSheet('Kayıtlı oyunlar', '', h + btn('shut', 'Kapat', '')); sheet = 'shelf'
}
// Kural metinleri: uygulama kılavuzunda (ui/Guide.kt) aynı kurallar anlatılır, biri değişince öbürü de güncellenir
var HOW = [
  [['Amaç', '14 taşı gruplara dizip 15. taşı "Bitir" alanına bırakan eli kazanır.'], ['Gruplar', 'Seri: aynı renkten art arda en az 3 taş, 12-13-1 de olur. Per: aynı sayıdan 3 ya da 4 farklı renk.'], ['Okey', 'Göstergenin bir üstü okeydir, her taşın yerine geçer. Yıldızlı sahte okey, okey olan taşın kendisi sayılır.'], ['Sıra sende', 'Desteden çek ya da soldakinin attığını al, sonra bir taş at. Taşı sürükle ya da dokunup yerine dokun.'], ['Istaka', '"Seri diz" ve "Çift diz" elini kendisi dizer. Taşa basılı tutunca arkası döner. Altı yeşil olanlar tamamlanmış gruptur.'], ['Kolay oyun', '"Yardım" açıkken ne yapman gerektiği yazar, "Yap" hamleyi yerine yapar. Öneriyi yalnız sen görürsün.'], ['Televizyonsuz', 'Uygulamada "Bu telefonda oyna"yı seç: tek başına bilgisayara karşı ya da QR okutan arkadaşlarınla.']],
  [['Amaç', 'Elindeki taşları yere indirip en az ceza puanıyla bitirmek. Toplamı en düşük olan kazanır.'], ['El açmak', 'Gruplarının sayı toplamı 101 olunca "El aç" yanar. İstersen 5 çiftle de açarsın.'], ['İşlemek', 'Elini açtıktan sonra taşlarını yerdeki gruplara eklersin: parlayan gruba sürükle ya da "İşle"ye bas.'], ['Sıra sende', 'Desteden çek ya da soldakinin attığını al. Yandan alınan taş o tur kullanılır ya da "Geri al" ile bırakılır. Sonra bir taş at.'], ['Bitirmek', 'Son taşını atan eli bitirir ve puanından 101 düşer.'], ['Kolay oyun', '"Yardım" açıkken ne yapman gerektiği yazar, "Yap" hamleyi yerine yapar. Öneriyi yalnız sen görürsün.'], ['Televizyonsuz', 'Uygulamada "Bu telefonda oyna"yı seç: tek başına bilgisayara karşı ya da QR okutan arkadaşlarınla.']]
], ALLR = [
  [['Puan', 'Herkes 10, 20 ya da 30 puanla başlar. Normal bitişte ötekilerden 2, okey atarak ya da yedi çiftle bitişte 4, ikisi birdense 8 düşer. Puanı biten olunca oyun kapanır, en çok puanı kalan kazanır.'], ['Çifte gitmek', 'Yedi çift dizen de biter, önceden söylemesi gerekmez. "Çifte gidiş ilanı" açıksa isteyen bunu masaya duyurur; duyuran o eli yalnız çiftle bitirir.'], ['Gösterge', 'Göstergenin eşi elindeyse ilk taşını atmadan "Gösterge" düğmesine bas: ötekilerden 1 puan düşer. Bu puanla kimse sıfıra inmez.'], ['Renkli gösterge', 'Açıksa gösterge kırmızı ya da siyah olduğunda el puanı iki katıdır.'], ['Deste biterse', 'Yandaki taşla da bitirilemiyorsa el puansız kapanır, yeni el dağıtılır.'], ['Eşli', 'Karşılıklı oturanlar ortaktır: biri bitirince ortağından puan düşmez.'], ['Seri', '12-13-1 geçerlidir, 13-1-2 geçersizdir.'], ['Kopan oyuncu', 'Yeri durur. 15 saniye dönmezse yerine bilgisayar oynar, dönünce kendisi sürdürür.']],
  [['El açmak', 'Seri ve perlerin toplamı en az 101 ya da en az 5 çift. Bütün elini bir turda indiren 101 bulmadan da açar. Çiftle açan yeni seri açamaz, yerdekilere işler.'], ['İşlemek', 'Bir turda aynı serinin aynı ucuna en çok 2 taş eklenir. 101 okeyde 12-13-1 sayılmaz.'], ['Bitiş puanı', 'Bitiren 101 düşer. Okey atarak, çiftle açıp ya da kimse açmadan bitirmek puanı ayrı ayrı ikiye katlar.'], ['Kalanlar', 'Açmayana 202 yazılır. Açana elindeki sayıların toplamı, çiftle açana iki katı yazılır. Elde kalan her okey 101 daha ekler.'], ['Cezalı', 'Okey atmak, yere işlenebilen taşı atmak ve yanlış açmak 101 ceza yazar. Atılan okey yandan alınamaz.'], ['Katlamalı', 'Her açan, önceki açıştan en az bir puan ya da bir çift fazlasıyla açar. Ortağı açana bu aranmaz.'], ['Yerden okey alma', 'Açıksa okeyin yerine geçtiği taşı koyan okeyi eline alır. Cezalıda grubun sahibine 101 yazılır.'], ['Deste biterse', 'Kimse açmadıysa puan yazılmaz. Açan varsa açmayana 202, açana elinde kalanlar yazılır.'], ['Eşli', 'Karşılıklı oturanlar ortaktır, bitirenin ortağına puan yazılmaz.'], ['Kopan oyuncu', 'Yeri durur. 15 saniye dönmezse yerine bilgisayar oynar.']]
]
function rules(l, t) { var h = '', i; for (i = 0; i < l.length; i++) h += '<div><h4>' + l[i][0] + '</h4><p>' + l[i][1] + '</p></div>'; openSheet(t, '', '<div class="rl">' + h + '</div>' + btn('shut', 'Tamam', 'p')); $('sheet').firstChild.className = 'bx wd1' }

// Masa
App.fs = function (w, h, wide) { return wide ? Math.min(h / 40, w / 68) : V && V.step != 'LOBBY' ? Math.min(w / 38, h / 72) : Math.max(13, Math.min(18, w / 25)) }
/** Koltuğun ekrandaki yeri: 0 alt, 1 sağ, 2 üst, 3 sol. İki kişi karşılıklı oturur. */
function pos(a) { var n = V.g.n; return n == 2 ? a * 2 : n == 3 ? [0, 1, 3][a] : a }
function txt(p) { return p.open ? p.open == 2 ? p.pts + ' çiftle açtı' : p.pts + ' ile açtı' : p.vow ? 'Çifte gidiyor' : big() ? 'Açmadı' : '' }
function lastEv(k) { for (var l = V.g.ev, i = l.length - 1; i >= 0; i--) if (l[i].k == k) return l[i]; return null }

/** Yerdeki gruplar: kutuya sığan en büyük taşla, sahibinin rengiyle. Çiftler sağdaki sütunlarda durur. */
function lay(g, W, H, max, can) {
  var r = [], p = [], i, t, x, y, h = '', out, new1 = {}; g.melds.forEach(function (m) { (m.s == 2 ? p : r).push(m) }); r.sort(function (a, b) { return a.o - b.o || a.id - b.id }); p.sort(function (a, b) { return a.o - b.o || a.id - b.id })
  g.ev.slice(-4).forEach(function (e) { if (e.k == 'lay' || e.k == 'steal') new1[e.id] = 1 })
  function wd(m) { return (m.l.length * 1.040 + .56) * t }
  for (t = max; t > 5; t -= .5) {
    var rh = 1.800 * t, rows = Math.max(1, Math.floor((H + .2 * t) / rh)), pc = Math.ceil(p.length / rows), pw = pc * 2.740 * t, w = W - pw - (pc ? .3 * t : 0); out = []; x = y = 0
    for (i = 0; i < r.length; i++) { if (x && x + wd(r[i]) > w) { x = 0; y++ } out.push([r[i], x, y * rh]); x += wd(r[i]) + .1 * t } if (y < rows && w > 0 && (!r.length || out.every(function (o) { return o[1] + wd(o[0]) <= w + 1 }))) { for (i = 0; i < p.length; i++) out.push([p[i], W - pw + Math.floor(i / rows) * 2.740 * t, i % rows * rh]); break }
  }
  (out || []).forEach(function (o) { var m = o[0], q = ''; m.l.forEach(function (id, i) { q += Tas.face(id, 0, new1[id] ? 'fr1' : '', Tas.kind(id) === g.okey ? m.k[i] : -1) }); var c = can && can.indexOf(m.id) >= 0; h += '<div class="md1' + (c ? ' can' : '') + '" id="m' + m.id + '"' + (can ? ' data-z="m" data-a="onm" data-v="' + m.id + '"' : '') + ' style="' + at(o[1], o[2]) + 'font-size:' + t + 'px;border-color:' + (seat(m.o).bot ? '#8FA6C8' : hue(seat(m.o).color)) + '">' + q + '</div>' })
  return h
}
function pile(n, s) { return '<div class="dkk" style="font-size:' + s.toFixed(1) + 'px">' + (n > 30 ? Tas.back(0, null, 'un un3') : '') + (n > 12 ? Tas.back(0, null, 'un un2') : '') + (n > 1 ? Tas.back(0, null, 'un un1') : '') + (n ? Tas.back(0, n) : '<div class="em0 slot"></div>') + '</div>' }
var U = 16
function table() {
  U = parseFloat(document.documentElement.style.fontSize); var g = V.g, w = vw(), h = vh(), b = big(), nar = w <= h * 1.120, i, q, p, s = '', F, S, D, dk, ig, ds, bs, m = ''
  frame('tab', '<div id="tab"><div id="fe"></div><div id="ml"></div><div id="di"></div><div id="dk"></div><div id="se"></div><div id="hu"></div><div id="say"></div></div>')
  if (nar) { F = b ? [.03, .29, .94, .45] : [.03, .25, .94, .48]; S = [[.5, .815], [.86, .165], [.5, .165], [.14, .165]]; D = b ? [[.84, .815], [.86, .262], [.5, .262], [.14, .262]] : [[.8, .67], [.8, .33], [.2, .33], [.2, .67]] }
  else { F = b ? [.135, .163, .73, .674] : [.115, .14, .77, .72]; S = [[.5, .922], [.932, .5], [.5, .078], [.068, .5]]; D = b ? [[.67, .915], [.93, .3], [.33, .08], [.068, .71]] : [[.74, .72], [.74, .27], [.26, .27], [.26, .72]] }
  ds = b ? nar ? 2.500 : 2.800 : nar ? 3.200 : 3.800; bs = b ? nar ? 2.900 : 4.100 : nar ? 4.200 : 5.200; dk = b ? nar ? [.2, .672] : [.778, .6] : nar ? [.37, .485] : [.448, .49]; ig = b ? nar ? [.42, .672] : [.778, .32] : nar ? [.63, .485] : [.558, .49]
  put('fe', '<div class="felt' + (b ? '' : ' ok') + '" style="left:' + F[0] * 100 + '%;top:' + F[1] * 100 + '%;width:' + F[2] * 100 + '%;height:' + F[3] * 100 + '%"></div>')
  if (b) { var x0 = F[0] * w + 1.900 * U, y0 = F[1] * h + 1.800 * U, mw = (nar ? (F[0] + F[2]) * w - 1.900 * U : .71 * w) - x0, mh = (nar ? .64 * h : (F[1] + F[3]) * h - 1.700 * U) - y0; put('ml', '<div style="position:absolute;' + at(x0, y0) + 'width:' + mw + 'px;height:' + mh + 'px">' + (g.melds.length ? lay(g, mw, mh, 2.300 * U) : '<p class="dim mid" style="position:absolute;left:0;right:0;top:44%;font-size:1.300em">Açılan eller burada görünür</p>') + '</div>') } else put('ml', '')
  // Atılan taşlar: üstteki, sıradakinin alabileceğidir
  var lt = lastEv('toss') || {}; for (i = 0; i < g.n; i++) { q = D[pos(i)]; var id = g.tossed[i], nx = !g.over && g.phase == 'DRAW' && (i + 1) % g.n == g.cur && id >= 0; m += '<div class="tp0 slot' + (nx ? ' go1' : '') + '" id="d' + i + '" style="' + at(q[0] * w, q[1] * h) + 'font-size:' + ds * U + 'px">' + (id >= 0 ? Tas.face(id, 0, lt.p === i && lt.id === id ? 'land' : '') : '<div class="em0"></div>') + '</div>' }
  put('di', m)
  put('dk', '<div class="tp0" id="zdk" style="' + at(dk[0] * w, dk[1] * h) + '">' + pile(g.deck, bs * U) + '</div><div class="cd" style="' + at(dk[0] * w, dk[1] * h + bs * .82 * U) + '">' + g.deck + ' taş kaldı</div><div class="tp0 ind" id="zig" style="' + at(ig[0] * w, ig[1] * h) + '">' + Tas.face(g.ind * 2, bs * U) + '</div><div class="cd" style="' + at(ig[0] * w, ig[1] * h + bs * .82 * U) + '">Gösterge<br><u>Okey: ' + Tas.name(g.okey) + '</u></div>')
  for (i = 0; i < g.n; i++) {
    p = seat(i); q = S[pos(i)]; var v = pos(i) % 2 == 1 || nar && pos(i) == 2, on = !g.over && g.cur == i, tx = txt(p), pt = sg(p.score) + ' puan' + (p.pen ? ' <i class="rd1" style="font-style:normal">+' + p.pen + '</i>' : '')
    if (!b && !(nar && pos(i) % 2)) { var R = [[.5, nar ? .69 : .785], [.825, .5], [.5, nar ? .295 : .235], [.175, .5]][pos(i)], k = ''; for (var j = 0; j < Math.min(15, p.n); j++) k += '<s></s>'; s += '<div class="rack" style="' + at(R[0] * w, R[1] * h) + 'transform:translate(-50%,-50%) rotate(' + [0, -83, 180, 83][pos(i)] + 'deg)"><i></i><span>' + k + '</span></div>' }
    s += '<div id="s' + i + '" class="st' + (v ? ' v' : '') + (pos(i) == 2 && !nar ? ' dn' : '') + (on ? ' on' : '') + (p.on ? '' : ' off') + (V.rules.team && g.n == 4 ? i % 2 ? ' tb' : ' ta' : '') + '" style="' + at(q[0] * w, q[1] * h) + '"><div class="row">' + pic(p) + (v ? '' : '<b class="cut">' + esc(p.name) + '</b>') + '<u>' + p.n + '</u></div>' + (v ? '<b class="nn cut">' + esc(p.name) + '</b>' : '') + '<div class="r2"><b class="gold">' + pt + '</b><span>' + tx + '</span></div>' + (on ? '<s>Sıra onda<span id="tm"></span></s>' : '') + '</div>'
  }
  put('se', s); feedBox()
  put('hu', '<div class="hl"><b>' + (b ? '<i>101</i> okey' : 'Okey') + '</b><span>' + [b && V.rules.pen ? 'Cezalı' : '', V.rules.team && g.n == 4 ? 'Eşli' : 'Tek', V.round + '. el' + (b && V.rules.rounds ? ' / ' + V.rules.rounds : '')].filter(function (x) { return x }).join(' · ') + '</span></div>' + (V.url ? '<div class="hq">' + QR.svg(V.url) + '<b>Katıl</b></div>' : '') + '<div class="hb">' + btn('hold', V.held ? 'Devam et' : 'Duraklat', 's') + '</div>' + (V.paused ? '<div class="hp">' + (V.held ? 'Oyun duraklatıldı' : 'Telefonların bağlanması bekleniyor') + '</div>' : ''))
}

// Akış yazısı
var feed = [], bub = ''
var WHY = { open: 'Yanlış açtı', okey: 'Okey attı', live: 'İşlek taş attı', steal: 'Okeyini kaptırdı' }
function note(e) {
  var me1 = !board && me() ? me().at : -2, mine = e.p === me1, n = '<b>' + (mine ? 'Sen' : nm(e.p)) + '</b> ', x = '', k = mine ? 'n' : ''
  switch (e.k) {
    case 'toss': x = n + mini(e.id) + ' attı' + k; break
    case 'take': x = n + mini(e.id) + ' aldı' + k; break
    case 'open': x = n + (e.pairs ? e.n + ' çiftle' : e.n + ' puanla') + ' açtı' + k; break
    case 'meld': x = n + 'yeni grup koydu' + k.replace('n', 'n'); break
    case 'lay': x = n + mini(e.id) + ' işledi' + k; break
    case 'pen': x = '<span class="rd1">' + n + low(WHY[e.why]) + k + ', +' + e.n + ' ceza</span>'; break
    case 'show': x = n + 'göstergeyi gösterdi' + k; break
    case 'vow': x = n + 'çifte gidiyor' + (mine ? 'sun' : ''); break
    case 'steal': x = n + 'yerdeki okeyi aldı' + k; break
    case 'fin': x = n + 'eli bitirdi' + k; break
    case 'empty': x = 'Deste bitti'; break
  }
  if (x) { feed.push(x); while (feed.length > 3) feed.shift() }
}
function low(s) { return s.charAt(0).toLocaleLowerCase('tr') + s.slice(1) }
function feedBox() { var h = '', i, l = feed.slice(-2); for (i = 0; i < l.length; i++) h += '<div>' + l[i] + '</div>'; put('say', (bub ? '<div class="bub">' + bub + '</div>' : '') + (h && !bub ? '<div class="fd1">' + h + '</div>' : '')) }

// Olaylar: taş uçar, yazı ve ses çıkar
function el(cls, html, css, ms, box) { var d = document.createElement('div'); d.className = cls; d.innerHTML = html; d.style.cssText = css || ''; $(box || 'fly').appendChild(d); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, ms); return d }
function tf(d, x, y, r, s) { d.style.webkitTransform = d.style.transform = 'translate(' + x.toFixed(1) + 'px,' + y.toFixed(1) + 'px)' + (r ? ' rotate(' + r + 'deg)' : '') + (s != null && s != 1 ? ' scale(' + s + ')' : '') }
function box(id) { var e = typeof id == 'string' ? $(id) : id; if (!e) return null; var r = e.getBoundingClientRect(); return r.width ? [r.left + r.width / 2, r.top + r.height / 2, r.width] : null }
function mineAt() { var p = !board && me(); return p ? p.at : -2 }
function seatBox(p) { return p === mineAt() ? box('rk') : box('s' + p) }
function tossBox(p) { var a = mineAt(); return a < 0 ? box('d' + p) : p === a ? box('zat') : (p + 1) % V.g.n === a ? box('zal') : box('d' + p) || box('s' + p) }
/** Olayın çıkış yeri, ekran yeni duruma geçmeden önce ölçülür. */
function before(e) { var a = mineAt(); if (e.p === a && els[e.id]) return box(els[e.id]); return null }
function fly(html, a, b, ms) { if (!a || !b) return; var s = Math.max(20, Math.min(b[2], board ? 5 * U : 60)), d = el('fc', html, 'font-size:' + s + 'px', ms + 80); tf(d, a[0] - s / 2, a[1] - s * .66, -14, .8); d.offsetWidth; d.style.webkitTransition = '-webkit-transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.style.transition = 'transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; tf(d, b[0] - s / 2, b[1] - s * .66, 0, 1) }
function pop(p, x, cls) { var a = p === mineAt() ? [vw() / 2, vh() * .4] : box('s' + p); if (a) el('pp1 ' + (cls || ''), x, at(Math.max(70, Math.min(vw() - 70, a[0])), a[1]), 1600) }
function banner(x, cls) { el('bn ' + (cls || ''), '<div>' + x + '</div>', '', 2000) }
function sparks(a, n) { if (!a) return; if (weak) n = n / 3; for (var i = 0; i < n; i++) (function (i) { var t = Math.random() * 6.300, r = (60 + Math.random() * 150) * (board ? U / 16 : .7), d = el('sk', '', at(a[0], a[1]) + 'background:' + hue(i) + ';transition:all .9s cubic-bezier(.1,.7,.3,1);-webkit-transition:all .9s cubic-bezier(.1,.7,.3,1)', 1050); setTimeout(function () { tf(d, Math.cos(t) * r, Math.sin(t) * r, 300, .2); d.style.opacity = 0 }, 20) })(i) }
function stage(e, from) {
  var own = e.p === mineAt(), a = from || seatBox(e.p), v = board || window.own ? 1 : own ? .9 : .25; joke(e)
  switch (e.k) {
    case 'draw': clack(v * .5); if (!own) fly(Tas.back(), box('zdk'), a, 420); break
    case 'take': clack(v * .7); if (!own) fly(Tas.face(e.id), tossBox((e.p + V.g.n - 1) % V.g.n), a, 420); break
    case 'toss': fly(Tas.face(e.id), a, tossBox(e.p), 400); clack(v, .36); break
    case 'back': fly(Tas.face(e.id), a, tossBox((e.p + V.g.n - 1) % V.g.n), 400); break
    case 'open': snd('good', v); talk(e.pairs ? 'k_okey_cift' : 'k_okey_acti', .4); banner(nm(e.p) + (e.pairs ? ' ' + e.n + ' çiftle açtı' : ' ' + e.n + ' puanla açtı')); sparks(a, 22); for (var i = 0; i < 6; i++) clack(v * .7, i * .07); break
    case 'meld': for (i = 0; i < 3; i++) clack(v * .7, i * .07); break
    case 'lay': fly(Tas.face(e.id), a, box('m' + e.m), 420); clack(v, .38); break
    case 'pen': snd('bad', v); if (own) pulse(); talk('k_okey_ceza k_ceza2 k_ceza3', .8); pop(e.p, '+' + e.n, 'bad'); banner(nm(e.p) + ': ' + low(WHY[e.why]) + ', +' + e.n); break
    case 'show': snd('good', v); talk('k_okey_gosterge', .5, true); banner(nm(e.p) + ' göstergeyi gösterdi'); sparks(box('zig'), 18); break
    case 'vow': banner(nm(e.p) + ' çifte gidiyor'); break
    case 'steal': snd('steal', v); banner(nm(e.p) + ' yerdeki okeyi aldı'); sparks(box('m' + e.m), 14); break
    case 'fin': clack(1); snd('win', v); fly(Tas.face(e.id), a, box('zig'), 520); talk(e.okey ? 'k_okey_okey' : 'k_okey_bitti', .4, true); banner(nm(e.p) + ' bitirdi!' + finTxt(e.okey, e.pairs, e.hand), 'xl'); sparks(a, 44); break
    case 'empty': banner('Deste bitti'); break
  }
}
function finTxt(o, p, h) { var l = []; if (o) l.push('okey atarak'); if (p) l.push(big() ? 'çiftle açıp' : 'yedi çiftle'); if (h) l.push('kimse açmadan'); return l.length ? '<br>' + Tas.up(l.join(', ')) : '' }
// Şakacı mod: yalnız yazı, kimseyi kırmaz
var JOKES = { pen: ['{p} hesabı masaya yazdırdı', 'Geçmiş olsun {p}, çaylar bizden', '{p} hayır işledi sayılır'], open: ['{p} kepengi kaldırdı', '{p} açtı, komşular uyansın', 'Bir açış, bin sessizlik'], show: ['{p} daha çayını içmeden puanı kaptı'], take: ['{p} yandakinin çöpünden hazine çıkardı', 'Al gülüm ver gülüm'], toss: ['{p} bu taşa hiç ısınamamıştı', 'O taş bir gün geri dönecek', '{p} attı ama gözü arkada kaldı'], fin: ['{p} ıstakayı topladı, yarın yine bekleriz', 'Kahvede alkış koptu: {p}!'], steal: ['{p} okeyi cebe indirdi'], empty: ['Deste bitti, çay bitmedi'] }
function joke(e) { var l = JOKES[e.k]; if (!board || !V.rules.joke || !l || e.k == 'toss' && e.q % 9 || e.k == 'take' && e.q % 4) return; bub = l[e.q % l.length].replace('{p}', nm(e.p)); if ($('say')) feedBox(); clearTimeout(joke.t); joke.t = setTimeout(function () { bub = ''; if ($('say')) feedBox() }, 4200) }

// El sonu ve kürsü
function bySeat() { return V.players.filter(function (p) { return p.at >= 0 }) }
function rowsHtml(ts) { var g = V.g; return bySeat().sort(function (a, b) { return (b.at == g.winner) - (a.at == g.winner) || (big() ? a.last - b.last : b.last - a.last) }).map(function (p) { return '<div class="rw1' + (p.at == g.winner ? ' win' : '') + '"><div class="who1">' + pic(p) + '<span class="cut">' + esc(p.name) + '</span></div><div class="tls">' + (g.hands ? g.hands[p.at].map(function (id) { return Tas.face(id, ts) }).join('') : '') + (big() && p.at == g.winner ? '<b class="gold">Elinde taş kalmadı</b>' : '') + '</div><div class="sc1">' + (p.last > 0 ? '+' : '') + sg(p.last) + '</div><div class="sc2">' + sg(p.score) + '</div></div>' }).join('') }
function title() { var g = V.g; return g.winner < 0 ? 'Deste bitti, el kapandı' : nm(g.winner) + ' eli bitirdi!' + finTxt(g.by[0], g.by[1], g.by[2]).replace('<br>', '<small>') + (g.by[0] || g.by[1] || g.by[2] ? '</small>' : '') }
function ends() {
  U = parseFloat(document.documentElement.style.fontSize)
  if (V.step == 'ROUND') { frame('rnd', '<div class="rnd"><h1 id="oh"></h1><div class="rws" id="rs"></div><div class="mid" id="ct" style="margin-top:.6em"></div></div>'); put('oh', title()); put('rs', rowsHtml(small() && vw() < vh() ? 2.200 * U : Math.min(2.500 * U, 36 * U / Math.max.apply(null, V.g.hands ? V.g.hands.map(function (l) { return l.length }) : [1]) / 1.090))); put('ct', btn('next', 'Sıradaki el', 'p') + '<span class="dim" style="margin-left:1em">Kendiliğinden başlar: <b id="tm"></b></span>'); return }
  var l = V.players.filter(function (p) { return p.at >= 0 }), i, h = '', r = '', o = l.length > 2 ? [1, 0, 2] : l.length == 2 ? [1, 0] : [0]
  frame('over', '<div class="ov" id="ov"><h1 id="oh" class="mid"></h1><div class="pod" id="pod"></div><div class="rst" id="rs"></div><div class="mid" id="ct" style="margin-top:1em;text-align:center"></div></div>')
  function info(p) { return p.wins ? p.wins + ' el kazandı' : 'El kazanamadı' }
  for (i = 0; i < o.length && l.length; i++) { var p = l[o[i]]; h += '<div class="pc p' + (o[i] + 1) + '">' + (p.bot ? '<span class="rb" style="margin:0 auto .3em;font-size:1.700em">' + ROBOT + '</span>' : av(p)) + '<div class="nm cut">' + esc(p.name) + '</div>' + medal(o[i]) + '<div class="bx"><b>' + sg(p.score) + '</b>' + info(p) + '</div></div>' }
  for (i = 3; i < l.length; i++) r += '<div class="rs"><div><span class="k">' + (i + 1) + '</span>' + pic(l[i]) + ' &nbsp;<span class="grow cut">' + esc(l[i].name) + '</span><span class="dim sm">' + info(l[i]) + '</span><b class="gold" style="margin-left:1em">' + sg(l[i].score) + '</b></div></div>'
  put('oh', (big() ? '101 okey' : 'Okey') + ' bitti, ' + V.round + ' el oynandı'); put('pod', h); put('rs', r); put('ct', btn('again', 'Yeni oyun', 'p') + (N ? ' &nbsp;' + btn('exit', 'Oyun seçimi', '') : ''))
}

// Telefon
var els = {}, sel = -1, sent = -1, wasTurn = false, G = null, arr = [], flips = {}, rackOf = '', pm = false, want = -1, dragging = null, shapeOf = '', first = false
function act(a) { send({ t: 'act', a: a }) }
function phone() {
  var v = V, p = me(), g = v.g; if (!p) return; document.body.classList.remove('mine')
  if (g && p.at >= 0 && v.hand && live()) return play(p, g)
  els = {}; wasTurn = false; sel = -1; dragging = null; var boss = v.boss == v.me
  if (v.step == 'ROUND' && p.at >= 0) { frame('rnd', '<div class="rnd"><h1 id="oh"></h1><div class="rws" id="rs"></div><div class="mid" id="ct" style="margin-top:.4em;padding-bottom:.6em"></div></div>'); put('oh', title()); put('rs', rowsHtml(vw() < vh() ? 23 : 26)); put('ct', boss ? btn('next', 'Sıradaki el', 'p') : '<span class="dim">Sıradaki el birazdan başlar: <b id="tm"></b></span>'); return }
  var b = '<div class="res">'
  frame('ph', '<div class="ph"><div class="hd row" id="hd1"></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  put('hd1', av(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (g && p.at >= 0 ? '<b class="gold">' + sg(p.score) + ' puan</b>' : ''))
  if (v.step == 'LOBBY') b += LOGO + '<h1 style="margin-top:.7em">Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">' + (v.rules.yuzbir ? '101 okey' : 'Okey') + '. Taşların bu ekranda açılacak, telefonu yan çevirince ıstaka büyür.</p>' + (boss ? btn('start', v.blocked || 'Oyunu başlat', v.blocked ? 'w' : 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + '<div style="margin-top:.6em">' + btn('how', 'Nasıl oynanır', 's') + ' ' + btn('leave', 'Ayrıl', 's') + '</div>'
  else if (v.step != 'OVER') b += '<h1>Masadasın</h1><p class="dim" style="margin:.6em 0 1em">Dört koltuk dolu. Sıradaki elde bir bilgisayarın yerine oturursun, yer yoksa masadan izlersin.</p>' + btn('leave', 'Ayrıl', 's')
  else b += (p.at >= 0 && p.rank < 4 ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (p.at < 0 ? 'Oyun bitti' : p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') + '</h1>' + (p.at < 0 ? '' : '<div class="pt">' + sg(p.score) + ' puan, ' + p.wins + ' el</div>') + '<div style="height:1em"></div>' + (boss ? btn('again', 'Yeni oyun', 'p w') : '') + (own && N ? btn('exit', 'Oyun seçimi', 'w') : '') + btn('leave', 'Ayrıl', 's')
  put('bd', b + '</div>')
}
function inset() { var d = $('sa'); if (!d) { d = document.createElement('div'); d.id = 'sa'; d.style.cssText = 'position:absolute;visibility:hidden;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)'; document.body.appendChild(d) } var c = window.getComputedStyle(d); return [c.paddingTop, c.paddingRight, c.paddingBottom, c.paddingLeft].map(function (x) { return parseFloat(x) || 0 }) }
/** Istaka ve küçük masanın ölçüleri. Yatayda ıstaka iki sıradır, dizme düğmeleri iki yanındadır; dikeyde üç ya da dört sıra. */
function geo() {
  var w = vw(), h = vh(), s = inset(), wide = w > h * 1.120, b = big(), e = parseFloat(document.documentElement.style.fontSize), L = 6 + s[3], R = w - 6 - s[1], T = 5 + s[0], B = h - 6 - s[2], o = { wide: wide, e: e }, tw, rh, x, y
  o.rows = wide ? 2 : b ? 4 : 3; o.cols = wide ? b ? 15 : 11 : b ? 8 : 7
  var sd = wide ? Math.max(40, Math.min(62, w * .062)) : 0, rw = R - L - (sd ? 2 * sd + 12 : 0); tw = Math.min((rw - 12) / o.cols / 1.050, (B - T) * (wide ? .46 : b ? .38 : .4) / o.rows / 1.460); rh = tw * 1.460; if (wide) rw = Math.min(rw, o.cols * tw * 1.050 + 40)
  o.tw = tw; o.cw = tw * 1.050; o.rh = rh; o.rk = [(L + R - rw) / 2, B - o.rows * rh - 4, rw, o.rows * rh + 4]; o.px = (rw - o.cols * o.cw) / 2 + (o.cw - tw) / 2; o.sl = [L, o.rk[1], o.rk[0] - L - 6, o.rk[3]]; o.sr = [o.rk[0] + rw + 6, o.rk[1], R - o.rk[0] - rw - 6, o.rk[3]]
  var tipH = e * (V.help ? 3.350 : 1.900), bh = (wide && b ? 3 : 2.800) * e; B = o.rk[1] - 6
  if (!wide) { o.hd = [L, T, R - L, 2.500 * e]; y = T + 2.700 * e; o.ac = [L, B - bh * (b ? 2 : 1), R - L, bh * (b ? 2 : 1)]; o.tip = [L, o.ac[1] - tipH - 4, R - L, tipH]; o.tb = [L, y, R - L, o.tip[1] - y - 5] }
  else if (b) { x = Math.max(9 * e, w * .17); o.hd = [R - x, T, x, 5.200 * e]; o.ac = [L + (R - L) * .47, B - bh, (R - L) * .53, bh]; o.tip = [L, B - bh + 2, (R - L) * .47 - 6, bh - 4]; o.tb = [L, T, R - L - x - 8, B - bh - T - 4] }
  else { x = (R - L) * .385; o.hd = [R - x, T, x, 2.300 * e]; o.ac = [R - x, B - bh, x, bh]; o.tip = [R - x, T + 2.500 * e, x, B - bh - T - 2.700 * e]; if (o.tip[3] > 4.400 * e) o.tip[3] = 4.400 * e; o.tb = [L, T, R - L - x - 8, B - T] }
  return o
}
function box2(id, q) { var s = $(id).style; s.left = q[0].toFixed(1) + 'px'; s.top = q[1].toFixed(1) + 'px'; s.width = q[2].toFixed(1) + 'px'; s.height = q[3].toFixed(1) + 'px' }
function play(p, g) {
  if (frame('hand', '<div class="hp2"><div id="hd"></div><div id="tb"></div><div id="tip"></div><div id="ac"></div><div id="sl"></div><div id="rk"></div><div id="sr"></div></div>')) { els = {}; first = true; bind() }
  var y = V.my, i, h, b = big(), old = shapeOf; G = geo(); ['hd', 'tb', 'tip', 'ac', 'rk'].forEach(function (k) { box2(k, G[k]) }); $('sl').style.display = $('sr').style.display = G.wide ? '' : 'none'
  if (G.wide) { box2('sl', G.sl); box2('sr', G.sr); put('sl', '<button class="btn sd" data-a="runs">Seri<small>diz</small></button>'); put('sr', '<button class="btn sd" data-a="pairs">Çift<small>diz</small></button>') }
  shapeOf = G.rows + 'x' + G.cols; sync(old); var gr = groups()
  document.body.classList[y.turn && !V.paused ? 'add' : 'remove']('mine')
  var t = V.paused ? V.held ? 'Durdu' : 'Masa bekleniyor' : g.over ? 'El bitti' : y.turn ? (y.draw ? 'Taş al' : 'Taş at') : 'Sıra: ' + nm(g.cur), pill = '<div class="tu' + (y.turn && !V.paused ? ' me' : '') + '">' + t + '<span id="tm"></span></div>', pts = sg(p.score) + ' puan' + (p.pen ? ' +' + p.pen : '')
  put('hd', G.wide && b ? '<div style="width:100%;align-self:flex-start;text-align:center"><div class="tu' + (y.turn && !V.paused ? ' me' : '') + '" style="max-width:100%;margin:0">' + t + '<span id="tm"></span></div><b style="display:block;margin-top:.35em;font-size:.92em;white-space:nowrap">Okey: ' + Tas.name(g.okey) + '</b><b class="gold" style="font-size:.92em">' + pts + '</b>' + (own ? '<br>' + btn('menu', 'Menü', 'mn') : '') + '</div>' : (own ? '<button class="mnb" data-a="menu">' + av(p) + '<i></i></button>' : av(p)) + '<div class="nme"><b class="cut">' + esc(p.name) + '</b><small>' + pts + (G.wide ? '' : ' · Okey: ' + Tas.name(g.okey)) + '</small></div>' + pill)
  small1(p, g, gr); tips(); buttons(gr); rack(gr)
  if (y.turn && !wasTurn && !V.paused) { snd('turn', .9); pulse(); el('fls', '', '', 520, 'fx'); clearTimeout(play.t); play.t = setTimeout(function () { if (V && V.my && V.my.turn && !V.paused) sample('k_sira', 1) }, 12000) } wasTurn = y.turn
}
/** Öneri kutusu; öneri yokken son hamleler yazar. */
function tips() {
  var t = V.my.tip, e = $('tip'); e.className = (t ? 'tp1' : '') + (G.wide && big() ? ' nr1' : '')
  put('tip', t ? '<span class="q">?</span><div class="grow"><b>' + esc(t.t) + '</b><small>' + esc(t.x) + '</small></div>' + btn('dotip', 'Yap', '') : '<div class="grow">' + feed.slice(V.help ? -2 : -1).map(function (x) { return '<div class="fdl">' + x + '</div>' }).join('') + '</div>')
}
function buttons(gr) {
  var y = V.my, b = big(), h = '', n; function bt(a, t, s, c, off) { return '<div class="bw"><button class="btn ' + (c || '') + '" data-a="' + a + '"' + (off ? ' data-off="1"' : '') + '>' + t + (s ? '<small>' + s + '</small>' : '') + '</button></div>' }
  var help = V.rules.help ? bt('help', 'Yardım', V.help ? 'açık' : 'kapalı', V.help ? 'on1' : '') : '', two = G.wide ? '' : bt('runs', 'Seri diz') + bt('pairs', 'Çift diz')
  if (b) {
    var o = plan(gr), can = y.turn && !y.draw
    h = y.open ? bt('open', 'Yere koy', o.g.length ? o.g.length + ' grup' : 'grup yok', can && o.g.length ? 'p' : '', !(can && o.g.length)) : bt('open', 'El aç', o.pair ? o.g.length + ' / ' + y.needc + ' çift' : o.v + ' / ' + y.need, can && o.ok ? 'p' : '', !(can && o.ok))
    n = 0; if (y.open) for (var k in y.lay) if (Tas.kind(+k) !== V.g.okey) n++
    h += bt('layall', 'İşle', n ? n + ' taş' : 'taş yok', can && n ? 'on1' : '', !(can && n)) + bt('back', 'Geri al', '', '', !y.back) + (G.wide ? '' : '<div class="br"></div>') + two + help
  } else h = two + (y.show ? bt('show', 'Gösterge', 'göster', 'p') : '') + (y.vow ? bt('vow', 'Çifte git') : me().vow ? bt('none', 'Çifte', 'gidiyorsun', 'on1') : '') + help
  put('ac', h)
}
/** Telefondaki küçük masa. */
function small1(p, g, gr) {
  var b = big(), y = V.my, W = G.tb[2], H = G.tb[3], e = G.e, h = '', i, n = g.n, me0 = p.at, L = (me0 + n - 1) % n, o = [], t, th, can = y.turn && !y.draw, lt = lastEv('toss') || {}
  for (i = 1; i < n; i++) o.push((me0 + i) % n)
  $('tb').className = b ? 'fl2' : 'fl1'
  function chip(a, x, y1, w, more) { var q = seat(a), on = !g.over && g.cur == a; return '<div class="cp' + (on ? ' on' : '') + (q.on ? '' : ' off') + (b && q.open ? ' op' : '') + '" id="s' + a + '" style="' + at(x, y1) + 'width:' + w.toFixed(0) + 'px">' + pic(q) + '<b>' + esc(q.name) + '</b><u>' + (more || sg(q.score)) + '</u></div>' }
  function zone(id, z, a, x, y1, s, inn, lab, go, c) { return '<div class="zn ' + (go ? 'go1 ' : '') + '" id="' + id + '"' + (z ? ' data-z="' + z + '"' : '') + ' data-a="' + a + '" style="' + at(x, y1) + '"><div style="font-size:' + s.toFixed(1) + 'px">' + inn + '</div>' + (lab ? '<div class="lb ' + (c || '') + '" style="font-size:' + (.82 * e).toFixed(1) + 'px">' + lab + '</div>' : '') + '</div>' }
  function hole(id, z, x, y1, s, w, txt, cls) { return '<div class="zn box1 ' + (cls || '') + '" id="' + id + '" data-z="' + z + '" data-a="on' + z + '" style="' + at(x, y1) + 'width:' + w.toFixed(0) + 'px;height:' + (s * 1.360).toFixed(0) + 'px"><span>' + txt + '</span></div>' }
  function side(x, y1, s, lab, c) { var id = g.tossed[L]; return zone('zal', y.take ? 'al' : '', 'ontake', x, y1, s, id >= 0 ? Tas.face(id, 0, lt.p === L && lt.id === id ? 'land' : '') : '<div class="em0 box1"></div>', lab, y.take, c) }
  function mine(x, y1, s, nl) { var id = g.tossed[me0]; return id >= 0 && !can ? zone('zat', '', 'none', x, y1, s, Tas.face(id, 0, lt.p === me0 && lt.id === id ? 'land' : ''), nl ? '' : 'Attığın') : hole('zat', 'at', x, y1, s, s * 1.050, 'At') }
  var ready = can && (gr.cover >= 14 || y.tip && y.tip.a.t == 'fin')
  if (!b) {
    W -= .84 * e; H -= .84 * e
    if (G.wide) {
      t = Math.min(W * .092, (H - 3.800 * e) / 1.360); th = 2.300 * e + (H - 3.500 * e) / 2; var s1 = t * .72
      h = o.map(function (a, i) { return chip(a, W * [.85, .5, .15][n == 4 ? i : n == 3 ? i * 2 : 1], 1.250 * e, W * .27) }).join('')
      h += side(W * .07 + 4, th, t, 'Al') + zone('zdk', y.draw ? 'dk' : '', 'ondraw', W * .385, th, t, Tas.back(0, g.deck), y.draw ? 'Çek' : 'Deste', y.draw && !y.take) + zone('zig', '', 'none', W * .495, th, t, Tas.face(g.ind * 2), 'Gösterge')
      o.forEach(function (a) { if (a == L) return; var id = g.tossed[a], x = W * (o.indexOf(a) == 0 && n > 2 ? .615 : .25); h += '<div class="tp0" id="d' + a + '" style="' + at(x, th) + 'font-size:' + s1 + 'px">' + (id >= 0 ? Tas.face(id, 0, lt.p === a && lt.id === id ? 'land' : '') : '<div class="em0"></div>') + '</div>' })
      h += mine(W * .75, th, t * 1.050) + hole('zfin', 'fin', W * .905, th, t * 1.050, t * 1.650, 'Bitir', 'fin' + (ready ? ' rdy1' : ''))
    } else {
      t = Math.min(W * .135, H * .2, 64); s1 = t * .74; var cy = Math.max(H * .37, 2.600 * e + t * .7), by = H - t * .7 - .5 * e, cw = Math.min(W * .3, 8.500 * e)
      h = o.map(function (a, i) { var k = n == 4 ? i : n == 3 ? i * 2 : 1; return chip(a, k == 1 ? W / 2 : k ? cw / 2 + 4 : W - cw / 2 - 4, k == 1 ? 1.300 * e : cy + t * .35, cw) }).join('')
      o.forEach(function (a) { if (a == L) return; var id = g.tossed[a], x = o.indexOf(a) == 0 && n > 2 ? W - s1 * .8 - 6 : s1 * .8 + 6; h += '<div class="tp0" id="d' + a + '" style="' + at(x, Math.min(s1 * .75 + .5 * e, cy + t * .35 - 1.100 * e - s1 * .68)) + 'font-size:' + s1 + 'px">' + (id >= 0 ? Tas.face(id, 0, lt.p === a && lt.id === id ? 'land' : '') : '<div class="em0"></div>') + '</div>' })
      h += zone('zdk', y.draw ? 'dk' : '', 'ondraw', W / 2 - t * .62, cy, t, Tas.back(0, g.deck), y.draw ? 'Çek' : 'Deste', y.draw && !y.take) + zone('zig', '', 'none', W / 2 + t * .62, cy, t, Tas.face(g.ind * 2), 'Gösterge')
      h += side(t * .75 + 4, by, t, 'Al', 'rt1') + hole('zfin', 'fin', W / 2, by, t, W * .31, 'Bitir<small style="font-size:.72em">taşı buraya bırak</small>', 'fin' + (ready ? ' rdy1' : '')) + mine(W - t * .75 - 4, by, t, true)
    }
  } else {
    var ch = 2.300 * e, mw, mh, zx, zy, x0; t = G.wide ? Math.min(W * .075, (H - ch - 1.500 * e) / 1.360, 62) : Math.min(W * .13, H * .2, 56)
    if (G.wide) { mw = W - 4 * t * 1.300 - 6; mh = H - ch } else { mw = W; mh = H - ch - t * 1.420 - 1.500 * e }
    x0 = (G.wide ? W : W) / o.length; h = o.map(function (a, i) { var q = seat(a), k = o.length - 1 - i; return chip(a, x0 * (k + .5), 1.050 * e, x0 - 5, (G.wide ? (q.open ? 'açtı' : sg(q.score) + ' puan') + ' · ' : '') + q.n + ' taş') }).join('')
    var c = null; if (can && y.open) { var d = dragging && dragging.id >= 0 ? dragging.id : sel, k; c = []; for (k in y.lay) if (d < 0 || +k == d) c = c.concat(y.lay[k]) }
    h += '<div class="mbox" id="mbox" style="' + at(0, ch) + 'width:' + mw + 'px;height:' + mh + 'px"><div style="position:absolute;left:5px;top:5px">' + (g.melds.length ? lay(g, mw - 10, mh - 10, G.wide ? 34 : 32, c || []) : '') + '</div>' + (g.melds.length ? '' : '<p class="dim mid sm" style="position:absolute;left:0;right:0;top:50%;margin-top:-.7em">Henüz kimse açmadı</p>') + '</div>'
    function zp(i) { return G.wide ? [mw + 6 + t * 1.300 * (i + .5), ch + (H - ch - 1.200 * e) / 2] : [W * (i + .5) / 4, H - t * .7 - 1.250 * e] }
    zx = zp(0); h += side(zx[0], zx[1], t, 'Al'); zx = zp(1); h += zone('zdk', y.draw ? 'dk' : '', 'ondraw', zx[0], zx[1], t, Tas.back(0, g.deck), y.draw ? 'Çek' : 'Deste', y.draw && !y.take); zx = zp(2); h += zone('zig', '', 'none', zx[0], zx[1], t, Tas.face(g.ind * 2), 'Gösterge'); zx = zp(3); h += mine(zx[0], zx[1], t)
  }
  put('tb', h)
}

// Istaka: arr[göz] = taş ya da -1
function key() { return V.id + '/' + V.round }
function keep() { store.set('rack', JSON.stringify({ k: rackOf, a: arr, s: shapeOf, f: flips, p: pm })) }
function empty() { var a = [], i; for (i = 0; i < G.rows * G.cols; i++) a.push(-1); return a }
/** Yan yana duran taşlar; sıra sonunda da kesilir. */
function runsOf(a, cols) { var l = [], c = null, i; for (i = 0; i < a.length; i++) { if (i % cols == 0) c = null; if (a[i] < 0) c = null; else { if (!c) l.push(c = []); c.push(a[i]) } } return l }
/** Grupları sıralara yerleştirir: önce aralarında boşluk bırakarak, sığmazsa bitişik. [rest] gruba girmeyenlerdir, sonda durur. */
function pack(gs, rest) {
  var gap, r, i, ok, use, a, R = G.rows, C = G.cols
  for (gap = 1; gap >= 0; gap--) {
    use = []; a = empty(); ok = true; for (r = 0; r < R; r++) use.push(0)
    var put1 = function (l) { for (r = 0; r < R; r++) { var x = use[r] ? use[r] + gap : 0; if (x + l.length <= C) { for (i = 0; i < l.length; i++) a[r * C + x + i] = l[i]; use[r] = x + l.length; return true } } return false }
    gs.forEach(function (l) { if (l.length > C) { if (!put1(l.slice(0, C)) || !put1(l.slice(C))) ok = false } else if (!put1(l)) ok = false })
    if (!ok) continue; var q = rest.slice(), sp = gap; for (r = 0; r < R && q.length; r++) { var x = use[r] ? use[r] + (use[r] < C - 1 ? 1 : 0) : 0; if (gap && r < R - 1 && C - x < 2 && q.length > 1) continue; while (x < C && q.length) a[r * C + x++] = q.shift() }
    if (!q.length) return a; if (!gap) for (i = 0; i < a.length && q.length; i++) if (a[i] < 0) a[i] = q.shift(); if (!q.length) return a
  }
  a = empty(); gs.concat([rest]).reduce(function (x, y) { return x.concat(y) }, []).forEach(function (id, i) { a[i] = id }); return a
}
/** Istakayı sunucudan gelen ele uydurur: giden taş kalkar, gelen taş istenen ya da ilk boş göze girer. Dizilişi telefon saklar. */
function sync(old) {
  var h = V.hand, i, k = key(), m = {}, s; h.forEach(function (x) { m[x] = 1 })
  if (rackOf != k) { rackOf = k; arr = []; flips = {}; pm = false; try { s = JSON.parse(store.get('rack')) } catch (e) { } if (s && s.k == k) { arr = s.a; flips = s.f || {}; pm = s.p; old = s.s } if (!arr.length) { arr = pack(V.runs[0], V.runs[1]); old = shapeOf } }
  if (old && old != shapeOf || arr.length != G.rows * G.cols) { var l = runsOf(arr, +(old || '').split('x')[1] || G.cols), gs = [], rs = []; l.forEach(function (x) { if (x.length > 1) gs.push(x); else rs.push(x[0]) }); arr = pack(gs, rs) }
  for (i = 0; i < arr.length; i++) if (arr[i] >= 0) { if (m[arr[i]]) delete m[arr[i]]; else arr[i] = -1 }
  var add = Object.keys(m).map(Number); if (add.length > 3) arr = pack(V.runs[0], V.runs[1]); else add.forEach(function (x) { if (want >= 0) { arr = insert(arr, x, want); want = -1; return } var j, b = -1; for (j = arr.length - 1; j >= 0; j--) if (arr[j] < 0 && (j % G.cols == 0 || arr[j - 1] < 0)) { b = j; break } if (b < 0) for (j = arr.length - 1; j >= 0; j--) if (arr[j] < 0) { b = j; break } while (b % G.cols > 1 && arr[b - 1] < 0 && arr[b - 2] < 0) b--; arr[b] = x })
  if (V.my.drawn >= 0 || add.length) want = -1; if (sel >= 0 && h.indexOf(sel) < 0) sel = -1; keep()
}
/** Taşı göze koyar; göz doluysa yanındakiler en yakın boşluğa doğru kayar. */
function insert(a, id, s) {
  var b = a.slice(), C = G.cols, from = b.indexOf(id), r = Math.floor(s / C), i, j; if (from >= 0) b[from] = -1; if (b[s] < 0) { b[s] = id; return b }
  for (i = s; i < (r + 1) * C && b[i] >= 0; i++); for (j = s; j >= r * C && b[j] >= 0; j--);
  if (i < (r + 1) * C) { while (i > s) { b[i] = b[i - 1]; i-- } } else if (j >= r * C) { while (j < s) { b[j] = b[j + 1]; j++ } } else { j = from >= 0 ? from : b.indexOf(-1); if (j < 0) return a; b[j] = b[s] }
  b[s] = id; return b
}
/** Istakada yan yana duran geçerli gruplar ve çiftler; taş sayısını (101'de puanı) en çok yapan bölünüş. */
function groups() {
  var b = big(), o = { s: [], p: [], pts: 0, cover: 0, on: {} }, l = runsOf(arr, G.cols)
  l.forEach(function (q) {
    var n = q.length, best = [[0, null]], i, k, v; for (i = 1; i <= n; i++) { best[i] = [best[i - 1][0], null]; for (k = 3; k <= i && k <= 13; k++) if ((v = Tas.group(q.slice(i - k, i), !b))) { v = b ? v * 20 + k : k * 1000 + v; if (best[i - k][0] + v > best[i][0]) best[i] = [best[i - k][0] + v, k, v] } }
    for (i = n; i > 0;) if (best[i][1]) { k = best[i][1]; o.s.push(q.slice(i - k, i)); o.pts += Tas.group(q.slice(i - k, i), !b); o.cover += k; i -= k } else i--
    var c = [0, 0]; for (i = 2; i <= n; i++) c[i] = Math.max(c[i - 1], c[i - 2] + (Tas.pair(q[i - 2], q[i - 1]) ? 1 : 0)); for (i = n; i > 1;) if (c[i] == c[i - 2] + 1 && Tas.pair(q[i - 2], q[i - 1])) { o.p.push([q[i - 2], q[i - 1]]); i -= 2 } else i--
  })
  var pair = b ? V.my.open == 2 || !V.my.open && (pm || o.p.length >= V.my.needc && o.pts < V.my.need) || V.my.open == 1 && !o.s.length : pm || o.p.length == 7; o.pair = pair; if (!b && o.p.length == 7) o.cover = 14
  ;(pair ? o.p : o.s).forEach(function (q) { q.forEach(function (x) { o.on[x] = 1 }) }); return o
}
/** Yere konacaklar: elde atılacak bir taş kalır. */
function plan(gr) {
  var l = (gr.pair ? gr.p : gr.s).slice(), n = 0, i, v = 0; l.forEach(function (q) { n += q.length })
  if (n >= V.hand.length) { for (i = 0; i < l.length; i++) if (l[i].length > 3) { l[i] = Tas.group(l[i].slice(0, -1), false) ? l[i].slice(0, -1) : l[i].slice(1); n--; break } if (n >= V.hand.length) n -= l.pop().length }
  l.forEach(function (q) { v += gr.pair ? 1 : Tas.group(q, false) }); return { g: l, v: v, pair: gr.pair, ok: l.length && (v >= (gr.pair ? V.my.needc : V.my.need) || n == V.hand.length - 1) }
}
function spot(i) { return [G.px + i % G.cols * G.cw, 2 + Math.floor(i / G.cols) * G.rh + G.tw * .08] }
function rack(gr) {
  var bx = $('rk'), i, r, id, d, seen = {}, y = V.my, tl = y.tip ? y.tip.l : [], q, o = $('rk').getBoundingClientRect(), k
  if (bx.getAttribute('data-s') != shapeOf + G.rh.toFixed(1)) { bx.setAttribute('data-s', shapeOf + G.rh.toFixed(1)); q = bx.querySelectorAll('.wd'); for (i = 0; i < q.length; i++) bx.removeChild(q[i]); for (r = 0; r < G.rows; r++) { d = document.createElement('div'); d.className = 'wd' + (r == G.rows - 1 ? ' lst' : ''); d.style.top = (r ? 2 + r * G.rh : 0) + 'px'; d.style.height = (r == G.rows - 1 ? G.rk[3] - 2 - r * G.rh : G.rh + (r ? 0 : 2)) + 'px'; bx.insertBefore(d, bx.children[r] || null) } }
  for (k in els) seen[k] = 1
  for (i = 0; i < arr.length; i++) {
    id = arr[i]; if (id < 0) continue; delete seen[id]; d = els[id]; q = spot(i); var fl = !!flips[id], ht = (fl ? 'b' : 'f') + V.g.okey
    if (!d) { d = els[id] = document.createElement('div'); d.className = 'ht'; d.setAttribute('data-id', id); d.innerHTML = fl ? Tas.back() : Tas.face(id); d.h = ht; if (!first) { var s = V.my.taken === id || lastEv('take') && lastEv('take').id === id ? box('zal') : box('zdk'); if (s) tf(d, s[0] - o.left - G.tw / 2, s[1] - o.top - G.tw * .66); d.classList.add('nw'); (function (d) { setTimeout(function () { d.classList.remove('nw') }, 2600) })(d) } bx.appendChild(d); d.offsetWidth }
    if (d.h != ht) { d.h = ht; (function (d, id, fl) { d.classList.add('fp'); setTimeout(function () { d.innerHTML = fl ? Tas.back() : Tas.face(id); d.offsetWidth; d.classList.remove('fp') }, 160) })(d, id, fl) }
    d.style.fontSize = G.tw.toFixed(1) + 'px'; if (!dragging || dragging.id !== id || !dragging.on) { tf(d, q[0], q[1]); d.style.zIndex = 2 }
    cls(d, 'gr1', gr.on[id]); cls(d, 'sl1', sel === id); cls(d, 'tpp', tl.indexOf(id) >= 0); cls(d, 'sent', sent === id)
  }
  for (k in seen) { if (els[k].parentNode) bx.removeChild(els[k]); delete els[k] } first = false
}
function cls(d, c, on) { d.classList[on ? 'add' : 'remove'](c) }
function redraw() { if (V && V.hand && $('rk')) play(me(), V.g) }

// Sürükleme, dokunma, basılı tutma
function bind() {
  var rk = $('rk'), tb = $('tb'), D = null, tm = 0, touch = 'ontouchstart' in window
  function pt(e) { var t = e.touches && e.touches[0] || e.changedTouches && e.changedTouches[0] || e; return [t.clientX, t.clientY] }
  function up1(n, a) { while (n && n !== document && !(n.getAttribute && n.getAttribute(a) != null)) n = n.parentNode; return n && n !== document ? n : null }
  function zone(x, y) { var l = document.querySelectorAll('#tb [data-z]'), i, r, z, b = null; for (i = 0; i < l.length; i++) { r = l[i].getBoundingClientRect(); z = l[i].getAttribute('data-z'); if (z == 'al' || z == 'dk' || x < r.left - 9 || x > r.right + 9 || y < r.top - 9 || y > r.bottom + 9) continue; if (z == 'm' && !canLay(D.id, +l[i].getAttribute('data-v'))) continue; b = l[i] } return b }
  function slot(x, y) { var o = rk.getBoundingClientRect(), cx = x - o.left - G.px, cy = y - o.top; if (cy < -G.rh * .35 || cy > o.height + 40) return -1; var c = Math.max(0, Math.min(G.cols - 1, Math.floor(cx / G.cw))), r = Math.max(0, Math.min(G.rows - 1, Math.floor(cy / G.rh))), s = r * G.cols + c; if (arr[s] >= 0 && arr[s] !== D.id && cx - c * G.cw > G.cw * .55 && c < G.cols - 1) s++; return s }
  function hov(z) { var o = qs('.hov'); if (o && o !== z) o.classList.remove('hov'); if (z) z.classList.add('hov') }
  function preview(a) { for (var i = 0; i < a.length; i++) if (a[i] >= 0 && a[i] !== D.id && els[a[i]]) { var q = spot(i); tf(els[a[i]], q[0], q[1]) } }
  function down(e) {
    if (D || sheet || !V.hand || !live()) return; var p = pt(e), n = up1(e.target, 'data-id'), z; ctx()
    if (n) { D = { id: +n.getAttribute('data-id'), el: n, x: p[0], y: p[1], s: -1 }; var q = spot(arr.indexOf(D.id)); D.px = q[0]; D.py = q[1]; tm = setTimeout(function () { if (!D || D.on) return; D.flip = true; flips[D.id] = !flips[D.id]; if (!flips[D.id]) delete flips[D.id]; tick1(); clack(.6); keep(); rack(groups()) }, 520) }
    else if ((z = up1(e.target, 'data-z')) && /^(al|dk)$/.test(z.getAttribute('data-z'))) D = { id: -1, z: z.getAttribute('data-z'), x: p[0], y: p[1], s: -1 }
    else if (up1(e.target, 'id') === rk || rk.contains(e.target)) { if (sel >= 0) { D = { id: sel, x: p[0], y: p[1], tapSlot: true } } }
  }
  function move(e) {
    if (!D || D.flip || D.tapSlot) return; var p = pt(e), dx = p[0] - D.x, dy = p[1] - D.y; if (!D.on && Math.abs(dx) + Math.abs(dy) < 9) return; e.preventDefault()
    if (!D.on) { D.on = true; clearTimeout(tm); sel = -1; dragging = D; if (D.id >= 0) { D.el.classList.add('dg'); D.el.classList.remove('sl1'); if (big() && V.my.open) small1(me(), V.g, groups()) } else { D.g = document.createElement('div'); D.g.id = 'gho'; D.g.innerHTML = D.z == 'dk' ? Tas.back(G.tw) : Tas.face(V.g.tossed[(me().at + V.g.n - 1) % V.g.n], G.tw); document.body.appendChild(D.g) } }
    if (D.id >= 0) tf(D.el, D.px + dx, D.py + dy - 14, 0, 1.080); else tf(D.g, p[0] - G.tw / 2, p[1] - G.tw * .9)
    var z = D.id >= 0 && V.my.turn && !V.my.draw ? zone(p[0], p[1] - 10) : null; hov(z); D.to = z; var s = z ? -1 : slot(p[0], p[1] - 10); if (s != D.s) { D.s = s; if (D.id >= 0) { D.a = s < 0 ? null : insert(arr, D.id, s); preview(D.a || arr) } }
  }
  function up(e) {
    if (!D) return; clearTimeout(tm); var d = D, p = pt(e); D = null
    if (d.tapSlot) { d.s = -1; D = d; var s = slot(p[0], p[1]); D = null; if (s >= 0) { arr = insert(arr, sel, s); sel = -1; clack(.5); keep(); redraw() } e.preventDefault(); return }
    if (!d.on) { dragging = null; if (d.id < 0) return; e.preventDefault(); if (d.flip) return; sel = sel === d.id ? -1 : d.id; clack(.25); redraw(); return }
    e.preventDefault(); hov(null); dragging = null
    if (d.id < 0) { document.body.removeChild(d.g); if (d.s >= 0) { want = d.s; act({ t: d.z == 'dk' ? 'draw' : 'take' }) } return }
    d.el.classList.remove('dg'); if (d.to) drop(d.id, d.to.getAttribute('data-z'), +d.to.getAttribute('data-v')); else if (d.a) { arr = d.a; clack(.5); keep() } redraw()
  }
  function off() { if (!D) return; clearTimeout(tm); if (D.g) document.body.removeChild(D.g); if (D.el) D.el.classList.remove('dg'); D = dragging = null; hov(null); redraw() }
  ;[rk, tb].forEach(function (b) { if (touch) { b.addEventListener('touchstart', down, false); b.addEventListener('touchmove', move, false); b.addEventListener('touchend', up, false); b.addEventListener('touchcancel', off, false) } b.addEventListener('contextmenu', function (e) { e.preventDefault() }, false) })
  if (!touch || !small()) { [rk, tb].forEach(function (b) { b.addEventListener('mousedown', function (e) { if (!bind.t) down(e) }, false) }); bind.m = move; bind.u = up; if (!bind.w) { bind.w = true; window.addEventListener('mousemove', function (e) { bind.m(e) }, false); window.addEventListener('mouseup', function (e) { bind.u(e) }, false) } rk.addEventListener('touchstart', function () { bind.t = true }, false) }
}
function canLay(id, m) { var y = V.my; return y.open && y.lay[id] && y.lay[id].indexOf(m) >= 0 }
/** Taş bir yere bırakıldı. Cezası olan hamle önce sorulur. */
function drop(id, z, m) {
  var y = V.my, j = Tas.kind(id) === V.g.okey, last = V.hand.length == 1; if (!y.turn || y.draw) return toast(y.turn ? 'Önce taş çek' : 'Sıra sende değil')
  if (z == 'at' && y.wins && y.wins.indexOf(id) >= 0) return openSheet('Bitirmek ister misin?', 'Elin tamam, bu taşla eli bitirebilirsin.', btn('finok', 'Bitir', 'p', 'data-v="' + id + '"') + btn('sure', 'Yine de at', '', 'data-v="' + id + '"') + btn('shut', 'Vazgeç', ''))
  if (z == 'at') { if (!last && (j || big() && V.rules.pen && y.lay[id])) return openSheet(j ? 'Okeyi mi atıyorsun?' : 'Bu taş işlek', big() && V.rules.pen ? 'Atarsan 101 ceza yazılır.' : 'Okey her taşın yerine geçer, elinde kalması daha iyi.', btn('shut', 'Vazgeç', 'p') + btn('sure', 'Yine de at', '', 'data-v="' + id + '"')); go(id, { t: 'toss', id: id }) }
  else if (z == 'fin') go(id, { t: 'fin', id: id }); else if (z == 'm') go(id, { t: 'lay', id: id, m: m })
}
function go(id, a) { sent = id; sel = -1; tick1(); act(a); redraw() }

// Süre
function time() { var t = $('tm'); if (!t || !V) return; var l = Math.ceil(Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()) / 1000), s = V.left < 0 ? '' : V.step == 'PLAY' ? (l > (board ? 60 : 90) ? '' : ' · ' + l + ' sn') : live() ? '' : l + ' sn'; if (V.step == 'PLAY' && seat(V.g.cur).bot) s = ''; if (t.textContent != s) t.textContent = s }
setInterval(time, 250)

// Düğmeler
var A = App.act
function rule(k, v) { var o = {}; o[k] = v; send({ t: 'rules', v: o }) }
A.kind = function (v) { rule('yuzbir', v == '1') }; A.preset = function (v) { if (+v >= 0) rule('preset', +v) }; A.sw = function (k) { rule(k, !V.rules[k]) }; A.rounds = function (v) { rule('rounds', +v) }; A.from = function (v) { rule('start', +v) }; A.limit = function (v) { rule('limit', +v) }; A.level = function (v) { rule('level', +v) }; A.theme = function (v) { send({ t: 'theme', v: +v }) }; A.move = function (v) { send({ t: 'move', id: +v }) }
A.how = function () { rules(HOW[V.rules.yuzbir ? 1 : 0], V.rules.yuzbir ? '101 okey nasıl oynanır?' : 'Okey nasıl oynanır?') }; A.rule = function () { rules(ALLR[V.rules.yuzbir ? 1 : 0], V.rules.yuzbir ? '101 okey kuralları' : 'Okey kuralları') }
A.shelf = shelf; A.load = function (v) { closeSheet(); send({ t: 'open', id: v }) }; A.del = function (v) { openSheet('Oyun silinsin mi?', 'Kayıtlı oyun silinir, geri alınamaz.', btn('shelf', 'Vazgeç', 'p') + btn('delok', 'Evet, sil', 'bad', 'data-v="' + v + '"')) }; A.delok = function (v) { send({ t: 'del', id: v }); closeSheet() }
A.park = function () { heldBy = false; closeSheet(); send({ t: 'park' }) }
A.none = function () { }; A.ondraw = function () { var y = V.my; if (y.draw) act({ t: y.end ? 'end' : 'draw' }); else toast(y.turn ? 'Taşını aldın, şimdi bir taş at' : 'Sıra sende değil') }; A.ontake = function () { var y = V.my; if (y.take) act({ t: 'take' }); else toast(y.turn ? y.draw ? 'Alınacak taş yok' : 'Taşını aldın, şimdi bir taş at' : 'Sıra sende değil') }
A.onat = function () { if (sel >= 0) drop(sel, 'at'); else toast('Önce atacağın taşa dokun ya da taşı buraya sürükle') }; A.onfin = function () { if (sel >= 0) drop(sel, 'fin'); else toast('Bitmek için son taşını buraya bırak') }; A.onm = function (v) { if (sel >= 0 && V.my.open) { if (canLay(sel, +v)) drop(sel, 'm', +v); else toast('Bu taş buraya işlenmez') } }
A.finok = function (v) { A.shut(); go(+v, { t: 'fin', id: +v }) }; A.sure = function (v) { A.shut(); go(+v, { t: 'toss', id: +v }) }
function arrange(l, p) { pm = p; arr = pack(l[0], l[1]); sel = -1; for (var i = 0; i < 4; i++) clack(.5, i * .06); keep(); redraw() }
A.runs = function () { arrange(V.runs, false) }; A.pairs = function () { arrange(V.pairs, true) }
A.open = function () { var y = V.my, o = plan(groups()); if (!y.turn || y.draw) return toast(y.turn ? 'Önce taş çek' : 'Sıra sende değil'); if (!o.g.length) return toast('Yan yana dizili geçerli grup yok'); if (!y.open && !o.ok) return toast(o.pair ? 'Yetmiyor: ' + o.v + ' / ' + y.needc + ' çift' : 'Yetmiyor: ' + o.v + ' / ' + y.need + '. "Seri diz" en iyi dizilişi bulur'); act({ t: 'open', g: o.g }) }
A.layall = function () { act({ t: 'layall' }) }; A.back = function () { act({ t: 'back' }) }; A.show = function () { act({ t: 'show' }) }; A.help = function () { send({ t: 'help', on: !V.help }) }
A.vow = function () { openSheet('Çifte gidiyor musun?', 'Masaya duyurulur ve bu eli yalnız yedi çiftle bitirebilirsin. Duyurmadan da çiftle bitebilirsin.', btn('shut', 'Vazgeç', '') + btn('vowok', 'Evet, çifte gidiyorum', 'p')) }; A.vowok = function () { A.shut(); act({ t: 'vow' }); arrange(V.pairs, true) }
A.dotip = function () { var t = V.my.tip; if (!t) return; if (t.a.id != null && t.a.t != 'lay') return go(t.a.id, t.a); act(t.a) }
A.own = function () { ask = false; own = true; size(); connect(); draw() }; A.menu = function () { window.appBack() }
A.invite = function () { closeSheet(); openSheet('Arkadaşını çağır', 'Kamerayla okutur, sıradaki elde bir bilgisayarın yerine oturur.', '<div style="width:12em;margin:.8em auto 0">' + QR.svg(V.url) + '</div>' + btn('shut', 'Tamam', 'p')) }
window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (sel >= 0) { sel = -1; redraw(); return true }
  if (ask) return false
  if ((board || own) && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  var tab = board || own, on = tab && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', tab ? (on ? 'Oyun kaldığı yerde durur, geri dönünce aynı elden sürer.' : 'Sonuçlar kapanır.') : 'Taşların durur. Yokken sıran gelirse yerine bilgisayar oynar.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (own && V.url && on ? btn('invite', 'Arkadaşını çağır', '') : '') + (on ? btn('park', 'Kaydet, başka oyun kur', '') + btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
// Sohbet: masanın ortasında deste ile bitirme yeri arasındaki boşlukta, telefonda yer yoksa akış satırlarında
Sohbet.turn = function () { return V && V.step == 'PLAY' && V.my && V.my.turn && !V.paused }
Sohbet.at = function () {
  if (!V || V.step != 'PLAY' || V.rules.yuzbir) return null
  if (board) return vw() > vh() ? { x: vw() * .35, y: vh() * .665, w: vw() * .3, h: vh() * .075, fs: 1.200 * U, max: 2 } : null
  var a = $('zdk'), b = $('zfin'); if (!a || !b || vw() > vh()) return null; a = a.getBoundingClientRect(); b = b.getBoundingClientRect(); var y = a.bottom + 20, h = b.top - y - 4
  return h < 18 ? null : { x: vw() * .17, y: y, w: vw() * .66, h: h, max: 3 }
}
Sohbet.line = function (x) { if (Sohbet.at()) return false; feed.push(x); if (feed.length > 6) feed.shift(); if (V && V.my && $('tip')) tips(); return !!(V && V.my && $('tip') && !V.my.tip) }
Sohbet.start()
size(); draw(); if (!ask) connect()
})()
