// İskambil oyunlarının ortak masası: bekleme ekranı, televizyon ve telefondaki masa, el, canlandırmalar, sesler.
// Oyuna özgü olan (orta alan, düğmeler, olaylar) batak.js ve pis.js'dedir: Masa(function (K) { return oyun }). Kurallar sunucudadır (kart/).
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır.
function Masa(make) {
'use strict'
var LOGO = App.logo, weak = !!(N && N.weak && N.weak()), endAt = 0, frozen = -1, lastQ = -1, lastStep = '', lastRound = 0, K = {}, O
var TONE = {
  play: function () { tone(330, 0, .07, .12, 'square'); tone(495, .05, .09, .1) }, draw: function () { tone(240, 0, .05, .08, 'square'); tone(300, .04, .05, .06, 'square') }, turn: function () { tune([659, 880], .09, .16) }, bad: function () { tune([220, 165], .12, .22, .14, 'sawtooth') },
  color: function () { tune([523, 659, 784, 1047], .06, .3, .14) }, skip: function () { tune([440, 330], .09, .14, .12, 'square') }, rev: function () { tune([392, 523, 392], .07, .12, .12) }, one: function () { tune([784, 1047, 1319], .08, .2, .18) }, bid: function () { tune([523, 659], .07, .12, .13) }, pass: function () { tone(262, 0, .1, .1) },
  cut: function () { tune([880, 440, 220], .05, .16, .16, 'sawtooth') }, take: function () { tune([587, 784], .07, .16, .13) }, bomb: function () { tone(90, 0, .22, .3, 'sawtooth'); tone(60, .02, .3, .3) }, win: function () { tune([523, 659, 784, 1047, 784, 1047, 1319], .13, .32, .18) }, deal: function () { tune([523, 440, 523, 659], .07, .12, .13) }
}
// Kayıtlı sesler TVuno'nun klasöründen gelir; oyun sesleri masadan, sıra sesi telefondan çıkar
var REC = { play: ['ucus1', 'ucus2', 'ucus3'], draw: ['cek'], turn: ['sira'], bad: ['eyvah'], color: ['renk'], skip: ['yay'], rev: ['yon'], one: ['tek'], bomb: ['bomba'], win: ['kazan'], deal: ['basla'], cut: ['patla'], take: ['degis'] }, VOL = { draw: .5, play: .8, turn: .9, color: .7, bad: .8, cut: .35, take: .4 }, PS = {}, SND = {}, said = 0
Object.keys(TONE).forEach(function (k) { PS[k] = function () { var l = REC[k]; return l && sample(l[Math.floor(Math.random() * l.length)], VOL[k] || 1) || TONE[k]() }; SND[k] = function () { if (board || own) PS[k]() } })
function talk(l, at, big) { var t = Date.now(); if (!(board || own) || !big && t - said < 5000) return; l = l.split(' '); if (sample('k_' + l[Math.floor(Math.random() * l.length)], 1, at)) said = t + 1000 * (at || 0) }
function loadAll() { if (loadAll.ok) return; loadAll.ok = true; if (!board && !own) return load(['sira', 'ucus1', 'ucus2', 'ucus3', 'cek', 'eyvah', 'kazan', 'k_sira']); var l = [], k; for (k in REC) l = l.concat(REC[k]); load(l.concat(O.voices.concat(own ? ['sira'] : []).map(function (v) { return 'k_' + v }))) }
function seat(at, v) { v = v || V; for (var i = 0; v && i < v.players.length; i++) if (v.players[i].at === at) return v.players[i]; return { name: '?', color: 0 } }
function nm(at) { return esc(seat(at).name) }

// Durum
App.view = function (m) {
  var fresh = !V || lastStep != m.step || lastRound != m.round
  if (!m.g || lastRound != m.round) lastQ = -1
  if (lastQ < 0) { queue = []; busy = false; clearTimeout(timer); $('fly').innerHTML = ''; $('fx').innerHTML = '' }
  var ev = [], i, dealt = false; if (m.g) for (i = 0; i < m.g.ev.length; i++) if (m.g.ev[i].q > lastQ && lastQ >= 0) ev.push(m.g.ev[i])
  if (m.g && m.g.ev.length) lastQ = Math.max(lastQ, m.g.ev[m.g.ev.length - 1].q); else if (!m.g) lastQ = -1; if (m.g && lastQ < 0) lastQ = 0
  if (board && m.g && lastStep == 'PLAY' && lastRound == m.round && (ev.length || busy)) { queue.push({ m: m, ev: ev, end: m.step != 'PLAY' }); return pump() }
  loadAll(); if (board) return apply(m, fresh)
  if (m.step != 'PLAY' && lastStep == 'PLAY' && lastRound == m.round && $('tb') && (ev.length || busy)) { queue.push({ m: m, ev: ev, end: true }); return pump() }
  if (fresh || !T) { queue = []; busy = false; clearTimeout(timer); setT(m); feed = []; if (m.g) for (i = 0; i < m.g.ev.length; i++) note(m.g.ev[i], m) } else if (ev.length || busy) queue.push({ m: m, ev: ev }); else setT(m)
  apply(m, fresh); feel(ev, fresh); if (queue.length) pump()
}
function setT(m) { T = m; if (m.g && O.sync) O.sync(m.g) }
function apply(m, fresh) {
  fresh = fresh || lastStep != m.step || lastRound != m.round; if (board) { setT(m); if (fresh && m.step == 'PLAY' && lastStep && lastStep != 'PLAY') { SND.deal(); talk('basla', .8, true) } } V = m; W = null; lastStep = m.step; lastRound = m.round
  endAt = Date.now() + m.left; frozen = m.paused || m.left < 0 ? m.left : -1
  if (fresh) { tip = null; pick = []; if (sheet && m.step != 'PLAY') closeSheet(); if (m.step == 'OVER' || m.step == 'ROUND') { PS.win(); talk(m.step == 'OVER' ? 'kazan' : 'el', 1.900, true); confetti() } else $('fx').innerHTML = '' }
  if (tip && (!m.g || m.g.rev != tip.rev)) tip = null
  if (fresh && small()) size()
  draw(); if (fresh && TV) focusMain()
}
window.draw = function () {
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  document.body.className = O.cls + (board ? ' brd' : ' phn') + (weak ? ' weak' : '')
  if (W) return drawWho()
  if (!board && !(own && V.step == 'LOBBY')) return phone()
  if (V.step == 'LOBBY') lobby(); else if (V.step == 'PLAY') table(); else ends()
}

// Bekleme ekranı
function modeName() { return V.mode }
function lobby() {
  var i, j, s = V.spec, m = s.modes[V.rules.mode], t = '', w = '', c = '', p = '', n = V.players.length, l = '', lv = ''
  for (i = 0; i < s.modes.length; i++) t += '<div class="mo"><button class="f' + (i == V.rules.mode ? ' on' : '') + '" data-a="mode" data-v="' + i + '" data-k="m' + i + '"><span class="fb">' + O.icons[i] + '<span class="grow"><b>' + s.modes[i].t + '</b><small>' + s.modes[i].x + '</small></span></span></button></div>'
  for (i = 0; i < s.opts.length; i++) {
    var o = s.opts[i]; if (m.off.indexOf(o.k) >= 0) continue
    if (!o.n.length) { w += '<div class="sw"><button class="f' + (V.rules[o.k] ? ' on' : '') + '" data-a="sw" data-v="' + o.k + '" data-k="s' + o.k + '"><i></i><span class="grow"><b>' + o.t + '</b><small>' + o.x + '</small></span></button></div>'; continue }
    c += '<div class="op"><h3>' + o.t + '</h3><div class="seg">'; for (j = 0; j < o.v.length; j++) c += '<button class="f' + (V.rules[o.k] == o.v[j] ? ' on' : '') + '" data-a="set" data-v="' + o.k + ':' + o.v[j] + '" data-k="o' + o.k + j + '">' + o.n[j] + '</button>'; c += '</div></div>'
  }
  for (i = 0; i < s.limits.length; i++) l += '<button class="f' + (V.rules.limit == s.limits[i] ? ' on' : '') + '" data-a="limit" data-v="' + s.limits[i] + '" data-k="l' + i + '">' + (s.limits[i] ? s.limits[i] + ' sn' : 'Sınırsız') + '</button>'
  for (i = 0; i < s.levels.length; i++) lv += '<button class="f' + (V.rules.level == i ? ' on' : '') + '" data-a="level" data-v="' + i + '" data-k="v' + i + '">' + s.levels[i] + '</button>'
  c += '<div class="op"><h3>Hamle süresi</h3><div class="seg">' + l + '</div></div><div class="op"><h3>Robotların gücü</h3><div class="seg">' + lv + '</div></div>'
  for (i = 0; i < n; i++) p += '<span class="pp' + (V.players[i].on ? '' : ' off') + '">' + av(V.players[i]) + esc(V.players[i].name) + '</span>'
  for (i = 0; i < V.bots && i < 9; i++) p += '<span class="pp">' + av({ bot: true, color: 3 + i }) + 'Robot</span>'
  var pr = V.pairs ? '<div class="prs"><span>Ortaklar</span><b>' + esc(V.pairs[0]) + ' + ' + esc(V.pairs[2]) + '</b><b>' + esc(V.pairs[1]) + ' + ' + esc(V.pairs[3]) + '</b>' + (n > 1 ? btn('mates', 'Eşleri değiştir', 's') : '') + '</div>' : ''
  var head = LOGO + '<div class="grow"></div>' + (V.saved.length ? btn('shelf', 'Kayıtlı oyunlar (' + V.saved.length + ')', 's') + ' &nbsp;' : '') + (N ? btn('exit', 'Oyun seçimi', 's') : ''), go = btn('start', V.blocked ? V.blocked : n == 1 && V.bots ? 'Robotlara karşı başla' : 'Oyunu başlat', V.blocked ? '' : 'p', V.blocked ? 'data-off="1"' : '')
  var mos = '<div class="mos">' + t + '</div>', sws = '<div class="sws">' + w + '</div>', ops = '<div class="ops">' + c + '</div>', side = invite() + '<div class="ppl">' + p + '</div>' + pr + (V.extra ? '<p class="dim sm mid">Bu türde ' + m.max + ' kişi oynar, ' + V.extra + ' kişi sırasını bekler.</p>' : '') + botRow()
  if (small()) smallLobby(head, side, '<h3>Oyun türü</h3>' + mos + '<h3>Ayarlar</h3>' + ops + '<h3>Kurallar</h3>' + sws, go)
  else {
    frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
    put('ll', '<div class="row">' + head + ' &nbsp;' + go + '</div>' + mos + ops + sws); put('lr', side)
  }
  if (sheet == 'shelf') shelf()
}
function ago(t) { var d = Math.max(0, Date.now() - t) / 60000; return d < 60 ? Math.round(d) + ' dk önce' : d < 1440 ? Math.round(d / 60) + ' saat önce' : Math.round(d / 1440) + ' gün önce' }
function shelf() {
  var h = '', i; for (i = 0; i < V.saved.length && i < 5; i++) { var s = V.saved[i]; h += '<div class="sv row"><div class="grow"><b>' + V.spec.modes[s.mode].t + (s.over ? ', bitti' : ', ' + s.round + '. el') + '</b><small class="cut">' + esc(s.names.join(', ')) + ' · ' + ago(s.at) + '</small></div>' + (s.over ? '' : btn('load', 'Sürdür', 's p', 'data-v="' + s.id + '"')) + ' &nbsp;' + btn('del', 'Sil', 's bad', 'data-v="' + s.id + '"') + '</div>' }
  if (!h) return closeSheet(); openSheet('Kayıtlı oyunlar', '', h + btn('shut', 'Kapat', '')); sheet = 'shelf'
}

// Masa. T canlandırmanın geldiği yer, V son durumdur
var U = 16, PX = [], PY = [], S = 1, T = null, P = { cx: 0, cy: 0, cw: 0, kind: [], sw: '' }, myAt = -1, queue = [], busy = false, timer = 0, frameKey = ''
var SLOT = [[0, 0], [1, 0], [1, 1], [1, 2], [1, 3], [0, 3], [-1, 3], [-1, 2], [-1, 1], [-1, 0]], SEAT = { 1: [5], 2: [0, 5], 3: [0, 4, 6], 4: [9, 1, 4, 6], 5: [9, 0, 1, 4, 6], 6: [9, 0, 1, 4, 5, 6], 7: [8, 9, 0, 1, 4, 5, 6], 8: [8, 9, 0, 1, 2, 4, 5, 6] }
function tall() { return small() && vw() < vh() }
App.fs = function (w, h, wide) { return wide ? Math.min(h / 38, w / 66) : V && V.step == 'PLAY' ? Math.min(w / 36, h / 68) : Math.max(13, Math.min(18, w / 25)) }
function count() { return V.players.filter(function (p) { return p.at >= 0 }).length }
/** Telefonda oyuncular masanın çevresinde, el altta. Batakta karşı, sağ ve sol; ötekinde üst sıra ve kenarlar. */
function pgeo() {
  var w = vw(), h = vh(), wide = w > h * 1.120, md = $('md').getBoundingClientRect(), hd = $('hd').getBoundingClientRect(), hw = $('hw').getBoundingClientRect(), n = count(), k = n - 1, j, x, y, c, sw, sh, side = 0, top = k, tight, A, rem, mid, nm1 = $('nme'), a, d = O.turn
  function id(j) { return ((myAt + d * j) % n + n) % n }
  myAt = me().at; U = Math.min(15, wide ? h / 33 : w / 36); PX = []; PY = []; P.kind = []; P.sw = ''
  if (wide) {
    var x0 = (nm1 ? nm1.getBoundingClientRect().right : 150) + U, each = (w - x0 - U * .5) / Math.max(1, k); tight = each < 11.300 * U; sw = tight ? Math.min(6.800, each / U - .200) : 11; sh = tight ? 5 : 4.300; each = Math.min(each, 14 * U); x0 = w - U * .5 - each * k
    for (j = 1; j <= k; j++) { a = id(j); PX[a] = x0 + each * (j - .5); PY[a] = Math.max(sh * U / 2 + 2, hd.top + hd.height / 2); P.kind[a] = tight ? ' nw' : ' cp' }
    if (tight) P.sw = 'width:' + sw.toFixed(2) + 'em;margin-left:' + (-sw / 2).toFixed(2) + 'em;'
    y = Math.max(hd.bottom, sh * U + 6) / U; A = rem = hw.top / U - y; mid = w * .54 / U - 1; P.cx = w * .27; c = O.cross ? Math.min(rem / 2.550, mid / 2.300) : Math.min(8.600, (rem - 2.700) / 1.500, mid / 2.260); P.cy = (y + (rem - (O.cross ? 0 : 2.200)) / 2) * U
  } else if (O.cross) {
    A = md.height / U; sh = A >= 25 ? 7.800 : 4.300; rem = A - sh - .600; y = md.top / U + sh + .500; mid = n == 4 ? w / U - 14.800 : w / U - 1
    c = Math.min(9.200, rem / 2.550, mid / 2.200); P.cx = w / 2; P.cy = (y + rem / 2) * U
    for (j = 1; j <= k; j++) { a = id(j); if (n == 4 && j != 2) { PX[a] = j == 1 ? 3.700 * U : w - 3.700 * U; PY[a] = P.cy; P.kind[a] = ' nw' } else { PX[a] = n == 4 ? w / 2 : w * (j == 1 ? .25 : .75); PY[a] = md.top + (sh / 2 + .200) * U; P.kind[a] = sh > 5 ? '' : ' cp' } }
  } else {
    if (k > 3) { side = k > 5 ? 2 : 1; top = k - 2 * side } tight = k > 5; if (side == 2) U = Math.max(6.500, Math.min(U, md.height / 17.400)); A = md.height / U; var full = !tight && A >= 19.600; sw = tight ? 6.800 : 11; sh = full ? 7.800 : tight ? 5 : 4.300
    rem = A - sh - .800; mid = w / U - (side ? 2 * sw + 1.200 : 1); P.cx = w / 2; y = md.top / U + sh + .800; c = Math.min(8.600, (rem - 2.700) / 1.500, mid / 2.260); P.cy = (y + (rem - 2.200) / 2) * U
    for (j = 1; j <= k; j++) {
      if (j <= side) { x = sw / 2 + .400; y = P.cy / U + (side == 1 ? 0 : j == 1 ? sh / 2 + .400 : -sh / 2 - .400) } else if (j <= side + top) { x = w / U * (j - side - .5) / top; y = md.top / U + sh / 2 + .200 } else { x = w / U - sw / 2 - .400; y = P.cy / U + (side == 1 ? 0 : j == k ? sh / 2 + .400 : -sh / 2 - .400) }
      a = id(j); PX[a] = x * U; PY[a] = y * U; P.kind[a] = full ? '' : tight ? ' nw' : ' cp'
    }
  }
  P.cw = Math.max(2.600, c) * U; P.rx = Math.min(mid / 2 - .500, P.cw / U * 1.130 + 2.200); P.ry = Math.max(3, Math.min(rem / 2, P.cw / U * .750 + 1.500))
  PX[myAt] = w / 2; PY[myAt] = Math.min(h - 2 * U, hw.top + 2 * U)
  $('tb').style.fontSize = $('fly').style.fontSize = $('fx').style.fontSize = U + 'px'; return n
}
function geo() {
  if (!board) return pgeo()
  U = parseFloat(document.documentElement.style.fontSize); $('fly').style.fontSize = $('fx').style.fontSize = ''; var w = vw(), h = vh(), n = count(), i, a, nar = w < h, q, x = Math.max(0, Math.min(4, (h / U - 68) / 2)); PX = []; PY = []; P.kind = []; P.sw = ''
  for (i = 0; i < n; i++) {
    if (tall()) { q = O.cross && n == 4 ? [[0, 3], [-1, 1.500], [0, 0], [1, 1.500]][i] : O.cross ? [[0, 3], [-1, 0], [1, 0]][i] : SLOT[(SEAT[n] || SEAT[8])[i]]; PX[i] = w / 2 + q[0] * Math.min(12 * U, w / 2 - 6 * U); a = [(10.500 + x) * U, (19.500 + x) * U, h - (23.500 + x) * U, h - (14.500 + x) * U]; PY[i] = q[1] % 1 ? h / 2 - 1.500 * U : a[q[1]]; if (O.cross && q[1] % 1) P.kind[i] = ' nw'; if (O.cross && q[1] % 1) PX[i] = w / 2 + q[0] * (w / 2 - 3.800 * U); continue }
    a = (90 + O.turn * 360 * i / n) * Math.PI / 180; if (!O.cross) a = (-90 + 360 * i / n + (n == 2 ? 90 : 0)) * Math.PI / 180; PX[i] = w / 2 + Math.cos(a) * w * (nar ? .36 : .385); PY[i] = h * (nar ? .46 : .5) + Math.sin(a) * h * (nar ? .33 : .355)
  }
  P.cx = w / 2; P.cy = tall() ? h / 2 - 1.500 * U : h * (nar ? .46 : .5); P.cw = (O.cross ? tall() ? 8.600 : 7.600 : tall() ? 7.200 : 8.600) * U; P.rx = tall() ? 16 : 21; P.ry = 10.400
  return n
}
function at(x, y) { return 'left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;' }
/** Masadaki bir yerde kart. */
function cardAt(html, x, y, r, cls) { return '<div class="pi ' + (cls || '') + '" style="' + at(x, y) + 'width:' + P.cw + 'px;margin:' + -P.cw * .75 + 'px 0 0 ' + -P.cw / 2 + 'px"><div class="pc1" style="transform:rotate(' + (r || 0) + 'deg)">' + html + '</div></div>' }
function table() {
  var g = T.g, n = geo()
  if (board) frame('tab', '<div id="felt"></div><div id="glow"></div><div id="ring"></div><div id="mid"></div><div id="seats"></div><div id="hud"></div><div id="say"></div>')
  if (frameKey != 'x' + n + vw()) { frameKey = 'x' + n + vw(); if (O.resized) O.resized() }
  O.center(g); drawSeats(g)
  if (board) put('hud', '<div class="hl"><b>' + App.title + '</b><span>' + modeName() + (V.goal == 1 ? '' : ' · ' + V.round + '. el' + (V.goal == 250 ? ', 250 puana kadar' : ' / ' + V.goal)) + '</span><div class="hi">' + O.hud(g) + '</div></div>' + (V.url ? '<div class="hq">' + QR.svg(V.url) + '</div>' : '') + '<div class="hb">' + btn('hold', V.held ? 'Devam et' : 'Duraklat', 's') + '</div>' + (V.paused ? '<div class="hp">' + (V.held ? 'Oyun duraklatıldı' : 'Telefonların bağlanması bekleniyor') + '</div>' : ''))
}
function drawSeats(g) {
  var h = '', i, l = T.players, nx = board || g.over || !O.next ? -1 : O.next(g)
  for (i = 0; i < l.length; i++) {
    var p = l[i]; if (p.at < 0 || !board && p.at == myAt) continue; var kd = P.kind[p.at] || '', on = !g.over && g.wait.indexOf(p.at) >= 0, k = Math.min(p.cards, board ? 9 : 7), b = '', j; for (j = 0; j < k; j++) b += '<i style="left:' + (j - (k - 1) / 2) * .95 + 'em;transform:rotate(' + (j - (k - 1) / 2) * 5 + 'deg)">' + Kagit.back + '</i>'
    h += '<div id="s' + p.at + '" class="st' + (on ? ' on' : '') + (p.on ? '' : ' off') + kd + (O.scls ? O.scls(p, g) : '') + (p.at == nx && !on ? ' nx' : '') + '" style="' + at(PX[p.at], PY[p.at]) + (kd == ' nw' ? P.sw : '') + (V.teams ? 'border-color:' + (p.team ? '#5CB3FF' : '#FF9F5C') : '') + '">' + (kd ? '' : '<div class="bk">' + b + '</div>') + '<div class="nmr">' + av(p) + '<b class="cut">' + esc(p.name) + '</b><u>' + O.badge(p, g) + '</u></div>' + (kd == ' nw' ? '<small class="nn cut">' + esc(p.name) + '</small>' : '') + '<small>' + O.sub(p, g) + '</small>' + (O.mark ? O.mark(p, g) : '') + (on && board ? '<s id="tm"></s>' : '') + '</div>'
  }
  put('seats', h)
}

// Olay sırası: olaylar tek tek canlandırılır, sonra masanın son hâli çizilir. Geride kalırsa hızlanır
function pump() {
  if (busy) return; var q = queue.shift(); if (!q) return; busy = true; S = queue.length > 3 ? .3 : queue.length > 1 ? .6 : 1
  if (queue.length > 5) { if (!board) for (var j = 0; j < q.ev.length; j++) note(q.ev[j], q.m); q.ev = [] }
  var i = 0; (function step() {
    if (i < q.ev.length) { var ms = 0; if (!board) note(q.ev[i], q.m); joke(q.ev[i], q.m); try { ms = O.stage(q.ev[i++], q.m) || 0 } catch (e) { setTimeout(function () { throw e }) } timer = setTimeout(step, ms * S); return }
    busy = false; var kp = $('fly').querySelectorAll('.kp'); for (i = 0; i < kp.length; i++) $('fly').removeChild(kp[i])
    if (!board) { setT(q.end || queue.length ? q.m : V); if (!T.g) setT(q.m); if ($('tb')) table(); if (!q.end) return pump(); busy = true }
    if (q.end) timer = setTimeout(function () { busy = false; queue = []; apply(q.m, true) }, 1100); else { apply(q.m, false); pump() }
  })()
}
function el(cls, html, css, ms, box) { var d = document.createElement('div'); d.className = cls; d.innerHTML = html; d.style.cssText = css || ''; $(box || 'fly').appendChild(d); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, ms); return d }
function tf(d, x, y, r, s) { d.style.webkitTransform = d.style.transform = 'translate(' + x + 'px,' + y + 'px) rotate(' + r + 'deg) scale(' + s + ')' }
function fly(html, a, b, ms, wait, r, s0, s1, cls) {
  var w = P.cw, d = el('fc ' + (cls || ''), html, 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px', cls == 'kp' ? 9000 : ms + wait + 60); ms *= S; wait *= S
  tf(d, a[0], a[1], r - 120, s0); d.style.opacity = wait ? 0 : 1
  setTimeout(function () { d.style.opacity = 1; d.style.webkitTransition = '-webkit-transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.style.transition = 'transform ' + ms + 'ms cubic-bezier(.3,.8,.4,1)'; d.offsetWidth; tf(d, b[0], b[1], r, s1) }, wait + 20)
}
function sp(p) { return [PX[p] || 0, PY[p] || 0] }
function pop(p, html, cls) { var a = sp(p); if (!board) a = [Math.max(7 * U, Math.min(vw() - 7 * U, a[0])), a[1]]; el('pp1 ' + (cls || ''), html, at(a[0], a[1]), 1500) }
function banner(html, cls) { el('bn ' + (cls || ''), '<div>' + html + '</div>', '', 1900) }
function sparks(x, y, col, n) { if (weak) n = n / 3; for (var i = 0; i < n; i++) { var a = Math.random() * 6.300, r = (5 + Math.random() * 12) * U, d = el('sk', '', at(x, y) + 'background:' + (col || hue(i)) + ';transition:all .8s cubic-bezier(.1,.7,.3,1);-webkit-transition:all .8s cubic-bezier(.1,.7,.3,1)', 950); (function (d, a, r) { setTimeout(function () { tf(d, Math.cos(a) * r, Math.sin(a) * r, 300, .2); d.style.opacity = 0 }, 20) })(d, a, r) } }
function flames(x, y, big) { var i, n = weak ? 7 : big ? 22 : 13, w = (big ? 13 : 7) * U; for (i = 0; i < n; i++) el('fl', FL, 'left:' + (x + (Math.random() - .5) * w).toFixed(0) + 'px;top:' + (y + (Math.random() - .3) * 2 * U).toFixed(0) + 'px;font-size:' + (U * (2.500 + Math.random() * (big ? 5 : 3))).toFixed(0) + 'px;animation-delay:' + (Math.random() * .5).toFixed(2) + 's;-webkit-animation-delay:' + (Math.random() * .5).toFixed(2) + 's', 1900) }
var FL = '<svg viewBox="-20 -26 40 50"><path fill="#FF5A1F" d="M2-23C4-10 18-8 18 6A18 17 0 0 1-18 6C-18-3-10-7-9-15-4-10-2-7-2-7S3-12 2-23z"/><path fill="#FFB02E" d="M1-12C2-3 12-1 12 8A12 12 0 0 1-12 8C-12 2-7 0-6-6-3-3-1-1-1-1S2-6 1-12z"/><path fill="#FFF0A8" d="M1 0C2 4 6 6 6 11A6 7 0 0 1-6 11C-6 7-3 5-1 0z"/></svg>'
var BMB = '<svg viewBox="-24 -34 48 60"><path d="M8-18Q12-30 22-26" fill="none" stroke="#C9A36A" stroke-width="4" stroke-linecap="round"/><path fill="#FFD04A" d="M22-34l2.500 5 5.500 1-4 4 1 6-5-3-5 3 1-6-4-4 5.500-1z"/><circle r="19" cy="4" fill="#191C2B"/><circle r="19" cy="4" fill="none" stroke="#fff" stroke-width="2" opacity=".5"/><ellipse cx="-7" cy="-4" rx="5" ry="3.500" fill="#fff" opacity=".6" transform="rotate(-35 -7 -4)"/></svg>'
function bomb(a, big) { SND.bomb(); el('bmb', BMB, at(a[0], a[1]), 440); setTimeout(function () { el('bang', '', at(a[0], a[1]), 500); sparks(a[0], a[1], '#FFB02E', big ? 26 : 14); flames(a[0], a[1], big); shake(big) }, 420) }
function shake(k) { var a = $(board ? 'app' : 'tb'); if (!a) return; a.classList.remove('sh1', 'sh2'); a.offsetWidth; a.classList.add(k ? 'sh2' : 'sh1'); setTimeout(function () { a.classList.remove('sh1', 'sh2') }, 700) }
/** Seçilen renk masaya dalga gibi yayılır. */
function wave(s, t) { SND.color(); var c = Kagit.TON[s]; el('wv', '', at(P.cx, P.cy) + 'background:' + c, 1100, 'fx'); el('wt', Kagit.icon(s, '#fff') + '<b>' + (t || Kagit.NAMES[s]) + '</b>', 'color:#fff', 1500, 'fx'); sparks(P.cx, P.cy, c, 26) }
/** Kartlar ortadan herkese dağılır. */
function dealt(n) { var i, j, m = weak ? 2 : 4; SND.deal(); for (j = 0; j < m; j++) for (i = 0; i < n; i++) fly(Kagit.back, [P.cx, P.cy], sp(i), 420, (j * n + i) * 70, 0, .8, .35); return m * n * 70 + 350 }
function joke(e, m) {
  if (!m.rules.joke || !O.jokes) return; var k = O.joke(e, m), l = O.jokes[k]
  if (!l || k != 'win' && e.q % 3) return; var d = $('say'); if (d) { d.innerHTML = '<div>' + l[e.q % l.length].replace('{p}', nm(e.p)) + '</div>'; clearTimeout(joke.t); joke.t = setTimeout(function () { if ($('say')) $('say').innerHTML = '' }, 3800) }
}

// El sonu ve kürsü
function sgn(n) { return (n > 0 ? '+' : '') + dots(n) }
function ends() {
  var l = V.players.filter(function (p) { return p.at >= 0 }), over = V.step == 'OVER', i, h = '', r = '', o = l.length > 2 ? [1, 0, 2] : l.length == 2 ? [1, 0] : [0]
  frame('over', '<div class="ov" id="ov"><h1 id="oh" class="mid"></h1><div class="pod" id="pod"></div><div class="rst" id="rs"></div><div class="mid" id="ct" style="margin-top:1em;text-align:center"></div></div>')
  put('oh', over ? '' : O.head(V.g))
  function info(p) { return (over ? p.wins + ' el kazandı' : sgn(p.last) + (O.did(p, V.g) ? ' · ' + O.did(p, V.g) : '')) }
  if (l.length) for (i = 0; i < o.length; i++) { var p = l[o[i]]; h += '<div class="pc p' + (o[i] + 1) + '">' + av(p) + '<div class="nm cut">' + esc(p.name) + '</div>' + medal(o[i]) + '<div class="bx"><b>' + dots(p.score) + '</b>' + info(p) + '</div></div>' }
  for (i = 3; i < l.length; i++) r += '<div class="rs"><div><span class="k">' + (i + 1) + '</span>' + av(l[i]) + '<span class="grow cut">' + esc(l[i].name) + '</span><span class="dim sm">' + info(l[i]) + '</span><b class="gold" style="margin-left:1em">' + dots(l[i].score) + '</b></div></div>'
  put('pod', h); put('rs', r); put('ct', over ? btn('again', 'Yeni oyun', 'p') + ' &nbsp;' + (N ? btn('exit', 'Oyun seçimi', '') : '') : btn('next', 'Sıradaki el', 'p') + '<span class="dim" style="margin-left:1em">Kendiliğinden başlar: <b id="tm"></b></span>')
}

// Telefon
var els = {}, order = [], focus = -1, prevHand = null, wasTurn = false, tip = null, pick = [], suitFor = -1
function hand() { return V && V.hand || [] }
function phone() {
  var v = V, p = me(), g = v.g; if (!p) return
  if (v.step == 'PLAY' && p.at >= 0 && v.hand) return play(p, g)
  els = {}; prevHand = null; document.body.classList.remove('mine')
  var boss = v.boss == v.me, b = '<div class="res">'
  frame('ph', '<div class="ph"><div class="hd row" id="hd"></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  put('hd', face(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (v.step != 'LOBBY' ? '<b class="gold" style="font-size:1.200em">' + dots(p.score) + '</b>' : ''))
  if (v.step == 'LOBBY') b += LOGO + '<h1 style="margin-top:.7em">Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">Oyun: ' + modeName() + '. Kartların bu ekranda açılacak.</p>' + ready(p) + (boss ? btn('start', v.blocked || 'Oyunu başlat', v.blocked ? 'w' : 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's')
  else if (p.at < 0) b += LOGO + '<h1 style="margin-top:.7em">Sıradasın</h1><p class="dim" style="margin:.6em 0 1em">' + (O.cross ? 'Biri kalkınca' : 'Sıradaki elde') + ' ya da kuran seni bir robotun yerine alınca oyuna girersin.</p>' + btn('leave', 'Ayrıl', 's')
  else { b += (v.step == 'OVER' && p.rank < 4 && (v.tv || vw() < vh()) ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (v.step == 'OVER' ? (p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') : O.head(g)) + '</h1><div class="pt">' + dots(p.score) + ' puan</div><div style="height:1em"></div>' + (v.tv ? '' : list1()) + (boss ? btn(v.step == 'OVER' ? 'again' : 'next', v.step == 'OVER' ? 'Yeni oyun' : 'Sıradaki el', 'p w') : '<p class="dim">' + (v.step == 'OVER' ? '' : 'Sıradaki el birazdan başlıyor') + '</p>') + (v.step != 'OVER' ? '' : !own ? btn('leave', 'Ayrıl', 's') : N ? btn('exit', 'Oyun seçimi', 'w') : '') }
  put('bd', b + '</div>')
}
function list1() { var h = '', i, l = V.players; for (i = 0; i < l.length; i++) if (l[i].at >= 0) h += '<div class="row' + (l[i].id == V.me ? ' me1' : '') + '"><i>' + l[i].rank + '</i>' + av(l[i]) + '<b class="grow cut">' + esc(l[i].name) + '</b><small class="dim" style="margin-right:.6em">' + (V.g ? O.did(l[i], V.g) : '') + '</small><span>' + sgn(l[i].last) + ' · ' + dots(l[i].score) + '</span></div>'; return '<div class="ls1' + (l.length > 6 || vw() > vh() ? ' many1' : '') + '">' + h + '</div>' }
var feed = []
function note(e, v) {
  var m1 = -2, i; for (i = 0; i < v.players.length; i++) if (v.players[i].id == v.me) m1 = v.players[i].at
  var n = function (p) { return p === m1 ? 'Sen' : esc(seat(p, v).name) }, x = O.note(e, function (p, a, b) { return '<b>' + n(p) + '</b> ' + (p === m1 ? b : a) }, v)
  if (!x) return; feed.push(x); while (feed.length > 3) feed.shift(); if ($('fd')) drawFeed()
}
function drawFeed() { var l = feed.slice(vh() < 700 ? -1 : -2), h = '', i; for (i = 0; i < l.length; i++) h += '<div class="' + (i == l.length - 1 ? 'nw1' : 'old1') + '">' + l[i] + '</div>'; put('fd', h) }
/** Sıra sende: titreşim, tek kısa flaş ve zil; uzun beklerse masa seslenir. */
function myTurn() {
  PS.turn(); try { if (N) (N.pulse ? N.pulse() : N.buzz()); else if (navigator.vibrate) navigator.vibrate([90, 70, 170]) } catch (e) { }
  el('fls', '', '', 520, 'fx'); clearTimeout(myTurn.t); myTurn.t = setTimeout(function () { if (V && V.my && V.my.wait && !V.paused) sample('k_sira', 1) }, 10000)
}
function play(p, g) {
  var y = V.my, s, t, nx = !g.over && O.next && O.next(g) === p.at && !y.turn
  if (frame('hand', '<div class="hp1"><div id="tb"><div id="felt"></div><div id="glow"></div><div id="ring"></div><div id="mid"></div><div id="seats"></div></div><div class="row" id="hd"></div><div id="md"></div><div id="inf"><div id="fd"></div><div id="tu"></div><div id="ac"></div></div><div id="hw"><div id="hand"></div></div></div>')) { els = {}; prevHand = null; bindHand() }
  put('hd', face(p) + '<div class="nme" id="nme"><b class="cut">' + esc(p.name) + '</b><small>' + O.mine(p, g) + ' · <span class="gold">' + dots(p.score) + ' puan</span></small></div><div class="grow"></div><small class="rt">' + O.hud(g) + '<br>' + (V.goal == 1 ? modeName() : V.round + (V.goal == 250 ? '. el' : '. el / ' + V.goal)) + '</small>')
  drawFeed()
  if (!y.turn) { pick = []; suitFor = -1 } if (suitFor >= 0 && V.hand.indexOf(suitFor) < 0) suitFor = -1
  t = V.paused ? (V.held ? 'Oyun duraklatıldı' : 'Masayı açan cihaz bekleniyor') : suitFor >= 0 ? 'Hangi renk olsun?' : tip ? tip.x : O.text(y, g)
  put('tu', '<div class="tu' + (V.paused ? '' : y.wait ? ' me' : nx ? ' nx' : '') + (t.length > 26 ? ' lg1' : '') + '"><h2>' + t + '</h2>' + (nx && !V.paused ? '<b class="nx2">Sonra sen, hazırlan</b>' : '') + '<span id="tm"></span></div>')
  s = V.paused ? '' : suitFor >= 0 ? suits('Rengi seç', 'color') + btn('nocolor', 'Vazgeç', 's') : O.acts(y, g); if (y.wait && V.rules.hint && !V.paused && suitFor < 0) { t = btn('help', 'Öner', 's tipb'); s = /^<div class="bidr/.test(s) ? s.slice(0, -6) + t + '</div>' : s + t }
  $('inf').className = /class="(bidr|s4)"/.test(s) ? 'few' : ''; put('ac', s); document.body.classList[y.turn && !V.paused ? 'add' : 'remove']('mine')
  render(); table()
  if (y.wait && !wasTurn) myTurn(); wasTurn = y.wait
}
/** Dört renk düğmesi, elde kaç kart olduğu yazar. */
function suits(t, a) { var i, j, n, h = '<div class="s4">'; for (i = 0; i < 4; i++) { n = 0; for (j = 0; j < V.hand.length; j++) if (Kagit.suit(V.hand[j]) == i && V.hand[j] != suitFor) n++; h += '<button class="btn' + (tip && tip.s === i ? ' tp' : '') + '" data-a="' + a + '" data-v="' + i + '" aria-label="' + Kagit.NAMES[i] + '">' + Kagit.icon(i) + '<b>' + Kagit.NAMES[i] + '</b><small>' + n + '</small></button>' } return h + '</div>' }

/** El: yelpaze. Az kart tek sıra, çok kart iki kat durur; köşeler hep görünür. */
var HG = { w: 0, h: 0, cw: 0, ch: 0, rows: [] }
function legal(id) { return V.ok && V.ok.indexOf(id) >= 0 }
function render() {
  var box = $('hand'), W0 = box.offsetWidth, sh = vh(), wide = W0 > sh * 1.120, c = Math.min(W0 * (V.hand.length > 28 ? .235 : V.hand.length > 13 ? .245 : .27), sh * (wide ? .23 : .18), 180), ch = c * 1.500, l = V.hand.slice(), i, k, seen = {}, bury = V.my['do'] == 'BURY'
  l.sort(function (a, b) { return O.key(a, V.g) - O.key(b, V.g) || a - b }); order = l
  var step1 = (W0 - 40 - c) / Math.max(1, l.length - 1), two = step1 < c * .3, half = two ? O.split ? O.split(l) : Math.ceil(l.length / 2) : l.length, rows = two ? [l.slice(0, half), l.slice(half)] : [l], lift = ch * .56
  HG = { w: W0, cw: c, ch: ch, rows: rows, two: two, lift: lift }; var H = ch * (two ? 1.560 : 1) + ch * .3 + 10; if (!l.length) H = 0; $('hw').style.height = H + 'px'; HG.H = H
  $('inf').style.bottom = wide ? H + 'px' : ''; geo()
  var bx = box.getBoundingClientRect(), sc = P.cw / c, go = function (d, q, a) { tf(d, q[0] - bx.left - c / 2, q[1] - bx.top - ch + ch * sc / 2, a, sc) }
  for (k in els) seen[k] = 1
  for (i = 0; i < l.length; i++) {
    var x = l[i], d = els[x]; delete seen[x]
    if (!d) { d = els[x] = document.createElement('div'); d.className = 'hc'; d.innerHTML = Kagit.face(x) + '<s></s>'; d.style.width = c + 'px'; d.style.height = ch + 'px'; go(d, O.from(), 0); box.appendChild(d); d.offsetWidth; if (prevHand) { d.classList.add('new'); PS.draw(); (function (d) { setTimeout(function () { d.classList.remove('new') }, 2600) })(d) } }
    if (d.style.width != c + 'px') { d.style.width = c + 'px'; d.style.height = ch + 'px' }
    var ok = legal(x) || bury; d.classList[ok && V.ok.length < l.length ? 'add' : 'remove']('ok'); d.classList[V.my.turn && !ok && V.ok.length ? 'add' : 'remove']('dim1'); d.classList[tip && (tip.c === x || tip.l && tip.l.indexOf(x) >= 0) ? 'add' : 'remove']('tp'); d.classList[pick.indexOf(x) >= 0 ? 'add' : 'remove']('pk')
  }
  for (k in seen) (function (d, k) { delete els[k]; d.classList.add('gone'); d.style.zIndex = 300; go(d, O.to(), 6); setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d) }, 420) })(els[k], k)
  prevHand = order; if (order.indexOf(focus) < 0) focus = -1; place()
}
function place() {
  var r, i, G = HG
  for (r = 0; r < G.rows.length; r++) {
    var l = G.rows[r], m = l.length, f = l.indexOf(focus), fan = Math.min(10, m * 1.500), room = G.w - 14 - G.cw - G.ch * Math.sin(fan / 115) * 2, step = Math.min(room / Math.max(1, m - 1), G.cw * .86), tot = step * (m - 1), xs = [0], sum1 = 0, a
    a = f < 0 ? 0 : Math.max(0, G.cw * .5 / step - 1); for (i = 0; i < m - 1; i++) { sum1 += 1 + a * Math.exp(-Math.pow((i + .5 - f) / 1.300, 2)); xs.push(sum1) }
    var k = sum1 ? Math.min(room, Math.max(tot, Math.min(room, sum1 * step))) / sum1 : 0, x0 = (G.w - G.cw - sum1 * k) / 2; l.x = []; l.a = []
    for (i = 0; i < m; i++) {
      var d = els[l[i]], t = m > 1 ? i / (m - 1) - .5 : 0, on = i == f, up = pick.indexOf(l[i]) >= 0, x = x0 + xs[i] * k, y = G.H - G.ch * 1.040 - 8 - (G.two && r == 0 ? G.lift : 0) + t * t * G.ch * .18 - (on || up ? G.ch * .22 : legal(l[i]) ? G.ch * .06 : 0); l.x.push(x); l.a.push(on ? 0 : t * fan); if (!d) continue
      d.style.zIndex = on ? 200 : r * 60 + i; d.classList[on ? 'add' : 'remove']('fo'); tf(d, x, y, l.a[i], on ? 1.140 : 1)
    }
  }
}
function hit(x, y) {
  var G = HG, i, r, row = G.two && y < G.H - G.ch * .98 ? 0 : G.rows.length - 1, l
  if (focus >= 0) for (r = 0; r < G.rows.length; r++) { i = G.rows[r].indexOf(focus); if (i >= 0 && x > G.rows[r].x[i] && x < G.rows[r].x[i] + G.cw && y < G.H - (G.two && !r ? G.lift : 0) - G.ch * .12) return focus }
  l = G.rows[row]; if (!l || !l.length) return -1; var up = G.H - 10 - (G.two && !row ? G.lift : 0) - y; for (i = l.length - 1; i > 0; i--) if (l.x[i] + up * Math.sin(l.a[i] / 57.300) <= x) break; return l[i]
}
/** Dokunmak kartı kaldırır, bir daha dokunmak ya da yukarı itmek atar. */
function bindHand() {
  var h = $('hw'), sx, sy, id, dy, on = false
  function xy(e) { var t = e.touches && e.touches[0] || e.changedTouches && e.changedTouches[0] || e, r = $('hand').getBoundingClientRect(); return [t.clientX - r.left, t.clientY - r.top] }
  function dn(e) { if (!HG.rows.length) return; var p = xy(e); sx = p[0]; sy = p[1]; dy = 0; on = true; id = hit(p[0], p[1]); ctx() }
  function mv(e) { if (!on) return; var p = xy(e); dy = p[1] - sy; if (Math.abs(p[0] - sx) < 9 && Math.abs(dy) < 12) return; e.preventDefault(); if (dy > -24) { var i = hit(p[0], p[1]); if (i != focus && Math.abs(p[0] - sx) > 14) { id = focus = i; place() } } else if (els[id]) { if (focus != id) { focus = id; place() } els[id].style.marginTop = Math.max(-HG.ch * .5, dy) + 'px' } }
  function up(e) { if (!on) return; on = false; if (els[id]) els[id].style.marginTop = ''; if (id < 0 || id == null) return; e.preventDefault(); if (dy < -HG.ch * .3) return cast(id); if (Math.abs(xy(e)[0] - sx) > 14) return; touch(id) }
  h.addEventListener('touchstart', dn, false); h.addEventListener('touchmove', mv, false); h.addEventListener('touchend', up, false)
  if (!('ontouchstart' in window)) { h.addEventListener('mousedown', dn, false); window.addEventListener('mousemove', mv, false); window.addEventListener('mouseup', up, false) }
}
function touch(id) {
  if (V.my['do'] == 'BURY') { var i = pick.indexOf(id); if (i >= 0) pick.splice(i, 1); else if (pick.length < 4) pick.push(id); focus = -1; return draw() }
  if (focus == id || store.get('tek') == '1' && V.my.turn && legal(id)) return cast(id); focus = id; suitFor = -1; draw()
}
function cast(id) {
  if (V.paused || V.my['do'] == 'BURY') return
  if (V.my.turn && !legal(id)) { TONE.bad(); if (els[id]) { els[id].classList.add('nah'); setTimeout(function () { if (els[id]) els[id].classList.remove('nah') }, 450) } return O.no ? O.no(id) : act({ t: 'play', c: id }) }
  if (!V.my.turn) { focus = id; place(); return toast('Sıra sende değil') }
  if (O.wild && O.wild(id)) { focus = suitFor = id; return draw() }
  focus = -1; PS.play(); buzz(); act({ t: 'play', c: id })
}
function act(a) { send({ t: 'act', a: a }) }
function feel(ev, fresh) { var p = me(), i; if (!p || !V.g || fresh) return; for (i = 0; i < ev.length; i++) if (O.hurt(ev[i], p.at)) { PS.bad(); buzz() } }
App.msg = function (m) { if (m.t != 'tip' || !V || !V.g) return; tip = m.v; tip.rev = V.g.rev; if (tip.c != null) focus = tip.c; if (tip.l) pick = tip.l.slice(); draw() }

// Süre
function time() { var t = $('tm'); if (!t || !V) return; if (V.paused) { t.textContent = ''; return } var l = Math.ceil(Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()) / 1000); if (V.left < 0) { t.textContent = ''; return } var s = V.step == 'PLAY' && V.g && V.g.wait.some(function (a) { return seat(a).bot }) ? '' : board && V.step == 'PLAY' ? (l <= 15 ? l : '') : l + ' sn'; if (t.textContent != s) t.textContent = s }
setInterval(time, 250)

// Düğmeler
var A = App.act
function rule(k, v) { var o = {}; o[k] = v; send({ t: 'rules', v: o }) }
A.mode = function (v) { rule('mode', +v) }; A.bots = function (v) { rule('bots', +v) }; A.level = function (v) { rule('level', +v) }; A.limit = function (v) { rule('limit', +v) }; A.sw = function (k) { rule(k, V.rules[k] ? 0 : 1) }; A.set = function (v) { v = v.split(':'); rule(v[0], +v[1]) }; A.mates = function () { rule('pair', (V.rules.pair + 1) % 3) }
A.shelf = shelf; A.load = function (v) { closeSheet(); send({ t: 'open', id: v }) }; A.del = function (v) { openSheet('Oyun silinsin mi?', 'Kayıtlı oyun silinir, geri alınamaz.', btn('shelf', 'Vazgeç', 'p') + btn('delok', 'Evet, sil', 'bad', 'data-v="' + v + '"')) }; A.delok = function (v) { send({ t: 'del', id: v }); closeSheet() }
A.park = function () { heldBy = false; closeSheet(); send({ t: 'park' }) }
A.help = function () { send({ t: 'help' }) }; A.color = function (v) { var c = suitFor; suitFor = -1; focus = -1; PS.play(); buzz(); act({ t: 'play', c: c, s: +v }) }; A.nocolor = function () { suitFor = focus = -1; draw() }; A.at = function () { if (focus >= 0) cast(focus) }
A.tek = function () { store.set('tek', store.get('tek') == '1' ? '0' : '1'); App.act.shut(); toast(store.get('tek') == '1' ? 'Karta bir kez dokununca atılır' : 'Kart ikinci dokunuşta atılır') }
window.appBack = function () {
  if (sheet) { A.shut(); return true }
  if (suitFor >= 0) { A.nocolor(); return true }
  if ((board || own) && (!V || V.step == 'LOBBY')) { if (N) return false; home(); return true }
  var tab = board || own, on = tab && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', tab ? (on ? 'Oyun kaldığı yerde durur, geri dönünce aynı elden sürer.' : 'Sonuçlar kapanır.') : 'Kartların durur. Yokken sıran gelirse yerine basit bir hamle yapılır.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (!TV && V && V.step != 'OVER' ? btn('invite', 'Arkadaşını çağır', '') : '') + masaBtn() + (O.menu ? O.menu() : '') + (!board && V && V.hand ? btn('tek', store.get('tek') == '1' ? 'Tek dokunuşla atma: açık' : 'Tek dokunuşla atma: kapalı', '') : '') + (on ? btn('park', 'Kaydet, başka oyun kur', '') + btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
window.addEventListener('resize', function () { if (V && V.hand && $('hand')) render() })
Sohbet.turn = function () { return V && V.step == 'PLAY' && V.my && V.my.wait && !V.paused }
Sohbet.at = function () { return board && V && V.step == 'PLAY' && vw() > vh() ? { x: 10 * U, y: vh() - 5.200 * U, w: vw() * .27, h: 4 * U, fs: 1.150 * U, max: 2, low: 1 } : null }
Sohbet.line = function (x) { feed.push(x); while (feed.length > 3) feed.shift(); if ($('fd')) drawFeed(); return !!$('fd') }

K = { P: P, A: A, SND: SND, talk: talk, seat: seat, nm: nm, at: at, el: el, fly: fly, sp: sp, pop: pop, banner: banner, sparks: sparks, flames: flames, bomb: bomb, shake: shake, wave: wave, dealt: dealt, cardAt: cardAt, suits: suits, act: act, tall: tall, count: count, sgn: sgn, legal: legal,
  U: function () { return U }, S: function () { return S }, T: function () { return T }, my: function () { return board ? -1 : myAt }, pick: function () { return pick }, focus: function () { return focus }, tip: function () { return tip }, x: function (p) { return PX[p] }, y: function (p) { return PY[p] } }
O = make(K); Sohbet.start(); size(); draw(); connect()
}
