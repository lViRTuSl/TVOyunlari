// TVuno ekranları, ortak parçalar bilgi/ortak.js'de, kart çizimleri kart.js'dedir. Kurallar sunucudadır (uno/Engine.kt).
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır.
(function () {
'use strict'
var LOGO = App.logo, weak = !!(N && N.weak && N.weak()), endAt = 0, frozen = -1, lastQ = -1, lastStep = '', lastRound = 0
var SND = {
  play: function () { tone(330, 0, .07, .12, 'square'); tone(495, .05, .09, .1) }, draw: function () { tone(240, 0, .05, .08, 'square'); tone(300, .04, .05, .06, 'square') }, turn: function () { tune([659, 880], .09, .16) }, bad: function () { tune([220, 165], .12, .22, .14, 'sawtooth') },
  color: function () { tune([523, 659, 784, 1047], .06, .3, .14) }, fire: function () { tune([196, 147, 110], .1, .34, .2, 'sawtooth') }, skip: function () { tune([440, 330], .09, .14, .12, 'square') }, rev: function () { tune([392, 523, 392], .07, .12, .12) }, one: function () { tune([784, 1047, 1319], .08, .2, .18) },
  shot: function () { tone(90, 0, .22, .3, 'sawtooth'); tone(60, .02, .3, .3) }, chute: function () { tune([1047, 988, 880, 784, 659], .12, .24, .1, 'sine') }, flip: function () { tune([262, 370, 523, 740], .07, .3, .13, 'sawtooth') }, win: function () { tune([523, 659, 784, 1047, 784, 1047, 1319], .13, .32, .18) }, swap: function () { tune([523, 440, 523, 659], .07, .12, .13) }
}
// Kayıtlı sesler varsa onlar çalar (tools/uno/ses.py), yoksa yukarıdaki tonlar. Oyun sesleri masadan, sıra sesi telefondan çıkar
var TONE = SND, REC = { play: ['ucus1', 'ucus2', 'ucus3'], draw: ['cek'], turn: ['sira'], bad: ['eyvah'], color: ['renk'], skip: ['yay'], rev: ['yon'], one: ['tek'], shot: ['patla'], bomb: ['bomba'], chute: ['parasut'], flip: ['karanlik'], win: ['kazan'], swap: ['degis'], deal: ['basla'] }, VOL = { draw: .5, play: .8, turn: .9, color: .7, bad: .8 }, PS = {}
var VOICE = ['basla', 'tek', 'tek2', 'yon', 'yon2', 'pas', 'parasut', 'ceza', 'ceza2', 'ceza3', 'renk', 'degis', 'ele', 'yaka', 'hakli', 'bosa', 'karanlik', 'el', 'kazan'], said = 0
TONE.deal = TONE.swap; TONE.bomb = TONE.shot; SND = {}
Object.keys(REC).forEach(function (k) { PS[k] = function () { var l = REC[k]; return sample(l[Math.floor(Math.random() * l.length)], VOL[k] || 1) || TONE[k]() }; SND[k] = function () { if (board || own) PS[k]() } })
/** Kısa konuşma, yalnız masadan. Üst üste binmesin diye arada en az beş saniye olur, büyük anlar beklemez. */
function talk(l, at, big) { var t = Date.now(); if (!(board || own) || !big && t - said < 5000) return; l = l.split(' '); if (sample('k_' + l[Math.floor(Math.random() * l.length)], 1, at)) said = t + 1000 * (at || 0) }
function loadAll() { if (loadAll.ok) return; loadAll.ok = true; if (!board && !own) return load(['sira', 'ucus1', 'ucus2', 'ucus3', 'cek', 'eyvah', 'kazan', 'k_sira']); var l = [], k; for (k in REC) l = l.concat(REC[k]); load(l.concat(VOICE.concat(own ? ['sira'] : []).map(function (v) { return 'k_' + v }))) }
function low(s) { return s.toLocaleLowerCase('tr') }
function seat(at) { for (var i = 0; V && i < V.players.length; i++) if (V.players[i].at === at) return V.players[i]; return { name: '?', color: 0 } }
function nm(at) { return esc(seat(at).name) }
function mode() { return V.rules.mode }
function sum(l) { return l.length }
function cname(c) { return '<b class="cn" style="background:' + Kart.pal(c).c + '">' + Kart.sym(c) + Kart.pal(c).n + '</b>' }

// Durum
App.view = function (m) {
  var fresh = !V || lastStep != m.step || lastRound != m.round; App.mode = m.rules.mode
  if (!m.g || !m.g.dark) { if (!m.g) Kart.set(false) }
  // Yeni elde olay sayacı baştan başlar
  if (!m.g || lastRound != m.round) lastQ = -1
  if (lastQ < 0) { queue = []; busy = false; clearTimeout(timer); $('fly').innerHTML = ''; $('fx').innerHTML = '' }
  var ev = [], i; if (m.g) for (i = 0; i < m.g.ev.length; i++) if (m.g.ev[i].q > lastQ && lastQ >= 0) ev.push(m.g.ev[i])
  if (m.g && m.g.ev.length) lastQ = Math.max(lastQ, m.g.ev[m.g.ev.length - 1].q); else if (!m.g) lastQ = -1; if (m.g && lastQ < 0) lastQ = 0
  if (board && m.g && lastStep == 'PLAY' && lastRound == m.round && (ev.length || busy)) { queue.push({ m: m, ev: ev, end: m.step != 'PLAY' }); return pump() }
  loadAll(); if (board) return apply(m, fresh)
  // Telefon: el ve düğmeler hemen değişir, küçük masa olayları sırayla canlandırıp arkadan gelir
  if (m.step != 'PLAY' && lastStep == 'PLAY' && lastRound == m.round && $('tb') && (ev.length || busy)) { queue.push({ m: m, ev: ev, end: true }); return pump() }
  if (fresh || !T) { queue = []; busy = false; clearTimeout(timer); T = m; feed = []; if (m.g) for (i = 0; i < m.g.ev.length; i++) note(m.g.ev[i], m) } else if (ev.length || busy) queue.push({ m: m, ev: ev }); else T = m
  apply(m, fresh); feel(ev, fresh); if (queue.length) pump()
}
function apply(m, fresh) {
  fresh = fresh || lastStep != m.step || lastRound != m.round; if (board) { T = m; if (fresh && m.step == 'PLAY' && lastStep && lastStep != 'PLAY') { SND.deal(); talk('basla', .8, true) } } V = m; W = null; lastStep = m.step; lastRound = m.round
  endAt = Date.now() + m.left; frozen = m.paused || m.left < 0 ? m.left : -1; if (m.g) Kart.set(m.g.dark)
  if (fresh) { if (sheet && m.step != 'PLAY') closeSheet(); if (m.step == 'OVER' || m.step == 'ROUND') { PS.win(); talk(m.step == 'OVER' ? 'kazan' : 'el', 1.900, true); confetti() } else $('fx').innerHTML = ''; hideBig() }
  if (fresh && small()) size()
  draw(); if (fresh && TV) focusMain()
}
window.draw = function () {
  if (ask) return drawAsk()
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  document.body.className = (V && V.g && V.g.dark ? 'dark' : '') + (board ? ' brd' : ' phn') + (weak ? ' weak' : '')
  if (W) { hideBig(); return drawWho() }
  if (!board && !(own && V.step == 'LOBBY')) return phone()
  if (V.step == 'LOBBY') lobby(); else if (V.step == 'PLAY') table(); else ends()
}

// Bekleme ekranı
function modeName() { return V.spec ? V.spec.modes[V.rules.mode].t : MODES[V.rules.mode] }
var MODES = ['Klasik', 'Acımasız', 'İki Yüzlü', 'Hep Joker', 'Kart Topu', 'Takım', 'Güç Kartı', 'Üç Yığın']
var MICON = [['n', 0, 7], ['x', -1, 10], ['f', 3, 0], ['w', -1, 0], ['hf', -1, 0], ['m', 2, 0], ['wf', -1, 0], ['two', 1, 0]]
function lobby() {
  var i, s = V.spec, m = s.modes[V.rules.mode], t = '', w = '', p = '', n = V.players.length, l = '', bs = '', lv = ''
  for (i = 0; i < s.modes.length; i++) t += '<div class="mo"><button class="f' + (i == V.rules.mode ? ' on' : '') + '" data-a="mode" data-v="' + i + '" data-k="m' + i + '"><span class="fb">' + Kart.icon(MICON[i][0], MICON[i][2], MICON[i][1] < 0 ? '#fff' : Kart.pal(MICON[i][1]).c) + '<span class="grow"><b>' + s.modes[i].t + '</b><small>' + s.modes[i].x + '</small></span></span></button></div>'
  for (i = 0; i < s.sw.length; i++) { var k = s.sw[i].k, must = m.must.indexOf(k) >= 0; if (m.off.indexOf(k) >= 0) continue; w += '<div class="sw"><button class="f' + (V.rules[k] ? ' on' : '') + '"' + (must ? ' disabled' : '') + ' data-a="sw" data-v="' + k + '" data-k="s' + k + '"><i></i><span class="grow"><b>' + s.sw[i].t + '</b><small>' + s.sw[i].x + '</small></span></button></div>' }
  for (i = 0; i < s.limits.length; i++) l += '<button class="f' + (V.rules.limit == s.limits[i] ? ' on' : '') + '" data-a="limit" data-v="' + s.limits[i] + '" data-k="l' + i + '">' + (s.limits[i] ? s.limits[i] + ' sn' : 'Sınırsız') + '</button>'
  for (i = 0; i < s.bots.length; i++) bs += '<button class="f' + (V.rules.bots == s.bots[i] ? ' on' : '') + '" data-a="bots" data-v="' + s.bots[i] + '" data-k="b' + i + '">' + (s.bots[i] < 0 ? 'Oto' : s.bots[i] || 'Yok') + '</button>'
  for (i = 0; i < s.levels.length; i++) lv += '<button class="f' + (V.rules.level == i ? ' on' : '') + '" data-a="level" data-v="' + i + '" data-k="v' + i + '">' + s.levels[i] + '</button>'
  for (i = 0; i < n; i++) p += '<span class="pp' + (V.players[i].on ? '' : ' off') + '">' + av(V.players[i]) + esc(V.players[i].name) + '</span>'
  if (V.bots && n) p += '<span class="pp">' + av({ bot: true, color: 3 }) + V.bots + ' bilgisayar</span>'
  var head = LOGO + '<div class="grow"></div>' + (V.saved.length ? btn('shelf', 'Kayıtlı oyunlar (' + V.saved.length + ')', 's') + ' &nbsp;' : '') + (N ? btn('exit', 'Oyun seçimi', 's') : ''), go = btn('start', V.blocked ? V.blocked : n == 1 && V.bots ? 'Bilgisayara karşı başla' : 'Oyunu başlat', V.blocked ? '' : 'p', V.blocked ? 'data-off="1"' : ''), lim = '<h3>Hamle süresi</h3><div class="seg">' + l + '</div>', rob = '<h3>Bilgisayar</h3><div class="seg">' + bs + '</div>', pow = '<div class="seg">' + lv + '</div>', set = '<div class="mos">' + t + '</div><div class="sws">' + w + '</div>'
  var side = Sohbet.card() + (V.url ? QR.svg(V.url) + '<p style="margin-top:.7em;font-weight:700">' + (own ? 'Arkadaşların okutup katılır' : 'Telefonunla okut, katıl') + '</p><p class="gold" style="font-weight:700">' + (guest ? '' : esc(V.url.replace(/^http:\/\/|\/$/g, ''))) + '</p>' : '<div class="card" style="padding:1.500em">' + (own ? 'Ev ağı yok, tek başına oynayabilirsin. Arkadaşların için Wi-Fi\'yi aç.' : 'Televizyon ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.') + '</div>') + '<div class="ppl">' + p + '</div>'
  if (small()) smallLobby(head, side, '<h3>Oyun türü</h3>' + set.replace('<div class="sws">', '<h3>Kurallar</h3><div class="sws">') + lim + rob + '<p class="dim sm" style="margin:.5em 0 .7em">Oto: tek başınaysan üç rakip oturur.</p>' + pow, go)
  else {
    frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
    put('ll', '<div class="row">' + head + ' &nbsp;' + go + '</div>' + set + '<div class="row lim">' + lim + '<div class="grow"></div>' + rob + '<div style="width:.7em"></div>' + pow + '</div>'); put('lr', side)
  }
  if (sheet == 'shelf') shelf()
}
function ago(t) { var d = Math.max(0, Date.now() - t) / 60000; return d < 60 ? Math.round(d) + ' dk önce' : d < 1440 ? Math.round(d / 60) + ' saat önce' : Math.round(d / 1440) + ' gün önce' }
function shelf() {
  var h = '', i; for (i = 0; i < V.saved.length && i < 5; i++) { var s = V.saved[i]; h += '<div class="sv row"><div class="grow"><b>' + MODES[s.mode] + (s.over ? ', bitti' : ', ' + s.round + '. el') + '</b><small class="cut">' + esc(s.names.join(', ')) + ' · ' + ago(s.at) + '</small></div>' + (s.over ? '' : btn('load', 'Sürdür', 's p', 'data-v="' + s.id + '"')) + ' &nbsp;' + btn('del', 'Sil', 's bad', 'data-v="' + s.id + '"') + '</div>' }
  if (!h) return closeSheet(); openSheet('Kayıtlı oyunlar', '', h + btn('shut', 'Kapat', '')); sheet = 'shelf'
}

// Masa: oyuncular çevrede, yığın ve deste ortada
var U = 16, PX = [], PY = [], S = 1
/** Dikey telefonda masa: oyuncular üstte ve altta ikişer sırada, saat yönünde. [sütun, sıra] */
var SLOT = [[0, 0], [1, 0], [1, 1], [1, 2], [1, 3], [0, 3], [-1, 3], [-1, 2], [-1, 1], [-1, 0]], SEAT = { 1: [5], 2: [0, 5], 3: [0, 4, 6], 4: [9, 1, 4, 6], 5: [9, 0, 1, 4, 6], 6: [9, 0, 1, 4, 5, 6], 7: [8, 9, 0, 1, 4, 5, 6], 8: [8, 9, 0, 1, 2, 4, 5, 6], 9: [8, 9, 0, 1, 2, 3, 4, 5, 6], 10: [7, 8, 9, 0, 1, 2, 3, 4, 5, 6] }
function tall() { return small() && vw() < vh() }
App.fs = function (w, h, wide) { return wide ? Math.min(h / 38, w / 66) : V && V.step == 'PLAY' ? Math.min(w / 36, h / 68) : Math.max(13, Math.min(18, w / 25)) }
/** Masanın ortası ve kart eni. Televizyonda ekrana, telefonda elin üstünde kalan yere göre. */
var T = null, P = { cx: 0, cy: 0, cw: 0, rx: 21, ry: 10.400, kind: '' }, myAt = -1
function pgeo() {
  var w = vw(), h = vh(), wide = w > h * 1.120, md = $('md').getBoundingClientRect(), hd = $('hd').getBoundingClientRect(), hw = $('hw').getBoundingClientRect(), n = V.players.filter(function (p) { return p.at >= 0 }).length, k = n - 1, m7 = mode() == 7, cols = m7 ? 4 : 2, j, x, y, sw, sh, side = 0, top = k, tight, full, A, rem, mid, goal = !!V.goal, nm1 = $('nme')
  myAt = me().at; U = Math.min(15, wide ? h / 33 : w / 36); PX = []; PY = []
  if (wide) {
    var x0 = (nm1 ? nm1.getBoundingClientRect().right : 150) + U, each = (w - x0 - U * .5) / Math.max(1, k); tight = each < 11.300 * U; sw = tight ? Math.min(6.800, each / U - .200) : 11; sh = tight ? (goal ? 5 : 4) : goal ? 4.300 : 3; each = Math.min(each, 14 * U); x0 = w - U * .5 - each * k
    for (j = 1; j <= k; j++) { PX[(myAt + j) % n] = x0 + each * (j - .5); PY[(myAt + j) % n] = Math.max(sh * U / 2 + 2, hd.top + hd.height / 2) }
    y = Math.max(hd.bottom, sh * U + 6) / U; A = rem = hw.top / U - y; mid = w * .54 / U - 1; P.cx = w * .27; full = false
  } else {
    if (k > 3) { side = k > 5 ? 2 : 1; top = k - 2 * side } tight = k > 5 || m7 && k > 3; if (side == 2) U = Math.max(6.500, Math.min(U, md.height / ((goal ? 5 : 4) * 3 + 2.400))); A = md.height / U; full = !tight && A >= 19.600; sw = tight ? 6.800 : 11; sh = full ? 7.800 : tight ? (goal ? 5 : 4) : goal ? 4.300 : 3
    rem = A - sh - .800; mid = w / U - (side ? 2 * sw + 1.200 : 1); P.cx = w / 2; y = md.top / U + sh + .800
  }
  var c = Math.max(2.800, Math.min(8.600, (rem - 2.700) / 1.500, mid / (cols * 1.130))); P.cw = c * U; P.cy = (y + (rem - 2.200) / 2) * U; P.kind = full ? '' : tight ? ' nw' : ' cp'; P.sw = tight ? 'width:' + sw.toFixed(2) + 'em;margin-left:' + (-sw / 2).toFixed(2) + 'em;' : ''
  P.rx = Math.min(mid / 2 - .500, cols * c * .565 + 2.200); P.ry = Math.max(3, Math.min(rem / 2, c * .750 + 1.500))
  if (!wide) for (j = 1; j <= k; j++) {
    if (j <= side) { x = sw / 2 + .400; y = P.cy / U + (side == 1 ? 0 : j == 1 ? sh / 2 + .400 : -sh / 2 - .400) } else if (j <= side + top) { x = w / U * (j - side - .5) / top; y = md.top / U + sh / 2 + .200 } else { x = w / U - sw / 2 - .400; y = P.cy / U + (side == 1 ? 0 : j == k ? sh / 2 + .400 : -sh / 2 - .400) }
    PX[(myAt + j) % n] = x * U; PY[(myAt + j) % n] = y * U
  }
  PX[myAt] = w / 2; PY[myAt] = Math.min(h - 2 * U, hw.top + 2 * U)
  $('tb').style.fontSize = $('fly').style.fontSize = $('fx').style.fontSize = U + 'px'; return n
}
function geo() {
  if (!board) return pgeo()
  U = parseFloat(document.documentElement.style.fontSize); var w = vw(), h = vh(), l = V.players.filter(function (p) { return p.at >= 0 }), n = l.length, i, a, nar = w < h, q, x = Math.max(0, Math.min(4, (h / U - 68) / 2)); PX = []; PY = []
  for (i = 0; i < n; i++) {
    if (tall()) { q = SLOT[(SEAT[n] || SEAT[10])[i]]; PX[i] = w / 2 + q[0] * Math.min(12 * U, w / 2 - 6 * U); PY[i] = [(10.500 + x) * U, (19.500 + x) * U, h - (23.500 + x) * U, h - (14.500 + x) * U][q[1]]; continue }
    a = (-90 + 360 * i / n + (n == 2 ? 90 : 0)) * Math.PI / 180; PX[i] = w / 2 + Math.cos(a) * w * (nar ? .36 : .385); PY[i] = h * (nar ? .46 : .5) + Math.sin(a) * h * (nar ? .33 : .355)
  }
  return n
}
function pilePos(k) { if (!board) return [P.cx + (mode() == 7 ? (k - .5) * 1.130 : .570) * P.cw, P.cy]; var w = vw(), h = vh(), y = tall() ? h / 2 - 1.500 * U : h * (w < h ? .46 : .5); return mode() == 7 ? [w / 2 + (k * 8 - 4) * U, y] : [w / 2 + (tall() ? 4.200 : 4.700) * U, y] }
function deckPos() { return !board ? [P.cx - (mode() == 7 ? 1.695 : .570) * P.cw, P.cy] : [vw() / 2 - (mode() == 7 ? 12.500 : tall() ? 5 : 6) * U, pilePos(0)[1]] }
function cw() { return !board ? P.cw : (mode() == 7 ? 6.800 : tall() ? 7.200 : 8.600) * U }
function at(x, y) { return 'left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;' }
/** Sırası gelecek oyuncu. */
function nextAt(v) { var g = v.g, n = 0, i, a = g.cur, k = 0; for (i = 0; i < v.players.length; i++) if (v.players[i].at >= 0) n++; do { a = (a + g.dir + n) % n; for (i = 0; i < v.players.length; i++) if (v.players[i].at === a && !v.players[i].out) return a } while (++k < n); return -1 }
function table() {
  var g = T.g, n = geo(), rx = board ? tall() ? 16 : 21 : P.rx, ry = board ? 10.400 : P.ry, cx = board ? vw() / 2 : P.cx, i, h = '', c = g.piles[0].c, w = cw()
  if (board) frame('tab', '<div id="glow"></div><div id="ring"></div><div id="deck"></div><div id="piles"></div><div id="seats"></div><div id="pen"></div><div id="hud"></div><div id="say"></div>')
  if (frameKey != 'x' + n + vw() + mode()) { frameKey = 'x' + n + vw() + mode(); olds = [[], [], []] }
  var col = mode() == 7 || c < 0 ? '#5C7BD9' : Kart.pal(c).c
  $('glow').style.background = 'radial-gradient(ellipse at ' + (board ? '50% 50%' : cx.toFixed(0) + 'px ' + P.cy.toFixed(0) + 'px') + ', ' + col + ' 0%, rgba(0,0,0,0) ' + (board ? 62 : 48) + '%)'
  for (i = 0; i < 14; i++) { var a = i * 2 * Math.PI / 14, dg = Math.atan2(Math.cos(a) * ry, -Math.sin(a) * rx) * 180 / Math.PI + (g.dir < 0 ? 180 : 0), y0 = pilePos(0)[1]; h += '<i style="' + at(cx + Math.cos(a) * rx * U, y0 + Math.sin(a) * ry * U) + 'color:' + col + ';transform:rotate(' + dg.toFixed(0) + 'deg)"><b style="animation-delay:' + ((g.dir > 0 ? i : 14 - i) * .11).toFixed(2) + 's;-webkit-animation-delay:' + ((g.dir > 0 ? i : 14 - i) * .11).toFixed(2) + 's"></b></i>' }
  put('ring', h)
  var d = deckPos(); put('deck', '<div class="dk" style="' + at(d[0], d[1]) + 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px">' + (g.deck > 20 ? '<div class="u2">' + Kart.back + '</div>' : '') + (g.deck > 1 ? '<div class="u1">' + Kart.back + '</div>' : '') + (g.deck ? Kart.back : '<div class="mt"></div>') + (V.rules.cannon ? '<div class="can">' + Kart.icon('hf', 0, '#fff') + '</div>' : '') + '<span>' + g.deck + '</span></div>')
  drawPiles(g); drawSeats(g)
  var pn = g.pen ? '+' + g.pen : g.penColor >= 0 ? Kart.pal(g.penColor).n + ' gelene kadar' : ''
  put('pen', pn ? '<div class="pn' + (g.pen > 5 ? ' hot' : '') + '" style="' + at(board ? cx - .8 * U : cx, board ? pilePos(0)[1] - (tall() ? 7.400 : 8.800) * U : P.cy - P.cw * .700) + '">' + pn + '</div>' : '')
  if (board) put('hud', '<div class="hl"><b>TV<i>uno</i></b><span>' + MODES[mode()] + (V.goal ? ' · ' + V.round + '. el · hedef ' + dots(V.goal) : '') + '</span></div>' + (V.url ? '<div class="hq">' + QR.svg(V.url) + '</div>' : '') + '<div class="hb">' + btn('hold', V.held ? 'Devam et' : 'Duraklat', 's') + '</div>' + (V.paused ? '<div class="hp">' + (V.held ? 'Oyun duraklatıldı' : 'Telefonların bağlanması bekleniyor') + '</div>' : ''))
}
var frameKey = '', olds = [[], [], []]
function drawPiles(g) {
  var h = '', w = cw(), i, j
  for (i = 0; i < g.piles.length; i++) {
    var p = g.piles[i], q = pilePos(i), top = JSON.stringify(p.f), o = olds[i]; if (!o.length || o[o.length - 1].t != top || o[o.length - 1].n != p.n) { o.push({ t: top, n: p.n, r: (p.n * 47 % 25) - 12 }); while (o.length > 5) o.shift() }
    h += '<div class="pi' + (p.lit ? '' : ' unlit') + (mode() == 7 ? ' h' + p.heat : '') + '" style="' + at(q[0], q[1]) + 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px">'
    for (j = 0; j < o.length; j++) { var last = j == o.length - 1, f = JSON.parse(o[j].t); h += '<div class="pc1" style="transform:rotate(' + o[j].r + 'deg)">' + Kart.face(f, last && f[1] < 0 ? p.c : -1) + '</div>' }
    h += (mode() == 7 ? '<div class="lamp"></div>' : p.c >= 0 ? '<div class="now">' + cname(p.c) + '</div>' : '') + '</div>'
  }
  put('piles', h)
}
function drawSeats(g) {
  var h = '', i, l = T.players, nx = board || g.over ? -1 : nextAt(T)
  for (i = 0; i < l.length; i++) {
    var p = l[i]; if (p.at < 0 || !board && p.at == myAt) continue; var on = !g.over && g.wait.indexOf(p.at) >= 0, k = Math.min(p.cards, board ? 9 : 7), b = '', j; for (j = 0; j < k; j++) b += '<i style="left:' + (j - (k - 1) / 2) * .95 + 'em;transform:rotate(' + (j - (k - 1) / 2) * 5 + 'deg)">' + Kart.back + '</i>'
    h += '<div id="s' + p.at + '" class="st' + (on ? ' on' : '') + (p.out ? ' out' : '') + (p.on ? '' : ' off') + (p.cards == 1 && !p.out ? ' one' : '') + (board ? '' : P.kind + (p.at == nx && !on ? ' nx' : '')) + '" style="' + at(PX[p.at], PY[p.at]) + (board ? '' : P.sw) + (mode() == 5 ? 'border-color:' + hue(p.team * 5 + 2) : '') + '">' + (!board && P.kind ? '' : '<div class="bk">' + b + '</div>') + '<div class="nmr">' + av(p) + '<b class="cut">' + esc(p.name) + '</b><u>' + (p.out ? '✕' : p.cards) + '</u></div>' + (!board && P.kind == ' nw' ? '<small class="nn cut">' + esc(p.name) + '</small>' : '') + (V.goal ? '<small>' + dots(p.score) + ' puan</small>' : '') + (mode() == 6 ? '<em class="' + (p.power ? 'gr' : 'rd') + '"></em>' : '') + (p.said && p.cards == 1 ? '<strong>TVUNO!</strong>' : '') + (on && board ? '<s id="tm"></s>' : '') + '</div>'
  }
  put('seats', h)
}

// Olay sırası: televizyon olayları tek tek canlandırır, sonra masanın son hâlini çizer. Geride kalırsa hızlanır
var queue = [], busy = false, timer = 0
function pump() {
  if (busy) return; var q = queue.shift(); if (!q) return; busy = true; S = queue.length > 3 ? .3 : queue.length > 1 ? .6 : 1
  // Yavaş televizyon oyunun gerisinde kalırsa ara olaylar canlandırılmadan geçilir
  if (queue.length > 5) { if (!board) for (var j = 0; j < q.ev.length; j++) note(q.ev[j], q.m); q.ev = [] }
  var i = 0; (function step() { if (i < q.ev.length) { var ms = 0; if (!board) note(q.ev[i], q.m); try { ms = stage(q.ev[i++], q.m) } catch (e) { setTimeout(function () { throw e }) } timer = setTimeout(step, ms * S) } else { busy = false; var kp = $('fly').querySelectorAll('.kp'); for (i = 0; i < kp.length; i++) $('fly').removeChild(kp[i]); if (!board) { T = q.end || queue.length ? q.m : V; if (!T.g) T = q.m; if ($('tb')) table(); if (!q.end) return pump(); busy = true } if (q.end) { timer = setTimeout(function () { busy = false; queue = []; apply(q.m, true) }, 900) } else { apply(q.m, false); pump() } } })()
}
function el(cls, html, css, ms, box) { var d = document.createElement('div'); d.className = cls; d.innerHTML = html; d.style.cssText = css || ''; $(box || 'fly').appendChild(d); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, ms); return d }
function tf(d, x, y, r, s) { d.style.webkitTransform = d.style.transform = 'translate(' + x + 'px,' + y + 'px) rotate(' + r + 'deg) scale(' + s + ')' }
/** Bir kartı uçurur. */
function fly(html, a, b, ms, wait, r, s0, s1, cls) {
  var w = cw(), d = el('fc ' + (cls || ''), html, 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px', cls == 'kp' ? 9000 : ms + wait + 60); ms *= S; wait *= S
  tf(d, a[0], a[1], r - 200, s0); d.style.opacity = wait ? 0 : 1
  setTimeout(function () { d.style.opacity = 1; d.style.webkitTransition = '-webkit-transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.style.transition = 'transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.offsetWidth; tf(d, b[0], b[1], r, s1) }, wait + 20)
}
function sp(p) { return [PX[p] || 0, PY[p] || 0] }
function pop(p, html, cls) { var a = sp(p); if (!board) a = [Math.max(7 * U, Math.min(vw() - 7 * U, a[0])), a[1]]; el('pp1 ' + (cls || ''), html, at(a[0], a[1]), 1500) }
function banner(html, cls) { el('bn ' + (cls || ''), '<div>' + html + '</div>', '', 1900) }
function flames(x, y, big) { var i, n = weak ? 7 : big ? 22 : 13, w = (big ? 13 : 7) * U; for (i = 0; i < n; i++) el('fl', FL, 'left:' + (x + (Math.random() - .5) * w).toFixed(0) + 'px;top:' + (y + (Math.random() - .3) * 2 * U).toFixed(0) + 'px;font-size:' + (U * (2.500 + Math.random() * (big ? 5 : 3))).toFixed(0) + 'px;animation-delay:' + (Math.random() * .5).toFixed(2) + 's;-webkit-animation-delay:' + (Math.random() * .5).toFixed(2) + 's', 1900) }
var FL = '<svg viewBox="-20 -26 40 50"><path fill="#FF5A1F" d="M2-23C4-10 18-8 18 6A18 17 0 0 1-18 6C-18-3-10-7-9-15-4-10-2-7-2-7S3-12 2-23z"/><path fill="#FFB02E" d="M1-12C2-3 12-1 12 8A12 12 0 0 1-12 8C-12 2-7 0-6-6-3-3-1-1-1-1S2-6 1-12z"/><path fill="#FFF0A8" d="M1 0C2 4 6 6 6 11A6 7 0 0 1-6 11C-6 7-3 5-1 0z"/></svg>'
function sparks(x, y, col, n) { if (weak) n = n / 3; for (var i = 0; i < n; i++) { var a = Math.random() * 6.300, r = (5 + Math.random() * 12) * U, d = el('sk', '', at(x, y) + 'background:' + (col || hue(i)) + ';transition:all .8s cubic-bezier(.1,.7,.3,1);-webkit-transition:all .8s cubic-bezier(.1,.7,.3,1)', 950); (function (d, a, r) { setTimeout(function () { tf(d, Math.cos(a) * r, Math.sin(a) * r, 300, .2); d.style.opacity = 0 }, 20) })(d, a, r) } }
/** Bomba düşer, patlar. */
var BMB = '<svg viewBox="-24 -34 48 60"><path d="M8-18Q12-30 22-26" fill="none" stroke="#C9A36A" stroke-width="4" stroke-linecap="round"/><path fill="#FFD04A" d="M22-34l2.500 5 5.500 1-4 4 1 6-5-3-5 3 1-6-4-4 5.500-1z"/><rect x="0" y="-21" width="12" height="9" rx="2" fill="#3A3F55" transform="rotate(20 6 -16)"/><circle r="19" cy="4" fill="#191C2B"/><circle r="19" cy="4" fill="none" stroke="#fff" stroke-width="2" opacity=".5"/><ellipse cx="-7" cy="-4" rx="5" ry="3.500" fill="#fff" opacity=".6" transform="rotate(-35 -7 -4)"/></svg>'
function bomb(a, big) { SND.bomb(); el('bmb', BMB, at(a[0], a[1]), 440); setTimeout(function () { el('bang', '', at(a[0], a[1]), 500); sparks(a[0], a[1], '#FFB02E', big ? 26 : 14); flames(a[0], a[1], big); shake(big) }, 420) }
function shake(k) { var a = $(board ? 'app' : 'tb'); if (!a) return; a.classList.remove('sh1', 'sh2'); a.offsetWidth; a.classList.add(k ? 'sh2' : 'sh1'); setTimeout(function () { a.classList.remove('sh1', 'sh2') }, 700) }
function wave(c) { SND.color(); var q = pilePos(0), p = Kart.pal(c); el('wv', '', at(q[0], q[1]) + 'background:' + p.c, 1100, 'fx'); el('wt', Kart.sym(c) + '<b>' + p.n + '</b>', 'color:#fff', 1500, 'fx'); sparks(q[0], q[1], p.c, 26) }

function stage(e, m) {
  var c = board ? vw() / 2 : P.cx, own = !board && e.p === myAt, q = pilePos(e.pile || 0), a = e.p == null ? q : sp(e.p), d = deckPos(), i, n; joke(e, m)
  switch (e.k) {
    case 'deal': return 0
    case 'play': SND.play(); if (!own) fly(Kart.face(e.f), a, q, 430, 0, (e.q * 31 % 25) - 12, .45, 1, 'kp'); if (mode() != 7) setTimeout(function () { if (e.f[1] < 0 && e.c >= 0) wave(e.c) }, 430 * S); if (e.flex) pop(e.p, 'GÜÇLÜ!', 'good')
      return e.f[1] < 0 && e.c >= 0 ? 1350 : 480
    case 'chute': SND.chute(); talk('parasut', .5, true); if (!board) c = vw() / 2; n = Math.min(e.l.length, 14); for (i = 0; i < n; i++) (function (i) { var x = c + (i - (n - 1) / 2) * Math.min(6 * U, (board ? 52 * U : vw() - 6 * U) / n); el('ch', CHU + '<div class="cc">' + Kart.face(e.l[i]) + '</div>', 'left:' + x + 'px;animation-delay:' + i * .09 * S + 's;-webkit-animation-delay:' + i * .09 * S + 's', 2300 + i * 90) })(i); if (n) banner('Paraşüt! ' + e.l.length + ' kart birden indi'); return n ? 1900 + n * 70 : 500
    case 'draw': case 'shot': n = Math.min(e.n, 10); if (e.k == 'shot') { SND.shot(); el('bang', '', at(d[0], d[1]), 500); if (!e.n) { pop(e.p, 'Boş atış!', 'good'); return 600 } shake(e.n > 3) }
      var bad = e.why != 'turn' && e.why != 'gift'; for (i = 0; i < n; i++) (function (i) { setTimeout(SND.draw, i * 90 * S); if (!own) fly(Kart.back, d, a, 420, i * 90, 0, 1, .3) })(i)
      if (e.n) setTimeout(function () { pop(e.p, '+' + e.n, bad ? 'bad' : ''); if (bad && e.n >= 4) { bomb(a, e.n >= 8); talk('ceza ceza2 ceza3', 1.500) } }, (n * 90 + 260) * S)
      return e.n ? n * 90 + (bad && e.n >= 4 ? 1500 : 420) : 60
    case 'skip': SND.skip(); talk('pas', .4); pop(e.p, 'PAS', 'bad'); return 550
    case 'skipall': SND.skip(); banner(nm(e.p) + ' herkesi atladı'); return 800
    case 'turn': SND.rev(); talk('yon yon2', .5); el('rv', Kart.icon('r', 0, '#fff'), at(c, pilePos(0)[1]), 900); return 600
    case 'swap': case 'gifted': SND.swap(); if (e.k == 'swap') talk('degis', .7); var b = sp(e.o); for (i = 0; i < (e.k == 'swap' ? 5 : 1); i++) { fly(Kart.back, a, b, 700, i * 60, 0, .4, .4); fly(Kart.back, b, a, 700, i * 60, 0, .4, .4) } banner(nm(e.p) + (e.k == 'swap' ? ' ile ' + nm(e.o) + ' el değişti' : ' ile ' + nm(e.o) + ' birer kart değişti')); return 1200
    case 'rotate': SND.swap(); talk('degis', .7); for (i = 0; i < PX.length; i++) for (var j = 0; j < 3; j++) fly(Kart.back, sp(i), sp((i + e.dir + PX.length) % PX.length), 800, j * 70, 0, .4, .4); banner('Bütün eller yana kaydı'); return 1300
    case 'flip': (e.dark ? SND.flip : SND.color)(); if (e.dark) talk('karanlik', .8, true); el('dkn', '', '', 1200, 'fx'); var ap = $(board ? 'app' : 'tb') || $('app'); ap.classList.add('spin3'); setTimeout(function () { Kart.set(e.dark); memo = {}; olds = [[], [], []]; ap.classList.remove('spin3') }, 620 * S); banner(e.dark ? 'Karanlık yüz!' : 'Aydınlık yüz!', 'xl'); return 1200
    case 'roulette': banner(nm(e.p) + ' renk seçiyor', 'xl'); return 700
    case 'color': wave(e.c); talk('renk', .6); return 1100
    case 'one': SND.one(); talk('tek tek2', .7); pop(e.p, 'TVUNO!', 'gold1'); sparks(a[0], a[1], null, 22); return 650
    case 'caught': SND.bad(); talk('yaka', .9); banner(nm(e.by) + ', ' + nm(e.p) + ' oyuncusunu yakaladı!'); return 800
    case 'judge': (e.guilty ? SND.one : SND.bad)(); talk(e.guilty ? 'hakli' : 'bosa', .9, true); banner(e.guilty ? 'İtiraz haklı! Cezayı ' + nm(e.o) + ' çekiyor' : 'İtiraz boşa çıktı, ' + nm(e.p) + ' 2 fazla çekiyor', 'xl'); return 1500
    case 'out': SND.shot(); talk('ele', .9, true); shake(1); sparks(a[0], a[1], '#FF5A1F', 34); flames(a[0], a[1], true); banner(nm(e.p) + ' elendi!', 'xl'); return 1700
    case 'burst': SND.shot(); shake(1); sparks(q[0], q[1], '#FFD04A', 30); banner('Yığın taştı! ' + nm(e.p) + ', ' + e.n + ' kart'); return 900
    case 'jump': SND.one(); pop(e.p, 'ARAYA GİRDİ!', 'gold1'); return 500
    case 'mate': banner('Sıra ortağa: ' + nm(e.o)); return 600
    case 'share': SND.swap(); for (i = 0; i < Math.min(e.n, 6); i++) fly(Kart.back, a, sp(e.o), 600, i * 70, 0, .4, .4); banner(nm(e.p) + ', ' + nm(e.o) + ' oyuncusuna ' + e.n + ' kart verdi'); return 1100
    case 'gift': banner(nm(e.p) + ' ve ' + nm(e.o) + ' kart seçiyor'); return 500
    case 'power': SND.rev(); banner('Güçler çevrildi'); return 600
    case 'clear': SND.color(); sparks(q[0], q[1], '#5DE6A8', 20); return 400
    case 'mix': banner('Deste karıldı'); return 400
    case 'over': pop(e.p, 'KAZANDI!', 'gold1'); sparks(a[0], a[1], null, 50); if (e.stuck) banner('Deste bitti, eli en hafif olan kazandı'); return 900
  }
  return 0
}
var CHU = '<svg class="cu" viewBox="0 0 100 78"><path fill="#fff" d="M2 44A48 42 0 0 1 98 44Q82 30 66 44 50 30 34 44 18 30 2 44z"/><path fill="#E3303C" d="M34 44Q30 12 50 2 70 12 66 44 50 30 34 44z"/><path d="M4 44L46 77M34 44L48 77M66 44L52 77M96 44L54 77" stroke="#fff" stroke-width="1.500"/></svg>'

// Şakacı mod: yalnız yazı, kimseyi kırmaz
var JOKES = {
  pen: ['{p} markete gidip poşetle döndü', '{p}, kartlara bir koltuk daha açalım mı?', 'Bu el değil, telefon rehberi', '{p} koleksiyona başladı', 'Kargo geldi: {p}, imza alalım'], skip: ['{p} çay molasında', '{p}, bir durak sonra ineceksin', 'Sıra {p} oyuncusuna el sallayıp geçti'],
  turn: ['Navigasyon: geri dönün', 'Rüzgâr değişti, saçlar bozuldu'], one: ['{p} kapıda ayakkabılarını giyiyor', 'Dikkat, {p} bavulu topladı'], caught: ['{p} söylemeyi unuttu, komşular duydu', 'Dalgınlık vergisi: 2 kart'], chute: ['Bugün hava kartlı, yer yer paraşütlü', '{p} balkonu temizledi'],
  swap: ['Komşuda pişer, bize de düşer', 'Etiketi üstündeydi, geri alınmaz'], out: ['{p} çayları tazelemeye gitti', '{p} artık baş yorumcu'], judge: ['Hakem düdüğü çaldı', 'Avukatını da getirseydin'], zero: ['Top nazlandı', 'Barut nemliymiş'], flip: ['Işıkları kim kapattı?', 'Madalyonun öteki yüzü'], win: ['{p} bulaşıktan kurtuldu', '{p} kumandayı hak etti']
}
function joke(e, m) {
  if (!m.rules.joke) return; var k = { skip: 'skip', turn: 'turn', one: 'one', caught: 'caught', chute: 'chute', swap: 'swap', rotate: 'swap', out: 'out', judge: 'judge', flip: 'flip', over: 'win' }[e.k] || (e.k == 'shot' && !e.n ? 'zero' : (e.k == 'draw' || e.k == 'shot') && e.n >= 4 ? 'pen' : ''), l = JOKES[k]
  if (!l || (k != 'out' && k != 'win' && k != 'pen' && e.q % 3)) return; var d = $('say'); if (d) { d.innerHTML = '<div>' + l[e.q % l.length].replace('{p}', nm(e.p)) + '</div>'; clearTimeout(joke.t); joke.t = setTimeout(function () { if ($('say')) $('say').innerHTML = '' }, 3800) }
}

// El sonu ve kürsü
function ends() {
  var l = V.players, over = V.step == 'OVER', i, h = '', r = '', o = l.length > 2 ? [1, 0, 2] : l.length == 2 ? [1, 0] : [0], top
  frame('over', '<div class="ov" id="ov"><h1 id="oh" class="mid"></h1><div class="pod" id="pod"></div><div class="rst" id="rs"></div><div class="mid" id="ct" style="margin-top:1em;text-align:center"></div></div>')
  top = V.g ? seat(V.g.winner) : l[0]
  put('oh', over ? '' : esc(top.name) + ' eli kazandı, +' + V.g.gained + ' puan')
  function info(p) { return V.goal ? p.wins + ' el kazandı' : p.at < 0 ? '' : p.out ? 'Elendi' : p.cards ? 'Elinde ' + p.cards + ' kart' : 'Eli bitti' }
  if (l.length) for (i = 0; i < o.length; i++) { var p = l[o[i]]; h += '<div class="pc p' + (o[i] + 1) + '">' + av(p) + '<div class="nm cut">' + esc(p.name) + '</div>' + medal(o[i]) + '<div class="bx"><b>' + (V.goal || p.score ? dots(p.score) : o[i] + 1 + '.') + '</b>' + info(p) + '</div></div>' }
  for (i = 3; i < l.length; i++) r += '<div class="rs"><div><span class="k">' + (i + 1) + '</span>' + av(l[i]) + '<span class="grow cut">' + esc(l[i].name) + '</span><span class="dim sm">' + info(l[i]) + '</span>' + (V.goal ? '<b class="gold" style="margin-left:1em">' + dots(l[i].score) + '</b>' : '') + '</div></div>'
  put('pod', h); put('rs', r); put('ct', over ? btn('again', 'Yeni oyun', 'p') + ' &nbsp;' + (N ? btn('exit', 'Oyun seçimi', '') : '') : btn('next', 'Sıradaki el', 'p') + '<span class="dim" style="margin-left:1em">Kendiliğinden başlar: <b id="tm"></b></span>')
}

// Telefon
var els = {}, order = [], focus = -1, sel = null, flash = {}, sent = -1, prevHand = null, lastDrawn = -1, wasTurn = false
function hand() { return V && V.hand || [] }
function card(id) { for (var i = 0, h = hand(); i < h.length; i++) if (h[i].id == id) return h[i]; return null }
/** Renk renk; her rengin başında özel kartları (en başta Paraşüt), sonra sayıları; jokerler en sağda. */
var RANK = { p: 0, two: 1, e: 2, s: 3, r: 4, f: 5, t: 6, d: 7, n: 9 }, WR = { w: 0, m: 1, wf: 1, cl: 1, gv: 2, r: 1, s: 2, s2: 3, wz: 4, ah: 5, hf: 6, ws: 7, wt: 8, td: 9, d: 9, wa: 9, wd: 10, wc: 10, wr: 11, x: 12 }
function key(c) { var f = c.f; return f[1] < 0 ? 9000 + (WR[f[0]] || 0) * 40 + f[2] : f[1] * 1000 + RANK[f[0]] * 40 + (f[0] == 'd' ? -f[2] : f[2]) }
function phone() {
  var v = V, p = me(), g = v.g; if (!p) return
  if (v.step == 'PLAY' && p.at >= 0) { if (p.out || !v.hand) v.hand = []; return play(p, g) }
  hideBig(); els = {}; prevHand = null
  var boss = v.boss == v.me, b = '<div class="res">'
  frame('ph', '<div class="ph"><div class="hd row" id="hd"></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  put('hd', face(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (v.goal && v.step != 'LOBBY' ? '<b class="gold" style="font-size:1.200em">' + dots(p.score) + '</b>' : ''))
  if (v.step == 'LOBBY') b += LOGO + '<h1 style="margin-top:.7em">Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">Oyun: ' + modeName() + '. Kartların bu ekranda açılacak.</p>' + (boss ? btn('start', v.blocked || 'Oyunu başlat', v.blocked ? 'w' : 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's')
  else if (v.step == 'PLAY') b += p.out ? '<h1>Elendin</h1><p class="dim" style="margin-top:.6em">25 karta ulaştın. Oyunu buradan izle.</p>' : '<h1>Masadasın</h1><p class="dim" style="margin:.6em 0 1em">Bu el sürüyor, sıradaki elde kart alacaksın.</p>' + btn('leave', 'Ayrıl', 's')
  else { var win = g && p.at >= 0 && (p.at == g.winner || mode() == 5 && p.team == seat(g.winner).team); b += (v.step == 'OVER' && p.rank < 4 && (v.tv || vw() < vh()) ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (v.step == 'OVER' ? (p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') : win ? 'Eli sen kazandın!' : 'Eli ' + (g ? nm(g.winner) : '') + ' kazandı') + '</h1>' + (v.goal ? '<div class="pt">' + dots(p.score) + ' puan</div>' : '') + '<div style="height:1em"></div>' + (v.tv ? '' : list1()) + (boss ? btn(v.step == 'OVER' ? 'again' : 'next', v.step == 'OVER' ? 'Yeni oyun' : 'Sıradaki el', 'p w') : '') + (v.step != 'OVER' ? '' : !own ? btn('leave', 'Ayrıl', 's') : N ? btn('exit', 'Oyun seçimi', 'w') : '') }
  put('bd', b + '</div>')
}
/** Televizyon yoksa sıralama telefonda görünür. */
function list1() { var h = '', i, l = V.players; for (i = 0; i < l.length; i++) if (l[i].at >= 0) h += '<div class="row' + (l[i].id == V.me ? ' me1' : '') + '"><i>' + l[i].rank + '</i>' + av(l[i]) + '<b class="grow cut">' + esc(l[i].name) + '</b><span>' + (V.goal ? (l[i].last ? '+' + l[i].last + ' · ' : '') + dots(l[i].score) : l[i].out ? 'Elendi' : l[i].cards ? l[i].cards + ' kart' : 'Bitti') + '</span></div>'; return '<div class="ls1' + (l.length > 6 || vw() > vh() ? ' many1' : '') + '">' + h + '</div>' }
/** Akış satırı: son hamleler yazıyla. */
var feed = []
function note(e, v) {
  var x = '', me1 = me1At(v), n = function (p) { return p === me1 ? 'Sen' : nmOf(v, p) }, w = function (p, a, b) { return '<b>' + n(p) + '</b> ' + (p === me1 ? b : a) }, col = function (f, t) { return '<i style="background:' + (f >= 0 ? Kart.pal(f).c : '#2A2A3D') + '">' + t + '</i>' }, f = e.f, t
  switch (e.k) {
    case 'play': t = Kart.info(f)[0]; x = w(e.p, col(f[1], t) + ' attı', col(f[1], t) + ' attın') + (f[1] < 0 && e.c >= 0 ? ', renk ' + col(e.c, Kart.pal(e.c).n) : ''); break
    case 'chute': x = w(e.p, 'Paraşütle ' + e.l.length + ' kart attı', 'Paraşütle ' + e.l.length + ' kart attın'); break
    case 'draw': if (e.n) x = w(e.p, e.n + ' kart çekti', e.n + ' kart çektin'); break
    case 'shot': x = e.n ? w(e.p, 'toptan ' + e.n + ' kart yedi', 'toptan ' + e.n + ' kart yedin') : w(e.p, 'boş atış yaptı', 'boş atış yaptın'); break
    case 'skip': x = w(e.p, 'sırasını kaçırdı', 'sıranı kaçırdın'); break
    case 'skipall': x = w(e.p, 'herkesi atladı', 'herkesi atladın'); break
    case 'turn': x = 'Yön değişti'; break
    case 'swap': x = '<b>' + n(e.p) + '</b> ve <b>' + n(e.o) + '</b> el değişti'; break
    case 'rotate': x = 'Bütün eller yana kaydı'; break
    case 'flip': x = e.dark ? 'Karanlık yüze geçildi' : 'Aydınlık yüze dönüldü'; break
    case 'color': x = 'Yeni renk ' + col(e.c, Kart.pal(e.c).n); break
    case 'one': x = w(e.p, 'TVUNO! dedi', 'TVUNO! dedin'); break
    case 'caught': x = w(e.p, 'TVUNO demeyi unuttu', 'TVUNO demeyi unuttun'); break
    case 'judge': x = e.guilty ? 'İtiraz haklı çıktı' : 'İtiraz boşa çıktı'; break
    case 'out': x = w(e.p, 'elendi', 'elendin'); break
    case 'burst': x = w(e.p, 'yığını taşırdı, ' + e.n + ' kart aldı', 'yığını taşırdın, ' + e.n + ' kart aldın'); break
    case 'jump': x = w(e.p, 'araya girdi', 'araya girdin'); break
    case 'share': x = w(e.p, 'ortağına ' + e.n + ' kart verdi', 'ortağına ' + e.n + ' kart verdin'); break
    case 'pass': x = w(e.p, 'pas dedi', 'pas dedin'); break
    case 'over': x = w(e.p, 'eli bitirdi', 'eli bitirdin'); break
  }
  if (!x) return; feed.push(x); while (feed.length > 3) feed.shift(); if ($('fd')) drawFeed()
}
function nmOf(v, p) { for (var i = 0; i < v.players.length; i++) if (v.players[i].at === p) return esc(v.players[i].name); return '?' }
function me1At(v) { for (var i = 0; i < v.players.length; i++) if (v.players[i].id == v.me) return v.players[i].at; return -2 }
function drawFeed() { var l = feed.slice(vh() < 700 ? -1 : -2), h = '', i; for (i = 0; i < l.length; i++) h += '<div class="' + (i == l.length - 1 ? 'nw1' : 'old1') + '">' + l[i] + '</div>'; put('fd', h) }
/** Sıra sende: iki vuruş titreşim, tek kısa flaş ve neşeli zil. Uzun beklerse masa seslenir. iPhone tarayıcısı titreşim vermez, orada flaş ve ses kalır. */
function myTurn() {
  PS.turn(); try { if (N) (N.pulse ? N.pulse() : N.buzz()); else if (navigator.vibrate) navigator.vibrate([90, 70, 170]) } catch (e) { }
  el('fls', '', '', 520, 'fx'); clearTimeout(myTurn.t); myTurn.t = setTimeout(function () { if (V && V.my && V.my.wait && !V.paused) sample('k_sira', 1) }, 10000)
}
function play(p, g) {
  var y = V.my, i, h = '', s = '', nx = !g.over && !p.out && nextAt(V) === p.at && !y.turn
  if (frame('hand', '<div class="hp1"><div id="tb"><div id="glow"></div><div id="ring"></div><div id="deck"></div><div id="piles"></div><div id="seats"></div><div id="pen"></div></div><div class="row" id="hd"></div><div id="md"></div><div id="inf"><div id="fd"></div><div id="tu"></div><div id="ac"></div></div><div id="hw"><div id="hand"></div></div></div>')) { els = {}; prevHand = null; bindHand() }
  put('hd', face(p) + '<div class="nme" id="nme"><b class="cut">' + esc(p.name) + '</b><small>' + (p.out ? 'Elendin' : V.hand.length + ' kart') + (V.goal ? ' · <span class="gold">' + dots(p.score) + ' puan</span>' : '') + '</small></div>' + (mode() == 6 ? '<em class="' + (p.power ? 'gr' : 'rd') + '"></em>' : '') + '<div class="grow"></div><small class="rt">' + MODES[mode()] + (V.goal ? ', ' + V.round + '. el<br>hedef ' + dots(V.goal) : '') + '</small>')
  drawFeed()
  var t = V.paused ? (V.held ? 'Oyun duraklatıldı' : 'Masayı açan cihaz bekleniyor') : p.out ? 'Elendin, oyunu buradan izle' : y.give ? 'Ortağına vereceğin karta dokun' : y.ask ? 'Bir renk seç' : y.turn && y.doubt ? nm(g.doubt) + ' ' + (g.pen ? '+' + g.pen : 'renk avı') + ' attı. Elinde o renk var mıydı?' : y.turn && y.take ? 'Ceza sende: ' + (g.pen ? '+' + g.pen : '') + '. Üstüne at ya da çek' : y.pair ? 'Aynı renkten bir kart daha atabilirsin' : y.turn ? 'Sıra sende!' : 'Sıra: ' + (g.wait.length ? nm(g.wait[0]) : '')
  put('tu', '<div class="tu' + (V.paused ? '' : y.wait ? ' me' : nx ? ' nx' : '') + (t.length > 26 ? ' lg1' : '') + '"><h2>' + t + '</h2>' + (nx && !V.paused ? '<b class="nx2">Sonra sen, hazırlan</b>' : '') + '<span id="tm"></span></div>')
  if (y.call) s += btn('call', 'TVUNO!', 'one'); if (y['catch'] != null) s += btn('catch', 'Yakala: ' + nm(y['catch']), 'bad1')
  if (y.doubt) s += btn('doubt', 'İtiraz et', 's'); if (y.take) s += btn('take', g.pen ? g.pen + ' kart çek' : 'Rengi bulana kadar çek', 's bad'); if (y.draw) s += btn('draw', V.rules.cannon ? 'Topu ateşle' : V.rules.until ? 'Oynayana kadar çek' : 'Kart çek', 's' + (canAny() ? '' : ' p')); if (y.pass) s += btn('pass', y.pair ? 'Bu kadar' : 'Elimde kalsın', 's')
  put('ac', s); document.body.classList[y.turn && !V.paused ? 'add' : 'remove']('mine')
  if (sent >= 0 && !card(sent)) sent = -1
  render(); table()
  if (y.wait && !wasTurn) myTurn(); wasTurn = y.wait
  if (y.ask && (!sel || sel.m != 'ask')) { sel = { m: 'ask' }; big() } else if (sel && sel.m == 'ask' && !y.ask) hideBig()
  else if (sel && sel.id != null && !card(sel.id)) hideBig(); else if (sel) big()
  if (y.turn && y.drawn >= 0 && y.drawn != lastDrawn && !sel) { lastDrawn = y.drawn; var dn = y.drawn; setTimeout(function () { if (V && V.my && V.my.drawn == dn && !sel) { sel = { m: 'card', id: dn }; big() } }, 750) }
  if (V.peek && peekKey != g.rev) { peekKey = g.rev; sel = { m: 'peek' }; big() }
}
var peekKey = -1, sentPile = 0
function canAny() { for (var i = 0, h = hand(); i < h.length; i++) if (h[i].can || h[i].flex) return true; return false }

/** El: elde tutulan yelpaze. Az kart tek sıra, çok kart iki kat durur; köşe sayıları hep görünür. Parmağın altındaki kart büyüyüp öne gelir, komşuları açılır. */
var HG = { w: 0, h: 0, cw: 0, ch: 0, rows: [], pos: {} }
function render() {
  var box = $('hand'), W0 = box.offsetWidth, sh = vh(), wide = W0 > sh * 1.120, c = Math.min(W0 * (V.hand.length > 28 ? .235 : V.hand.length > 20 ? .26 : .3), sh * (wide ? .23 : .2), 190), ch = c * 1.500, l = V.hand.slice(), i, k, seen = {}
  l.sort(function (a, b) { return key(a) - key(b) || a.id - b.id }); order = l.map(function (x) { return x.id })
  var step1 = (W0 - 40 - c) / Math.max(1, l.length - 1), two = step1 < c * .315, half = two ? Math.ceil(l.length / 2) : l.length, rows = two ? [l.slice(0, half), l.slice(half)] : [l], lift = ch * .5
  HG = { w: W0, cw: c, ch: ch, rows: rows, two: two, lift: lift }; var H = ch * (two ? 1.500 : 1) + ch * .34 + 10; $('hw').style.height = H + 'px'; HG.H = H
  if (!l.length) { $('hw').style.height = '0px'; HG.H = H = 0 }
  // Yatayda yazı ve düğmeler sağda, elin hemen üstünde durur
  $('inf').style.bottom = wide ? H + 'px' : ''; pgeo()
  // Yeni kart desteden gelir, atılan kart yığına uçar
  var bx = box.getBoundingClientRect(), sc = P.cw / c, go = function (d, q, a) { tf(d, q[0] - bx.left - c / 2, q[1] - bx.top - ch + ch * sc / 2, a, sc) }
  for (k in els) seen[k] = 1
  for (i = 0; i < l.length; i++) {
    var x = l[i], d = els[x.id], t = JSON.stringify([x.f, x.b, Kart.isDark()]); delete seen[x.id]
    if (!d) { d = els[x.id] = document.createElement('div'); d.className = 'hc'; d.style.width = c + 'px'; d.style.height = ch + 'px'; go(d, deckPos(), 0); box.appendChild(d); d.offsetWidth; if (prevHand) { d.classList.add('new'); PS.draw(); (function (d) { setTimeout(function () { d.classList.remove('new') }, 2600) })(d) } }
    if (d.style.width != c + 'px') { d.style.width = c + 'px'; d.style.height = ch + 'px' }
    if (d.t != t) { d.t = t; d.innerHTML = Kart.face(x.f, -1, x.b) + '<s></s>' }
    var ok = x.can || x.flex || x.jump || V.my.give; d.classList[ok ? 'add' : 'remove']('ok'); d.classList[V.my.turn && !ok ? 'add' : 'remove']('dim1')
  }
  for (k in seen) (function (d, k) { delete els[k]; d.classList.add('gone'); d.style.zIndex = 300; go(d, pilePos(mode() == 7 ? sentPile : 0), 8); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, 420) })(els[k], k)
  prevHand = order; if (order.indexOf(focus) < 0) focus = -1; place()
}
function place() {
  var r, i, G = HG
  for (r = 0; r < G.rows.length; r++) {
    var l = G.rows[r], m = l.length, f = -9, fan = Math.min(11, m * 1.800), room = G.w - 14 - G.cw - G.ch * Math.sin(fan / 115) * 2, step = Math.min(room / Math.max(1, m - 1), G.cw * .86), tot = step * (m - 1), xs = [0], sum1 = 0, a
    for (i = 0; i < m; i++) if (l[i].id == focus) f = i
    a = f < 0 ? 0 : Math.max(0, G.cw * .62 / step - 1); for (i = 0; i < m - 1; i++) { sum1 += 1 + a * Math.exp(-Math.pow((i + .5 - f) / 1.300, 2)); xs.push(sum1) }
    var k = sum1 ? Math.min(room, Math.max(tot, Math.min(room, sum1 * step))) / sum1 : 0, x0 = (G.w - G.cw - sum1 * k) / 2; l.x = []; l.a = []
    for (i = 0; i < m; i++) {
      var d = els[l[i].id], t = m > 1 ? i / (m - 1) - .5 : 0, on = i == f, x = x0 + xs[i] * k, y = G.H - G.ch * 1.055 - 10 - (G.two && r == 0 ? G.lift : 0) + t * t * G.ch * .22 - (on ? G.ch * .24 : (l[i].can || l[i].flex || l[i].jump ? G.ch * .05 : 0)); l.x.push(x); l.a.push(on ? 0 : t * fan); if (!d) continue
      d.style.zIndex = on ? 200 : r * 60 + i; d.classList[on ? 'add' : 'remove']('fo'); tf(d, x, y, l.a[i], on ? 1.260 : 1)
    }
  }
}
/** Parmağın altındaki kart. Önce büyümüş kart, sonra üstte görünen. */
function hit(x, y) {
  var G = HG, r, i, row = G.two && y < G.H - G.ch * .98 ? 0 : G.rows.length - 1, l, d
  if (focus >= 0 && (d = els[focus])) for (r = 0; r < G.rows.length; r++) { i = G.rows[r].map(function (c) { return c.id }).indexOf(focus); if (i >= 0 && x > G.rows[r].x[i] && x < G.rows[r].x[i] + G.cw && y < G.H - (G.two && !r ? G.lift : 0) - G.ch * .12) return focus }
  l = G.rows[row]; if (!l || !l.length) return -1; var up = G.H - 10 - (G.two && !row ? G.lift : 0) - y; for (i = l.length - 1; i > 0; i--) if (l.x[i] + up * Math.sin(l.a[i] / 57.300) <= x) break; return l[i].id
}
/** Sürüklerken kartlar kaymasın diye konum, büyütülmemiş dizilişten bulunur. */
function under(x, y) { var G = HG, row = G.two && y < G.H - G.ch * .98 ? 0 : G.rows.length - 1, l = G.rows[row], m = l.length, room = G.w - 14 - G.cw - G.ch * Math.sin(Math.min(11, m * 1.800) / 115) * 2, s = Math.min(room / Math.max(1, m - 1), G.cw * .86), x0 = (G.w - G.cw - s * (m - 1)) / 2; return m ? l[Math.max(0, Math.min(m - 1, Math.floor((x - x0) / s)))].id : -1 }
function bindHand() {
  var h = $('hw'), sx, sy, moved, on = false
  function xy(e) { var t = e.touches && e.touches[0] || e.changedTouches && e.changedTouches[0] || e, r = $('hand').getBoundingClientRect(); return [t.clientX - r.left, t.clientY - r.top] }
  function dn(e) { if (!HG.rows.length || sel) return; var p = xy(e); sx = p[0]; sy = p[1]; moved = false; on = true; ctx() }
  function mv(e) { if (!on) return; var p = xy(e); if (!moved && Math.abs(p[0] - sx) < 9 && Math.abs(p[1] - sy) < 14) return; e.preventDefault(); moved = true; var i = under(p[0], p[1]); if (i != focus) { focus = i; place(); try { if (navigator.vibrate) navigator.vibrate(6) } catch (x) { } } }
  function up(e) { if (!on) return; on = false; if (moved) return; e.preventDefault(); var p = xy(e), i = hit(p[0], p[1]); if (i >= 0) { focus = i; place(); sel = { m: 'card', id: i }; big(); why() } }
  h.addEventListener('touchstart', dn, false); h.addEventListener('touchmove', mv, false); h.addEventListener('touchend', up, false)
  if (!('ontouchstart' in window)) { h.addEventListener('mousedown', dn, false); window.addEventListener('mousemove', mv, false); window.addEventListener('mouseup', up, false) }
}
/** Kart şimdi neden atılamıyor? */
function reason(x) { var y = V.my, g = V.g; if (V.paused) return 'Oyun durdu'; if (y.give || x.can || x.flex || x.jump) return ''; if (!y.turn) return 'Sıra sende değil'; if (y.take) return V.rules.stack ? 'Cezanın üstüne atılmaz' : 'Önce cezayı çek ya da itiraz et'; if (y.drawn >= 0) return 'Yalnız çektiğin kartı atabilirsin'; if (y.pair) return 'İkinci kart aynı renkten olmalı'; if (x.f[0] == 't' && V.hand.length == 1) return 'Bu kartla el bitirilmez'; return mode() == 7 ? 'Işığı yanan yığınlara uymuyor' : 'Yerdeki karta uymuyor: ' + (g.piles[0].c >= 0 ? low(Kart.pal(g.piles[0].c).n) + ' ya da aynı simge gerek' : '') }
function why() { var x = sel && card(sel.id); if (x && V.my.turn && reason(x)) { TONE.bad(); $('big').classList.add('nah'); clearTimeout(why.t); why.t = setTimeout(function () { if (sel && sel.id == x.id && card(x.id) && reason(x)) hideBig() }, 1900) } }
function wild(f) { return f[1] < 0 && mode() != 3 && mode() != 7 && f[0] != 'wz' }
function target(f) { return f[0] == 't' || f[0] == 'ws' || f[0] == 'wt' || V.rules.seven && f[0] == 'n' && f[2] == 7 && V.hand.length > 1 }
function hideBig() { if (!sel && !$('big').className) return; sel = null; clearTimeout(why.t); $('big').className = ''; $('big').innerHTML = ''; memo.big = null }
function colors(cancel, title) { var h = '', i, j, n; for (i = 0; i < 4; i++) { n = 0; for (j = 0; j < V.hand.length; j++) if (V.hand[j].f[1] == i && V.hand[j].id != sel.id) n++; h += '<button class="cl" style="background:' + Kart.pal(i).c + '" data-a="col" data-v="' + i + '">' + Kart.sym(i) + '<b>' + Kart.pal(i).n + '</b><span>elinde ' + n + '</span></button>' } return '<div class="cols"><h2>' + title + '</h2><div class="c4">' + h + '</div>' + (cancel ? '<button class="btn" data-a="nope">Vazgeç</button>' : '') + '</div>' }
/** Büyük kart: dokununca açılır, "At" ya da yukarı fırlatma atar, başka yere dokunmak vazgeçirir. Renk, oyuncu ve yığın seçimi aynı katmanda sürer. */
function big() {
  var x = sel.id != null && card(sel.id), h = '', i, l, m = sel.m, f
  if (m == 'ask') h = colors(false, V.g.ask == 1 ? 'Rulet: bu renk gelene kadar çekeceksin' : 'Oyun hangi renkle sürsün?')
  else if (m == 'peek') { h = '<div class="pk1"><h2>' + nm(V.peek.p) + ' oyuncusunun eli</h2><div class="pks">'; for (i = 0; i < V.peek.l.length; i++) h += '<i>' + Kart.face(V.peek.l[i]) + '</i>'; h += '</div><button class="btn p" data-a="nope">Tamam</button></div>' }
  else if (!x) return hideBig()
  else if (m == 'color') h = colors(true, 'Hangi renk olsun?')
  else if (m == 'who') { h = '<div class="cols"><h2>Kimi seçiyorsun?</h2><div class="wl">'; l = V.players; for (i = 0; i < l.length; i++) if (l[i].id != V.me && l[i].at >= 0 && !l[i].out && !(mode() == 5 && !l[i].cards)) h += '<button class="btn w who1" data-a="who" data-v="' + l[i].id + '">' + av(l[i]) + '<b class="grow cut">' + esc(l[i].name) + '</b><span>' + l[i].cards + ' kart</span></button>'; h += '</div><button class="btn" data-a="nope">Vazgeç</button></div>' }
  else if (m == 'pile') { h = '<div class="cols"><h2>Hangi yığına?</h2><div class="row" style="justify-content:center">'; for (i = 0; i < x.can.length; i++) h += '<button class="mp1 h' + V.g.piles[x.can[i]].heat + '" data-a="pile" data-v="' + x.can[i] + '">' + Kart.face(V.g.piles[x.can[i]].f) + '</button>'; h += '</div><p class="dim">Kırmızı ışık: her an taşabilir</p><button class="btn" data-a="nope">Vazgeç</button></div>' }
  else { f = Kart.info(x.f, V.rules.seven); var r = reason(x); h = '<div class="bc" id="bc">' + Kart.face(x.f, -1, x.b) + '</div><div class="bt"><h2>' + f[0] + '</h2><p class="dim">' + f[1] + (x.b && mode() == 6 ? ' Güçlü yüzü: ' + Kart.info(x.b)[0] + '.' : '') + '</p>' + (r ? '<p class="rs1">' + r + '</p>' : '<div class="at1">' + (V.my.give ? btn('ver', 'Ortağıma ver', 'p') : (x.can || x.jump ? btn('at', x.jump ? 'Araya gir, at' : 'At', 'p') : '') + (x.flex ? btn('flex', 'Güçlü yüzüyle at', x.can ? '' : 'p') : '')) + (V.my.pass && V.my.drawn == x.id ? btn('pass', 'Elimde kalsın', '') : '') + '</div>') + '</div>' }
  var b = $('big'); b.className = 'on ' + (m == 'card' ? 'cd' : 'fu'); if (memo.big !== h) { memo.big = h; b.innerHTML = h; if (m == 'card') bindBig() }
}
function bindBig() {
  var d = $('bc'), sy = null, dy = 0; if (!d) return
  d.addEventListener('touchstart', function (e) { sy = e.touches[0].clientY; dy = 0 }, false)
  d.addEventListener('touchmove', function (e) { e.preventDefault(); dy = Math.min(30, e.touches[0].clientY - sy); d.style.webkitTransform = d.style.transform = 'translateY(' + dy + 'px) rotate(' + dy / 40 + 'deg)' }, false)
  d.addEventListener('touchend', function (e) { var x = sel && card(sel.id); if (dy < -70 && x && !reason(x)) return V.my.give ? App.act.ver() : x.can || x.jump ? App.act.at() : App.act.flex(); d.style.webkitTransform = d.style.transform = '' }, false)
}
$('big').addEventListener('click', function (e) { if (sel && sel.m == 'card' && (e.target === $('big') || e.target.tagName == 'P' || e.target.tagName == 'H2')) { hideBig(); focus = -1; place() } })
function next() {
  var x = card(sel.id); if (!x) return hideBig(); var f = sel.flex ? x.b : x.f
  if (mode() == 7 && sel.pile == null) { if (x.can.length > 1) { sel.m = 'pile'; return big() } sel.pile = x.can[0] }
  if (wild(f) && sel.c == null) { sel.m = 'color'; return big() }
  if (target(f) && sel.who == null) { sel.m = 'who'; return big() }
  var a = { t: 'play', card: x.id, flex: !!sel.flex, pile: sel.pile || 0 }; if (sel.c != null) a.c = sel.c; if (sel.who != null) a.who = sel.who
  sent = x.id; focus = -1; sentPile = a.pile; PS.play(); buzz(); act(a); hideBig()
}
function act(a) { send({ t: 'act', a: a }) }
/** Telefonda yalnız sahibini ilgilendiren olaylar hissettirilir. */
/** Kendi başına gelenler: ses ve titreşim. Yazısı akışta, canlandırması küçük masada. */
function feel(ev, fresh) {
  var p = me(), i, e; if (!p || !V.g || fresh) return
  for (i = 0; i < ev.length; i++) { e = ev[i]; if ((e.k == 'draw' || e.k == 'shot') && e.p === p.at && e.why != 'turn' && e.n >= 2 || e.k == 'caught' && e.p === p.at) { PS.bad(); buzz() } }
}

// Süre
function time() { var t = $('tm'); if (!t || !V) return; var l = Math.ceil(Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()) / 1000); if (V.left < 0) { t.textContent = ''; return } var s = V.step == 'PLAY' && V.g && V.g.wait.some(function (a) { return seat(a).bot }) ? '' : board && V.step == 'PLAY' ? (l <= 15 ? l : '') : l + ' sn'; if (t.textContent != s) t.textContent = s }
setInterval(time, 250)

// Düğmeler
var A = App.act
A.mode = function (v) { send({ t: 'rules', v: { mode: +v } }) }; A.bots = function (v) { send({ t: 'rules', v: { bots: +v } }) }; A.level = function (v) { send({ t: 'rules', v: { level: +v } }) }; A.limit = function (v) { send({ t: 'rules', v: { limit: +v } }) }; A.sw = function (k) { var o = {}; o[k] = !V.rules[k]; send({ t: 'rules', v: o }) }
A.shelf = shelf; A.load = function (v) { closeSheet(); send({ t: 'open', id: v }) }; A.del = function (v) { openSheet('Oyun silinsin mi?', 'Kayıtlı oyun silinir, geri alınamaz.', btn('shelf', 'Vazgeç', 'p') + btn('delok', 'Evet, sil', 'bad', 'data-v="' + v + '"')) }; A.delok = function (v) { send({ t: 'del', id: v }); closeSheet() }
A.park = function () { heldBy = false; closeSheet(); send({ t: 'park' }) }
A.at = function () { sel.flex = false; next() }; A.flex = function () { sel.flex = true; next() }; A.ver = function () { act({ t: 'give', card: sel.id }); hideBig() }
A.col = function (v) { if (sel.m == 'ask') { act({ t: 'color', c: +v }); return hideBig() } sel.c = +v; next() }; A.who = function (v) { sel.who = +v; next() }; A.pile = function (v) { sel.pile = sentPile = +v; next() }; A.nope = function () { hideBig(); focus = -1; if (V.hand) place() }
;['draw', 'take', 'doubt', 'call'].forEach(function (k) { A[k] = function () { hideBig(); act({ t: k }) } }); A.pass = function () { hideBig(); act({ t: 'pass' }) }; A['catch'] = function () { act({ t: 'catch' }) }
window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (sel && sel.m != 'ask') { A.nope(); return true }
  if (ask) return false
  if ((board || own) && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  var tab = board || own, on = tab && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', tab ? (on ? 'Oyun kaldığı yerde durur, geri dönünce aynı elden sürer.' : 'Sonuçlar kapanır.') : 'Kartların durur. Yokken sıran gelirse yerine basit bir hamle yapılır.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (own && V.url && on ? btn('invite', 'Arkadaşını çağır', '') : '') + (on ? btn('park', 'Kaydet, başka oyun kur', '') + btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
window.addEventListener('resize', function () { if (V && V.hand && $('hand')) render() })
// Sohbet: televizyonda QR'ın yanındaki boşlukta, telefonda akış satırlarının arasında
Sohbet.turn = function () { return V && V.step == 'PLAY' && V.my && V.my.wait && !V.paused }
Sohbet.at = function () { return board && V && V.step == 'PLAY' && vw() > vh() ? { x: 10 * U, y: vh() - 5.200 * U, w: vw() * .27, h: 4 * U, fs: 1.150 * U, max: 2, low: 1 } : null }
Sohbet.line = function (x) { feed.push(x); while (feed.length > 3) feed.shift(); if ($('fd')) drawFeed(); return !!$('fd') }
Sohbet.start()
size(); draw(); if (!ask) connect()
})()
