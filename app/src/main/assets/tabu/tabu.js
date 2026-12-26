// TabuTV ekranları, ortak parçalar bilgi/ortak.js'dedir. Kurallar ve süre sunucudadır (tabu/Tabu.kt); açık kart yalnız anlatanla denetleyene gelir.
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır.
(function () {
'use strict'
var LOGO = App.logo, weak = !!(N && N.weak && N.weak()), endAt = 0, frozen = -1, lastQ = -1, lastStep = '', sent = 0, cardAt = 0, seenNo = -1, tickS = -1, spun = -1
var TC = [['#FF6A3D', '#B32E12'], ['#27B4F0', '#0B5E9E'], ['#F2A81D', '#8F5A00'], ['#35C27A', '#0F6B46']], TP = [['#6B3BE0', '#C04BD8'], ['#E0622E', '#C22C4E'], ['#1E9A58', '#0F6F7A'], ['#1E8FD0', '#3A55D0'], ['#B0672A', '#8A3A1E'], ['#C03A6E', '#7A2FA8'], ['#8A3BE0', '#3F3AC0'], ['#12907C', '#1C6FB0'], ['#4A66D8', '#2A2F98'], ['#C2433A', '#8C1F56'], ['#A8742A', '#6E4A1C'], ['#D94FA8', '#8E2BC0']]
var MODES = [['Klasik', '60 sn, 5 yasak kelime', 'Bilinen +1, tabu −1'], ['Hızlı', '30 sn, pas yok', 'Kolay kelimeler'], ['Usta', '45 sn, 7 yasak kelime', 'Zor kelimeler'], ['Çılgın', 'Her tur çark döner', 'Fısılda, robot ol, katla']]
var WHEEL = ['2 kat', 'Fısılda', 'Tek kelime', 'Robot', 'Şarkı', '+15 sn', 'Pas bol', 'Spiker', 'Kıpırdama']

// Sesler: TVuno'nun ortak kayıtları (sira, kazan, yay, eyvah), TabuTV'nin kendi efektleri ve konuşmalar (t_*). Yüklenemezse tarayıcıda üretilen tonlar çalar
var TONE = { yes: function () { tune([784, 1047, 1319], .07, .22, .16) }, tabu: function () { tone(2400, 0, .16, .2, 'square'); tone(2400, .2, .42, .2, 'square') }, pass: function () { tune([440, 330], .08, .12) }, turn: function () { tune([659, 880], .09, .16) }, end: function () { tune([392, 294], .2, .5, .2, 'sawtooth') }, win: function () { tune([523, 659, 784, 1047, 784, 1047, 1319], .13, .32, .18) }, heart: function () { tone(70, 0, .12, .35, 'sine') }, spin: function () { for (var i = 0; i < 16; i++) tone(900, i * i * .01, .04, .08, 'square') }, bad: function () { tune([220, 165], .12, .22, .14, 'sawtooth') } }
var REC = { yes: 'bildi', tabu: 'duduk', pass: 'yay', turn: 'sira', end: 'gong', win: 'kazan', heart: 'kalp', spin: 'cark', bad: 'eyvah' }, VOL = { pass: .5, heart: .8, yes: .9 }, SND = {}, said = 0
Object.keys(REC).forEach(function (k) { SND[k] = function () { return sample(REC[k], VOL[k] || 1) || TONE[k]() } })
var VOICE = ['basla', 'bildi', 'bildi2', 'bildi3', 'tabu', 'tabu2', 'tabu3', 'son', 'bitti', 'cark', 'altin', 'rekor', 'kazan']
/** Konuşma yalnız büyük ekrandan ve az: anlatanın sözünü kesmemeli. */
function talk(l, at, gap) { var t = Date.now(); if (!board || t - said < (gap || 0)) return; l = l.split(' '); if (sample('t_' + l[Math.floor(Math.random() * l.length)], 1, at)) said = t }
function loadAll() { if (loadAll.ok) return; loadAll.ok = true; var l = ['sira', 'bildi', 'duduk', 'kazan']; if (board) l = l.concat(['yay', 'gong', 'kalp', 'cark', 'eyvah'], VOICE.map(function (v) { return 't_' + v })); load(l) }
function pulse() { try { if (N) (N.pulse ? N.pulse() : N.buzz()); else if (navigator.vibrate) navigator.vibrate([90, 70, 170]) } catch (e) { } }
function flash(c) { var f = $('fl'); f.className = ''; f.innerHTML = ''; f.style.background = c || '#fff'; f.offsetWidth; f.className = 'on' }

// Küçük parçalar
var NO = '<svg class="yk" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="3.600"/><path d="M6 6l12 12" stroke="currentColor" stroke-width="3.600"/></svg>'
var OK = '<svg class="yk" viewBox="0 0 24 24"><circle cx="12" cy="12" r="11" fill="#27B45A"/><path d="M6.500 12.500l3.800 3.800 7-8" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>'
var FF = '<svg class="yk" viewBox="0 0 24 24"><circle cx="12" cy="12" r="11" fill="#8A93B8"/><path d="M7 7.500l5 4.500-5 4.500zM12.500 7.500l5 4.500-5 4.500z" fill="#fff"/></svg>'
var DUD = '<svg class="dd" viewBox="0 0 64 56"><g transform="rotate(-10 30 34)"><circle cx="22" cy="36" r="16" fill="#fff"/><path d="M20 20h38a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H34z" fill="#fff"/><circle cx="22" cy="36" r="7" fill="#E5293E"/><path d="M38 20h5v6h-5z" fill="#E5293E"/></g><path d="M8 12L4 5M19 9l-1-8M30 11l4-7" stroke="#fff" stroke-width="3.500" stroke-linecap="round"/></svg>'
var EMO = ['<svg viewBox="0 0 40 40"><circle cx="20" cy="20" r="18" fill="#FFD04A"/><path d="M9 17q4-6 8 0M23 17q4-6 8 0" fill="none" stroke="#5A3A00" stroke-width="2.800" stroke-linecap="round"/><path d="M10 22h20q-1 11-10 11t-10-11z" fill="#5A3A00"/></svg>', '<svg viewBox="0 0 40 40"><path d="M20 35C-6 17 8-1 20 11 32-1 46 17 20 35z" fill="#FF4D6D"/></svg>', '<svg viewBox="0 0 40 40"><path d="M20 3l5 11 12 1.500-9 8 2.500 12L20 29.500 9.500 35.500 12 23.500l-9-8L15 14z" fill="#FFD04A"/></svg>', '<b>Vay!</b>']
var RAYS = (function () { var h = '<svg class="rays" viewBox="-100 -100 200 200"><g fill="#fff">'; for (var i = 0; i < 18; i++) { var a = i * Math.PI / 9, b = a + Math.PI / 18; h += '<path d="M0 0L' + (Math.cos(a) * 140).toFixed(1) + ' ' + (Math.sin(a) * 140).toFixed(1) + 'L' + (Math.cos(b) * 140).toFixed(1) + ' ' + (Math.sin(b) * 140).toFixed(1) + 'z"/>' } return h + '</g></svg>' })()
function grad(c, d) { return 'background:' + c[0] + ';background:linear-gradient(' + (d || '180deg') + ',' + c[0] + ',' + c[1] + ')' }
function solo() { return V.rules.teams == 0 }
function by(id) { for (var i = 0; V && i < V.players.length; i++) if (V.players[i].id == id) return V.players[i]; return { name: '?', color: 0, id: -1 } }
function side(id) { return V.sides[id] || { name: '?', color: 0, score: 0 } }
function sc(s) { return solo() ? [hue(s.color), hue(s.color)] : TC[s.color] }
function crew(s) { return V.players.filter(function (p) { return p.side == s.id }) }
function tcol(n) { for (var i = 0; i < V.topics.length; i++) if (V.topics[i].n == n) return TP[i % TP.length]; return TP[0] }
function pts(n) { return n > 0 ? '+' + n : n < 0 ? '−' + -n : '0' }
function whyx(e) { return e.why == 'hand' ? 'El kol oynattı' : e.why == 'part' ? 'Kelimenin parçasını söyledi' : e.why == 'wheel' ? 'Çark kuralını bozdu' : e.why == 'self' ? 'Ağzından kaçtı' : e.why ? '“' + e.why + '” dedi' : 'Düdük çaldı' }
function mark(r) { return r == 'y' ? OK : r == 't' ? '<span class="rd">' + NO + '</span>' : FF }
function kart(c, tap, cls) {
  var w = c.w.length, l = w > 24 ? ' w3' : w > 15 ? ' w2' : w > 9 ? ' w1' : '', h = '', i; for (i = 0; i < c.b.length; i++) h += (tap ? '<button data-a="buzz" data-v="' + i + '"' : '<div') + ' class="yb' + (tap ? ' f' : '') + '"><span>' + NO + '<b' + (c.b[i].length > 15 ? ' class="l"' : '') + '>' + esc(c.b[i]) + '</b></span>' + (tap ? '</button>' : '</div>')
  return '<div class="kc n' + c.b.length + ' ' + (cls || '') + '"><div class="kt" style="' + grad(tcol(c.c), '120deg') + '">' + RAYS + '<small>' + esc(c.c) + '</small><b class="' + l + '">' + esc(c.w) + '</b></div><div class="kb">' + h + '</div></div>'
}
var BACK = '<div class="kc bck"><div><span>' + NO + '</span></div></div>'
function ring(id) { return '<div class="rg" id="' + id + '"><svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="43" fill="rgba(0,0,0,.28)" stroke="rgba(0,0,0,.35)" stroke-width="12"/><circle class="arc" cx="50" cy="50" r="43" fill="none" stroke="#FFD04A" stroke-width="12" stroke-linecap="round" stroke-dasharray="270.200" stroke-dashoffset="0"/></svg><b class="sec"></b></div>' }
function wheel(i) {
  var h = '<div class="whl"><svg viewBox="-104 -104 208 208" id="wh" data-i="' + i + '">', n = WHEEL.length, k
  for (k = 0; k < n; k++) { var a = (k - .5) * 2 * Math.PI / n - Math.PI / 2, b = a + 2 * Math.PI / n; h += '<path d="M0 0L' + 100 * Math.cos(a) + ' ' + 100 * Math.sin(a) + 'A100 100 0 0 1 ' + 100 * Math.cos(b) + ' ' + 100 * Math.sin(b) + 'z" fill="' + TP[(k * 5 + 1) % TP.length][0] + '" stroke="#fff" stroke-width="2"/><text transform="rotate(' + k * 360 / n + ') translate(0 -84) rotate(90)" x="0" y="4.500" font-size="13.500" font-weight="700" font-family="Fredoka" fill="#fff">' + WHEEL[k] + '</text>' }
  return h + '<circle r="15" fill="#fff"/><circle r="8" fill="#FFD04A"/></svg><s></s></div>'
}
/** Çark bir kez döner; sonradan açılan ekranda durduğu yerde görünür. */
function turnWheel(now) { var w = $('wh'); if (!w) return; var a = -w.getAttribute('data-i') * 360 / WHEEL.length; function set(d, t) { w.style.webkitTransition = w.style.transition = t; w.style.webkitTransform = w.style.transform = 'rotate(' + d + 'deg)' } if (!now) return set(a, 'none'); set(0, 'none'); w.getBoundingClientRect(); set(1800 + a, 'transform 2.600s cubic-bezier(.12,.7,.15,1)') }

// Durum
App.view = function (m) {
  var first = lastStep != m.step || !V, ev = [], i, was = V; V = m; W = null; loadAll()
  for (i = 0; i < m.ev.length; i++) if (lastQ >= 0 && m.ev[i].q > lastQ) ev.push(m.ev[i])
  lastQ = m.ev.length ? m.ev[m.ev.length - 1].q : 0
  if (m.left != null) { endAt = Date.now() + m.left; frozen = m.paused || m.step == 'READY' ? m.left : -1 }
  if (m.no !== seenNo || m.step != lastStep) { seenNo = m.no; cardAt = Date.now(); sent = 0 }
  if (first) { tickS = -1; if (small()) size(); if (sheet && !sheetKeep) closeSheet(); if (m.step != 'OVER') $('fx').innerHTML = '' }
  lastStep = m.step; draw(); if (first && TV) focusMain();
  for (i = 0; i < ev.length; i++) (board ? onBoard : onPhone)(ev[i])
  if (sheetKeep == 'words' && m.step == 'LOBBY' && was && was.own && String(was.own) != String(m.own)) words()
}
function entry(no) { for (var i = 0; i < V.log.length; i++) if (V.log[i].no == no) return V.log[i]; return null }
function onBoard(e) {
  var x = e.no && V.log && entry(e.no)
  switch (e.k) {
    case 'ready': if (V.spin != null) { SND.spin(); talk('cark', .1); turnWheel(true) } else SND.turn(); break
    case 'go': tickS = -1; talk('basla'); break
    case 'yes': SND.yes(); talk('bildi bildi2 bildi3', .5, 14000); if (x) joke('yes', e); break
    case 'pass': SND.pass(); joke('pass', e); break
    case 'tabu': SND.tabu(); talk('tabu tabu2 tabu3', .85, 6000); if (x) stamp(x); joke('tabu', e); break
    case 'undo': toast('Düdük geri alındı'); break
    case 'sum': SND.end(); if (e.rec) { talk('rekor', 1.200); confetti2() } else talk('bitti', .9); break
    case 'gold': talk('altin', .3); break
    case 'over': SND.win(); talk('kazan', 1.900); confetti(); break
    case 'emo': emo(e); break
  }
}
function onPhone(e) {
  var r = V.role
  switch (e.k) {
    case 'ready': if (r == 'tell') { SND.turn(); pulse(); flash('#FFD04A') } break
    case 'go': if (r == 'check') buzz(); break
    case 'yes': if (r != 'check') SND.yes(); break
    case 'tabu': if (r == 'tell') { pulse(); flash('#FF2440') } SND.tabu(); break
    case 'sum': buzz(); break
    case 'over': pulse(); if (won(me())) { SND.win(); confetti() } break
  }
}
function stamp(x) { var b = $('big'); b.className = ''; b.innerHTML = '<div class="dam"><b>Tabu!</b><span>' + esc(whyx(x)) + '</span></div>'; b.offsetWidth; b.className = 'on'; flash('#FF2440'); var a = $('app'); a.className = 'shk'; clearTimeout(stamp.t); stamp.t = setTimeout(function () { b.className = ''; b.innerHTML = ''; a.className = '' }, 1700) }
function emo(e) { if ($('emo').childNodes.length > 14) return; var d = document.createElement('div'), p = by(e.p); d.className = 'em'; d.style.left = 22 + Math.random() * 56 + '%'; d.innerHTML = EMO[e.e] + '<small>' + esc(p.name) + '</small>'; $('emo').appendChild(d); setTimeout(function () { $('emo').removeChild(d) }, 2600) }
function confetti2() { if (weak) return; var s = V.step; confetti(); setTimeout(function () { if (V && V.step != 'OVER') $('fx').innerHTML = '' }, 5000) }

// Şakacı mod: yalnız yazı, kimseyi kırmaz
var JOKES = {
  yes: ['{p} anlatmadı, resmen gösterdi', 'Bunu komşu bile bildi', 'Takım tek yürek, tek beyin', 'Telepati ücretsizdi, yarın paralı', 'Çay koyun, bu tur uzun sürer', '{p} bu işin kitabını yazıyor'],
  pass: ['Bu kart biraz utangaç çıktı', 'Pas geçmek de bir sanattır', 'Kart kenarda çay içiyor', 'O kelimeyi sözlük bile bilmiyor'],
  tabu: ['Düdük sıcakken çalınır', 'Ağızdan çıkan kelime geri dönmez', 'Rakip takımın kulağı radar', 'Dil sürçmesi, puan düşmesi', '{p} yasağı severek deldi']
}
function joke(k, e) { if (!V.rules.joke || k == 'yes' && e.q % 3) return; var l = JOKES[k], d = $('say'); if (!d) return; d.innerHTML = '<div>' + l[Math.floor(Math.random() * l.length)].replace('{p}', esc(by(V.teller).name)) + '</div>'; clearTimeout(joke.t); joke.t = setTimeout(function () { if ($('say')) $('say').innerHTML = '' }, 4200) }

window.draw = function () {
  if (ask) return drawAsk()
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  $('bg').className = V && V.cur >= 0 && V.step != 'LOBBY' && !solo() ? 's' + side(V.cur).color : ''; if (!V || V.step != 'PLAY') $('vg').className = ''
  if (W) return drawWho()
  if (board) (({ LOBBY: lobby, OVER: over })[V.step] || game)(); else phone()
}

// Kurulum
function seg(t, k, l, cur) { var h = '', i; for (i = 0; i < l.length; i++) h += '<button class="f' + (l[i][0] === cur ? ' on' : '') + '" data-a="set" data-v="' + k + ' ' + l[i][0] + '" data-k="' + k + l[i][0] + '">' + l[i][1] + '</button>'; return '<div class="op"><h3>' + t + '</h3><div class="seg">' + h + '</div></div>' }
function sw(k, t, x) { return '<div class="sw"><button class="f' + (V.rules[k] ? ' on' : '') + '" data-a="sw" data-v="' + k + '" data-k="w' + k + '"><i></i><span><b>' + t + '</b><small>' + x + '</small></span></button></div>' }
function who1(p) { return '<button class="pq f' + (p.on ? '' : ' off') + '" data-a="mv" data-v="' + p.id + '" data-k="p' + p.id + '"' + (solo() ? ' disabled' : '') + '>' + av(p) + '<b class="cut">' + esc(p.name) + '</b></button>' }
function lobby() {
  var i, v = V, r = v.rules, h = '', t = '', n = v.players.length, m = '', T = r.teams
  for (i = 0; i < 4; i++) m += '<div class="mo"><button class="f' + (v.mode == i ? ' on' : '') + '" data-a="mode" data-v="' + i + '" data-k="m' + i + '"><b>' + MODES[i][0] + '</b><small>' + MODES[i][1] + '<br>' + MODES[i][2] + '</small></button></div>'
  for (i = 0; i < v.topics.length; i++) t += '<button class="tq f' + (v.topics[i].on ? ' on' : '') + '" data-a="topic" data-v="' + i + '" data-k="t' + i + '"' + (v.topics[i].on ? ' style="' + grad(TP[i % TP.length], '120deg') + '"' : '') + '>' + (v.topics[i].on ? '<u>✓</u>' : '') + esc(v.topics[i].n) + '</button>'
  h = '<div class="mos">' + m + '</div><div class="ops">' + seg('Süre', 'secs', [[30, '30 sn'], [45, '45'], [60, '60'], [90, '90']], r.secs) + seg('Pas hakkı', 'pass', [[0, 'Yok'], [3, '3'], [5, '5'], [-1, 'Sınırsız']], r.pass) + seg('Yasak kelime', 'ban', [[4, '4'], [5, '5'], [7, '7']], r.ban) + seg('Zorluk', 'level', [[0, 'Kolay'], [1, 'Karışık'], [2, 'Zor']], r.level) + seg('Bitiş', 'goal', [[1, '1’er kez'], [2, '2’şer kez'], [30, '30 puan'], [50, '50']], r.goal) + seg('Takım', 'teams', [[2, '2'], [3, '3'], [4, '4'], [0, 'Takımsız, 3 kişi']], r.teams) + '</div>' +
    '<div class="tqs"><h3>Konular <span class="dim">' + dots(v.cards) + ' kart</span></h3>' + t + '</div><div class="sws">' + sw('joke', 'Şakacı mod', 'Ekrana kısa espriler düşer') + sw('gold', 'Altın tur', 'Beraberlikte 30 sn uzatma') + sw('rival', 'Tabu rakibe yazar', 'Senden düşmez, rakibe +1') + '</div>'
  var go = '<button class="btn f' + (v.blocked ? '' : ' p') + '" data-a="start" data-k="start"' + (v.blocked ? ' data-off="1"' : '') + '>' + (v.blocked && !n ? 'Oyuncu bekleniyor' : 'Oyunu başlat') + '</button>', out = N ? btn('exit', 'Oyun seçimi', small() ? 's' : '') : '', own = btn('own', 'Kendi kelimeni ekle', small() ? 's' : ''), g = ''
  if (T == 0) { for (i = 0; i < n; i++) g += who1(v.players[i]); g = '<div class="tm solo"><h2>Takımsız</h2>' + g + (n < 3 ? '<div class="pq emp">Katıl</div>' : '') + '<p class="sm">Biri anlatır, biri bilir, biri denetler. Bilince ikisi de puan alır.</p></div>' }
  else for (i = 0; i < T; i++) { var c = '', l = v.players.filter(function (p) { return p.team == i }); l.forEach(function (p) { c += who1(p) }); g += '<div class="tm" style="' + grad(TC[i]) + '"><h2 class="cut">' + esc(v.names[i]) + '</h2>' + c + (l.length < 3 ? '<div class="pq emp">Katıl</div>' : '') + '</div>' }
  var qr = v.url ? '<div class="qx">' + QR.svg(v.url) + '<div><p style="font-weight:700">Telefonunla okut, takımını seç</p><p class="gold" style="font-weight:700">' + esc(v.url.replace(/^http:\/\/|\/$/g, '')) + '</p></div></div>' : '<div class="card" style="padding:1.200em">Televizyon ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.</div>'
  var sideH = qr + '<div class="tms t' + T + (n > 8 ? ' many' : '') + '">' + g + '</div>' + (T ? btn('shuffle', 'Takımları karıştır', 's w') : '') + '<p class="hint sm">' + esc(v.blocked && n ? v.blocked : v.hint || '') + '</p>'
  if (small()) return smallLobby(LOGO + '<div class="grow"></div>' + out, sideH, h + '<div style="margin-top:1em">' + own + '</div>', go)
  frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
  put('ll', '<div class="row">' + LOGO + '<div class="grow"></div></div>' + h + '<div class="go">' + go + ' &nbsp;' + own + ' &nbsp;' + out + '</div>'); put('lr', sideH); $('lr').className = 'r' + (n > 8 ? ' few' : '')
}

// Büyük ekran
function panel(s) {
  var on = s.id == V.cur || solo() && by(V.mate).side == s.id, l = crew(s), h = '', i, big = V.sides.length < 3 && l.length < 5, t = 0
  for (i = 0; i < V.log.length; i++) t += V.log[i].pts
  if (solo()) h = '<div class="mb"><small>' + ({ tell: 'Anlatıyor', guess: 'Tahmin ediyor', check: 'Denetliyor' })[l[0] ? l[0].role : ''] + '</small></div>'
  else for (i = 0; i < l.length; i++) { var p = l[i], R = p.role == 'tell' ? 'Anlatıyor' : p.role == 'guess' ? 'Tahmin ediyor' : 'Düdük elinde'; h += big ? '<div class="mb' + (p.role == 'tell' ? ' me' : '') + (p.on ? '' : ' off') + '">' + av(p) + '<span class="cut">' + esc(p.name) + '<small>' + (p.on ? R : 'Bağlantısı koptu') + '</small></span></div>' : '<span class="mi' + (p.role == 'tell' ? ' me' : '') + (p.on ? '' : ' off') + '">' + av(p) + (V.sides.length < 3 ? '<b class="cut">' + esc(p.name) + '</b>' : '') + '</span>' }
  return '<div class="pn' + (on ? ' on' : '') + (big || solo() ? '' : ' sm2') + '" style="' + (solo() ? 'background:' + hue(s.color) : grad(sc(s))) + '"><h2 class="cut">' + (solo() && l[0] ? av(l[0]) + ' ' : '') + esc(s.name) + '</h2><strong>' + pts0(s.score) + '</strong><em>' + (s.id == V.cur && V.step != 'READY' ? 'Bu turda ' + pts(t) : s.id == V.cur ? 'Sıra onlarda'.replace('onlarda', solo() ? 'onda' : 'bu takımda') : solo() && on ? 'Tahmin ediyor' : 'Denetliyor') + '</em>' + (solo() ? '' : '<div class="mbs">' + h + '</div>') + '</div>'
}
function pts0(n) { return n < 0 ? '−' + -n : n }
function why() { return ({ held: 'Oyun duraklatıldı', board: '', none: 'Telefonların bağlanması bekleniyor', teller: esc(by(V.teller).name) + ' bağlantısını kaybetti, birazdan sıra geçer', check: 'Denetleyen telefonların bağlanması bekleniyor' })[V.why] || '' }
function game() {
  var v = V, i, a = '', b = '', t = by(v.teller), L = v.log, h = '', last = L[L.length - 1], sum = v.step == 'SUM'
  frame('gm', '<div class="tg"><div class="t1 row" id="t1"></div><div class="t2"><div class="tl" id="tl"></div><div class="sg" id="sg"></div><div class="tl" id="tr"></div></div><div class="t3" id="t3"><div class="sq" id="sq"></div><div class="lg" id="lgx"></div><div class="nx" id="nx"></div></div><div id="say"></div></div>')
  put('t1', LOGO + '<span class="inf">' + (v.gold ? '<b class="gold">Altın tur</b>' : (MODES[v.mode] ? MODES[v.mode][0] : 'Kendi ayarın') + ' · ' + v.round + '. tur' + (v.need ? ' / ' + v.need : ', hedef ' + v.rules.goal + ' puan')) + '</span><span class="grow"></span>' + (sum ? btn('next', 'Devam', 's p') : btn('skip', 'Sırayı geç', 's')) + ' &nbsp;' + btn('hold', v.held ? 'Devam et' : 'Duraklat', 's'))
  for (i = 0; i < v.sides.length; i++) if (i % 2) b += panel(v.sides[i]); else a += panel(v.sides[i])
  put('tl', a); put('tr', b)
  if (v.step == 'READY') h = RAYS + '<div class="rd1"><p class="kim">' + (v.gold ? 'Berabere! Altın tur' : 'Sıra ' + (solo() ? 'şimdi' : '<b>' + esc(side(v.cur).name) + '</b> takımında')) + '</p>' + (v.spin != null ? wheel(v.spin) + '<div class="spx">' + esc(v.spinText) + '</div>' : '<div class="ava">' + av(t) + '</div>') + '<div class="adn">' + esc(t.name) + ' anlatacak' + (solo() ? ', ' + esc(by(v.mate).name) + ' bilecek' : '') + '</div><p class="dim">Telefonunda “Hazırım”a basınca süre başlar</p></div>'
  else if (sum) {
    var y = 0, d = 0; L.forEach(function (e) { if (e.r == 'y') y++; d += e.pts }); h = RAYS + '<div class="smx"><h1>Süre doldu!</h1><p class="big1">' + esc(t.name) + ' <b class="gold">' + y + ' kart</b> bildirdi, ' + pts(d) + ' puan</p><div class="grd' + (L.length > 12 ? ' many' : '') + '">'
    for (i = 0; i < L.length; i++) h += chip(L[i]); h += '</div></div>'
  } else h = RAYS + '<i class="bm b1"></i><i class="bm b2"></i><div class="plt"></div>' + ring('rg') + '<div class="ava on">' + av(t) + '<span class="pil">' + esc(t.name) + ' anlatıyor</span></div>' + '<div class="nxt">' + BACK + '<small>Açık kart gizli</small></div>' + '<div id="rv"></div>' + (v.spin != null ? '<div class="spx sp2">' + esc(v.spinText) + '</div>' : '')
  put('sg', h); if (v.step == 'READY' && spun != v.spin + '.' + v.teller + v.round) { spun = v.spin + '.' + v.teller + v.round; turnWheel(false) }
  if ($('rv')) put('rv', last ? '<div class="rvx r' + last.r + '" data-n="' + last.no + '">' + (last.r == 'y' ? '<div class="brs"></div>' : '') + kart(last.card) + '<div class="tag">' + (last.r == 'y' ? 'Bildi! ' + pts(last.pts) : last.r == 't' ? 'Tabu! ' + (v.rules.rival ? 'Rakibe +1' : pts(last.pts)) : last.r == 'x' ? 'Geri alındı' : 'Pas') + '</div></div>' : '<div class="ilk dim">Bilinen kartlar burada açılır</div>')
  var w = why(); if (w) h = ''; put('sq', v.url ? QR.svg(v.url) + '<small>Katıl</small>' : '')
  h = ''; if (!sum) for (i = Math.max(0, L.length - 6); i < L.length; i++) h += chip(L[i]); put('lgx', w ? '<div class="wy">' + w + '</div>' : h)
  var q = v.then && by(v.then.p), y1 = L.filter(function (e) { return e.r == 'y' }).length
  put('nx', '<b>' + (q && !v.gold ? 'Sırada: ' + (solo() ? '' : esc(side(v.then.side).name) + ', ') + esc(q.name) : '&nbsp;') + '</b><small>' + (sum ? 'Kendiliğinden geçer: <span id="tm"></span>' : v.rec < 3 ? 'Henüz rekor kırılmadı' : y1 >= v.rec ? 'Yeni rekor geliyor!' : v.rec - y1 < 4 ? v.rec - y1 + 1 + ' kart daha bilirse rekor' : 'Rekor ' + v.rec + ' kart, ' + esc(v.recBy)) + '</small>'); time()
}
function chip(e) { return '<div class="ch c' + e.r + '"><div class="row">' + mark(e.r) + '<span class="grow"></span><b>' + (e.r == 'u' || e.r == 'x' ? '' : e.r == 't' && V.rules.rival ? 'Rakibe +1' : pts(e.pts)) + '</b></div><strong' + (e.card.w.length > 13 ? ' class="l"' : '') + '>' + esc(e.card.w) + '</strong>' + (e.r == 't' ? '<small class="cut">' + esc(whyx(e)) + '</small>' : e.r == 'x' ? '<small>Geri alındı</small>' : e.r == 'u' ? '<small>Süre bitti</small>' : '') + '</div>' }

// Sonuç
function won(p) { if (!p || !V.sides) return false; var t = -999; V.sides.forEach(function (s) { t = Math.max(t, s.score) }); return p.side >= 0 && side(p.side).score == t }
function over() {
  var l = V.sides.slice().sort(function (a, b) { return b.score - a.score }), h = '', r = '', i, o = l.length > 2 ? [1, 0, 2] : [1, 0], tie = l.length > 1 && l[0].score == l[1].score
  frame('over', '<div class="ov tov" id="ov"><h1 id="oh" class="mid"></h1><div class="pod" id="pod"></div><div class="aw" id="aw"></div><div class="rst" id="rs"></div><div class="mid" id="ct" style="margin-top:.8em;text-align:center"></div></div>')
  put('oh', tie ? 'Berabere bitti!' : esc(l[0].name) + ' kazandı!')
  for (i = 0; i < o.length; i++) { var s = l[o[i]], m = '', k = o[i]; if (!s) continue; while (k > 0 && l[k - 1].score == s.score) k--; crew(s).forEach(function (p) { m += av(p) }); h += '<div class="pc p' + (k + 1) + '"><div class="tmx">' + m + '</div><div class="nm cut">' + esc(s.name) + '</div>' + medal(k) + '<div class="bx"><b>' + pts0(s.score) + '</b>puan</div></div>' }
  function best(k) { var b = null; V.players.forEach(function (p) { if (p[k] > 0 && (!b || p[k] > b[k])) b = p }); return b }
  var A = [['En iyi anlatan', 'right', ' kart'], ['En hızlı tur', 'best', ' kart'], ['En iyi düdük', 'buzz', ' tabu']], w = ''; A.forEach(function (x) { var p = best(x[1]); if (p) w += '<div class="awd">' + av(p) + '<span><small>' + x[0] + '</small><b>' + esc(p.name) + '</b></span><b class="gold">' + p[x[1]] + x[2] + '</b></div>' })
  var P = V.players.filter(function (p) { return p.side >= 0 }).sort(function (a, b) { return b.right - a.right || b.buzz - a.buzz })
  if (P.length > 8) P = P.slice(0, 9)
  for (i = 0; i < P.length; i++) r += '<div class="rs"><div>' + av(P[i]) + '<span class="grow cut">' + esc(P[i].name) + '</span><span class="dim sm">' + P[i].right + ' kart bildirdi' + (P[i].buzz ? ', ' + P[i].buzz + ' düdük' : '') + '</span></div></div>'
  put('pod', h); put('aw', w); put('rs', r); $('ov').className = 'ov tov' + (V.players.length > 8 ? ' many' : ''); put('ct', btn('again', 'Yeni oyun', 'p') + ' &nbsp;' + (N ? btn('exit', 'Oyun seçimi', '') : ''))
}

// Telefon
function phone() {
  var v = V, p = me(), b = '', i, r = v.role, boss = v.boss == v.me, st = v.step; if (!p) return
  var live = st == 'PLAY' && v.card && (r == 'tell' || r == 'check'), cls = 'ph tp1' + (st != 'LOBBY' && st != 'OVER' ? ' fr' + (r == 'tell' ? ' gld' : '') : ''), cap = st == 'LOBBY' ? (solo() ? 'Takımsız oyun' : esc(v.names[p.team])) : ({ tell: 'Sen anlatıyorsun!', guess: 'Tahmin et, sesli söyle!', check: esc(by(v.teller).name) + ' anlatıyor, sen denetle!', watch: 'Oyunu izliyorsun' })[r]
  if (st == 'OVER') cap = 'Oyun bitti'; if (st == 'SUM') cap = 'Tur bitti'
  frame('ph', '<div class="ph" id="pp"><div class="hd row" id="hd"></div><div class="bar tb" id="pb"><i id="fill"></i><b id="ps"></b></div><div id="bd"></div></div>'); $('pp').className = cls
  var s = ''; if (v.sides && st != 'LOBBY') for (i = 0; i < v.sides.length; i++) s += '<span class="sk' + (v.sides[i].id == p.side ? ' mine' : '') + '" style="background:' + sc(v.sides[i])[0] + '">' + pts0(v.sides[i].score) + '</span>'
  put('hd', av(p) + '<span class="grow cut"><b class="cut" style="display:block;font-size:1.150em;line-height:1.100">' + esc(p.name) + '</b><small class="' + (r == 'tell' && st != 'OVER' ? 'gold' : 'dim') + '">' + cap + '</small></span>' + s)
  $('pb').style.display = st == 'PLAY' && r != 'guess' && r != 'watch' ? 'block' : 'none'
  var L = v.log || [], lt = null; for (i = L.length - 1; i >= 0 && !lt; i--) if (L[i].r == 't') lt = L[i]
  if (st == 'LOBBY') b = plobby(p, boss)
  else if (st == 'OVER') { var w = won(p); b = '<div class="res">' + (w ? medal(0).replace('md', 'mk') : '') + '<h1>' + (p.side < 0 ? 'Oyun bitti' : w ? 'Kazandınız!'.replace('dınız', solo() ? 'dın' : 'dınız') : 'Bu sefer olmadı') + '</h1><p style="margin:.7em 0 1.200em">' + p.right + ' kart bildirdin' + (p.buzz ? ', ' + p.buzz + ' tabu yakaladın' : '') + '</p>' + (boss ? btn('again', 'Yeni oyun', 'p w') : '') + btn('leave', 'Ayrıl', 's') + '</div>' }
  else if (v.paused && v.why != 'teller') b = '<div class="res"><h1>Oyun durdu</h1><p class="dim" style="margin:.6em 0 1em">' + (why() || 'Televizyondaki oyun ekranı bekleniyor') + '</p>' + (boss && v.held ? btn('hold', 'Devam et', 'p') : '') + '</div>'
  else if (st == 'READY') b = '<div class="res">' + (r == 'tell' ? '<div class="el">Sıra sende!</div>' + (v.spin != null ? '<div class="spx">' + esc(v.spinText) + '</div>' : '') + '<p style="margin:.4em 0 1.400em">Kartı kimseye gösterme. ' + (v.left < v.dur ? 'Kalan süre: ' + Math.ceil(v.left / 1000) + ' sn.' : 'Bastığında ' + v.dur / 1000 + ' saniye başlar.') + '</p>' + btn('ready', 'Hazırım', 'p w xl') : '<div class="ava">' + av(by(v.teller)) + '</div><h1>' + esc(by(v.teller).name) + ' anlatacak</h1>' + (v.spin != null ? '<div class="spx">' + esc(v.spinText) + '</div>' : '') + '<p class="dim" style="margin-top:.7em">' + (r == 'guess' ? 'Sen bileceksin. Aklına geleni yüksek sesle söyle.' : r == 'check' ? 'Kart sende de açılacak. Yasak kelimeyi duyunca üstüne bas.' : 'Sıradaki oyunda sen de varsın.') + '</p>') + '</div>'
  else if (st == 'SUM') { var y = L.filter(function (e) { return e.r == 'y' }).length; b = '<div class="scr"><h1 class="mid">Süre doldu!</h1><p class="mid" style="margin:.3em 0 .8em">' + (r == 'tell' ? '<b class="gold">' + y + ' kart</b> bildirdin' : esc(by(v.teller).name) + ' <b class="gold">' + y + ' kart</b> bildirdi') + '</p>'; for (i = 0; i < L.length; i++) b += '<div class="lr">' + mark(L[i].r) + '<span class="grow"><b>' + esc(L[i].card.w) + '</b>' + (L[i].r == 't' ? '<small>' + esc(whyx(L[i])) + '</small>' : L[i].r == 'u' ? '<small>Süre bitti</small>' : L[i].r == 'x' ? '<small>Düdük geri alındı</small>' : '') + '</span>' + (L[i].r == 't' && r == 'check' ? '<button class="btn s f" data-a="undo" data-v="' + L[i].no + '">Geri al</button>' : '<b>' + (L[i].r == 't' && v.rules.rival ? '' : pts(L[i].pts)) + '</b>') + '</div>'; b += '</div>' + (boss ? btn('next', 'Sıradaki tur', 'p w') : '') }
  else if (live && r == 'tell') b = '<div class="pl2"><div class="pk1" id="sw1">' + kart(v.card) + (v.spin != null ? '<p class="spx">' + esc(v.spinText) + '</p>' : '') + '</div><div class="pr2"><div class="row two"><button class="ab yes f" data-a="yes"><span>' + OK + '<span>Bildi!<small>yukarı kaydır</small></span></span></button><button class="ab pas f" data-a="pass"' + (v.pass == 0 ? ' disabled' : '') + '><span><span>Pas<small>' + (v.pass < 0 ? 'Sınırsız' : v.pass ? v.pass + ' kaldı' : 'Bitti') + '</small></span></span></button></div><button class="ab oop f" data-a="oops">Ağzımdan yasak kelime kaçtı</button>' + strip(L) + '</div></div>'
  else if (live) b = '<div class="pl2"><div class="pk1"><p class="mid ipu">Yasak kelimeyi duyunca üstüne bas</p>' + kart(v.card, true) + '</div><div class="pr2"><div class="row two ks"><button class="ab f" data-a="foul" data-v="hand">El kol oynattı</button><button class="ab f" data-a="foul" data-v="' + (v.speech ? 'wheel' : 'part') + '">' + (v.speech ? 'Çarka uymadı' : 'Kelimenin parçası') + '</button></div><button class="dud f" data-a="foul" data-v="">' + DUD + '<b>Tabu!</b></button>' + (lt ? '<div class="un row"><b class="grow">' + esc(lt.card.w) + ': ' + esc(whyx(lt)) + '</b><button class="f" data-a="undo" data-v="' + lt.no + '">Geri al</button></div>' : '<div class="un row emp">Yanlış basarsan buradan geri alırsın</div>') + '</div></div>'
  else { var e = L[L.length - 1], em = ''; for (i = 0; i < 4; i++) em += '<button class="eb f" data-a="emo" data-v="' + i + '">' + EMO[i] + '</button>'
    b = '<div class="gs"><div class="g1">' + ring('rg') + '<div class="g2"><div class="ava on">' + av(by(v.teller)) + '</div>' + BACK + '</div><p class="dim">' + (v.why == 'teller' ? why() : esc(by(v.teller).name) + ' anlatıyor, kelime sende görünmez') + '</p>' + (v.spin != null ? '<div class="spx">' + esc(v.spinText) + '</div>' : '') + '</div><div class="g3"><div class="gl r' + (e ? e.r : '') + '" data-n="' + (e ? e.no : 0) + '">' + (e ? mark(e.r) + '<b class="grow">' + esc(e.card.w) + (e.r == 'y' ? ' bilindi!' : e.r == 't' ? ' tabu oldu' : e.r == 'x' ? ' geri alındı' : ' pas geçildi') + '</b><b>' + (e.r == 'y' ? pts(e.pts) : '') + '</b>' : '<b class="grow mid">Haydi, ilk kart geliyor</b>') + '</div>' + strip(L.slice(0, -1)) + '<p class="dim sm mid" style="margin:.7em 0 .4em">Televizyona tepki gönder</p><div class="row ebs">' + em + '</div></div></div>' }
  put('bd', b); time()
}
function strip(L) { var h = '', i, n = Math.max(0, L.length - 4); for (i = L.length - 1; i >= n; i--) h += '<span>' + mark(L[i].r) + esc(L[i].card.w) + '</span>'; return '<div class="stp">' + (h || '<span class="dim">Bilinen kartlar burada birikir</span>') + '</div>' }
function plobby(p, boss) {
  var h = '<div class="scr">' + '<div class="mid" style="margin:.6em 0 1em">' + LOGO + '</div>', i
  if (!solo()) { h += '<h3>Takımını seç</h3><div class="tch">'; for (i = 0; i < V.rules.teams; i++) h += '<button class="tb1 f' + (p.team == i ? ' on' : '') + '" style="' + grad(TC[i]) + '" data-a="team" data-v="' + i + '"><b class="cut">' + esc(V.names[i]) + '</b><small class="cut">' + (V.players.filter(function (q) { return q.team == i }).map(function (q) { return esc(q.name) }).join(', ') || 'Boş') + '</small></button>'; h += '</div>' + btn('tname', 'Takımın adını değiştir', 's w') } else h += '<p class="mid">Üç kişilik oyun: her tur biriniz anlatır, biriniz bilir, biriniz denetler.</p>'
  h += btn('own', 'Kendi kelimeni ekle' + (V.own.length ? ' (' + V.own.length + ')' : ''), 's w') + '<p class="hint sm mid">' + esc(V.blocked || V.hint || '') + '</p></div>'
  return h + (boss ? btn('start', 'Oyunu başlat', V.blocked ? 'w' : 'p w') : '<p class="mid dim" style="padding:.6em">Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's w')
}

// Süre
function time() {
  if (!V || V.left == null) return
  var l = Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()), s = Math.ceil(l / 1000), f = Math.min(1, l / V.dur), play = V.step == 'PLAY', hot = play && s <= 10, el = $('rg'), i
  if ($('tm')) $('tm').textContent = s + ' sn'
  if (el) { el.className = 'rg' + (hot ? ' hot' : ''); el.querySelector('.arc').setAttribute('stroke-dashoffset', 270.200 * (1 - f)); el.querySelector('.arc').setAttribute('stroke', hot ? '#FF4D63' : '#FFD04A'); el.querySelector('.sec').textContent = s }
  if ($('fill')) { $('fill').style.width = f * 100 + '%'; $('ps').textContent = s + ' saniye'; $('pb').className = 'bar tb' + (hot ? ' hot' : '') }
  if (play && !V.paused) $('vg').className = hot ? 'on' : ''
  if (hot && s != tickS && s > 0 && frozen < 0) { if (board) { SND.heart(); if (s == 10) talk('son', 0, 2500) } else if (s == 10 && V.role == 'tell') buzz(); tickS = s }
}
setInterval(time, 100)

// Düğmeler
var A = App.act, sheetKeep = null, shut0 = A.shut
A.shut = function () { sheetKeep = null; shut0() }
A.mode = function (v) { send({ t: 'rules', v: { mode: +v } }) }; A.set = function (v) { var o = {}; v = v.split(' '); o[v[0]] = +v[1]; send({ t: 'rules', v: o }) }; A.sw = function (k) { var o = {}; o[k] = !V.rules[k]; send({ t: 'rules', v: o }) }
A.topic = function (v) { send({ t: 'topic', n: V.topics[+v].n }) }; A.shuffle = function () { send({ t: 'shuffle' }) }; A.mv = function (v) { var p = by(+v); send({ t: 'team', id: +v, to: (p.team + 1) % V.rules.teams }) }; A.team = function (v) { send({ t: 'team', to: +v }) }
A.ready = function () { send({ t: 'ready' }) }; A.skip = function () { openSheet('Sıra geçilsin mi?', 'Bu tur burada biter, bilinen kartların puanı kalır.', btn('shut', 'Vazgeç', 'p') + btn('skipok', 'Evet, sırayı geç', '')) }; A.skipok = function () { if (heldBy) send({ t: 'hold', on: false }); heldBy = false; closeSheet(); send({ t: 'skip' }) }
/** Aynı kart için bir kez gönderilir; kart yeni açıldıysa kısa bekleme, çift dokunuş sıradaki kartı yakmasın. */
function act(m) { if (sent == V.no || Date.now() - cardAt < 350) return; sent = V.no; m.no = V.no; send(m); setTimeout(function () { sent = 0 }, 1200) }
A.yes = function () { act({ t: 'yes' }) }; A.pass = function () { if (V.pass) act({ t: 'pass' }) }; A.oops = function () { act({ t: 'oops' }) }
/** Düdük: kart az önce değiştiyse önceki karta sayılır, denetleyen onu duyup basmıştır. */
function no() { var l = V.log[V.log.length - 1]; return Date.now() - cardAt < 700 && l && l.r == 'y' ? l.no : V.no }
function blow(m) { var n = no(); if (sent == n) return; sent = m.no = n; m.t = 'buzz'; send(m); setTimeout(function () { sent = 0 }, 1200) }
A.buzz = function (v) { blow({ i: +v }) }; A.foul = function (v) { blow({ k: v }) }; A.undo = function (v) { send({ t: 'undo', no: +v }) }
A.emo = function (v) { send({ t: 'emo', k: +v }); buzz() }
A.tname = function () { sheetKeep = 'name'; openSheet('Takımın adı', 'En çok 14 harf', '<input class="inp" id="tn" maxlength="14" autocomplete="off" value="' + esc(V.names[me().team]) + '">' + btn('tnok', 'Kaydet', 'p') + btn('shut', 'Vazgeç', '')) }
A.tnok = function () { send({ t: 'tname', x: $('tn').value }); A.shut() }
function words() {
  var h = '', o = V.own || [], i; sheetKeep = 'words'; for (i = 0; i < o.length; i++) h += '<div class="ow row"><b class="grow cut">' + esc(o[i]) + '</b><button class="btn s f" data-a="unword" data-v="' + i + '">Sil</button></div>'
  openSheet('Kendi kelimeleriniz', board && TV ? 'Aile şakaları, tanıdıklar, evinizin kelimeleri: telefonundaki “Kendi kelimeni ekle” düğmesinden yazılır, “Bizim kelimeler” konusunda çıkar.' : 'Tanıdıklar, aile şakaları, sizin kelimeleriniz. “Bizim kelimeler” konusunda çıkar.', (board && TV ? '' : '<input class="inp" id="ow" maxlength="40" autocomplete="off" placeholder="Anlatılacak kelime"><input class="inp" id="ob" maxlength="180" autocomplete="off" placeholder="4-7 yasak kelime, virgülle">' + btn('word', 'Ekle', 'p')) + (h ? '<div class="ows">' + h + '</div>' : '') + btn('shut', 'Kapat', board && TV ? 'p' : ''))
}
A.own = words; A.word = function () { var w = $('ow').value.trim(), b = $('ob').value.trim(); if (!w || b.split(',').filter(function (x) { return x.trim() }).length < 4) return toast(w ? 'En az 4 yasak kelime yaz, virgülle ayır' : 'Kelimeyi yaz'); send({ t: 'word', w: w, ban: b }) }; A.unword = function (v) { send({ t: 'unword', w: V.own[+v] }) }
;['leave', 'finish', 'quit'].forEach(function (k) { var f = A[k]; A[k] = function (v) { sheetKeep = null; f(v) } })

// Kartı yukarı kaydırmak "Bildi!" demektir
var ty = null; document.addEventListener('touchstart', function (e) { var n = e.target; ty = null; while (n && n.id != 'sw1') n = n.parentNode; if (n) ty = e.touches[0].clientY }, false); document.addEventListener('touchend', function (e) { if (ty != null && ty - e.changedTouches[0].clientY > 60) A.yes(); ty = null }, false)

window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (ask) return false
  if (board && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  var on = board && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', board ? (on ? 'Oyun kaldığı yerde durur, geri dönünce aynı turdan sürer.' : 'Sonuçlar kapanır.') : 'Yerin ve puanın durur, istediğin zaman dönebilirsin.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (on ? btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
size(); draw(); if (!ask) connect()
})()
