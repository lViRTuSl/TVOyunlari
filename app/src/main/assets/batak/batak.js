// Batak: masanın ortası, ihale, koz ve olaylar. Ortak masa iskambil/masa.js'dedir. ES5 kalır.
Masa(function (K) {
'use strict'
var trk = [], hold = -1, P = K.P, SND = K.SND
K.A.bury = function () { K.act({ t: 'bury', l: K.pick().slice() }) }
function ic(s, t) { return '<svg class="ki" viewBox="-20 -20 40 40"><rect x="-13" y="-18" width="26" height="36" rx="4" fill="#fff"/><g transform="translate(0 -3) scale(.8)">' + Kagit.icon(s).replace(/<\/?svg[^>]*>/g, '') + '</g><text y="14" text-anchor="middle" font-size="11" font-weight="700" font-family="Fredoka" fill="' + Kagit.ink(s) + '">' + t + '</text></svg>' }
/** Oyuncunun kartı ortada kendi yönünde durur. */
function dir(p) { var n = K.count(), a = K.my() < 0 ? 0 : K.my(), j = ((p - a) * -1 % n + n) % n, d = n == 4 ? [[0, .5], [-.62, 0], [0, -.5], [.62, 0]][j] : [[0, .42], [-.6, -.22], [.6, -.22]][j]; return [P.cx + d[0] * P.cw, P.cy + d[1] * P.cw] }
function mid() { var h = '', i, q; for (i = 0; i < trk.length; i++) { q = dir(trk[i][0]); h += K.cardAt(Kagit.face(trk[i][1]), q[0], q[1], trk[i][1] * 37 % 9 - 4, trk[i][0] === hold ? 'win' : '') } put('mid', h) }
function tz(s, t) { return '<span class="tz">' + Kagit.icon(s) + t + '</span>' }
function solo() { return V.rules.mode == 2 || V.rules.mode == 6 }
function low(s) { return s.toLocaleLowerCase('tr') }
return {
  cls: 'batak', turn: -1, cross: true, voices: ['basla', 'el', 'kazan', 'pas'],
  icons: [ic(0, 'A'), ic(1, '2+2'), ic(0, 'KOZ'), ic(3, '3'), ic(2, '4'), ic(1, '+4'), ic(3, '358')],
  sync: function (g) { trk = g.trick.slice(); hold = -1 },
  center: function (g) {
    var w = P.cw * 2.900, h = P.cw * 2.720, f = $('felt'), U = K.U(); if (board && !K.tall()) { w = 40 * U; h = 23.500 * U } f.style.cssText = K.at(P.cx - w / 2, P.cy - h / 2) + 'width:' + w + 'px;height:' + h + 'px'
    $('glow').style.background = g.trump < 0 ? 'none' : 'radial-gradient(' + (board ? 'ellipse' : 'circle') + ' at ' + P.cx.toFixed(0) + 'px ' + P.cy.toFixed(0) + 'px, ' + Kagit.TON[g.trump] + ' 0%, rgba(0,0,0,0) 45%)'; mid()
  },
  hud: function (g) { return (g.trump >= 0 ? tz(g.trump, 'Koz') : '') + (g.bidder >= 0 && !solo() && g.phase != 'BID' ? ' <span class="dim">İhale ' + g.high + (board ? ', ' + K.nm(g.bidder) : '') + '</span>' : '') || 'İhale' },
  badge: function (p, g) { return g.phase == 'PLAY' ? V.teams ? p.sum : p.took : p.cards },
  sub: function (p, g) { return dots(p.score) + ' puan' },
  scls: function (p, g) { return g.phase == 'PLAY' && (solo() || p.at == g.bidder) && p.sum >= p.bid && p.bid > 0 ? ' won1' : '' },
  mark: function (p, g) {
    var h = p.at == g.dealer ? '<span class="dl">D</span>' : '', b = p.bid; if (b < 0) return h
    if (g.phase == 'BID' || g.phase == 'SAY') return h + '<span class="bd1' + (b ? p.at == g.bidder ? ' hi1' : '' : ' no') + '">' + (b || 'Pas') + '</span>'
    return h + (b > 0 ? '<span class="bd1' + (p.at == g.bidder && !solo() ? ' hi1' : '') + '">' + p.sum + ' / ' + b + '</span>' : '')
  },
  mine: function (p, g) { var o = V.teams ? K.seat((p.at + 2) % 4).name : ''; return g.phase == 'PLAY' ? p.sum + (p.bid > 0 ? ' / ' + p.bid : '') + ' el' + (o ? ', ortak ' + esc(o) : '') : o ? 'Ortağın ' + esc(o) : p.cards + ' kart' },
  key: function (c, g) { var s = Kagit.suit(c); return (g.trump >= 0 && s == g.trump ? -1 : s) * 20 - Kagit.rank(c) },
  // İki sıraya bölünürken bir renk iki sıraya dağılmasın
  split: function (l) { var h = Math.ceil(l.length / 2), b = h, i, d = 99; for (i = Math.floor(l.length * .36); i <= Math.ceil(l.length * .64); i++) if (Kagit.suit(l[i]) != Kagit.suit(l[i - 1]) && Math.abs(i - h) < d) { d = Math.abs(i - h); b = i } return b },
  from: function () { return [P.cx, P.cy] }, to: function () { return dir(K.my()) },
  text: function (y, g) {
    var n = K.nm(g.cur), t = T1()
    if (y['do'] == 'BID') return g.high ? K.nm(g.bidder) + ' ' + g.high + ' dedi. Sen?' : 'İhaleye gir ya da pas de'
    if (y['do'] == 'SAY') return 'Kaç el alırsın?'
    if (y['do'] == 'BURY') return K.pick().length < 4 ? 'Gömülecek 4 kartı seç (' + K.pick().length + ')' : 'Bu dördü gömülsün mü?'
    if (y['do'] == 'KOZ') return 'Kozu seç'
    if (y['do'] == 'PLAY') return t.length ? 'Sıra sende!' : 'Eli sen aç'
    return { BID: n + ' düşünüyor', SAY: n + ' söylüyor', BURY: n + ' kart gömüyor', KOZ: n + ' koz seçiyor', PLAY: 'Sıra: ' + n }[g.phase]
  },
  acts: function (y, g) {
    var h = '', i, t = K.tip(), f = K.focus()
    if (y['do'] == 'BID' || y['do'] == 'SAY') { h = '<div class="bidr">' + (y['do'] == 'BID' ? btn('bid', 'Pas', 'pas' + (t && t.n === 0 ? ' tp' : ''), 'data-v="0"') : ''); for (i = y.from; i <= y.to; i++) h += btn('bid', i, (t && t.n === i ? 'tp' : i == y.from ? 'p' : ''), 'data-v="' + i + '"'); return h + '</div>' }
    if (y['do'] == 'BURY') return K.pick().length == 4 ? btn('bury', '4 kartı göm', 'p') : ''
    if (y['do'] == 'KOZ') return K.suits('Koz', 'koz')
    return y.turn && f >= 0 && K.legal(f) ? btn('at', 'At: ' + Kagit.name(f), 'p') : ''
  },
  stage: function (e, m) {
    var S = K.S(), a = e.p == null ? [P.cx, P.cy] : K.sp(e.p), q, i, own1 = e.p === K.my()
    switch (e.k) {
      case 'deal': trk = []; hold = -1; mid(); return K.dealt(K.count())
      case 'again': K.banner('Herkes pas dedi, yeniden dağıtılıyor'); return 1200
      case 'bid': (e.n ? SND.bid : SND.pass)(); K.pop(e.p, e.n ? e.n + '!' : 'Pas', e.n ? 'gold1' : ''); return 520
      case 'won': SND.one(); K.banner('İhale ' + K.nm(e.p) + ' oyuncusunda: ' + e.n, 'xl'); K.sparks(a[0], a[1], null, 20); return 1300
      case 'kitty': SND.draw(); for (i = 0; i < 4; i++) K.fly(Kagit.back, [P.cx + (i - 1.500) * P.cw * .5, P.cy], a, 520, i * 110, 0, .9, .3); K.banner(m.rules.mode == 6 ? K.nm(e.p) + ' 8 el almalı' : 'Gömü ' + K.nm(e.p) + ' oyuncusunun'); return 1000
      case 'bury': SND.play(); for (i = 0; i < 4; i++) K.fly(Kagit.back, a, [P.cx, P.cy], 420, i * 80, 0, .3, .5); return 700
      case 'trump': K.wave(e.s, 'Koz ' + low(Kagit.NAMES[e.s])); return 1250
      case 'play': (e.cut ? SND.cut : SND.play)(); q = dir(e.p); if (!own1) K.fly(Kagit.face(e.c), a, q, 380, 0, e.c * 37 % 9 - 4, .4, 1); if (e.cut) { K.pop(e.p, 'Koz!', 'gold1'); K.sparks(q[0], q[1], Kagit.TON[Kagit.suit(e.c)], 12) }
        setTimeout(function () { if (!trk.some(function (x) { return x[0] === e.p })) { trk.push([e.p, e.c]); if ($('mid')) mid() } }, (own1 ? 260 : 400) * S); return 480
      case 'take': hold = e.p; mid(); SND.take(); setTimeout(function () { var l = trk; trk = []; hold = -1; if (!$('mid')) return; mid(); l.forEach(function (x, i) { K.fly(Kagit.face(x[1]), dir(x[0]), a, 380, i * 40, 0, 1, .2) }); K.pop(e.p, e.n + '. el', own1 ? 'good' : '') }, 750 * S); return 1250
      case 'over': if (e.ok === false) { SND.bad(); K.shake(1); K.bomb(a, true); K.banner(K.nm(e.p) + ' battı!', 'xl'); return 1800 } K.sparks(a[0], a[1], null, 40); if (e.ok) K.banner(K.nm(e.p) + ' ihaleyi tuttu!', 'xl'); return 1200
    }
    return 0
  },
  note: function (e, w, v) {
    switch (e.k) {
      case 'bid': return e.n ? w(e.p, '<b>' + e.n + '</b> dedi', '<b>' + e.n + '</b> dedin') : w(e.p, 'pas dedi', 'pas dedin')
      case 'won': return w(e.p, 'ihaleyi ' + e.n + ' ile aldı', 'ihaleyi ' + e.n + ' ile aldın')
      case 'bury': return w(e.p, '4 kart gömdü', '4 kart gömdün')
      case 'trump': return w(e.p, 'kozu seçti: ', 'kozu seçtin: ') + Kagit.icon(e.s, Kagit.ink(e.s) == '#171C33' ? '#fff' : '#FF8A97') + ' ' + low(Kagit.NAMES[e.s])
      case 'play': return w(e.p, Kagit.chip(e.c) + (e.cut ? ' ile kesti' : ' attı'), Kagit.chip(e.c) + (e.cut ? ' ile kestin' : ' attın'))
      case 'take': return w(e.p, 'eli ' + Kagit.chip(e.c) + ' ile aldı', 'eli ' + Kagit.chip(e.c) + ' ile aldın')
    }
  },
  hurt: function (e, p) { return e.k == 'over' && e.ok === false && e.p === p },
  head: function (g) { var b = K.nm(g.bidder), w = V.players.filter(function (p) { return p.at >= 0 && p.last > 0 }).sort(function (a, b) { return b.last - a.last })[0]; if (solo()) return w ? esc(w.name) + ' eli önde bitirdi' : 'El bitti'; return b + (V.teams ? ' ve ortağı' : '') + (g.gains && g.gains[g.bidder] < 0 ? ' battı' : ' ihaleyi tuttu') },
  did: function (p, g) { return p.sum == null ? '' : p.sum + (p.bid > 0 ? ' / ' + p.bid : '') + ' el' },
  menu: function () { return V && V.g && V.step == 'PLAY' && V.g.last.length ? btn('last', 'Son eli göster', '') : '' },
  joke: function (e, m) { return e.k == 'over' ? e.ok === false ? 'bust' : 'win' : e.k == 'play' && e.cut ? 'cut' : e.k == 'bid' && e.n >= 9 ? 'big' : e.k == 'again' ? 'pass' : '' },
  jokes: { bust: ['{p} batıyor, can yeleği var mı?', '{p} ihaleyi değil, borcu aldı'], win: ['{p} çayları hak etti', 'Masanın müteahhidi: {p}'], cut: ['{p} makası çıkardı', 'Kesildi, geçmiş olsun', '{p} izinsiz inşaata mühür vurdu'], big: ['{p} yükseklerden uçuyor', '{p} belediye ihalesi sandı'], pass: ['Herkes nazlandı', 'Bu el kimse çalışmak istemiyor'] }
}
function T1() { return V.g.trick }
})
App.act.bid = function (v) { send({ t: 'act', a: { t: 'bid', n: +v } }) }
App.act.koz = function (v) { send({ t: 'act', a: { t: 'trump', s: +v } }) }
App.act.last = function () { var h = '<div class="lt">', i, l = V.g.last; for (i = 0; i < l.length; i++) { var n = '?', j; for (j = 0; j < V.players.length; j++) if (V.players[j].at === l[i][0]) n = V.players[j].name; h += '<div>' + Kagit.face(l[i][1]) + '<small>' + esc(n) + '</small></div>' } openSheet('Son el', '', h + '</div>' + btn('shut', 'Tamam', 'p')) }
