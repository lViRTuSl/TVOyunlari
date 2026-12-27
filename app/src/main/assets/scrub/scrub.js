// scrubTV ekranları (Türkçe ve English aynı sayfa). Ortak parçalar bilgi/ortak.js'de, taş ve temalar tema.js'dedir; kurallar sunucudadır (scrub/Engine.kt).
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır.
(function () {
'use strict'
var EN = location.port == '8840' || /[?&]l=en/.test(SEARCH), weak = !!(N && N.weak && N.weak()), endAt = 0, frozen = -1, lastQ = -1, lastStep = '', lastId = '', U = 16
var CFX = ['Ortaokul başı', 'Ortaokul sonu', 'Lise başı', 'Lise sonu', 'Üniversite', 'Ana dil gibi']
var CF = ['A1', 'A2', 'B1', 'B2', 'C1', 'C2'], CFN = ['Başlangıç', 'Temel', 'Orta', 'Orta üstü', 'İleri', 'Usta'], TC = ['#FF6A3D', '#2F9DE8', '#2FB56A', '#E0A416']
function logo() { return '<div class="slogo"><span>' + ['s', 'c', 'r', 'u', 'b'].map(function (c) { return '<i class="tl">' + c + '</i>' }).join('') + '<i class="tl nw">TV</i></span>' + (EN ? '<b>English</b>' : '') + '</div>' }
App.logo = logo(); if (EN) { App.title = 'scrubTV English'; App.info = 'Oynarken İngilizce öğreten kelime oyunu'; document.title = App.title }

// Sesler: taş sesi burada üretilir, ötekiler öteki oyunların kayıtlarıdır. Masanın sesi televizyondan, kendi taşının sesi telefondan çıkar
var nz = null
function clack(v, at) { try { if (!ctx() || ac.state && ac.state != 'running') return; var i, d, s = ac.createBufferSource(), g = ac.createGain(), f = ac.createBiquadFilter(); if (!nz) { nz = ac.createBuffer(1, 2600, 44100); d = nz.getChannelData(0); for (i = 0; i < 2600; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / 2600, 6) } s.buffer = nz; f.type = 'bandpass'; f.frequency.value = 1500 + Math.random() * 400; f.Q.value = 1.100; g.gain.value = (v || 1) * 1.700; s.connect(f); f.connect(g); g.connect(ac.destination); s.start(ac.currentTime + (at || 0)); tone(620 + Math.random() * 90, at || 0, .05, .12 * (v || 1), 'sine') } catch (e) { } }
var REC = { turn: 'sira', bad: 'eyvah', win: 'kazan', good: 'tek', seven: 'yay', swap: 'degis', deal: 'basla', f1: 'ucus1', f2: 'ucus2', f3: 'ucus3' }, TONE = { turn: [659, 880], bad: [220, 165], win: [523, 659, 784, 1047], good: [784, 1047], seven: [523, 659, 784, 1047, 1319], swap: [523, 440, 659], deal: [392, 523], f1: [], f2: [], f3: [] }
function snd(k, v) { return sample(REC[k], v || .8) || tune(TONE[k], .1, .2) }
var VOICE = ['k_kazan', 'k_pas', 'k_bosa', 'k_hakli', 'k_okey_basla', 't_bildi2', 't_rekor'], said = 0
function talk(n, at, big) { var t = Date.now(); if (!(board || own) || !big && t - said < 7000) return; if (sample(n, 1, at)) said = t + 1000 * (at || 0) }
function loadAll() { if (loadAll.ok) return; loadAll.ok = true; var l = [], k; for (k in REC) l.push(REC[k]); load(board ? l.concat(VOICE) : own ? l.concat(VOICE, ['k_sira']) : l.concat(['k_sira'])) }
function pulse() { try { if (N) (N.pulse ? N.pulse() : N.buzz()); else if (navigator.vibrate) navigator.vibrate([90, 70, 170]) } catch (e) { } }
function tick1() { try { if (N) N.buzz(); else if (navigator.vibrate) navigator.vibrate(12) } catch (e) { } }
/** Kelimeyi cihazın kendi okuyucusu söyler; okuyucusu olmayan cihazda sessiz geçer. */
function speak(w) { try { w = EN ? w.toLowerCase() : w.toLocaleLowerCase('tr'); if (N) { if (N.say) N.say(w, EN ? 'en' : 'tr'); return } var s = window.speechSynthesis; if (!s) return; var u = new SpeechSynthesisUtterance(w); u.lang = EN ? 'en-US' : 'tr-TR'; u.rate = .85; s.cancel(); s.speak(u) } catch (e) { } }
function canSpeak() { return N ? !!N.say : !!window.speechSynthesis }

// Küçük yardımcılar
function L(i) { return V.abc ? V.abc.l.charAt(i) : '' }
function val(t, l) { return t >= 98 ? 0 : V.abc.v[l] }
function up(s) { return EN ? s.toUpperCase() : s.toLocaleUpperCase('tr') }
function word(w, s, c) { return '<span class="wd1 ' + (c || '') + '"' + (s ? ' style="font-size:' + s + 'em"' : '') + '>' + w.split('').map(function (x) { return Tema.tile(x, V && V.abc ? V.abc.v[V.abc.l.indexOf(x)] : null) }).join('') + '</span>' }
function sts() { return V.g ? V.g.seats : [] }
function seat(a) { return sts()[a] || { name: '?', color: 0 } }
function nm(a) { return esc(seat(a).name) }
function col(s) { return V.teams ? TC[s.at % 4] : hue(s.color) }
function pic(s) { return V.teams ? '<span class="av" style="background:' + TC[s.at % 4] + '">' + esc(s.name.charAt(0)) + '</span>' : av(s) }
function sg(n) { return (n < 0 ? '−' : '') + Math.abs(n) }
function qs(s) { return document.querySelector(s) }
function at(x, y) { return 'left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;' }
/** Tahtayı gösteren ekran: televizyon, masa olan telefon ya da "Tahta" sayfasını açan oyuncu (App.tab). */
function brd() { return board || !!App.tab }
/** Bu telefon oyunu kuruyor; masa mı, oyuncu mu olacağı seçilir. */
function roles() { return !TV && !guest && (board || own) }
function bots() { return V.players.some(function (p) { return p.bot && p.at >= 0 }) }
function humans() { return V.players.filter(function (p) { return !p.bot && p.at >= 0 && p.on }).length }
function lev(l) { return l ? '<i class="cf cf' + l + '">' + CF[l - 1] + '</i>' : '' }
function seg(a, l, on, f) { var h = '', i; for (i = 0; i < l.length; i++) h += '<button class="f' + (l[i] === on ? ' on' : '') + '" data-a="' + a + '" data-v="' + l[i] + '" data-k="' + a + i + '">' + f(l[i], i) + '</button>'; return '<div class="seg">' + h + '</div>' }
/** Oyunu durdurmadan açılan pencere: kendi telefonundaki küçük işler masayı bekletmez. */
function box0(t, x, l, c) { sheet = l || 'x'; $('sheet').innerHTML = '<div class="bx ' + (c || '') + '">' + (t ? '<h2>' + t + '</h2>' : '') + (x ? '<p class="dim" style="margin-top:.4em">' + x + '</p>' : '') + l + '</div>'; $('sheet').className = 'on'; focusMain() }
var ICO = { mix: 'M4 7h3l10 10h3M17 14l3 3-3 3M4 17h3l3-3M14 10l3-3h3M17 4l3 3-3 3', swap: 'M5 9h13M15 5l4 4-4 4M19 16H6M9 12l-4 4 4 4', pass: 'M5 6l7 6-7 6zM13 6l7 6-7 6z', hint: 'M9 18h6M10 21h4M12 3a6 6 0 0 0-3.500 10.900V16h7v-2.100A6 6 0 0 0 12 3z', book: 'M4 5a3 3 0 0 1 3-1h5v16H7a3 3 0 0 0-3 1zM20 5a3 3 0 0 0-3-1h-5v16h5a3 3 0 0 1 3 1z', back: 'M9 6L4 11l5 5M4 11h10a5 5 0 0 1 0 10h-3', say: 'M4 9v6h4l5 4V5L8 9zM16.500 8.500a5 5 0 0 1 0 7M19 6a8.500 8.500 0 0 1 0 12', board: 'M4 4h16v16H4zM4 9.300h16M4 14.700h16M9.300 4v16M14.700 4v16', hand: 'M3 13h6v7H3zM9.500 13h5v7h-5zM15 13h6v7h-6zM8 4h8v6H8z', fit: 'M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5', plus: 'M12 5v14M5 12h14', zoom: 'M10.500 4a6.500 6.500 0 1 0 0 13 6.500 6.500 0 0 0 0-13zM15.500 15.500L21 21M8 10.500h5M10.500 8v5' }
function ico(k) { return '<svg class="ico" viewBox="0 0 24 24"><path d="' + ICO[k] + '" fill="none" stroke="currentColor" stroke-width="2.200" stroke-linecap="round" stroke-linejoin="round"/></svg>' }

// Durum
var landing = {}, landMs = 0, evKey = ''
App.view = function (m) {
  var i, ev = [], same = V && lastId == m.id, was = lastStep, fresh = !V || was != m.step || !same, old = V
  if (App.tab && (m.step != 'PLAY' || m.turn && !(old && old.turn) || m.vote || m.check)) { App.tab = false; size() }
  if (old && m.step != 'OVER') m.players.forEach(function (p) { if (!p.bot && p.id !== m.me && !old.players.some(function (q) { return q.id == p.id })) { toast(p.name + ' katıldı'); tune([523, 784], .09, .16) } })
  if (m.g) { if (!same) { lastQ = -1; landing = {}; pl = {}; sel = -1; cur = null; swp = null } for (i = 0; i < m.g.ev.length; i++) if (m.g.ev[i].q > lastQ && same && lastQ >= 0) ev.push(m.g.ev[i]); if (m.g.ev.length) lastQ = m.g.ev[m.g.ev.length - 1].q } else lastQ = -1
  var g0 = {}; ev.forEach(function (e) { if (e.k == 'play' && e.p === mineAt()) for (var j = 0; j < e.puts.length; j += 3) if (pl[e.puts[j]]) g0[e.q] = true })
  V = m; W = null; lastStep = m.step; lastId = m.id; endAt = Date.now() + m.left; frozen = m.paused || m.left < 0 ? m.left : -1; loadAll()
  if (old && old.g && m.g && old.g.rev != m.g.rev) { ghost = []; mate = []; pv = null; noz = false; if (azm) { zm = 1; azm = false } }
  ev.forEach(function (e) { if (e.k != 'play') return; landing = {}; if (!g0[e.q]) for (var j = 0; j < e.puts.length; j += 3) landing[e.puts[j]] = .42 + j / 3 * .13 }); if (!same && m.g) landing = {}
  if (fresh) {
    if (m.step != 'OVER') $('fx').innerHTML = ''; if (sheet) closeSheet()
    if (m.step == 'PLAY' && was == 'LOBBY') { snd('deal'); talk('k_okey_basla', .6, true); for (i = 0; i < 7; i++) clack(.5, .2 + i * .08) }
    if (m.step == 'QUIZ' && was == 'PLAY') snd('good'); if (m.step == 'OVER' && was && was != 'LOBBY' && same) setTimeout(function () { snd('win'); talk(V.sum && V.sum.record ? 't_rekor' : 'k_kazan', .8, true); confetti() }, ev.length ? 900 : 100)
    if (small()) size()
  }
  var from = ev.map(function (e) { return seatBox(e.p) }); draw()
  if (!document.hidden) ev.forEach(function (e, i) { setTimeout(function () { try { stage(e, from[i], g0[e.q]) } catch (x) { setTimeout(function () { throw x }) } }, i * 400) })
  if (fresh && TV) focusMain()
}
App.msg = function (m) {
  if (m.t == 'pv') { if (m.k == seq) { pv = m; if ($('inf')) { info(); if (!hv) acts(); rate(); preview() } } }
  else if (m.t == 'dr') { if (V && V.g && m.p === V.g.cur) { ghost = m.c; mate = m.m || []; ghosts(); if (board && m.c.length > dn) clack(.25); dn = m.c.length } }
  else if (m.t == 'card') cardBox(m)
}
var dn = 0
window.draw = function () {
  if (ask) return drawAsk1()
  document.body.className = 'th' + (V ? V.rules.theme : 0) + (brd() ? ' brd' : ' phn') + (weak ? ' weak' : '') + (EN ? ' en' : ''); Tema.scene(V ? V.rules.theme : 0, weak)
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  if (W) { if (auto && !W.err) { auto = false; A.join(); return } return drawWho1() }
  if (!brd() && !(own && V.step == 'LOBBY')) return phone()
  if (V.step == 'LOBBY') lobby(); else if (V.step == 'PLAY') table(); else if (V.step == 'QUIZ') quizTv(); else overTv()
}

// Kurulum
var PRE = ['Kolay', 'Klasik', 'Usta']
function lobby() {
  var i, r = V.rules, s = V.spec, w = '', p = '', q, th = '', head, go, side, more, me1 = own && me()
  for (i = 0; i < s.sw.length; i++) { q = s.sw[i]; w += '<div class="sw"><button class="f' + (r[q.k] ? ' on' : '') + '" data-a="sw" data-v="' + q.k + '" data-k="s' + q.k + '"><i></i><span class="grow"><b>' + q.t + '</b><small>' + q.x + '</small></span></button></div>' }
  for (i = 0; i < s.themes.length; i++) th += themeBtn(i, r.theme, s.themes[i])
  var pre = seg('preset', [0, 1, 2, -1], r.preset, function (v) { return v < 0 ? 'Kendi ayarım' : PRE[v] }), lim = seg('limit', s.limits, r.limit, function (v) { return v ? v + ' sn' : 'Sınırsız' }), lv = seg('level', [0, 1, 2], r.level, function (v) { return s.levels[v] }), ln = seg('length', [0, 1, 2], r.length, function (v) { return s.lengths[v] }), tm = seg('teams', s.teams, r.teams, function (v) { return v ? v + ' takım' : 'Tek tek' }), sz = seg('size', s.sizes, r.size, function (v) { return v + ' kişi' })
  var n = V.players.length, tn = r.teams || (n > 4 ? 4 : 0), max = 8, want = tn && n > 1 ? r.bots ? tn : 0 : r.bots ? r.size : 2
  for (i = 0; i < n || i < Math.max(want, 2); i++) { q = V.players[i]; p += q ? '<button class="se f' + (q.on ? '' : ' off') + '" data-a="move" data-v="' + q.id + '" data-k="p' + q.id + '"' + (tn && n > 1 && i < max ? ' style="border-left-color:' + TC[i % tn] + '"' : '') + '>' + av(q) + '<b class="grow cut">' + esc(q.name) + '</b>' + (EN ? lev(q.level + 1) : '') + '<small>' + (!q.on ? 'Koptu' : i >= max ? 'İzler' : 'Hazır') + '</small></button>' : '<div class="se no">' + av({ bot: true, color: 7 }) + '<b class="grow">' + (r.bots ? 'Bilgisayar' : 'Boş') + '</b><small>' + (r.bots ? s.levels[r.level] : '') + '</small></div>' }
  p = '<div class="seats1">' + p + (n > 1 ? '<p class="dim sm" style="margin-top:.5em">Yer değiştirmek için ada bas</p>' : '') + (V.record.w ? '<p class="sm rkr">En yüksek hamle: <b class="ac">' + esc(V.record.w) + ' ' + V.record.s + '</b><br>' + esc(V.record.who) + '</p>' : '') + '</div>'
  head = logo() + '<div class="grow"></div>' + (V.saved.length ? btn('shelf', 'Kayıtlı oyunlar (' + V.saved.length + ')', 's') + ' &nbsp;' : '') + (N ? btn('exit', 'Oyun seçimi', 's') : ''); go = btn('start', V.blocked || (own && n < 2 ? 'Bilgisayara karşı başla' : 'Oyunu başlat'), V.blocked ? '' : 'p', V.blocked ? 'data-off="1"' : ''); more = btn('how', 'Nasıl oynanır', '') + btn('rule', 'Tüm kurallar', '')
  side = Sohbet.card() + (V.url ? QR.svg(V.url) + '<p style="margin-top:.5em;font-weight:700">' + (own ? 'Arkadaşların okutup katılır' : 'Telefonunla okut, katıl') + '</p><p class="ac" style="font-weight:700">' + (guest ? '' : esc(V.url.replace(/^http:\/\/|\/$/g, ''))) + '</p>' : '<div class="card" style="padding:1.200em">' + (own ? 'Ev ağı yok, tek başına oynayabilirsin. Arkadaşların için Wi-Fi\'yi aç.' : 'Cihaz ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.') + '</div>') + p
  var lvl = EN ? levels(r.cefr, 'cefr') : '', call = V.url && roles() ? btn('invite', 'Arkadaşını çağır', 'cal') : ''
  var top = '<h3>Bu telefon</h3>' + pick2(own ? 'own' : 'host') + (EN ? '<h3>İngilizce seviyesi</h3>' + lvl : ''), wd = vw() > vh()
  if (small()) smallLobby(head, (wd ? '' : top) + '<h3>Arkadaşını çağır</h3>' + side, (wd ? top : '') + '<h3>Tema</h3><div class="tms">' + th + '</div><h3>Hazır ayar</h3>' + pre + '<h3>Seçenekler</h3><div class="sws">' + w + '</div><h3>Hamle süresi</h3>' + lim + '<h3>Oyun boyu</h3>' + ln + '<h3>Bilgisayar</h3>' + lv + '<h3>Bilgisayarla birlikte</h3>' + sz + '<h3>Takım</h3>' + tm + '<div class="xt">' + more + '</div>', '<div class="ft2">' + call + go + '</div>')
  else { frame('lob', '<div class="lob pn"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>'); put('ll', '<div class="row">' + (roles() ? head.replace('<div class="grow"></div>', '<div class="grow"></div><div class="seg rl2"><button class="f' + (own ? ' on' : '') + '" data-a="own" data-k="own">Oyuncu + tahta</button><button class="f' + (own ? '' : ' on') + '" data-a="host" data-k="host">Sadece tahta</button></div><div class="grow"></div>') : head) + '</div>' + (EN ? '<div class="row ln cfl"><h3>İngilizce seviyesi</h3><div class="grow">' + lvl + '</div></div>' : '') + '<div class="tms">' + th + '</div><div class="row ln"><div class="half"><h3>Hazır ayar</h3>' + pre + '</div><div class="half"><h3>Bilgisayar</h3>' + lv + '</div></div><div class="sws">' + w + '</div><div class="row ln"><div class="half"><h3>Hamle süresi</h3>' + lim + '</div><div class="half"><h3>Oyun boyu</h3>' + ln + '</div></div><div class="row ln"><div class="half"><h3>Takım</h3>' + tm + '</div><div class="half"><h3>Masada</h3>' + sz + '</div></div><div class="go">' + go + more + '</div>'); $('lr').className = 'r' + (n > 4 ? ' lot' : ''); put('lr', side) }
  if (sheet == 'shelf') shelf()
}
function themeBtn(i, on, name) { return '<div class="tw1"><button class="tmb f tm' + i + (on == i ? ' on' : '') + '" data-a="theme" data-v="' + i + '" data-k="t' + i + '"><u>A</u><u>' + (EN ? 'B' : 'Ş') + '</u><u>' + (EN ? 'C' : 'K') + '</u><b>' + name + '</b></button></div>' }
function pick2(on) { return '<div class="pk2"><button class="pk f' + (on == 'own' ? ' on' : '') + '" data-a="own" data-k="own">' + ico('hand') + '<b>Oyuncu + tahta</b><small>Sen de bu telefondan oynarsın</small></button><button class="pk f' + (on == 'host' ? ' on' : '') + '" data-a="host" data-k="host">' + ico('board') + '<b>Sadece tahta</b><small>Ekran ortada durur, herkes kendi telefonundan oynar</small></button></div>' }
/** İlk ekran: bu telefonda oyun kurulur ya da kurulu oyuna katılınır. */
function drawAsk1() {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>')
  put('pg', '<div class="mid" style="margin:1.300em 0 .8em">' + logo() + '<p class="dim" style="margin-top:.5em">' + App.info + '</p></div>' + (EN ? '<h3>İngilizce seviyen</h3>' + levels(form.level == null ? 1 : form.level) : '') + '<h3>Bu telefonda oyun kur</h3>' + pick2('') + '<p class="dim sm mid" style="margin-top:.5em">İkisinde de arkadaşların QR kodu okutup katılır, boş yerlere bilgisayar oturur.</p>' + (N.canScan() ? '<h3>Kurulu oyuna katıl</h3>' + btn('scan', 'QR kodu okut', 'w') : '') + btn('exit', 'Oyun seçimi', 's w'))
}
function drawWho1() {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>'); var i, l = form.level == null ? W.level || 0 : form.level
  var h = '<div class="mid" style="margin:1.200em 0">' + logo() + '</div><div class="card" style="padding:1.200em"><h2 style="margin-bottom:.6em">Adın ne?</h2><input class="inp" id="nm" data-k="nm" maxlength="14" autocomplete="off" value="' + esc(form.name) + '" placeholder="Adını yaz">' + (EN ? '<h3 style="margin-top:.8em">İngilizce seviyen</h3>' + levels(l) : '') + btn('join', own ? 'Masaya otur' : 'Oyuna katıl', 'p w') + '</div>'
  if (W.gone.length) { h += '<h3 class="dim" style="margin:1.300em 0 .2em">Bağlantın koptuysa adını seç</h3>'; for (i = 0; i < W.gone.length; i++) h += '<button class="btn w f" style="text-align:left" data-a="claim" data-v="' + W.gone[i].id + '">' + av(W.gone[i]) + ' &nbsp;' + esc(W.gone[i].name) + '</button>' }
  if (own) h += btn('host', 'Oynamayacağım, yalnız tahta olsun', 's w'); put('pg', h)
}
function levels(on, a) { var h = '', i; for (i = 0; i < 6; i++) h += '<button class="lv1 f' + (on === i ? ' on' : '') + '" data-a="' + (a || 'mylevel') + '" data-v="' + i + '" data-k="lv' + i + '">' + lev(i + 1) + '<b>' + CFN[i] + '</b><small>' + CFX[i] + '</small></button>'; return '<div class="lvs">' + h + '</div><p class="dim sm lvn">' + (a ? 'Herkes için geçer. İsteyen kendi telefonunda değiştirir.' : 'İpuçları, test ve ek puan buna göre gelir, istediğin an değişir.') + '</p>' }
function ago(t) { var d = Math.max(0, Date.now() - t) / 60000; return d < 60 ? Math.round(d) + ' dk önce' : d < 1440 ? Math.round(d / 60) + ' saat önce' : Math.round(d / 1440) + ' gün önce' }
function shelf() {
  var h = '', i; for (i = 0; i < V.saved.length && i < 5; i++) { var s = V.saved[i]; h += '<div class="sv row"><div class="grow"><b>' + s.n + ' hamle' + (s.over ? ', bitti' : '') + '</b><small class="cut">' + esc(s.names.join(', ')) + ' · ' + ago(s.at) + '</small></div>' + (s.over ? '' : btn('load', 'Sürdür', 's p', 'data-v="' + s.id + '"')) + ' &nbsp;' + btn('del', 'Sil', 's bad', 'data-v="' + s.id + '"') + '</div>' }
  if (!h) return closeSheet(); openSheet('Kayıtlı oyunlar', '', h + btn('shut', 'Kapat', '')); sheet = 'shelf'
}
// Kural metinleri: uygulama kılavuzunda (ui/Guide.kt) aynı kurallar anlatılır, biri değişince öbürü de güncellenir
function how() {
  var l = [['Amaç', '7 taşınla tahtada kelime kurup en çok puanı toplamak. Taşın köşesindeki sayı onun puanıdır.'], ['İlk kelime', 'Ortadaki yıldızdan geçer. Sonraki her kelime tahtadaki taşlara değer; soldan sağa ya da yukarıdan aşağı okunur.'], ['Sıra sende', 'Taşı tahtaya sürükle ya da önce kareye, sonra taşlara dokun. Puanın oynamadan önce görünür, beğenince "Oyna"ya bas.'], ['Renkli kareler', 'H×2 ve H×3 harfin, K×2 ve K×3 kelimenin puanını katlar. Yalnız üstüne yeni taş konduğunda sayılır.'], ["7'de 7", 'Yedi taşını birden oynarsan 50 puan daha.'], ['Boş taş', 'İki boş taş her harfin yerine geçer, puanı sıfırdır.']]
  if (EN) l.push(['Öğren', 'Her kelimenin Türkçesi, okunuşu ve örnek cümlesi ekrana gelir. Tahtadaki taşa dokununca sen de açarsın.'], ['Seviyen', 'Telefonunda A1\'den C2\'ye seçersin. Kendi seviyenden kelime 5, üstünden kelime 10 puan daha getirir.'], ['Mini test', 'Oyun sonunda çıkan kelimelerden sorulur, doğru başına 5 puan. Bilemediklerin defterine girer ve sonraki oyunda ipucu olarak döner.'])
  l.push(['Kolay oyun', 'Açıkken ipucu bedavadır, "Yerleştir" kelimeyi yerine koyar. Kapalıyken ipucu 2, 3 ve 5 puandır.'], ['Televizyonsuz', 'Uygulamada "Oyuncu + tahta"yı seçersen sen de oynarsın: tek başına bilgisayara karşı ya da QR okutan arkadaşlarınla. "Sadece tahta"da ekran ortada durur.'], ['Tahtayı büyüt', 'İki parmakla ya da çift dokunarak yakınlaş, köşedeki düğmeyle tamamına dön. Taş sürüklerken tahta kendiliğinden yakınlaşır.']); return l
}
function allr() {
  var l = [['Taşlar', '100 taş vardır, ikisi boştur. Hamleden sonra elin torbadan yediye tamamlanır. Orta ve kısa oyunda torba daha küçüktür.'], ['Değiştir ve pas', 'Sıranı vererek istediğin taşları torbadan değiştirebilirsin, torbada 7 taştan az kalınca değişim olmaz. İstersen pas geçersin.'], ['Sözlük', 'Kelimeyi oyun denetler. Sözlükte olmayan kelimeyi "Masaya sor" ile sorabilirsin: çoğunluk kabul ederse kelime bu cihazın sözlüğüne girer.'], ['İtiraz', 'Açıksa sözlük uyarmaz, kelimeyi rakipler denetler. İtiraz haklıysa taşlar geri döner ve sıra geçer, boşa çıkarsa itiraz eden 10 puan kaybeder.']]
  if (!EN) l.push(['Hangi kelimeler?', 'Türkçe sözlükteki kelimeler geçer, özel adlar ve kısaltmalar geçmez. Şapkalı harfler düz sayılır. "Ekli kelimeler" açılırsa evlerde, geldim gibi kelimeler de geçer.'])
  else l.push(['Hangi kelimeler?', 'İngilizce kelime oyunlarında kullanılan geniş liste geçer: çoğullar, geçmiş zamanlar ve -ing halleri de içindedir. Özel adlar geçmez.'])
  l.push(['Sürpriz kareler', 'Açıksa tahtadaki paketlerin üstüne ilk gelen 5 ile 25 puan arası kazanır.'], ['Oyunun sonu', 'Torba bitip biri elini boşaltınca oyun biter. Elde kalan taşların puanı düşülür, bitirene eklenir. Herkes arka arkaya iki tur kelime kuramazsa da biter.'], ['Takım', '4 kişiden sonrası takım olur. Takım aynı taşları paylaşır, ortaklar birbirinin tahtaya dizdiğini görür.'], ['Kopan oyuncu', 'Yeri durur. 15 saniye dönmezse yerine bilgisayar oynar, dönünce kendisi sürdürür. Sonradan gelen bir bilgisayarın yerine oturur.']); return l
}
function rules(l, t) { var h = '', i; for (i = 0; i < l.length; i++) h += '<div><h4>' + l[i][0] + '</h4><p>' + l[i][1] + '</p></div>'; openSheet(t, '', '<div class="rl">' + h + '</div>' + btn('shut', 'Tamam', 'p')); $('sheet').firstChild.className = 'bx wd2' }

// Tahta (televizyonda ve telefonda aynı parça)
var ghost = [], mate = [], pv = null, cell = 40
function bdHtml() { return '<div class="bd" id="bd1"><div class="bi" id="bi"><div id="gr"></div><div id="bt"></div><div id="gh"></div><div id="wv"></div></div></div>' }
function drawBoard(c) {
  cell = c; $('bi').style.fontSize = c.toFixed(2) + 'px'; var g = V.g, gf = null, i, b = g.board, h = '', nw = {}, l; if (g.gifts.length) { gf = {}; for (i = 0; i < g.gifts.length; i += 2) gf[g.gifts[i]] = g.gifts[i + 1] }
  put('gr', Tema.grid(V.abc.b, gf)); if (g.last) g.last.c.forEach(function (x) { nw[x] = 1 })
  for (i = 0; i < b.length; i += 3) { l = landing[b[i]]; h += '<div class="ct' + (l != null ? ' ld' : '') + '" style="' + cs(b[i]) + (l != null ? '-webkit-animation-delay:' + l.toFixed(2) + 's;animation-delay:' + l.toFixed(2) + 's' : '') + '">' + Tema.tile(L(b[i + 2]), val(b[i + 1], b[i + 2]), nw[b[i]] ? 'nw' : '') + '</div>' }
  put('bt', h); ghosts()
}
function cs(c) { return 'left:' + (c % 15) + 'em;top:' + Math.floor(c / 15) + 'em;' }
function ghosts() {
  if (!$('gh')) return; var h = '', i, t = !board && V.tip && V.turn && V.tip.c && !Object.keys(pl).length ? V.tip.c : []; for (i = 0; i < t.length; i++) h += '<div class="hc" style="' + cs(t[i]) + '"></div>'
  if (mate.length && !V.turn1) for (i = 0; i < mate.length; i += 3) { if (!pl[mate[i]]) h += '<div class="ct gst" style="' + cs(mate[i]) + '">' + Tema.tile(L(mate[i + 2]), val(mate[i + 1], mate[i + 2]), 'dr') + '</div>' }
  else for (i = 0; i < ghost.length; i++) h += '<div class="ct gst" style="' + cs(ghost[i]) + '">' + Tema.back() + '</div>'
  if (cur && !board) h += '<div class="cr" style="' + cs(cur.c) + '"><svg viewBox="0 0 24 24"><path d="' + (cur.d == 1 ? 'M4 12h15M13 6l6 6-6 6' : 'M12 4v15M6 13l6 6 6-6') + '" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/></svg></div>'
  put('gh', h)
}
function cbox(c) { var r = $('bi') && $('bi').getBoundingClientRect(); return r && r.width ? [r.left + (c % 15 + .5) * cell, r.top + (Math.floor(c / 15) + .5) * cell, cell] : null }

// Televizyon masası
App.fs = function (w, h, wide) { return wide ? Math.min(h / 34, w / 64) : V && V.step != 'LOBBY' ? Math.min(w / 34, h / 62) : Math.max(13, Math.min(18, w / 25)) }
function table() {
  U = parseFloat(document.documentElement.style.fontSize); var g = V.g, w = vw(), h = vh(), nar = w <= h * 1.120, bs = nar ? Math.min(w - U, h * .58) : Math.min(h - 1.700 * U, w * .55), i, s = '', l = sts(), lo = ''
  frame('tab', '<div class="tab" id="tab"><div id="lc"><div id="lh1"></div><div id="se"></div><div id="ct1"></div></div><div id="mc">' + bdHtml() + '</div><div id="rc"><div id="wc"></div><div id="lo"></div><div id="q1"></div></div><div id="hp1"></div></div>')
  var pad = bs * .014, c = Math.floor((bs - 2 * pad) / 15 * 4) / 4, side = nar ? 0 : (w - bs) / 2
  $('tab').className = 'tab ' + (nar ? 'nr' : 'wd') + ' n' + g.n; $('bd1').style.padding = pad.toFixed(1) + 'px'; if (!nar) { $('lc').style.width = $('rc').style.width = side.toFixed(0) + 'px' } else $('lc').style.width = $('rc').style.width = ''
  $('mc').style.width = (c * 15 + 2 * pad).toFixed(0) + 'px'; drawBoard(c)
  put('lh1', logo())
  for (i = 0; i < l.length; i++) { var p = l[i], on = !g.over && g.cur == p.at && !V.check; s += '<div class="st pn' + (on ? ' on2' : '') + (p.on ? '' : ' off') + '" id="s' + p.at + '" style="border-left-color:' + col(p) + '"><div class="row">' + pic(p) + '<div class="grow"><b class="cut">' + esc(p.name) + '</b><small class="cut">' + (p.crew ? p.crew.map(function (q) { return esc(q.name) }).join(', ') : !p.on ? 'Telefonu koptu' : on ? p.bot ? 'Düşünüyor' : 'Sıra onda' : p.n + ' taş') + '</small></div><u class="ac">' + sg(p.score) + '</u></div>' + (on ? '<div class="tb1"><i id="tb"></i><span id="tm"></span></div>' : '') + '</div>' }
  put('se', s)
  put('ct1', '<div class="row bagr pn"><div class="bag">' + BAG + '<b>' + g.bag + '</b></div><small class="dim">torbada<br>kalan taş</small><div class="grow"></div>' + (App.tab ? btn('hand1', 'Taşlarım', 's p') : btn('hold', V.held ? 'Devam et' : 'Duraklat', 's')) + '</div>')
  put('wc', panel()); l = g.log.slice(nar ? -3 : -5).reverse(); if (g.log.length && !V.check && !V.vote) l = l.slice(1); for (i = 0; i < l.length; i++) lo += '<div class="lg1"><i style="background:' + col(seat(l[i].p)) + '"></i><b class="grow cut">' + l[i].w + '</b><u>' + l[i].s + '</u></div>'
  put('lo', (board && roles() && bots() ? btn('own', 'Ben de oynayayım', 's p jn') : '') + (bub ? '<div class="bub">' + bub + '</div>' : '') + lo); put('q1', V.url ? '<div class="row q1 pn"><div class="qrb">' + QR.svg(V.url) + '</div><div class="grow"><b>Sen de katıl</b><small class="dim">Kamerayla okut</small></div></div>' : '')
  put('hp1', V.paused ? '<div class="hp pn">' + (V.held ? 'Oyun duraklatıldı' : 'Telefonların bağlanması bekleniyor') + '</div>' : '')
}
var BAG = '<svg viewBox="0 0 48 52"><path d="M15 12c-9 9-13 18-12 27 1 8 7 11 21 11s20-3 21-11c1-9-3-18-12-27z" fill="#C9632F"/><path d="M15 12c-9 9-13 18-12 27 1 8 7 11 21 11C12 46 11 24 21 12z" fill="#A84C1F"/><path d="M13 3l5 4 6-5 6 5 5-4-3 10H16z" fill="#E08A4F"/><rect x="13" y="10" width="22" height="5" rx="2.500" fill="#FFD166"/></svg>'
/** Sağdaki büyük pano: son kelimenin kartı, oylama ya da itiraz. */
function panel() {
  var g = V.g, c = V.check, v = V.vote, l = g.last
  if (v) return '<div class="wc1 pn hotp"><small class="ac">' + esc(v.who) + ' masaya soruyor</small>' + word(v.w[0], fit(v.w[0])) + '<p>Bu kelime sözlükte yok. Kabul edelim mi?</p><div class="row vt"><b class="yes1">' + v.yes.length + ' evet</b><b class="no1">' + v.no.length + ' hayır</b><span class="dim">' + v.of + ' oy</span></div><div class="tb1"><i id="tb"></i><span id="tm"></span></div></div>'
  if (c) return '<div class="wc1 pn hotp"><small class="ac">' + nm(c.p) + ' oynadı</small>' + word(c.w[0], fit(c.w[0])) + '<p>' + (c.w.length > 1 ? 'Ayrıca ' + c.w.slice(1).join(', ') + '. ' : '') + 'İtirazı olan telefonundan bassın.</p><div class="tb1"><i id="tb"></i><span id="tm"></span></div></div>'
  if (!l) return '<div class="wc1 pn"><small class="ac">İlk kelime</small><h2>Yıldızdan geçer</h2><p>' + (EN ? 'Oynanan her kelimenin Türkçesi, okunuşu ve örnek cümlesi burada açılır.' : 'Oynanan her kelimenin anlamı burada açılır.') + '</p></div>'
  var k = g.cards.filter(function (x) { return x.w == l.w[0] })[0]
  return '<div class="wc1 pn"><div class="row"><small class="ac grow cut">' + nm(l.p) + '</small><b class="ps">+' + l.s + '</b></div>' + word(l.w[0], fit(l.w[0])) + (k ? body(k) : '') + (l.w.length > 1 ? '<p class="dim sm">Ayrıca: ' + l.w.slice(1).join(', ') + '</p>' : '') + '</div>'
}
function fit(w) { return Math.min(2.100, (brd() ? small() ? 13 : 11.200 : 14) / w.length) }
/** Kelime kartının içi: seviye, okunuş, anlam, örnek. */
function body(k, f) {
  if (!EN) return k.m ? '<p class="mn">' + esc(k.m) + '</p>' : ''
  var x = k.x ? '<p class="ex">' + mark(k.x, k.w) + (k.y ? '<br><span>' + esc(k.y) + '</span>' : '') + '</p>' : ''
  return '<div class="ipa">' + lev(k.l) + (k.s ? '<b>' + esc(k.s) + '</b>' : '') + (k.i ? '<span>' + esc(k.i) + '</span>' : '') + (f && canSpeak() ? '<button class="sayb" data-a="say" data-v="' + esc(k.w) + '">' + ico('say') + '</button>' : '') + '</div>' + (k.b ? '<p class="dim sm">Kökü: ' + esc(k.b) + '</p>' : '') + (k.m ? '<p class="mn">' + esc(k.m) + '</p>' : '') + x
}
function mark(x, w) { return esc(x).replace(new RegExp('\\b(' + w + ')\\b', 'ig'), '<b class="ac">$1</b>') }

// Şakacı mod: yalnız yazı, kimseyi kırmaz
var bub = '', JOKES = { play: ['{p} harfleri hizaya soktu', 'Sözlük bu hamleyi ayakta alkışladı', '{p} kelimeyi cebinden çıkardı', 'Bu kelime dün gece çalışılmış'], big: ['{p} tahtayı ısıttı, dokunmayın', 'Bu puanla bakkaldan veresiye açılır', 'Rakipler hesap makinesini arıyor'], pass: ['{p} derin düşüncelere daldı, çıkamadı', 'Pas da bir kelimedir, üç harfli', '{p} harflerine küstü'], swap: ['{p} harfleriyle yollarını ayırdı', 'Eski harfler gider, yenisi gelir'], undo: ['{p} yeni bir dil icat etti ama tutmadı', 'Bu kelime yalnız {p} sözlüğünde var'], end: ['Torba bitti, laf bitmedi'] }
function joke(e) { var k = e.k == 'play' && e.s >= 30 ? 'big' : e.k, l = JOKES[k]; if (!board || !V.rules.joke || !l || e.k == 'play' && k != 'big' && e.q % 3) return; bub = l[e.q % l.length].replace('{p}', nm(e.p)); if (V.step == 'PLAY') table(); clearTimeout(joke.t); joke.t = setTimeout(function () { bub = ''; if (V && V.step == 'PLAY') table() }, 6500) }

// Olaylar: taş uçar, kelime parlar, puan yükselir
function el(cls, html, css, ms, box) { var d = document.createElement('div'); d.className = cls; d.innerHTML = html; d.style.cssText = css || ''; (box || $('fly')).appendChild(d); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, ms); return d }
function tf(d, x, y, r, s) { d.style.webkitTransform = d.style.transform = 'translate(' + x.toFixed(1) + 'px,' + y.toFixed(1) + 'px)' + (r ? ' rotate(' + r + 'deg)' : '') + (s != null && s != 1 ? ' scale(' + s.toFixed(3) + ')' : '') }
function box(e) { e = typeof e == 'string' ? $(e) : e; if (!e) return null; var r = e.getBoundingClientRect(); return r.width ? [r.left + r.width / 2, r.top + r.height / 2, r.width] : null }
function mineAt() { var p = V && !board && me(); return p && p.at >= 0 ? p.at : -2 }
function seatBox(p) { return p === mineAt() && $('rkz') ? box('rkz') : box('s' + p) }
function fly(html, a, b, ms, wait) { if (!a || !b) return; var s = b[2] * .92, d = el('fc', html, 'font-size:' + s + 'px;opacity:0', ms + wait + 60); tf(d, a[0] - s / 2, a[1] - s / 2, -40, 1.500); setTimeout(function () { d.style.opacity = 1; d.style.webkitTransition = '-webkit-transform ' + ms + 'ms cubic-bezier(.25,.75,.35,1)'; d.style.transition = 'transform ' + ms + 'ms cubic-bezier(.25,.75,.35,1)'; d.offsetWidth; tf(d, b[0] - s / 2, b[1] - s / 2, 0, 1) }, wait + 10) }
function banner(x, cls, ms) { el('bn ' + (cls || ''), '<div>' + x + '</div>', '', ms || 2200) }
function sparks(a, n, r0) { if (!a) return; if (weak) n = Math.ceil(n / 3); for (var i = 0; i < n; i++) (function (i) { var t = Math.random() * 6.300, r = (50 + Math.random() * 130) * (r0 || 1) * (board ? U / 14 : .7), d = el('sk', '', at(a[0], a[1]) + 'background:' + hue(i * 3) + ';transition:all .9s cubic-bezier(.1,.7,.3,1);-webkit-transition:all .9s cubic-bezier(.1,.7,.3,1)', 1050); setTimeout(function () { tf(d, Math.cos(t) * r, Math.sin(t) * r, 300, .2); d.style.opacity = 0 }, 20) })(i) }
function flash(ms) { el('fls', '', '', ms || 520, $('fx')) }
function shake() { var a = $('bd1'); if (!a || weak) return; a.classList.remove('shk'); a.offsetWidth; a.classList.add('shk') }
var NT = [523, 587, 659, 784, 880, 1047, 1175, 1319, 1568, 1760, 2093, 2349, 2637, 2794, 3136]
function stage(e, from, mine) {
  var v = board || own ? 1 : e.p === mineAt() ? .8 : .2, n, i, a = from || seatBox(e.p); joke(e)
  switch (e.k) {
    case 'play':
      n = e.puts.length / 3; if (!mine) for (i = 0; i < n; i++) (function (i) { fly(Tema.tile(L(e.puts[i * 3 + 2]), val(e.puts[i * 3 + 1], e.puts[i * 3 + 2]), 'nw'), a, cbox(e.puts[i * 3]), 420, i * 130); clack(v, .4 + i * .13) })(i)
      setTimeout(function () { shine(e, v) }, mine ? 120 : n * 130 + 520); break
    case 'undo': snd('bad', v); talk('k_hakli', .5, true); banner('İtiraz haklı: ' + e.w.join(', ') + ' yok', 'bad'); shake(); if (e.p === mineAt()) pulse(); break
    case 'fine': snd('bad', v); talk('k_bosa', .5, true); banner(nm(e.p) + ' boşuna itiraz etti, −' + e.n, 'bad'); break
    case 'swap': snd('swap', v); if (board) for (i = 0; i < Math.min(e.n, 7); i++) fly(Tema.back(), a, box(qs('.bag')), 480, i * 80); else if (e.p !== mineAt()) toast(seat(e.p).name + ' ' + e.n + ' taş değiştirdi'); break
    case 'pass': tune([440, 330], .12, .18, .12 * v); talk('k_pas', .3); if (board) banner(e.late ? nm(e.p) + ': süre doldu' : nm(e.p) + ' pas geçti'); else if (e.p !== mineAt() || e.late) toast((e.p === mineAt() ? 'Süren doldu' : seat(e.p).name + ' pas geçti')); break
    case 'end': break
  }
}
/** Kelimenin harfleri sırayla parlar, her harfte ses bir basamak yükselir; sonra puanı çıkar. */
function shine(e, v) {
  var g = V && V.step != 'LOBBY' && $('wv'), t = 0, big = e.s >= 40 || e.seven, wv = $('wv'); if (!g) return after()
  e.cells.forEach(function (cl, j) {
    cl.forEach(function (c, i) { var d = t + i * .07; el('gl', '', cs(c) + '-webkit-animation-delay:' + d + 's;animation-delay:' + d + 's', 1000 + d * 1000, wv); if (j == 0) tone(NT[Math.min(i, 14)] / 2, d, .22, .11 * v, 'triangle') })
    var m = cl[cl.length - 1], d = t + cl.length * .07; el('bb', '+' + e.n[j], cs(m) + '-webkit-animation-delay:' + d + 's;animation-delay:' + d + 's', 1700 + d * 1000, wv); t += cl.length * .07 + .12
  })
  setTimeout(function () {
    if (!V || !V.g) return; var a = seatBox(e.p); snd('good', v * .7); if (a) { el('up1', '+' + e.s, at(Math.max(60, Math.min(vw() - 60, a[0])), a[1]), 1700); if (board) sparks(a, 10, .6) }
    if (e.g) { banner('Sürpriz! +' + e.g, 'gold1'); sparks(cbox(e.puts[0]), 24) } if (e.x > 0 && EN) el('up1 lvl', 'Seviye +' + e.x, at(vw() / 2, vh() * .3), 1800)
    if (e.seven) { flash(700); shake(); snd('seven', v); talk('t_bildi2', .5, true); banner("7'DE 7!<small>yedi taş birden, +50</small>", 'xl', 2800); if (!weak) confetti1(); e.puts.forEach(function (x, i) { if (i % 3 == 0) sparks(cbox(x), 9) }) }
    else if (big) { shake(); talk('t_bildi2', .4); banner(['Muhteşem!', 'Şahane!', 'Usta işi!'][e.q % 3] + ' +' + e.s, 'gold1'); e.cells[0].forEach(function (c, i) { if (i % 2 == 0) sparks(cbox(c), 7) }) }
    after()
  }, t * 1000 + 100)
  function after() { if (board && V && V.rules.say || own && V && V.rules.say) setTimeout(function () { speak(e.w[0]) }, 500) }
}
function confetti1() { var h = '', i; for (i = 0; i < 50; i++) h += '<i style="left:' + Math.random() * 100 + '%;background:' + hue(i) + ';-webkit-animation:fall ' + (1.800 + Math.random() * 1.600) + 's linear both;animation:fall ' + (1.800 + Math.random() * 1.600) + 's linear both"></i>'; el('cnf', h, '', 3600, $('fx')) }

// Mini test ve sonuç, televizyonda
function quizTv() {
  frame('qz', '<div class="qz"><div id="q0"></div></div>'); var h = '', l = V.quiz || []
  l.forEach(function (q) { var p = V.players.filter(function (x) { return x.id == q.id })[0], d = '', i; if (!p) return; for (i = 0; i < q.of; i++) d += '<i class="' + (i < q.n ? 'on' : '') + '"></i>'; h += '<div class="qp pn">' + av(p) + '<b class="grow cut">' + esc(p.name) + '</b><span class="dts">' + d + '</span><u class="ac">' + (q.n == q.of ? q.good + ' doğru' : '') + '</u></div>' })
  put('q0', '<div class="mid">' + logo() + '<h1>Mini test</h1><p class="dim">Bu oyunda çıkan kelimeler soruluyor. Cevaplar telefonlarda, doğru başına 5 puan.</p></div><div class="qps' + (l.length > 4 ? ' two' : '') + '">' + h + '</div><div class="mid tmr"><b id="tm" class="ac"></b> ' + btn('finish', 'Testi bitir', 's') + '</div>')
}
function stats() { var s = V.sum, h = ''; function c(t, x, y) { h += '<div class="sc0 pn"><small class="dim">' + t + '</small><b>' + x + '</b><small class="ac">' + (y || '') + '</small></div>' } if (s.best) c('En iyi hamle', s.best.w + ' ' + s.best.s, nm(s.best.p) + (s.record ? ', yeni rekor!' : '')); if (s.long) c('En uzun kelime', s.long.w, nm(s.long.p)); c('Hamle', s.moves, s.sevens ? s.sevens + " kez 7'de 7" : ''); return h }
function order() { return sts().slice().sort(function (a, b) { return a.rank - b.rank || a.at - b.at }) }
function gainTxt(p) { return [p.rest ? (p.rest > 0 ? '+' : '−') + Math.abs(p.rest) + ' taş' : '', p.gain ? '+' + p.gain + ' test' : ''].filter(function (x) { return x }).join(', ') }
function overTv() {
  frame('ovr', '<div class="ovr"><div class="ol"><h1 id="oh"></h1><div class="pod" id="pod"></div><div class="rst" id="rs"></div><div class="mid" id="ct"></div></div><div class="or"><div id="ss1"></div><div id="wl"></div></div></div>')
  var l = order(), i, h = '', r = '', o = l.length > 2 ? [1, 0, 2] : [1, 0], w = V.sum.words, x = '', max = small() ? 40 : 11
  for (i = 0; i < o.length; i++) { var p = l[o[i]]; if (p) h += '<div class="pc p' + (o[i] + 1) + '">' + pic(p) + '<div class="nm cut">' + esc(p.name) + '</div>' + medal(Math.min(p.rank, 3) - 1) + '<div class="bx"><b>' + sg(p.score) + '</b><small>' + (gainTxt(p) || 'puan') + '</small></div></div>' }
  for (i = 3; i < l.length; i++) r += '<div class="rs"><div><span class="k">' + l[i].rank + '</span>' + pic(l[i]) + ' &nbsp;<span class="grow cut">' + esc(l[i].name) + '</span><b class="ac">' + sg(l[i].score) + '</b></div></div>'
  put('oh', l[0] && (l[1] && l[1].rank == 1 ? 'Berabere!' : esc(l[0].name) + ' kazandı!')); put('pod', h); put('rs', r); put('ct', btn('again', 'Yeni oyun', 'p') + (N ? ' &nbsp;' + btn('exit', 'Oyun seçimi', '') : '')); put('ss1', stats())
  for (i = 0; i < w.length && i < max; i++) x += '<div class="wl1">' + lev(w[i].l) + '<b>' + w[i].w + '</b><span class="cut">' + esc(w[i].m) + '</span></div>'; put('wl', x ? '<div class="pn wlb"><h3>' + (EN ? 'Bu oyunda öğrendikleriniz' : 'Bu oyunun kelimeleri') + '</h3>' + x + '</div>' : '')
}

// Telefon. pl[hücre] = {t taş, l harf}; ord = ıstakadaki taşlar (tahtaya konanın yeri -1)
var pl = {}, ord = [], sel = -1, cur = null, swp = null, seq = 0, wasTurn = false, G = null, els = {}, zm = 1, zx = .5, zy = .5, D = null, shapeKey = '', lastExam = '', shownWas = 0
// azm: taş sürüklenirken kendiliğinden yakınlaştı, hamleden sonra geri açılır. noz: bu turda kendiliğinden yakınlaşma yok. hv: parmağın altındaki taşın düşeceği kare
var azm = false, noz = false, hv = null, okw = false
function act(a) { send({ t: 'act', a: a }) }
function isB(t) { return t >= 98 }
function face1(t) { if (isB(t)) return Tema.tile('', 0); var i = V.hand.indexOf(t), l = V.tiles[i]; return Tema.tile(L(l), V.abc.v[l]) }
function flat() { var a = [], c; for (c in pl) a.push(+c, pl[c].t, pl[c].l); return a }
function phone() {
  var p = me(), v = V, b, boss = v.boss == v.me; if (!p) return; document.body.classList.remove('mine')
  if (v.step == 'PLAY' && p.at >= 0) return play(p)
  els = {}; $('hl') && ($('hl').innerHTML = ''); wasTurn = false; D = null
  frame('ph', '<div class="ph"><div class="hd row" id="hd1"></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  var s = p.at >= 0 && v.g ? seat(p.at) : null; put('hd1', face(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (s ? '<b class="ac">' + sg(s.score) + ' puan</b>' : ''))
  if (v.step == 'QUIZ' && v.exam) return exam()
  b = '<div class="res">'
  if (v.step == 'LOBBY') b += logo() + '<h1 style="margin-top:.6em">Hazırsın!</h1><p class="dim" style="margin:.5em 0 1em">Taşların bu ekranda açılacak, kimse görmez.</p>' + (EN ? '<h3>İngilizce seviyen</h3>' + levels(v.level) + bookBtn() : '') + (boss ? btn('start', v.blocked || 'Oyunu başlat', v.blocked ? 'w' : 'p w') : '<p style="margin-top:.8em">Oyunun başlaması bekleniyor</p>') + '<div style="margin-top:.7em">' + btn('how', 'Nasıl oynanır', 's') + ' ' + btn('leave', 'Ayrıl', 's') + '</div>'
  else if (v.step == 'QUIZ') b += '<h1>Mini test</h1><p class="dim" style="margin:.6em 0 1em">Arkadaşların soruları cevaplıyor, sonuç birazdan.</p>'
  else if (v.step == 'PLAY') b += '<h1>İzliyorsun</h1><p class="dim" style="margin:.6em 0 1em">Masa dolu. Bir yer boşalınca sonraki oyunda oturursun.</p>' + btn('leave', 'Ayrıl', 's')
  else {
    b += (s && s.rank < 4 ? medal(s.rank - 1).replace('md', 'mk') : '') + '<h1>' + (!s ? 'Oyun bitti' : s.rank == 1 ? 'Kazandın!' : s.rank + '. oldun') + '</h1>' + (s ? '<div class="pt">' + sg(s.score) + ' puan</div>' + (gainTxt(s) ? '<p class="dim">' + gainTxt(s) + '</p>' : '') : '')
    if (own) b += '<div class="ls1">' + order().map(function (q) { return '<div class="row' + (s && q.at == s.at ? ' me1' : '') + '"><i>' + q.rank + '</i>' + pic(q) + '<b class="grow cut">' + esc(q.name) + '</b><span>' + sg(q.score) + '</span></div>' }).join('') + '</div>'
    var gr = v.graded; if (gr) b += '<div class="card grd"><b>Mini test: ' + gr.good + ' / ' + gr.of + ' doğru</b>' + (gr.miss.length ? '<p class="dim sm">Defterine giren kelimeler, sonraki oyunda ipucu olarak döner:</p>' + words(gr.miss) : '<p class="dim sm">Hepsini bildin!</p>') + '</div>'
    b += '<div style="height:.6em"></div>' + (boss ? btn('again', 'Yeni oyun', 'p w') : '') + (v.sum.words.length ? btn('wlist', 'Oyunun kelimeleri (' + v.sum.words.length + ')', 'w') : '') + (own && N ? btn('exit', 'Oyun seçimi', 'w') : '') + btn('leave', 'Ayrıl', 's')
  }
  put('bd', b + '</div>')
}
function words(l) { return '<div class="wds">' + l.map(function (x) { return '<div class="wl1">' + lev(x.l) + '<b>' + esc(x.w) + '</b><span>' + esc(x.m || '') + '</span>' + (EN && canSpeak() ? '<button class="sayb" data-a="say" data-v="' + esc(x.w) + '">' + ico('say') + '</button>' : '') + '</div>' }).join('') + '</div>' }
function bookBtn() { var b = V.book; return b.miss.length || b.known ? btn('book', 'Kelime defterin: ' + b.known + ' öğrendin, ' + b.miss.length + ' çalışılacak', 's w') : '' }
/** Mini test: cevap verilince doğrusu kısa süre görünür, sonra sıradaki soru gelir. */
function exam() {
  var e = V.exam, k = V.id + '/' + e.i, show = e.was && shownWas != k && (lastExam && lastExam != k || shownWas == k + '+'), q, h = '', i
  if (show && shownWas != k + '+') { shownWas = k + '+'; var ok = e.was.right == e.was.v; if (ok) { tune([784, 1047], .09, .2); tick1() } else { snd('bad', .5); pulse() } clearTimeout(exam.t); exam.t = setTimeout(function () { shownWas = k; if (V && V.step == 'QUIZ') draw() }, ok ? 1500 : 3000) }
  lastExam = k; q = show ? e.was : e.q
  if (!q) { put('bd', '<div class="res"><h1>' + e.good + ' / ' + e.of + ' doğru</h1><p class="dim" style="margin-top:.6em">Ötekiler bitirince sonuç açılacak.</p></div>'); return }
  for (i = 0; i < q.o.length; i++) h += '<button class="qo' + (show ? i == q.right ? ' ok' : i == q.v ? ' no' : ' dimm' : '') + '" ' + (show ? 'disabled' : 'data-a="ans" data-v="' + i + '"') + '>' + esc(q.k == 0 ? q.o[i] : q.o[i].toLowerCase()) + '</button>'
  var t = q.k == 0 ? '<small class="dim">' + (EN ? 'Türkçesi ne?' : 'Anlamı ne?') + '</small><h1>' + esc(q.w) + '</h1>' + (EN ? '<p>' + (q.s ? '<b>' + esc(q.s) + '</b> ' : '') + (canSpeak() ? '<button class="sayb" data-a="say" data-v="' + esc(q.w) + '">' + ico('say') + '</button>' : '') + '</p>' : '') : q.k == 1 ? '<small class="dim">İngilizcesi hangisi?</small><h1 class="sm1">' + esc(q.m) + '</h1>' : '<small class="dim">Boşluğa hangisi gelir?</small><h1 class="sm1">' + esc(q.x) + '</h1><p class="dim">' + esc(q.y || '') + '</p>'
  put('bd', '<div class="exm"><div class="row"><b class="grow">' + (show ? e.i : e.i + 1) + ' / ' + e.of + '</b><b class="ac" id="tm"></b></div><div class="qq">' + t + (show && EN ? '<p class="ac" style="font-weight:700">' + esc(q.w) + ': ' + esc(q.m) + '</p>' : '') + '</div><div class="qos">' + h + '</div></div>')
}

/** Oyun ekranının ölçüleri. Dikeyde tahta ortada, yatayda soldadır. */
function geo() {
  var w = vw(), h = vh(), wide = w > h * 1.120, e = parseFloat(document.documentElement.style.fontSize), d = $('sa'), o = { wide: wide, e: e }, x, y
  if (!d) { d = document.createElement('div'); d.id = 'sa'; d.style.cssText = 'position:absolute;visibility:hidden;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)'; document.body.appendChild(d) } var c = window.getComputedStyle(d), T = 5 + (parseFloat(c.paddingTop) || 0), R = w - 6 - (parseFloat(c.paddingRight) || 0), B = h - 7 - (parseFloat(c.paddingBottom) || 0), l = 6 + (parseFloat(c.paddingLeft) || 0)
  var hd = 2.500 * e, ss = 2.100 * e, ac1 = 2.900 * e, ac2 = 3.200 * e, inf = 3.500 * e, bs, rk
  if (!wide) {
    rk = Math.min((R - l - 14) / 7.350, 60); bs = Math.min(R - l, B - T - hd - ss - inf - rk * 1.300 - ac1 - ac2 - 22); y = T; o.hd = [l, y, R - l, hd]; y += hd + 3; o.ss = [l, y, R - l, ss]; y += ss + 4; var fr = B - y - bs - inf - rk * 1.300 - ac1 - ac2 - 14, gp = Math.max(0, Math.min(fr / 4, 14)); if (fr > 60) { inf += Math.min(fr - 40, 3 * e) } y += gp; o.bd = [l + (R - l - bs) / 2, y, bs, bs]; y += bs + 5; o.inf = [l, y, R - l, inf]
    o.ac2 = [l, B - ac2, R - l, ac2]; o.ac1 = [l, B - ac2 - ac1 - 3, R - l, ac1]; o.rk = [l, B - ac2 - ac1 - 8 - rk * 1.300, R - l, rk * 1.300]; if (o.inf[1] + inf > o.rk[1] - 3) o.inf[3] = o.rk[1] - 3 - o.inf[1]
  } else {
    bs = Math.min(B - T, (R - l) * .56); o.bd = [l, T + (B - T - bs) / 2, bs, bs]; x = l + bs + 10; var W1 = R - x; rk = Math.min((W1 - 12) / 7.350, 56, h * .15); o.hd = [x, T, W1, hd]; o.ss = [x, T + hd + 3, W1, ss]; o.ac2 = [x, B - ac2, W1, ac2]; o.ac1 = [x, B - ac2 - ac1 - 3, W1, ac1]; o.rk = [x, B - ac2 - ac1 - 7 - rk * 1.300, W1, rk * 1.300]; o.inf = [x, o.ss[1] + ss + 4, W1, o.rk[1] - o.ss[1] - ss - 8]
  }
  o.tw = rk; o.gap = (o.rk[2] - 7 * rk) / 8; return o
}
function box2(id, q) { var s = $(id).style; s.left = q[0].toFixed(1) + 'px'; s.top = q[1].toFixed(1) + 'px'; s.width = q[2].toFixed(1) + 'px'; s.height = q[3].toFixed(1) + 'px' }
function play(p) {
  if (frame('hand', '<div class="ply"><div id="hd"></div><div id="ss"></div><div id="vp">' + bdHtml() + '</div><button id="zb" data-a="zoom"></button><div id="inf"></div><div id="rkz" class="rkb"></div><div id="ac1"></div><div id="ac2"></div><div id="hl"></div></div>')) { els = {}; bind() }
  var g = V.g, my = V.turn && !V.paused, s = seat(p.at), t, h, i; V.turn1 = V.turn
  G = geo();[['hd', G.hd], ['ss', G.ss], ['vp', G.bd], ['inf', G.inf], ['rkz', G.rk], ['ac1', G.ac1], ['ac2', G.ac2]].forEach(function (x) { box2(x[0], x[1]) }); box2('zb', [G.bd[0] + G.bd[2] - 2.500 * G.e, G.bd[1] + G.bd[3] - 2.500 * G.e, 2.300 * G.e, 2.300 * G.e]); put('zb', ico(zm > 1 ? 'fit' : 'zoom'))
  sync(); if (!V.turn) swp = null; layBoard()
  document.body.classList[my ? 'add' : 'remove']('mine')
  t = V.paused ? V.held ? 'Durdu' : 'Masa bekleniyor' : V.vote ? 'Oylama' : V.check ? 'İtiraz?' : g.over ? 'Bitti' : my ? 'Sıra sende' : 'Sıra: ' + nm(g.cur)
  put('hd', face(p) + '<div class="nme"><b class="cut">' + esc(p.name) + (EN ? ' ' + lev(V.level + 1) : '') + '</b><small class="ac">' + sg(s.score) + ' puan</small></div><button class="tbb pn" data-a="board1">' + ico('board') + '<b>Tahta</b></button><div class="tu' + (my ? ' hot1' : ' pn') + '">' + t + '<span id="tm"></span></div>')
  h = sts().map(function (q) { return '<div class="cp pn' + (!g.over && g.cur == q.at ? ' on2' : '') + (q.on ? '' : ' off') + '" id="s' + q.at + '">' + pic(q) + '<b class="cut">' + (q.at == p.at && !V.teams ? 'Sen' : esc(q.name)) + '</b><u class="ac">' + sg(q.score) + '</u></div>' }).join('') + (own && V.url && bots() ? '<button class="cp cl0" data-a="invite">' + ico('plus') + 'Çağır</button>' : '') + '<div class="cp pn bg0">' + BAG + '<u>' + g.bag + '</u></div>'; $('ss').className = sts().length + (own && V.url && bots() ? 1 : 0) > 3 && !G.wide ? 'slm' : ''; put('ss', h)
  info(); acts(); hand(); preview()
  if (my && !wasTurn) { snd('turn', .9); pulse(); flash(); clearTimeout(play.t); play.t = setTimeout(function () { if (V && V.turn && !V.paused && V.step == 'PLAY') sample('k_sira', 1) }, 15000) } wasTurn = my
  if (my && G.k < 34 && zm == 1 && !store.get('zt')) { store.set('zt', 1); toast('İki parmakla tahtayı büyüt') }
  if (V.vote || V.check) { if (!play.v) { play.v = true; if (V.vote ? V.vote.p !== p.at : V.check.p !== p.at) { tone(700, 0, .12); tone(520, .13, .16); tick1() } } } else play.v = false
}
function layBoard() { var pad = G.bd[2] * .016, c = (G.bd[2] - 2 * pad) / 15 * zm, bs = c * 15, W1 = G.bd[2] - 2 * pad, ox = -(bs - W1) * zx, oy = -(bs - W1) * zy; $('bd1').style.padding = pad.toFixed(1) + 'px'; G.pad = pad; G.c = c; G.ox = G.bd[0] + pad + ox; G.oy = G.bd[1] + pad + oy; drawBoard(c); var s = $('bi').style; s.marginLeft = ox.toFixed(1) + 'px'; s.marginTop = oy.toFixed(1) + 'px'; s.webkitTransform = s.transform = ''; G.mx = ox; G.my = oy; $('vp').className = zm > 1 ? 'zz' : ''; G.k = c }
function lim(x, a, b) { return Math.max(a, Math.min(b, x)) }
/** Tahtanın (cx, cy) noktası, kare cinsinden, ekranın (px, py) noktasında kalacak biçimde z kat yakınlaşır. */
function view1(z, cx, cy, px, py) { zm = z = lim(z, 1, 3); var W1 = G.bd[2] - 2 * G.pad, k = W1 / 15 * z, o = k * 15 - W1; zx = o > 1 ? lim((cx * k - px + G.bd[0] + G.pad) / o, 0, 1) : .5; zy = o > 1 ? lim((cy * k - py + G.bd[1] + G.pad) / o, 0, 1) : .5 }
/** Parmak hareket ederken tahta yeniden dizilmez, yalnız büyütülüp kaydırılır; parmak kalkınca commit() keskin hâlini çizer. */
function live() {
  if (live.w) return; live.w = true; (window.requestAnimationFrame || setTimeout)(function () {
    live.w = false; if (!G || !$('bi') || !$('hl') || App.tab) return; var W1 = G.bd[2] - 2 * G.pad, k = W1 / 15 * zm, o = k * 15 - W1, s = $('bi').style; G.k = k; G.ox = G.bd[0] + G.pad - o * zx; G.oy = G.bd[1] + G.pad - o * zy
    s.webkitTransformOrigin = s.transformOrigin = '0 0'; s.webkitTransform = s.transform = 'translate(' + (-o * zx - G.mx).toFixed(1) + 'px,' + (-o * zy - G.my).toFixed(1) + 'px) scale(' + (k / cell).toFixed(4) + ')'
    $('hl').className = 'lv'; hand(); preview()
  })
}
function commit() { if (!$('hl')) return; if (zm < 1.080) zm = 1; $('hl').className = ''; put('zb', ico(zm > 1 ? 'fit' : 'zoom')); layBoard(); hand(); preview() }
function zoomTo(z, px, py) {
  var a = zm, cx = (px - G.ox) / G.k, cy = (py - G.oy) / G.k, t0 = Date.now(), id = zoomTo.id = (zoomTo.id || 0) + 1
  ;(function f() { if (id != zoomTo.id || !$('hl')) return; var t = Math.min(1, (Date.now() - t0) / 220), e = 1 - Math.pow(1 - t, 3); view1(a + (z - a) * e, cx, cy, px, py); if (t < 1) { live(); (window.requestAnimationFrame || setTimeout)(f) } else commit() })()
}
/** Eldeki taşları sunucudan gelenle eşitler; tahtaya dizilenler yerinde kalır. */
function sync() {
  var i, m = {}, c, b = {}, k = V.id; if (ord.k != k) { ord = []; try { var s = JSON.parse(store.get('rack')); if (s && s.k == k) ord = s.o } catch (e) { } ord.k = k; pl = {} }
  V.hand.forEach(function (t) { m[t] = 1 }); for (i = 0; i < V.g.board.length; i += 3) b[V.g.board[i]] = 1
  for (c in pl) if (!m[pl[c].t] || b[c]) delete pl[c]; var used = {}; for (c in pl) used[pl[c].t] = 1
  for (i = 0; i < 7; i++) if (ord[i] == null || !m[ord[i]]) ord[i] = -1; else delete m[ord[i]]
  for (i in m) { var j = ord.indexOf(-1); if (j >= 0) ord[j] = +i } ord.length = 7; if (cur && (b[cur.c] || !V.hand.length)) cur = null
  if (sel >= 0 && V.hand.indexOf(sel) < 0) sel = -1; keep()
}
function keep() { store.set('rack', JSON.stringify({ k: V.id, o: ord })) }
function onBoard(t) { for (var c in pl) if (pl[c].t === t) return +c; return -1 }
function spot(i) { return [G.rk[0] + G.gap + i * (G.tw + G.gap), G.rk[1] + G.tw * .13, 1] }
function cspot(c) { var k = G.k * .92 / G.tw; return [G.ox + (c % 15) * G.k + G.k * .04, G.oy + Math.floor(c / 15) * G.k + G.k * .04, k] }
/** Taşlar tek katmanda durur, yer değiştirirken kayar. */
function hand() {
  var hl = $('hl'), seen = {}, i, t, d, q, c; for (i in els) seen[i] = 1
  for (i = 0; i < 7; i++) {
    t = ord[i]; if (t < 0) continue; delete seen[t]; d = els[t]; c = onBoard(t); q = c >= 0 ? cspot(c) : spot(i)
    var html = c >= 0 ? Tema.tile(L(pl[c].l), val(t, pl[c].l), 'dr') : face1(t)
    if (!d) { d = els[t] = document.createElement('div'); d.className = 'ht'; d.setAttribute('data-id', t); hl.appendChild(d); var b = box(qs('.bg0')); if (b && V.g.last) { tf(d, b[0], b[1], 0, .3); d.offsetWidth } }
    if (d.h != html) { d.innerHTML = html; d.h = html } d.style.fontSize = G.tw.toFixed(1) + 'px'; if (!D || !D.on || D.id !== t) { tf(d, q[0], q[1], 0, q[2]); d.style.zIndex = c >= 0 ? 3 : 4 }
    var hid = c >= 0 && zm > 1 && (q[0] < G.bd[0] - 2 || q[1] < G.bd[1] - 2 || q[0] + G.k * .9 > G.bd[0] + G.bd[2] + 2 || q[1] + G.k * .9 > G.bd[1] + G.bd[3] + 2); d.style.visibility = hid ? 'hidden' : ''
    cls(d, 'sl1', sel === t || swp && swp.indexOf(t) >= 0); cls(d, 'db', !!swp && swp.indexOf(t) < 0); cls(d, 'ok1', c >= 0 && okw === 1); cls(d, 'bad1', c >= 0 && okw === -1)
  }
  for (i in seen) { if (els[i].parentNode) hl.removeChild(els[i]); delete els[i] }
}
function cls(d, c, on) { d.classList[on ? 'add' : 'remove'](c) }
function redraw() { if (V && V.step == 'PLAY' && $('hl') && me() && me().at >= 0) play(me()) }
/** Dizilen kelime geçerliyse taşların çevresi yeşil, sözlükte yoksa kırmızı olur. */
function rate() { var o = !pv || pv.err || !pv.w || !pv.w.length || pv.w.some(function (w) { return w.ok == null }) ? 0 : pv.w.every(function (w) { return w.ok }) ? 1 : -1; if (o == 1 && okw !== 1) { tone(988, 0, .08, .08); tone(1319, .07, .12, .08) } okw = o; if ($('hl')) hand() }
/** Taş henüz bırakılmadan, düşeceği karedeki puan sorulur. */
function hover(c) {
  var t = D.id, o = onBoard(t), l = o >= 0 ? pl[o].l : V.tiles[V.hand.indexOf(t)], a = [], k; if (isB(t) && o < 0) return; hv = { c: c, t: t }; D.hv = true
  for (k in pl) if (pl[k].t !== t) a.push(+k, pl[k].t, pl[k].l); a.push(c, t, l); seq++; send({ t: 'dr', k: seq, p: a })
}
/** Diziliş değişti: puanı sunucuya sorulur, ötekiler yerleri görür. */
function changed() { seq++; pv = null; hv = null; okw = 0; send({ t: 'dr', k: seq, p: flat() }); redraw() }

function info() {
  var h, t = V.tip, a = me().at, v = V.vote, c = V.check, n = Object.keys(pl).length || (hv ? 1 : 0), l = V.g.last
  if (v && v.p !== a) h = '<div class="grow"><b>' + esc(v.who) + ': ' + v.w.join(', ') + '</b><small>Sözlükte yok, kabul ediyor musun?</small></div>'
  else if (v) h = '<div class="grow"><b>Masa oyluyor: ' + v.w.join(', ') + '</b><small>' + v.yes.length + ' evet, ' + v.no.length + ' hayır</small></div>'
  else if (c && c.p !== a) h = '<div class="grow"><b>' + nm(c.p) + ': ' + c.w.join(', ') + '</b><small>Kelime yoksa itiraz et. Boşa çıkarsa −10 puan.</small></div>'
  else if (c) h = '<div class="grow"><b>' + c.w.join(', ') + '</b><small>İtiraz süresi bekleniyor</small></div>'
  else if (swp) h = '<div class="grow"><b>Değişecek taşlara dokun</b><small>Sıran rakibe geçer</small></div>'
  else if (n && pv) h = pv.err ? '<div class="grow"><b class="warn">' + esc(pv.err) + '</b><small>' + (V.turn ? 'Taşı geri almak için üstüne dokun' : 'Sıran gelene kadar deneyebilirsin') + '</small></div>' : '<div class="grow pvw">' + pv.w.map(function (w) { return '<span class="' + (w.ok === false ? 'bad' : '') + '">' + w.w + ' <u>' + (w.ok === false ? 'yok' : w.s) + '</u></span>' }).join('') + (pv.seven ? "<span>7'de 7 <u>50</u></span>" : '') + (pv.x ? '<span>' + (EN ? 'Seviye' : 'Sürpriz') + ' <u>' + pv.x + '</u></span>' : '') + '</div>'
  else if (n) h = '<div class="grow dim">Hesaplanıyor</div>'
  else if (t && V.turn) h = '<div class="grow"><b>' + (t.w ? t.w + ', ' + t.s + ' puan' : t.n + ' harfli' + (t.a ? ', ' + t.a + ' ile başlıyor' : '') + ', ' + t.s + ' puan') + (t.back ? ' <i class="nb">defterinden</i>' : '') + ' ' + (EN ? lev(t.l) : '') + '</b><small>' + esc(t.m || '') + '</small></div>' + (t.p ? btn('place', 'Yerleştir', '') : '')
  else if (l) { var k = V.g.cards.filter(function (x) { return x.w == l.w[0] })[0]; h = '<div class="grow" data-a="last"><b>' + (l.p === a && !V.teams ? 'Sen' : nm(l.p)) + ': ' + l.w[0] + ' <span class="ac">+' + l.s + '</span>' + (k && EN ? ' ' + lev(k.l) : '') + '</b><small>' + (k ? (EN && k.s ? k.s + ' · ' : '') + esc(k.m) : '') + '</small></div>' }
  else h = '<div class="grow"><b>' + (V.turn ? 'İlk kelime yıldızdan geçer' : 'Rakibin ilk kelimeyi kuruyor') + '</b><small>Taşı sürükle ya da kareye dokunup taşlara dokun</small></div>'
  $('inf').className = 'pn' + (v || c ? ' hotp' : t && V.turn && !n ? ' tipp' : ''); put('inf', h)
}
function acts() {
  var a = me().at, n = Object.keys(pl).length, my = V.turn && !V.paused, v = V.vote, c = V.check, bad = pv && pv.w && pv.w.some(function (w) { return w.ok === false }), h, t = V.tip, cost = V.help ? 0 : V.cost[t ? Math.min(t.step, 2) : 0]
  function ib(k, i, x, off, y) { return '<button class="ib pn' + (off ? ' offb' : '') + '" data-a="' + k + '">' + ico(i) + '<b>' + x + (y ? ' <u>' + y + '</u>' : '') + '</b></button>' }
  put('ac1', ib('mix', 'mix', 'Karıştır') + ib('swap', 'swap', 'Değiştir', !my || !V.swap) + ib('pass', 'pass', 'Pas', !my) + ib('hint', 'hint', 'İpucu', !my || t && t.step > 2, cost ? '−' + cost : '') + ib('dict', 'book', 'Sözlük'))
  if (v && v.p !== a) h = btn('no', 'Hayır', V.vote.no.indexOf(V.me) >= 0 ? 'brd1' : '') + btn('yes', 'Evet, kabul', 'p')
  else if (c && c.p !== a) h = c.ok.indexOf(V.me) >= 0 ? '<div class="btn w wt">Ötekiler bekleniyor</div>' : btn('dispute', 'İtiraz et', 'bad') + btn('okay', 'Tamam', 'p')
  else if (swp) h = btn('swno', 'Vazgeç', '') + btn('swok', swp.length ? swp.length + ' taşı değiştir' : 'Taş seç', swp.length ? 'p' : '')
  else h = '<button class="btn bk0' + (n ? '' : ' offb') + '" data-a="recall">' + ico('back') + '</button>' + (bad && my ? btn('ask1', humans() > 1 ? 'Masaya sor' : 'Yine de kabul et', 'hot1') : '<button class="btn grow' + (my && n && pv && !pv.err ? ' p' : ' offb') + '" data-a="go">' + (pv && !pv.err && n ? 'Oyna, +' + (pv.s + pv.x) : my ? 'Oyna' : 'Sıranı bekle') + '</button>')
  put('ac2', h)
}
/** Tahtadaki son taşın köşesinde canlı puan. */
function preview() { var o = qs('.pvs'); if (o) o.parentNode.removeChild(o); if (!pv || pv.err || !hv && !Object.keys(pl).length) return; var m = 0, c; for (c in pl) if (!hv || pl[c].t !== hv.t) m = Math.max(m, +c); if (hv) m = Math.max(m, hv.c); var q = cspot(m), d = document.createElement('div'); d.className = 'pvs hot1' + (pv.w.some(function (w) { return w.ok === false }) ? ' bad' : ''); d.innerHTML = pv.s + pv.x; d.style.cssText = at(lim(q[0] + G.k * .75, G.bd[0], G.bd[0] + G.bd[2] - 34), lim(q[1] - 9, G.bd[1], G.bd[1] + G.bd[3] - 24)); $('hl').appendChild(d) }

function free(c) { return c >= 0 && c < 225 && !pl[c] && !taken(c) }
function taken(c) { for (var i = 0; i < V.g.board.length; i += 3) if (V.g.board[i] === c) return true; return false }
function lay(t, c) {
  var o = onBoard(t), l = o >= 0 ? pl[o].l : -1; if (o >= 0) delete pl[o]; var i = V.hand.indexOf(t); sel = -1; clack(.7); tick1()
  if (isB(t) && l < 0) { pl[c] = { t: t, l: 0 }; redraw(); return pick(c) } pl[c] = { t: t, l: isB(t) ? l : V.tiles[i] }; changed()
}
/** Boş taşın harfi seçilir. */
function pick(c) { var h = '', i; for (i = 0; i < V.abc.l.length; i++) h += '<button class="lp" data-a="letter" data-v="' + c + ':' + i + '">' + Tema.tile(L(i), 0) + '</button>'; box0('Boş taş hangi harf olsun?', '', '<div class="lps">' + h + '</div>'); sheet = 'pick:' + c }
function step1(c, d) { do { if (d == 1) { if (c % 15 == 14) return -1; c++ } else { c += 15; if (c > 224) return -1 } } while (taken(c) || pl[c]); return c }
/** Tahtadaki taşa dokununca içinden geçen kelimelerin kartı açılır. */
function wordsAt(c) { var b = {}, i, l = [], g = V.g.board; for (i = 0; i < g.length; i += 3) b[g[i]] = L(g[i + 2]); [1, 15].forEach(function (d) { var a = c, s = ''; while ((d == 1 ? a % 15 > 0 : a >= 15) && b[a - d]) a -= d; for (; b[a]; a += d) { s += b[a]; if (d == 1 && a % 15 == 14 || a + d > 224) break } if (s.length > 1) l.push(s) }); return l }
var others = []
function cardBox(m) {
  var k = m.card, o = others.filter(function (x) { return x != m.w }), st = m.ok === true ? '<p class="okk">Geçerli kelime</p>' : m.ok === false ? '<p class="warn">Sözlükte yok</p>' : m.look ? '<p class="dim">İtirazlı oyunda sözlük oyun bitene kadar kapalı.</p>' : ''
  box0('', '', '<div class="wc2">' + word(m.w, fit(m.w)) + (m.look ? st : '') + (m.look && m.ok == null ? '' : k ? body(k, true) : '<p class="dim">Bu kelimenin kartı yok.</p>') + '</div>' + (o.length && !m.look ? btn('card', o[0], 's', 'data-v="' + o[0] + '"') : '') + (m.look ? btn('dict', 'Başka kelime', '') : '') + btn('shut', 'Tamam', 'p')); others = others.length > 1 ? others : []
}

// Sürükleme ve dokunma
function bind() {
  var rt = qs('.ply'), touch = 'ontouchstart' in window
  function pt(e) { var t = e.touches && e.touches[0] || e.changedTouches && e.changedTouches[0] || e; return [t.clientX, t.clientY] }
  function idOf(n) { while (n && n !== rt) { if (n.getAttribute && n.getAttribute('data-id') != null) return n; n = n.parentNode } return null }
  function cellAt(x, y) { if (x < G.bd[0] || y < G.bd[1] || x > G.bd[0] + G.bd[2] || y > G.bd[1] + G.bd[3]) return -1; var c = Math.floor((x - G.ox) / G.k), r = Math.floor((y - G.oy) / G.k); return c < 0 || r < 0 || c > 14 || r > 14 ? -1 : r * 15 + c }
  function near(c) { if (c < 0 || free(c) || D && pl[c] && pl[c].t === D.id) return c; return -1 }
  function hov(c) { var o = $('hov'); if (!o) { o = document.createElement('div'); o.id = 'hov' } if (c < 0) { if (o.parentNode) o.parentNode.removeChild(o); return } if (o.parentNode !== $('bi')) $('bi').appendChild(o); var th = D && D.el ? D.el.innerHTML : ''; if (o.h !== th) { o.innerHTML = th; o.h = th } o.style.left = c % 15 + 'em'; o.style.top = Math.floor(c / 15) + 'em' }
  function slot(x) { return Math.max(0, Math.min(6, Math.floor((x - G.rk[0]) / (G.tw + G.gap)))) }
  var P = null, lt = null, tw = 0
  function two(e) { var a = e.touches[0], b = e.touches[1]; return { x: (a.clientX + b.clientX) / 2, y: (a.clientY + b.clientY) / 2, d: Math.max(20, Math.sqrt(Math.pow(a.clientX - b.clientX, 2) + Math.pow(a.clientY - b.clientY, 2))) } }
  function inVp(x, y) { return x > G.bd[0] && y > G.bd[1] && x < G.bd[0] + G.bd[2] && y < G.bd[1] + G.bd[3] }
  /** İki parmak: tahta parmakların arasındaki yerden büyür ve birlikte kayar. */
  function pinch(e) { if (sheet || !V || V.step != 'PLAY' || D && D.id >= 0 && D.on) return; var q = two(e); if (!inVp(q.x, q.y)) return; if (D && D.el) D.el.classList.remove('dg'); D = null; lt = null; clearTimeout(tw); zoomTo.id = (zoomTo.id || 0) + 1; P = { d: q.d, z: zm, cx: (q.x - G.ox) / G.k, cy: (q.y - G.oy) / G.k } }
  /** Yakınken taş kenara götürülünce tahta o yana kayar. */
  function edge() {
    if (!D || !D.on || D.id < 0 || zm < 1.200 || !inVp(D.px, D.py)) { if (D) D.e = 0; return } var m = G.k * .7, x = D.px < G.bd[0] + m ? -1 : D.px > G.bd[0] + G.bd[2] - m ? 1 : 0, y = D.py < G.bd[1] + m ? -1 : D.py > G.bd[1] + G.bd[3] - m ? 1 : 0, o = G.k * 15 - G.bd[2] + 2 * G.pad
    if (!x && !y) { D.e = 0; return } if (++D.e < 7) return; zx = lim(zx + x * G.k * .2 / o, 0, 1); zy = lim(zy + y * G.k * .2 / o, 0, 1); live(); aim()
  }
  /** Dolu karenin üstündeyken en yakın boş kareyi seçer. */
  function snap(x, y) { var c = cellAt(x, y), b = near(c), m = G.k * 1.050; if (b >= 0 || c < 0) return b; [-1, 1, -15, 15].forEach(function (d) { var n = c + d; if (n < 0 || n > 224 || d * d == 1 && Math.floor(n / 15) != Math.floor(c / 15) || near(n) < 0) return; var q = Math.sqrt(Math.pow(G.ox + (n % 15 + .5) * G.k - x, 2) + Math.pow(G.oy + (Math.floor(n / 15) + .5) * G.k - y, 2)); if (q < m) { m = q; b = n } }); return b }
  function aim() { var c = snap(D.px, D.py); if (c === D.c && D.set) return; D.set = true; D.c = c; hov(c); clearTimeout(hover.t); if (c >= 0) hover.t = setTimeout(function () { if (D && D.on && D.c === c) hover(c) }, 70); else if (hv) { hv = null; pv = null; okw = 0; info(); preview() } }
  if (!bind.e) bind.e = setInterval(function () { bind.edge() }, 40); bind.edge = edge
  function down(e) {
    if (e.touches && e.touches.length > 1) return pinch(e)
    if (D || sheet || !V || V.step != 'PLAY' || !V.hand) return; var z = e.target; while (z && z !== rt) { if (z.tagName == 'BUTTON') return; z = z.parentNode } ctx(); var p = pt(e), n = idOf(e.target), c = n ? -1 : cellAt(p[0], p[1])
    if (n) { var t = +n.getAttribute('data-id'), o = onBoard(t); D = { id: t, el: n, x: p[0], y: p[1], s: o >= 0 ? cspot(o) : spot(ord.indexOf(t)), k: o >= 0, c: -1 } }
    else if (c >= 0) D = { id: -1, x: p[0], y: p[1], cell: c, zx: zx, zy: zy }
  }
  function move(e) {
    if (P) { e.preventDefault(); if (e.touches && e.touches.length > 1) { var q = two(e); view1(P.z * q.d / P.d, P.cx, P.cy, q.x, q.y); azm = false; live() } return }
    if (!D) return; var p = pt(e), dx = p[0] - D.x, dy = p[1] - D.y; if (!D.on && Math.abs(dx) + Math.abs(dy) < 8) return; e.preventDefault(); D.on = true
    if (D.id < 0) { if (zm > 1) { var r = G.k * 15 - G.bd[2] + 2 * G.pad; zx = Math.max(0, Math.min(1, D.zx - dx / r)); zy = Math.max(0, Math.min(1, D.zy - dy / r)); live() } return }
    if (swp) return; D.el.classList.add('dg'); D.el.style.zIndex = 50; D.el.style.visibility = ''; D.px = p[0]; D.py = p[1] - G.tw * .85; D.tl = (D.tl || 0) * .7 + lim((p[0] - (D.lx == null ? p[0] : D.lx)) * 1.500, -16, 16) * .3; D.lx = p[0]; tf(D.el, D.px - G.tw / 2, D.py - G.tw / 2, Math.round(D.tl), 1.080)
    var i = ord.indexOf(D.id), j = slot(p[0]); if (!D.k && p[1] > G.rk[1] - 4 && i !== j) { ord.splice(i, 1); ord.splice(j, 0, D.id); clack(.15); hand() }
    aim(); if (inVp(D.px, D.py) && zm == 1 && !noz && G.k < 34) { if (!D.az || Math.abs(D.px - D.ax) + Math.abs(D.py - D.ay) > 10) { clearTimeout(D.az); D.ax = D.px; D.ay = D.py; D.az = setTimeout(function () { if (D && D.on && inVp(D.px, D.py) && zm == 1) { azm = true; zoomTo(1.900, D.px, D.py) } }, 150) } } else if (D.az && zm == 1) { clearTimeout(D.az); D.az = 0 }
  }
  function up1(e) {
    if (P) { if (!e.touches || e.touches.length < 2) { P = null; commit() } return } if (e.touches && e.touches.length) return
    if (!D) return; clearTimeout(D.az); clearTimeout(hover.t); var d = D, p = pt(e); D = null; hov(-1); if (e.cancelable !== false && e.type != 'mouseup') e.preventDefault()
    if (d.id < 0) { if (d.on) commit(); else tap(d, p); return } if (zm > 1 && d.on) commit()
    if (!d.on || swp) return tapTile(d.id)
    d.el.classList.remove('dg'); if (d.c >= 0) return lay(d.id, d.c)
    var o = onBoard(d.id), i, j; if (o >= 0) { delete pl[o]; clack(.5) }
    if (p[1] > G.rk[1] - G.tw * .6 && p[1] < G.rk[1] + G.rk[3] + 30 && p[0] > G.rk[0] - 10) { i = ord.indexOf(d.id); j = slot(p[0]); ord.splice(i, 1); ord.splice(j, 0, d.id); keep(); clack(.4) } if (o >= 0 || d.hv) changed(); else redraw()
  }
  /** Tek dokunuş kareyi seçer, çift dokunuş oraya yakınlaşır ya da tahtanın tamamına döner. */
  function tap(d, p) {
    var t = Date.now(); clearTimeout(tw); if (lt && t - lt.t < 300 && Math.abs(p[0] - lt.x) + Math.abs(p[1] - lt.y) < 40) { cur = lt.cur; lt = null; ghosts(); flip(p[0], p[1]); return }
    if (sel >= 0) { lt = null; return tapCell(d.cell) } lt = { t: t, x: p[0], y: p[1], cur: cur }; if (taken(d.cell)) tw = setTimeout(function () { if (V && V.g && !sheet) tapCell(d.cell) }, 300); else tapCell(d.cell)
  }
  function off() { if (P) { P = null; commit() } if (!D) return; clearTimeout(D.az); if (D.el) D.el.classList.remove('dg'); var h1 = D.hv; D = null; hov(-1); if (h1) changed(); else redraw() }
  if (touch) { rt.addEventListener('touchstart', function (e) { bind.t = Date.now(); down(e) }, false); rt.addEventListener('touchmove', move, false); rt.addEventListener('touchend', up1, false); rt.addEventListener('touchcancel', off, false) }
  rt.addEventListener('mousedown', function (e) { if (Date.now() - (bind.t || 0) > 900) down(e) }, false); bind.m = move; bind.u = up1; if (!bind.w) { bind.w = true; window.addEventListener('mousemove', function (e) { if (D && Date.now() - (bind.t || 0) > 900) bind.m(e) }, false); window.addEventListener('mouseup', function (e) { if (D && Date.now() - (bind.t || 0) > 900) bind.u(e) }, false) }
  rt.addEventListener('contextmenu', function (e) { e.preventDefault() }, false)
}
function tapTile(t) {
  var o = onBoard(t); if (swp) { var i = swp.indexOf(t); if (i >= 0) swp.splice(i, 1); else swp.push(t); clack(.3); return redraw() }
  if (o >= 0) { delete pl[o]; sel = -1; if (cur) cur.c = o; clack(.4); return changed() }
  if (cur && free(cur.c)) { var c = cur.c, n = step1(c, cur.d); lay(t, c); cur = n >= 0 ? { c: n, d: cur.d } : null; if (!sheet) ghosts(); return }
  sel = sel === t ? -1 : t; clack(.25); redraw()
}
function tapCell(c) {
  if (pl[c]) return; if (taken(c)) { others = wordsAt(c); if (others.length) send({ t: 'card', w: others[0] }); return }
  if (sel >= 0) { cur = null; return lay(sel, c) }
  cur = !cur || cur.c !== c ? { c: c, d: cur ? cur.d : 1 } : cur.d == 1 ? { c: c, d: 15 } : null; tick1(); ghosts()
}

// Süre
function time() {
  if (!V) return; var t = $('tm'), b = $('tb'), l = Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()), s = V.left < 0 ? '' : Math.ceil(l / 1000), g = V.g, bot = V.step == 'PLAY' && g && !V.check && !V.vote && seat(g.cur).bot, full = V.check ? 12000 : V.vote ? 25000 : (V.rules.limit || 15) * 1000
  if (V.step == 'PLAY' && bot) s = ''; if (t) { var x = s === '' ? '' : V.step == 'QUIZ' ? s + ' sn' : brd() ? s : ' · ' + s; if (t.textContent != x) t.textContent = x }
  if (b) { b.style.width = (s === '' ? 100 : Math.min(100, l / full * 100)) + '%'; b.className = bot ? 'thk' : s !== '' && l < 11000 ? 'hot' : '' }
  if (s !== '' && s <= 5 && s > 0 && V.step == 'PLAY' && !V.paused && !V.check && time.s != s && (board || V.turn)) tone(s == 1 ? 990 : 740, 0, .09, .12, 'square'); time.s = s
}
setInterval(time, 200)

// Düğmeler
var A = App.act
function rule(k, v) { var o = {}; o[k] = v; send({ t: 'rules', v: o }) }
A.preset = function (v) { if (+v >= 0) rule('preset', +v) }; A.sw = function (k) { rule(k, !V.rules[k]) };['limit', 'level', 'length', 'teams', 'size'].forEach(function (k) { A[k] = function (v) { rule(k, +v) } }); A.theme = function (v) { send({ t: 'theme', v: +v }); if (sheet == 'themes') setTimeout(themes, 250) }; A.move = function (v) { send({ t: 'move', id: +v }) }; A.mylevel = function (v) { form.level = +v; store.set('level', v); if (V) send({ t: 'level', v: +v }); else draw() }
var TH = ['Neon', 'Ahşap', 'Boğaz', 'Uzay', 'Şeker', 'Kutup']
function themes() { box0('Tema', '', '<div class="tms">' + TH.map(function (n, i) { return themeBtn(i, V.rules.theme, n) }).join('') + '</div>' + btn('shut', 'Tamam', 'p')); sheet = 'themes' }
A.themes = themes; A.how = function () { rules(how(), App.title + ' nasıl oynanır?') }; A.rule = function () { rules(allr(), App.title + ' kuralları') }
A.shelf = shelf; A.load = function (v) { closeSheet(); send({ t: 'open', id: v }) }; A.del = function (v) { openSheet('Oyun silinsin mi?', 'Kayıtlı oyun silinir, geri alınamaz.', btn('shelf', 'Vazgeç', 'p') + btn('delok', 'Evet, sil', 'bad', 'data-v="' + v + '"')) }; A.delok = function (v) { send({ t: 'del', id: v }); closeSheet() }
A.park = function () { heldBy = false; closeSheet(); send({ t: 'park' }) }
A.say = function (v) { speak(v) }; A.ans = function (v) { send({ t: 'ans', i: V.exam.i, v: +v }) }
/** Yakınsa tahtanın tamamına döner, değilse verilen yere yakınlaşır. */
function flip(x, y) { azm = false; if (zm > 1) { noz = true; zoomTo(1, x, y) } else zoomTo(2, x, y) }
A.zoom = function () { var k = Object.keys(pl), c = k.length ? +k[0] : cur ? cur.c : V.tip && V.tip.c ? V.tip.c[0] : V.g.last ? V.g.last.c[0] : 112, q = cbox(c) || [0, 0]; flip(q[0], q[1]) }
A.board1 = function () { App.tab = true; D = null; size(); draw() }; A.hand1 = function () { App.tab = false; size(); draw() }
/** Kuran telefonun rolü: oyuncu ya da yalnız tahta. Kurulumda yer boşalır, oyun sürerken bilgisayarın yerine oturulur. */
function role(p) { if (ask || p != own) { if (own && V && V.step == 'LOBBY') send({ t: 'leave' }); auto = p && !ask && !!form.name; ask = false; own = p; board = !p; App.tab = false; V = W = null; closeSheet(); size(); connect(); draw() } }
var auto = false; A.own = function () { role(true) }; A.host = function () { role(false) }
form.level = store.get('level') == null ? null : +store.get('level')
function lvNow() { return form.level == null ? W && W.level || 0 : form.level }
A.join = function () { if ($('nm')) form.name = $('nm').value.trim(); if (!form.name) { $('nm').focus(); return toast('Adını yaz') } store.set('name', form.name); ctx(); var m = { t: 'join', name: form.name }; if (EN) m.level = lvNow(); send(m) }
A.cefr = function (v) { form.level = +v; store.set('level', v); rule('cefr', +v) }
A.mix = function () { var i, j, t; for (i = 6; i > 0; i--) { j = Math.floor(Math.random() * (i + 1)); t = ord[i]; ord[i] = ord[j]; ord[j] = t } for (i = 0; i < 4; i++) clack(.4, i * .05); keep(); redraw() }
A.recall = function () { if (!Object.keys(pl).length) return; pl = {}; cur = null; clack(.5); changed(); preview() }
A.go = function () { if (!V.turn) return toast('Sıra sende değil, dizdiğin taşlar yerinde kalır'); if (!Object.keys(pl).length) return toast('Önce tahtaya taş diz'); if (pv && pv.err) return toast(pv.err); act({ t: 'play', p: flat() }) }
A.ask1 = function () { var w = pv.w.filter(function (x) { return x.ok === false }).map(function (x) { return x.w }).join(', '); box0(w + ' sözlükte yok', humans() > 1 ? 'Ötekiler oylar, çoğunluk evet derse sayılır ve bu cihazın sözlüğüne girer.' : 'Doğru bir kelime olduğundan eminsen sayılır ve bu cihazın sözlüğüne girer.', btn('ask2', humans() > 1 ? 'Masaya sor' : 'Eminim, kabul et', 'p') + btn('shut', 'Vazgeç', '')) }
A.ask2 = function () { closeSheet(); act({ t: 'ask', p: flat() }) }
A.yes = function () { act({ t: 'vote', yes: true }) }; A.no = function () { act({ t: 'vote', yes: false }) }; A.okay = function () { act({ t: 'okay' }) }; A.dispute = function () { act({ t: 'dispute' }) }
A.swap = function () { if (!V.turn) return toast('Sıra sende değil'); if (!V.swap) return toast('Torbada 7 taştan az kaldı, değişim olmaz'); if (Object.keys(pl).length) { pl = {}; changed() } swp = []; sel = -1; cur = null; redraw() }; A.swno = function () { swp = null; redraw() }; A.swok = function () { if (!swp.length) return; var l = swp; swp = null; act({ t: 'swap', l: l }) }
A.pass = function () { if (!V.turn) return toast('Sıra sende değil'); box0('Pas geçiyor musun?', 'Bu tur puan almazsın, taşların kalır.', btn('shut', 'Vazgeç', 'p') + btn('passok', 'Evet, pas', '')) }; A.passok = function () { closeSheet(); pl = {}; act({ t: 'pass' }) }
A.hint = function () { if (!V.turn) return toast('İpucu sıran gelince açılır'); if (V.tip && V.tip.step > 2) return; if (Object.keys(pl).length) { pl = {}; changed() } act({ t: 'hint' }) }
A.place = function () { var p = V.tip.p, i; pl = {}; cur = null; for (i = 0; i < p.length; i += 3) pl[p[i]] = { t: p[i + 1], l: p[i + 2] }; clack(.8); changed() }
A.letter = function (v) { v = v.split(':'); closeSheet(); if (pl[v[0]]) { pl[v[0]].l = +v[1]; changed() } }
A.last = function () { var l = V.g.last; if (l) { others = l.w.slice(0, 2); send({ t: 'card', w: l.w[0] }) } }; A.card = function (v) { send({ t: 'card', w: v }) }
A.dict = function () { box0('Sözlük', EN ? 'Kelimenin geçerli olup olmadığına, anlamına ve okunuşuna bak.' : 'Kelimenin geçerli olup olmadığına ve anlamına bak.', '<input class="inp" id="lk" maxlength="15" autocomplete="off" autocapitalize="characters" placeholder="Kelimeyi yaz" style="margin-top:.8em">' + btn('look', 'Bak', 'p') + (EN ? bookBtn() + btn('mylv', 'Seviyen: ' + CF[V.level], '') : '') + btn('shut', 'Kapat', '')); $('lk').focus() }
A.look = function () { var w = $('lk').value.trim(); if (w.length < 2) return toast('Kelimeyi yaz'); others = []; send({ t: 'card', w: w, look: true }) }
A.mylv = function () { box0('İngilizce seviyen', '', levels(V.level) + btn('shut', 'Tamam', 'p')); sheet = 'lv' }; var ml = A.mylevel; A.mylevel = function (v) { ml(v); if (sheet) { V.level = +v; A.mylv() } }
A.book = function () { var b = V.book; box0('Kelime defterin', b.known + ' kelime öğrendin.' + (b.miss.length ? ' Bunlar çalışılacak, ipucunda önce bunlar gelir:' : ''), (b.miss.length ? words(b.miss.slice().reverse()) : '') + btn('shut', 'Tamam', 'p') + (b.miss.length ? btn('forget', 'Çalışılacakları sil', 's') : ''), 'wd2') }; A.forget = function () { closeSheet(); send({ t: 'forget' }) }
A.wlist = function () { box0('Oyunun kelimeleri', '', words(V.sum.words) + btn('shut', 'Tamam', 'p'), 'wd2') }
var shut0 = A.shut; A.shut = function () { var m = /^pick:(\d+)/.exec(sheet || ''); shut0(); if (m && pl[m[1]]) { delete pl[m[1]]; changed() } }
document.addEventListener('keydown', function (e) { if (e.keyCode == 13 && e.target.id == 'lk') { e.preventDefault(); A.look() } })
window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (App.tab) { A.hand1(); return true } if (swp) { swp = null; redraw(); return true } if (sel >= 0 || cur) { sel = -1; cur = null; redraw(); return true }
  if (ask) return false
  if ((board || own) && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  var tab = board || own, on = tab && (V.step == 'PLAY' || V.step == 'QUIZ')
  openSheet('Çıkmak istiyor musunuz?', tab ? on ? 'Oyun kaldığı yerde durur, geri dönünce aynı yerden sürer.' : 'Sonuçlar kapanır.' : 'Taşların durur. Yokken sıran gelirse yerine bilgisayar oynar.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (own && V.url && on ? btn('invite', 'Arkadaşını çağır', '') : '') + (board && roles() && bots() ? btn('own', 'Ben de oynayayım', '') : '') + (tab ? btn('themes', 'Temayı değiştir', '') : '') + (on ? btn('park', 'Kaydet, başka oyun kur', '') + btn('finish', V.step == 'QUIZ' ? 'Testi bitir' : 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
Sohbet.turn = function () { return V && V.step == 'PLAY' && V.turn && !V.paused }
Sohbet.start()
size(); draw(); if (!ask) connect()
})()
