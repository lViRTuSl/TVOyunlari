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
  apply(m, fresh); if (!board) feel(ev, fresh)
}
function apply(m, fresh) {
  fresh = fresh || lastStep != m.step || lastRound != m.round; V = m; W = null; lastStep = m.step; lastRound = m.round
  endAt = Date.now() + m.left; frozen = m.paused || m.left < 0 ? m.left : -1; if (m.g) Kart.set(m.g.dark)
  if (fresh) { if (sheet && m.step != 'PLAY') closeSheet(); if (m.step == 'OVER' || m.step == 'ROUND') { SND.win(); confetti() } else $('fx').innerHTML = ''; hideBig() }
  if (fresh && small()) size()
  draw(); if (fresh && TV) focusMain()
}
window.draw = function () {
  if (ask) return drawAsk()
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  document.body.className = (V && V.g && V.g.dark ? 'dark' : '') + (board ? ' brd' : ' phn') + (weak ? ' weak' : '')
  if (W) { hideBig(); return drawWho() }
  if (!board) return phone()
  if (V.step == 'LOBBY') lobby(); else if (V.step == 'PLAY') table(); else ends()
}

// Bekleme ekranı
function modeName() { return V.spec ? V.spec.modes[V.rules.mode].t : MODES[V.rules.mode] }
var MODES = ['Klasik', 'Acımasız', 'İki Yüzlü', 'Hep Joker', 'Kart Topu', 'Takım', 'Güç Kartı', 'Üç Yığın']
var MICON = [['n', 0, 7], ['x', -1, 10], ['f', 3, 0], ['w', -1, 0], ['hf', -1, 0], ['m', 2, 0], ['wf', -1, 0], ['two', 1, 0]]
function lobby() {
  var i, s = V.spec, m = s.modes[V.rules.mode], t = '', w = '', p = '', n = V.players.length, l = ''
  for (i = 0; i < s.modes.length; i++) t += '<div class="mo"><button class="f' + (i == V.rules.mode ? ' on' : '') + '" data-a="mode" data-v="' + i + '" data-k="m' + i + '"><span class="fb">' + Kart.icon(MICON[i][0], MICON[i][2], MICON[i][1] < 0 ? '#fff' : Kart.pal(MICON[i][1]).c) + '<span class="grow"><b>' + s.modes[i].t + '</b><small>' + s.modes[i].x + '</small></span></span></button></div>'
  for (i = 0; i < s.sw.length; i++) { var k = s.sw[i].k, must = m.must.indexOf(k) >= 0; if (m.off.indexOf(k) >= 0) continue; w += '<div class="sw"><button class="f' + (V.rules[k] ? ' on' : '') + '"' + (must ? ' disabled' : '') + ' data-a="sw" data-v="' + k + '" data-k="s' + k + '"><i></i><span class="grow"><b>' + s.sw[i].t + '</b><small>' + s.sw[i].x + '</small></span></button></div>' }
  for (i = 0; i < s.limits.length; i++) l += '<button class="f' + (V.rules.limit == s.limits[i] ? ' on' : '') + '" data-a="limit" data-v="' + s.limits[i] + '" data-k="l' + i + '">' + (s.limits[i] ? s.limits[i] + ' sn' : 'Sınırsız') + '</button>'
  for (i = 0; i < n; i++) p += '<span class="pp' + (V.players[i].on ? '' : ' off') + '">' + av(V.players[i]) + esc(V.players[i].name) + '</span>'
  var head = LOGO + '<div class="grow"></div>' + (V.saved.length ? btn('shelf', 'Kayıtlı oyunlar (' + V.saved.length + ')', 's') + ' &nbsp;' : '') + (N ? btn('exit', 'Oyun seçimi', 's') : ''), go = btn('start', V.blocked ? V.blocked : 'Oyunu başlat', V.blocked ? '' : 'p', V.blocked ? 'data-off="1"' : ''), lim = '<h3>Hamle süresi</h3><div class="seg">' + l + '</div>', set = '<div class="mos">' + t + '</div><div class="sws">' + w + '</div>'
  var side = (V.url ? QR.svg(V.url) + '<p style="margin-top:.7em;font-weight:700">Telefonunla okut, katıl</p><p class="gold" style="font-weight:700">' + esc(V.url.replace(/^http:\/\/|\/$/g, '')) + '</p>' : '<div class="card" style="padding:1.500em">Televizyon ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.</div>') + '<div class="ppl">' + p + '</div>'
  if (small()) smallLobby(head, side, '<h3>Oyun türü</h3>' + set.replace('<div class="sws">', '<h3>Kurallar</h3><div class="sws">') + lim, go)
  else {
    frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
    put('ll', '<div class="row">' + head + '</div>' + set + '<div class="row lim">' + go + '<div class="grow"></div>' + lim + '</div>'); put('lr', side)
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
function geo() {
  U = parseFloat(document.documentElement.style.fontSize); var w = vw(), h = vh(), l = V.players.filter(function (p) { return p.at >= 0 }), n = l.length, i, a, nar = w < h, q, x = Math.max(0, Math.min(4, (h / U - 68) / 2)); PX = []; PY = []
  for (i = 0; i < n; i++) {
    if (tall()) { q = SLOT[(SEAT[n] || SEAT[10])[i]]; PX[i] = w / 2 + q[0] * Math.min(12 * U, w / 2 - 6 * U); PY[i] = [(10.500 + x) * U, (19.500 + x) * U, h - (23.500 + x) * U, h - (14.500 + x) * U][q[1]]; continue }
    a = (-90 + 360 * i / n + (n == 2 ? 90 : 0)) * Math.PI / 180; PX[i] = w / 2 + Math.cos(a) * w * (nar ? .36 : .385); PY[i] = h * (nar ? .46 : .5) + Math.sin(a) * h * (nar ? .33 : .355)
  }
  return n
}
function pilePos(k) { var w = vw(), h = vh(), y = tall() ? h / 2 - 1.500 * U : h * (w < h ? .46 : .5); return mode() == 7 ? [w / 2 + (k * 8 - 4) * U, y] : [w / 2 + (tall() ? 4.200 : 4.700) * U, y] }
function deckPos() { return [vw() / 2 - (mode() == 7 ? 12.500 : tall() ? 5 : 6) * U, pilePos(0)[1]] }
function cw() { return (mode() == 7 ? 6.800 : tall() ? 7.200 : 8.600) * U }
function at(x, y) { return 'left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;' }
function table() {
  var g = V.g, n = geo(), rx = tall() ? 16 : 21, i, h = '', c = g.piles[0].c, w = cw()
  frame('tab', '<div id="glow"></div><div id="ring"></div><div id="deck"></div><div id="piles"></div><div id="seats"></div><div id="pen"></div><div id="hud"></div><div id="say"></div>')
  if (frameKey != 'x' + n + vw() + mode()) { frameKey = 'x' + n + vw() + mode(); olds = [[], [], []] }
  var col = mode() == 7 || c < 0 ? '#5C7BD9' : Kart.pal(c).c
  $('glow').style.background = 'radial-gradient(ellipse at 50% 50%, ' + col + ' 0%, rgba(0,0,0,0) 62%)'
  for (i = 0; i < 14; i++) { var a = i * 2 * Math.PI / 14, dg = Math.atan2(Math.cos(a) * 10.400, -Math.sin(a) * rx) * 180 / Math.PI + (g.dir < 0 ? 180 : 0), y0 = pilePos(0)[1]; h += '<i style="' + at(vw() / 2 + Math.cos(a) * rx * U, y0 + Math.sin(a) * 10.400 * U) + 'color:' + col + ';transform:rotate(' + dg.toFixed(0) + 'deg)"><b style="animation-delay:' + ((g.dir > 0 ? i : 14 - i) * .11).toFixed(2) + 's;-webkit-animation-delay:' + ((g.dir > 0 ? i : 14 - i) * .11).toFixed(2) + 's"></b></i>' }
  put('ring', h)
  var d = deckPos(); put('deck', '<div class="dk" style="' + at(d[0], d[1]) + 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px">' + (g.deck > 20 ? '<div class="u2">' + Kart.back + '</div>' : '') + (g.deck > 1 ? '<div class="u1">' + Kart.back + '</div>' : '') + (g.deck ? Kart.back : '<div class="mt"></div>') + (V.rules.cannon ? '<div class="can">' + Kart.icon('hf', 0, '#fff') + '</div>' : '') + '<span>' + g.deck + '</span></div>')
  drawPiles(g); drawSeats(g)
  var pn = g.pen ? '+' + g.pen : g.penColor >= 0 ? Kart.pal(g.penColor).n + ' gelene kadar' : ''
  put('pen', pn ? '<div class="pn' + (g.pen > 5 ? ' hot' : '') + '" style="' + at(vw() / 2 - .8 * U, pilePos(0)[1] - (tall() ? 7.400 : 8.800) * U) + '">' + pn + '</div>' : '')
  put('hud', '<div class="hl"><b>TV<i>uno</i></b><span>' + MODES[mode()] + (V.goal ? ' · ' + V.round + '. el · hedef ' + dots(V.goal) : '') + '</span></div>' + (V.url ? '<div class="hq">' + QR.svg(V.url) + '</div>' : '') + '<div class="hb">' + btn('hold', V.held ? 'Devam et' : 'Duraklat', 's') + '</div>' + (V.paused ? '<div class="hp">' + (V.held ? 'Oyun duraklatıldı' : 'Telefonların bağlanması bekleniyor') + '</div>' : ''))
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
  var h = '', i, l = V.players
  for (i = 0; i < l.length; i++) {
    var p = l[i]; if (p.at < 0) continue; var on = !g.over && g.wait.indexOf(p.at) >= 0, k = Math.min(p.cards, 9), b = '', j; for (j = 0; j < k; j++) b += '<i style="left:' + (j - (k - 1) / 2) * .95 + 'em;transform:rotate(' + (j - (k - 1) / 2) * 5 + 'deg)">' + Kart.back + '</i>'
    h += '<div id="s' + p.at + '" class="st' + (on ? ' on' : '') + (p.out ? ' out' : '') + (p.on ? '' : ' off') + (p.cards == 1 && !p.out ? ' one' : '') + '" style="' + at(PX[p.at], PY[p.at]) + (mode() == 5 ? 'border-color:' + hue(p.team * 5 + 2) : '') + '"><div class="bk">' + b + '</div><div class="nmr">' + av(p) + '<b class="cut">' + esc(p.name) + '</b><u>' + (p.out ? '✕' : p.cards) + '</u></div>' + (V.goal ? '<small>' + dots(p.score) + ' puan</small>' : '') + (mode() == 6 ? '<em class="' + (p.power ? 'gr' : 'rd') + '"></em>' : '') + (p.said && p.cards == 1 ? '<strong>TVUNO!</strong>' : '') + (on ? '<s id="tm"></s>' : '') + '</div>'
  }
  put('seats', h)
}

// Olay sırası: televizyon olayları tek tek canlandırır, sonra masanın son hâlini çizer. Geride kalırsa hızlanır
var queue = [], busy = false, timer = 0
function pump() {
  if (busy) return; var q = queue.shift(); if (!q) return; busy = true; S = queue.length > 3 ? .3 : queue.length > 1 ? .6 : 1
  // Yavaş televizyon oyunun gerisinde kalırsa ara olaylar canlandırılmadan geçilir
  if (queue.length > 5) q.ev = []
  var i = 0; (function step() { if (i < q.ev.length) { var ms = 0; try { ms = stage(q.ev[i++], q.m) } catch (e) { setTimeout(function () { throw e }) } timer = setTimeout(step, ms * S) } else { busy = false; if (q.end) { timer = setTimeout(function () { apply(q.m, true) }, 900) } else { apply(q.m, false); pump() } } })()
}
function el(cls, html, css, ms, box) { var d = document.createElement('div'); d.className = cls; d.innerHTML = html; d.style.cssText = css || ''; $(box || 'fly').appendChild(d); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, ms); return d }
function tf(d, x, y, r, s) { d.style.webkitTransform = d.style.transform = 'translate(' + x + 'px,' + y + 'px) rotate(' + r + 'deg) scale(' + s + ')' }
/** Bir kartı uçurur. */
function fly(html, a, b, ms, wait, r, s0, s1, cls) {
  var w = cw(), d = el('fc ' + (cls || ''), html, 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px', ms + wait + 60); ms *= S; wait *= S
  tf(d, a[0], a[1], r - 200, s0); d.style.opacity = wait ? 0 : 1
  setTimeout(function () { d.style.opacity = 1; d.style.webkitTransition = '-webkit-transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.style.transition = 'transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.offsetWidth; tf(d, b[0], b[1], r, s1) }, wait + 20)
}
function sp(p) { return [PX[p] || 0, PY[p] || 0] }
function pop(p, html, cls) { var a = sp(p); el('pp1 ' + (cls || ''), html, at(a[0], a[1]), 1500) }
function banner(html, cls) { el('bn ' + (cls || ''), '<div>' + html + '</div>', '', 1900) }
function flames(x, y, big) { SND.fire(); var i, n = weak ? 7 : big ? 22 : 13, w = (big ? 13 : 7) * U; for (i = 0; i < n; i++) el('fl', FL, 'left:' + (x + (Math.random() - .5) * w).toFixed(0) + 'px;top:' + (y + (Math.random() - .3) * 2 * U).toFixed(0) + 'px;font-size:' + (U * (2.500 + Math.random() * (big ? 5 : 3))).toFixed(0) + 'px;animation-delay:' + (Math.random() * .5).toFixed(2) + 's;-webkit-animation-delay:' + (Math.random() * .5).toFixed(2) + 's', 1900) }
var FL = '<svg viewBox="-20 -26 40 50"><path fill="#FF5A1F" d="M2-23C4-10 18-8 18 6A18 17 0 0 1-18 6C-18-3-10-7-9-15-4-10-2-7-2-7S3-12 2-23z"/><path fill="#FFB02E" d="M1-12C2-3 12-1 12 8A12 12 0 0 1-12 8C-12 2-7 0-6-6-3-3-1-1-1-1S2-6 1-12z"/><path fill="#FFF0A8" d="M1 0C2 4 6 6 6 11A6 7 0 0 1-6 11C-6 7-3 5-1 0z"/></svg>'
function sparks(x, y, col, n) { if (weak) n = n / 3; for (var i = 0; i < n; i++) { var a = Math.random() * 6.300, r = (5 + Math.random() * 12) * U, d = el('sk', '', at(x, y) + 'background:' + (col || hue(i)) + ';transition:all .8s cubic-bezier(.1,.7,.3,1);-webkit-transition:all .8s cubic-bezier(.1,.7,.3,1)', 950); (function (d, a, r) { setTimeout(function () { tf(d, Math.cos(a) * r, Math.sin(a) * r, 300, .2); d.style.opacity = 0 }, 20) })(d, a, r) } }
function shake(k) { var a = $('app'); a.classList.remove('sh1', 'sh2'); a.offsetWidth; a.classList.add(k ? 'sh2' : 'sh1'); setTimeout(function () { a.classList.remove('sh1', 'sh2') }, 700) }
function wave(c) { SND.color(); var q = pilePos(0), p = Kart.pal(c); el('wv', '', at(q[0], q[1]) + 'background:' + p.c, 1100, 'fx'); el('wt', Kart.sym(c) + '<b>' + p.n + '</b>', 'color:#fff', 1500, 'fx'); sparks(q[0], q[1], p.c, 26) }

function stage(e, m) {
  var c = vw() / 2, q = pilePos(e.pile || 0), a = e.p == null ? q : sp(e.p), d = deckPos(), i, n; joke(e, m)
  switch (e.k) {
    case 'play': SND.play(); fly(Kart.face(e.f), a, q, 430, 0, (e.q * 31 % 25) - 12, .45, 1); if (mode() != 7) setTimeout(function () { if (e.f[1] < 0 && e.c >= 0) wave(e.c) }, 430 * S); if (e.flex) pop(e.p, 'GÜÇLÜ!', 'good')
      return e.f[1] < 0 && e.c >= 0 ? 1350 : 480
    case 'chute': SND.chute(); n = Math.min(e.l.length, 14); for (i = 0; i < n; i++) (function (i) { var x = c + (i - (n - 1) / 2) * Math.min(6 * U, 52 * U / n); el('ch', CHU + '<div class="cc">' + Kart.face(e.l[i]) + '</div>', 'left:' + x + 'px;animation-delay:' + i * .09 * S + 's;-webkit-animation-delay:' + i * .09 * S + 's', 2300 + i * 90) })(i); if (n) banner('Paraşüt! ' + e.l.length + ' kart birden indi'); return n ? 1900 + n * 70 : 500
    case 'draw': case 'shot': n = Math.min(e.n, 10); if (e.k == 'shot') { SND.shot(); el('bang', '', at(d[0], d[1]), 500); if (!e.n) { pop(e.p, 'Boş atış!', 'good'); return 600 } shake(e.n > 3) }
      var bad = e.why != 'turn' && e.why != 'gift'; for (i = 0; i < n; i++) (function (i) { setTimeout(SND.draw, i * 90 * S); fly(Kart.back, d, a, 420, i * 90, 0, 1, .3) })(i)
      if (e.n) setTimeout(function () { pop(e.p, '+' + e.n, bad ? 'bad' : ''); if (bad && e.n >= 4) { flames(a[0], a[1], e.n >= 8); shake(e.n >= 8) } }, (n * 90 + 260) * S)
      return e.n ? n * 90 + (bad && e.n >= 4 ? 1300 : 420) : 60
    case 'skip': SND.skip(); pop(e.p, 'PAS', 'bad'); return 550
    case 'skipall': SND.skip(); banner(nm(e.p) + ' herkesi atladı'); return 800
    case 'turn': SND.rev(); el('rv', Kart.icon('r', 0, '#fff'), at(c, pilePos(0)[1]), 900); return 600
    case 'swap': case 'gifted': SND.swap(); var b = sp(e.o); for (i = 0; i < (e.k == 'swap' ? 5 : 1); i++) { fly(Kart.back, a, b, 700, i * 60, 0, .4, .4); fly(Kart.back, b, a, 700, i * 60, 0, .4, .4) } banner(nm(e.p) + (e.k == 'swap' ? ' ile ' + nm(e.o) + ' el değişti' : ' ile ' + nm(e.o) + ' birer kart değişti')); return 1200
    case 'rotate': SND.swap(); for (i = 0; i < PX.length; i++) for (var j = 0; j < 3; j++) fly(Kart.back, sp(i), sp((i + e.dir + PX.length) % PX.length), 800, j * 70, 0, .4, .4); banner('Bütün eller yana kaydı'); return 1300
    case 'flip': SND.flip(); el('dkn', '', '', 1200, 'fx'); $('app').classList.add('spin3'); setTimeout(function () { Kart.set(e.dark); memo = {}; olds = [[], [], []]; $('app').classList.remove('spin3') }, 620 * S); banner(e.dark ? 'Karanlık yüz!' : 'Aydınlık yüz!', 'xl'); return 1200
    case 'roulette': banner(nm(e.p) + ' renk seçiyor', 'xl'); return 700
    case 'color': wave(e.c); return 1100
    case 'one': SND.one(); pop(e.p, 'TVUNO!', 'gold1'); sparks(a[0], a[1], null, 22); return 650
    case 'caught': SND.bad(); banner(nm(e.by) + ', ' + nm(e.p) + ' oyuncusunu yakaladı!'); return 800
    case 'judge': (e.guilty ? SND.one : SND.bad)(); banner(e.guilty ? 'İtiraz haklı! Cezayı ' + nm(e.o) + ' çekiyor' : 'İtiraz boşa çıktı, ' + nm(e.p) + ' 2 fazla çekiyor', 'xl'); return 1500
    case 'out': SND.shot(); shake(1); sparks(a[0], a[1], '#FF5A1F', 34); flames(a[0], a[1], true); banner(nm(e.p) + ' elendi!', 'xl'); return 1700
    case 'burst': SND.shot(); shake(1); sparks(q[0], q[1], '#FFD04A', 30); banner('Yığın taştı! ' + nm(e.p) + ', ' + e.n + ' kart'); return 900
    case 'jump': SND.one(); pop(e.p, 'ARAYA GİRDİ!', 'gold1'); return 500
    case 'mate': banner('Sıra ortağa: ' + nm(e.o)); return 600
    case 'share': SND.swap(); for (i = 0; i < Math.min(e.n, 6); i++) fly(Kart.back, a, sp(e.o), 600, i * 70, 0, .4, .4); banner(nm(e.p) + ', ' + nm(e.o) + ' oyuncusuna ' + e.n + ' kart verdi'); return 1100
    case 'gift': banner(nm(e.p) + ' ve ' + nm(e.o) + ' kart seçiyor'); return 500
    case 'power': SND.rev(); banner('Güçler çevrildi'); return 600
    case 'clear': SND.color(); sparks(q[0], q[1], '#5DE6A8', 20); return 400
    case 'mix': banner('Deste karıldı'); return 400
    case 'over': SND.win(); pop(e.p, 'KAZANDI!', 'gold1'); sparks(a[0], a[1], null, 50); if (e.stuck) banner('Deste bitti, eli en hafif olan kazandı'); return 900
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
var sorted = store.get('sort') != '0', els = {}, order = [], focus = -1, sel = null, flash = {}, sent = -1, prevHand = null, lastDrawn = -1, wasTurn = false
function hand() { return V && V.hand || [] }
function card(id) { for (var i = 0, h = hand(); i < h.length; i++) if (h[i].id == id) return h[i]; return null }
/** Renk renk; her rengin başında özel kartları (en başta Paraşüt), sonra sayıları; jokerler en sağda. */
var RANK = { p: 0, two: 1, e: 2, s: 3, r: 4, f: 5, t: 6, d: 7, n: 9 }, WR = { w: 0, m: 1, wf: 1, cl: 1, gv: 2, r: 1, s: 2, s2: 3, wz: 4, ah: 5, hf: 6, ws: 7, wt: 8, td: 9, d: 9, wa: 9, wd: 10, wc: 10, wr: 11, x: 12 }
function key(c) { var f = c.f; return f[1] < 0 ? 9000 + (WR[f[0]] || 0) * 40 + f[2] : f[1] * 1000 + RANK[f[0]] * 40 + (f[0] == 'd' ? -f[2] : f[2]) }
function phone() {
  var v = V, p = me(), g = v.g; if (!p) return
  if (v.step == 'PLAY' && v.hand && !p.out) return play(p, g)
  hideBig(); els = {}; prevHand = null
  var boss = v.boss == v.me, b = '<div class="res">'
  frame('ph', '<div class="ph"><div class="hd row" id="hd"></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  put('hd', av(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (v.goal && v.step != 'LOBBY' ? '<b class="gold" style="font-size:1.200em">' + dots(p.score) + '</b>' : ''))
  if (v.step == 'LOBBY') b += LOGO + '<h1 style="margin-top:.7em">Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">Oyun: ' + modeName() + '. Kartların bu ekranda açılacak.</p>' + (boss ? btn('start', v.blocked || 'Oyunu başlat', v.blocked ? 'w' : 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's')
  else if (v.step == 'PLAY') b += p.out ? '<h1>Elendin</h1><p class="dim" style="margin-top:.6em">25 karta ulaştın. Oyunu televizyondan izle.</p>' : '<h1>Masadasın</h1><p class="dim" style="margin:.6em 0 1em">Bu el sürüyor, sıradaki elde kart alacaksın.</p>' + btn('leave', 'Ayrıl', 's')
  else { var win = g && p.at >= 0 && (p.at == g.winner || mode() == 5 && p.team == seat(g.winner).team); b += (v.step == 'OVER' && p.rank < 4 ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (v.step == 'OVER' ? (p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') : win ? 'Eli sen kazandın!' : 'Eli ' + (g ? nm(g.winner) : '') + ' kazandı') + '</h1>' + (v.goal ? '<div class="pt">' + dots(p.score) + ' puan</div>' : '') + '<div style="height:1em"></div>' + (boss ? btn(v.step == 'OVER' ? 'again' : 'next', v.step == 'OVER' ? 'Yeni oyun' : 'Sıradaki el', 'p w') : '') + (v.step == 'OVER' ? btn('leave', 'Ayrıl', 's') : '') }
  put('bd', b + '</div>')
}
function play(p, g) {
  var y = V.my, i, h = '', s = ''
  if (frame('hand', '<div class="hp1"><div class="row" id="hd"></div><div id="op"></div><div id="md"></div><div id="ac"></div><div id="hw"><div id="hand"></div></div></div>')) { els = {}; bindHand() }
  put('hd', av(p) + '<b class="grow cut">' + esc(p.name) + ' <span class="dim">' + V.hand.length + ' kart</span></b>' + (mode() == 6 ? '<em class="' + (p.power ? 'gr' : 'rd') + '"></em>' : '') + '<button class="srt' + (sorted ? ' on' : '') + '" data-a="sort">Diz</button>')
  var l = V.players.filter(function (x) { return x.at >= 0 }).sort(function (a, b) { return a.at - b.at }), n = l.length
  for (i = 1; i < n; i++) { var o = l[(p.at + (g.dir > 0 ? i : n - i)) % n]; h += '<span class="o1' + (g.wait.indexOf(o.at) >= 0 ? ' on' : '') + (o.out ? ' out' : '') + (o.on ? '' : ' off') + (mode() == 5 && o.team == p.team ? ' mt' : '') + '">' + av(o) + '<b class="cut">' + esc(o.name) + '</b><u class="' + (o.cards == 1 ? 'one' : '') + '">' + (o.out ? '✕' : o.cards) + '</u></span>' }
  put('op', h)
  var t = V.paused ? (V.held ? 'Oyun duraklatıldı' : 'Televizyon bekleniyor') : y.give ? 'Ortağına vereceğin karta dokun' : y.ask ? 'Bir renk seç' : y.turn && y.doubt ? nm(g.doubt) + ' ' + (g.pen ? '+' + g.pen : 'renk avı') + ' attı. Elinde o renk var mıydı?' : y.turn && y.take ? 'Ceza sende: ' + (g.pen ? '+' + g.pen : '') + '. Üstüne at ya da çek' : y.pair ? 'Aynı renkten bir kart daha atabilirsin' : y.turn ? 'Sıra sende!' : 'Sıra: ' + (g.wait.length ? nm(g.wait[0]) : '')
  h = ''; for (i = 0; i < g.piles.length; i++) { var q = g.piles[i]; h += '<div class="mp' + (q.lit ? '' : ' unlit') + (mode() == 7 ? ' h' + q.heat : '') + '">' + Kart.face(q.f, q.c) + '</div>' }
  put('md', '<div class="mps">' + h + '</div><div class="mt1"><h2 class="' + (y.turn || y.give ? 'gold' : '') + '">' + t + '</h2>' + (mode() != 7 && g.piles[0].c >= 0 ? '<p>Geçerli renk ' + cname(g.piles[0].c) + '</p>' : '') + (y.wait && V.left > 0 ? '<p class="dim" id="tm"></p>' : '') + '</div>')
  if (y.call) s += btn('call', 'TVUNO!', 'one'); if (y['catch'] != null) s += btn('catch', 'Yakala: ' + nm(y['catch']), 'bad1')
  if (y.doubt) s += btn('doubt', 'İtiraz et', 's'); if (y.take) s += btn('take', g.pen ? g.pen + ' kart çek' : 'Rengi bulana kadar çek', 's bad'); if (y.draw) s += btn('draw', V.rules.cannon ? 'Topu ateşle' : V.rules.until ? 'Oynayana kadar çek' : 'Kart çek', 's' + (canAny() ? '' : ' p')); if (y.pass) s += btn('pass', y.pair ? 'Bu kadar' : 'Elimde kalsın', 's')
  put('ac', s); document.body.classList[y.turn && !V.paused ? 'add' : 'remove']('mine')
  document.body.classList[s ? 'add' : 'remove']('act')
  if (sent >= 0 && !card(sent)) sent = -1
  render()
  if (y.wait && !wasTurn) { SND.turn(); buzz() } wasTurn = y.wait
  if (y.ask && (!sel || sel.m != 'ask')) { sel = { m: 'ask' }; big() } else if (sel && sel.m == 'ask' && !y.ask) hideBig()
  else if (sel && sel.id != null && !card(sel.id)) hideBig(); else if (sel) big()
  if (y.turn && y.drawn >= 0 && y.drawn != lastDrawn && !sel) { lastDrawn = y.drawn; var dn = y.drawn; setTimeout(function () { if (V && V.my && V.my.drawn == dn && !sel) { sel = { m: 'card', id: dn }; big() } }, 750) }
  if (V.peek && peekKey != g.rev) { peekKey = g.rev; sel = { m: 'peek' }; big() }
}
var peekKey = -1
function canAny() { for (var i = 0, h = hand(); i < h.length; i++) if (h[i].can || h[i].flex) return true; return false }

/** El: elde tutulan yelpaze. Az kart tek sıra, çok kart iki kat durur; köşe sayıları hep görünür. Parmağın altındaki kart büyüyüp öne gelir, komşuları açılır. */
var HG = { w: 0, h: 0, cw: 0, ch: 0, rows: [], pos: {} }
function render() {
  var box = $('hand'), W0 = box.offsetWidth, sh = vh(), wide = W0 > sh * 1.120, c = Math.min(W0 * (V.hand.length > 28 ? .235 : V.hand.length > 20 ? .26 : .3), sh * (wide ? .23 : .2), 190), ch = c * 1.500, l = V.hand.slice(), i, k, seen = {}
  if (sorted) l.sort(function (a, b) { return key(a) - key(b) || a.id - b.id }); order = l.map(function (x) { return x.id })
  var step1 = (W0 - 40 - c) / Math.max(1, l.length - 1), two = step1 < c * .315, half = two ? Math.ceil(l.length / 2) : l.length, rows = two ? [l.slice(0, half), l.slice(half)] : [l], lift = ch * .5
  HG = { w: W0, cw: c, ch: ch, rows: rows, two: two, lift: lift }; var H = ch * (two ? 1.500 : 1) + ch * .34 + 10; $('hw').style.height = H + 'px'; HG.H = H
  // Yerdeki kart, elden kalan yere sığacak kadar küçülür
  var ms = document.querySelectorAll('.mp'), em = parseFloat(document.documentElement.style.fontSize), mw = Math.max(2.600 * em, Math.min((wide ? 5.200 : 6.400) * em, (sh - H - (wide ? 4 : 18.500) * em) / 1.500)); for (i = 0; i < ms.length; i++) ms[i].style.width = mw + 'px'
  // Yatayda düğmeler sağda, elin hemen üstünde durur
  $('ac').style.bottom = wide ? H + 'px' : ''
  for (k in els) seen[k] = 1
  for (i = 0; i < l.length; i++) {
    var x = l[i], d = els[x.id], t = JSON.stringify([x.f, x.b, Kart.isDark()]); delete seen[x.id]
    if (!d) { d = els[x.id] = document.createElement('div'); d.className = 'hc'; d.style.width = c + 'px'; d.style.height = ch + 'px'; tf(d, W0 / 2 - c / 2, -sh * .5, 160, .5); box.appendChild(d); d.offsetWidth; if (prevHand) { d.classList.add('new'); SND.draw(); (function (d) { setTimeout(function () { d.classList.remove('new') }, 2600) })(d) } }
    if (d.style.width != c + 'px') { d.style.width = c + 'px'; d.style.height = ch + 'px' }
    if (d.t != t) { d.t = t; d.innerHTML = Kart.face(x.f, -1, x.b) + '<s></s>' }
    var ok = x.can || x.flex || x.jump || V.my.give; d.classList[ok ? 'add' : 'remove']('ok'); d.classList[V.my.turn && !ok ? 'add' : 'remove']('dim1')
  }
  for (k in seen) (function (d, k) { delete els[k]; d.classList.add('gone'); d.style.zIndex = 300; tf(d, W0 / 2 - c / 2, -sh * .6, 200, .7); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, 420) })(els[k], k)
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
function why() { var x = sel && card(sel.id); if (x && V.my.turn && reason(x)) { SND.bad(); $('big').classList.add('nah'); clearTimeout(why.t); why.t = setTimeout(function () { if (sel && sel.id == x.id && card(x.id) && reason(x)) hideBig() }, 1900) } }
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
  sent = x.id; focus = -1; SND.play(); buzz(); act(a); if (wild(f)) wave2(sel.c); hideBig()
}
function act(a) { send({ t: 'act', a: a }) }
function wave2(c) { el('wv', '', 'left:50%;top:40%;background:' + Kart.pal(c).c, 1000, 'fx') }
/** Telefonda yalnız sahibini ilgilendiren olaylar hissettirilir. */
function feel(ev, fresh) {
  var p = me(), i, e; if (!p || !V.g || fresh) return
  for (i = 0; i < ev.length; i++) { e = ev[i]; var mine = e.p === p.at
    if ((e.k == 'draw' || e.k == 'shot') && mine && e.why != 'turn') { if (e.n) { toast('+' + e.n + ' kart geldi'); if (e.n >= 4) { U = 16; flames(vw() / 2, vh() * .8, true); shake(1); buzz() } } }
    else if (e.k == 'skip' && mine) { toast('Bu turu kaçırdın'); SND.skip() } else if (e.k == 'color' || e.k == 'play' && e.f[1] < 0 && e.c >= 0 && !mine) { wave2(e.c); toast(Kart.pal(e.c).n + ' seçildi') }
    else if (e.k == 'swap' && (mine || e.o === p.at)) { toast(esc2(seat(mine ? e.o : e.p).name) + ' ile el değiştin'); SND.swap() } else if (e.k == 'rotate') { toast('Eller yana kaydı'); SND.swap() }
    else if (e.k == 'caught' && mine) { toast('Yakalandın! TVUNO demeyi unuttun'); SND.bad() } else if (e.k == 'judge' && (mine || e.o === p.at)) toast(e.guilty ? 'İtiraz haklı çıktı' : 'İtiraz boşa çıktı')
    else if (e.k == 'flip') { SND.flip(); toast(e.dark ? 'Karanlık yüz!' : 'Aydınlık yüz!') } else if (e.k == 'burst' && mine) toast('Yığın taştı!') }
}
function esc2(s) { return s }

// Süre
function time() { var t = $('tm'); if (!t || !V) return; var l = Math.ceil(Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()) / 1000); if (V.left < 0) { t.textContent = ''; return } var s = board && V.step == 'PLAY' ? (l <= 15 ? l : '') : !board ? 'Kalan süre ' + l + ' sn' : l + ' sn'; if (t.textContent != s) t.textContent = s }
setInterval(time, 250)

// Düğmeler
var A = App.act
A.mode = function (v) { send({ t: 'rules', v: { mode: +v } }) }; A.limit = function (v) { send({ t: 'rules', v: { limit: +v } }) }; A.sw = function (k) { var o = {}; o[k] = !V.rules[k]; send({ t: 'rules', v: o }) }
A.shelf = shelf; A.load = function (v) { closeSheet(); send({ t: 'open', id: v }) }; A.del = function (v) { openSheet('Oyun silinsin mi?', 'Kayıtlı oyun silinir, geri alınamaz.', btn('shelf', 'Vazgeç', 'p') + btn('delok', 'Evet, sil', 'bad', 'data-v="' + v + '"')) }; A.delok = function (v) { send({ t: 'del', id: v }); closeSheet() }
A.park = function () { heldBy = false; closeSheet(); send({ t: 'park' }) }
A.sort = function () { sorted = !sorted; store.set('sort', sorted ? '1' : '0'); toast(sorted ? 'Kartlar kendiliğinden dizilir' : 'Kartlar geliş sırasında durur'); memo = {}; draw() }
A.at = function () { sel.flex = false; next() }; A.flex = function () { sel.flex = true; next() }; A.ver = function () { act({ t: 'give', card: sel.id }); hideBig() }
A.col = function (v) { if (sel.m == 'ask') { act({ t: 'color', c: +v }); wave2(+v); return hideBig() } sel.c = +v; next() }; A.who = function (v) { sel.who = +v; next() }; A.pile = function (v) { sel.pile = +v; next() }; A.nope = function () { hideBig(); focus = -1; if (V.hand) place() }
;['draw', 'take', 'doubt', 'call'].forEach(function (k) { A[k] = function () { hideBig(); act({ t: k }) } }); A.pass = function () { hideBig(); act({ t: 'pass' }) }; A['catch'] = function () { act({ t: 'catch' }) }
window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (sel && sel.m != 'ask') { A.nope(); return true }
  if (ask) return false
  if (board && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  var on = board && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', board ? (on ? 'Oyun kaldığı yerde durur, geri dönünce aynı elden sürer.' : 'Sonuçlar kapanır.') : 'Kartların durur. Yokken sıran gelirse yerine basit bir hamle yapılır.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (on ? btn('park', 'Kaydet, başka oyun kur', '') + btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
window.addEventListener('resize', function () { if (V && V.hand && $('hand')) render() })
size(); draw(); if (!ask) connect()
})()
