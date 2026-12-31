// Pis Yedili: deste, yer, renk, ceza ve olaylar. Ortak masa iskambil/masa.js'dedir. ES5 kalır.
Masa(function (K) {
'use strict'
var P = K.P, SND = K.SND, olds = []
function ic(t, s, x) { return '<svg class="ki" viewBox="-20 -20 40 40"><rect x="-13" y="-18" width="26" height="36" rx="4" fill="#fff"/><text y="' + (x ? 7 : 3) + '" text-anchor="middle" font-size="' + (x ? 17 : 19) + '" font-weight="700" font-family="Fredoka" fill="' + Kagit.ink(s) + '">' + t + '</text>' + (x ? '' : '<g transform="translate(0 10) scale(.55)">' + Kagit.icon(s).replace(/<\/?svg[^>]*>/g, '') + '</g>') + '</svg>' }
function deck() { return [P.cx - .600 * P.cw, P.cy] }
function pile() { return [P.cx + .600 * P.cw, P.cy] }
function low(s) { return s.toLocaleLowerCase('tr') }
function wild(c) { var r = Kagit.rank(c); return r == 11 || r == 0 }
return {
  cls: 'pis', turn: 1, voices: ['basla', 'el', 'kazan', 'pas', 'tek2', 'yon', 'yon2', 'ceza', 'ceza2', 'ceza3', 'renk', 'yaka'],
  icons: [ic('7', 0), ic('7', 1), ic('JK', 1, 1)],
  resized: function () { olds = [] }, wild: wild,
  next: function (g) { var n = K.count(); return ((g.cur + g.dir) % n + n) % n },
  center: function (g) {
    var U = K.U(), i, a, dg, h = '', col = Kagit.TON[g.color], w = P.cw, d = deck(), q = pile(), f = $('felt'), fw = (board ? 38 : Math.min(vw() / U - 1, w / U * 3.300)) * U, fh = (board ? 21.500 : Math.min(17, w / U * 1.900 + 3)) * U
    f.style.cssText = K.at(P.cx - fw / 2, P.cy - fh / 2) + 'width:' + fw + 'px;height:' + fh + 'px'; if (K.tall()) f.style.cssText = K.at(P.cx - 17 * U, P.cy - 9 * U) + 'width:' + 34 * U + 'px;height:' + 18 * U + 'px'
    $('glow').style.background = 'radial-gradient(' + (board ? 'ellipse' : 'circle') + ' at ' + P.cx.toFixed(0) + 'px ' + P.cy.toFixed(0) + 'px, ' + col + ' 0%, rgba(0,0,0,0) ' + (board ? 58 : 46) + '%)'
    for (i = 0; i < 14; i++) { a = i * 2 * Math.PI / 14; dg = Math.atan2(Math.cos(a) * P.ry, -Math.sin(a) * P.rx) * 180 / Math.PI + (g.dir < 0 ? 180 : 0); var dl = ((g.dir > 0 ? i : 14 - i) * .11).toFixed(2); h += '<i style="' + K.at(P.cx + Math.cos(a) * P.rx * U, P.cy + Math.sin(a) * P.ry * U) + 'color:#F2C450;transform:rotate(' + dg.toFixed(0) + 'deg)"><b style="animation-delay:' + dl + 's;-webkit-animation-delay:' + dl + 's"></b></i>' }
    put('ring', h)
    h = '<div class="dk" style="' + K.at(d[0], d[1]) + 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px">' + (g.deck > 20 ? '<div class="u2">' + Kagit.back + '</div>' : '') + (g.deck > 1 ? '<div class="u1">' + Kagit.back + '</div>' : '') + (g.deck ? Kagit.back : '<div class="mt"></div>') + '<span>' + g.deck + '</span></div>'
    if (g.top >= 0) { if (!olds.length || olds[olds.length - 1].n != g.count) { if (!olds.length) g.under.forEach(function (c, i) { olds.push({ c: c, n: -1, r: (c * 47 + i * 31) % 27 - 13 }) }); olds.push({ c: g.top, n: g.count, r: g.count * 47 % 25 - 12 }); while (olds.length > 5) olds.shift() } } else olds = []
    h += '<div class="pi" style="' + K.at(q[0], q[1]) + 'width:' + w + 'px;margin:' + -w * .75 + 'px 0 0 ' + -w / 2 + 'px">'; if (!olds.length) h += '<div class="pc1"><div class="mt" style="padding-bottom:146%;border-radius:.8em;border:.15em dashed rgba(255,255,255,.4)"></div></div>'; for (i = 0; i < olds.length; i++) h += '<div class="pc1" style="transform:rotate(' + olds[i].r + 'deg)">' + Kagit.face(olds[i].c) + '</div>'
    h += '<div class="now"><span class="tz">' + Kagit.icon(g.color) + Kagit.NAMES[g.color] + '</span></div></div>'
    if (g.pen) h += '<div class="pn' + (g.pen > 5 ? ' hot' : '') + '" style="' + K.at(P.cx, board ? P.cy - (K.tall() ? 7.400 : 8.800) * U : P.cy - w * .700) + '">+' + g.pen + '</div>'
    put('mid', h)
  },
  hud: function (g) { return '<span class="tz">' + Kagit.icon(g.color) + Kagit.NAMES[g.color] + '</span>' + (g.pen && !board ? ' <span class="dim">Ceza +' + g.pen + '</span>' : '') },
  badge: function (p) { return p.cards }, sub: function (p) { return dots(p.score) + ' puan' },
  scls: function (p) { return p.cards == 1 ? ' one' : '' }, mark: function (p) { return p.said && p.cards == 1 ? '<strong>TEK KART!</strong>' : '' },
  mine: function (p) { return p.cards + ' kart' },
  key: function (c) { var r = Kagit.rank(c); return r == 0 ? 990 : r == 11 ? 900 + Kagit.suit(c) : Kagit.suit(c) * 100 + (r == 7 ? 0 : r) },
  from: deck, to: pile,
  text: function (y, g) {
    if (y.take) return 'Ceza sende: ' + g.pen + ' kart. ' + (V.ok.length ? '7 at ya da çek' : 'Çek')
    if (!y.turn) return 'Sıra: ' + K.nm(g.cur)
    if (y.drawn >= 0) return 'Çektiğin kart uydu, at ya da geç'
    return g.top < 0 ? 'Sinekle başla' : V.ok.length ? 'Sıra sende!' : 'Uyan kartın yok, kart çek'
  },
  acts: function (y, g) {
    var f = K.focus(), h = ''; if (y.call) h += btn('call', 'Tek kart!', 'one'); if (y['catch'] != null) h += btn('catch', 'Yakala: ' + K.nm(y['catch']), 'bad1')
    if (y.turn && f >= 0 && K.legal(f)) h += btn('at', 'At: ' + Kagit.name(f), 'p')
    if (y.take) h += btn('draw', g.pen + ' kart çek', 's bad'); else if (y.draw) h += btn('draw', V.rules.until ? 'Oynayana kadar çek' : 'Kart çek', 's' + (V.ok.length ? '' : ' p')); if (y.pass) h += btn('pass', 'Geç', 's')
    return h
  },
  no: function (c) { var y = V.my, g = V.g; toast(y.take ? V.rules.stack && g.top >= 0 && Kagit.rank(g.top) == 7 ? 'Cezanın üstüne yalnız 7 atılır' : 'Önce cezayı çek' : y.drawn >= 0 ? 'Yalnız çektiğin kartı atabilirsin' : V.hand.length == 1 && V.rules.plain ? 'Özel kartla bitirilmez' : g.top < 0 ? 'İlk kart sinek olmalı' : wild(c) ? 'Vale üstüne vale atılmaz' : 'Uymuyor: ' + low(Kagit.NAMES[g.color]) + (Kagit.rank(g.top) ? ' ya da ' + Kagit.letter(Kagit.rank(g.top)) : '') + ' gerek') },
  stage: function (e, m) {
    var S = K.S(), a = e.p == null ? pile() : K.sp(e.p), own1 = e.p === K.my(), q = pile(), d = deck(), n, i, bad
    switch (e.k) {
      case 'deal': olds = []; return K.dealt(K.count())
      case 'play': SND.play(); if (!own1) K.fly(Kagit.face(e.c), a, q, 430, 0, e.q * 31 % 25 - 12, .45, 1, 'kp'); if (e.s >= 0) setTimeout(function () { K.wave(e.s); K.talk('renk', .6) }, 430 * S); return e.s >= 0 ? 1350 : 480
      case 'draw': n = Math.min(e.n, 10); bad = e.why == 'pen' || e.why == 'late'; for (i = 0; i < n; i++) (function (i) { setTimeout(SND.draw, i * 90 * S); if (!own1) K.fly(Kagit.back, d, a, 420, i * 90, 0, 1, .3) })(i)
        setTimeout(function () { K.pop(e.p, '+' + e.n, bad ? 'bad' : ''); if (bad && e.n >= 3) { K.bomb(a, e.n >= 6); K.talk('ceza ceza2 ceza3', 1.500) } }, (n * 90 + 260) * S); return n * 90 + (bad && e.n >= 3 ? 1500 : 420)
      case 'skip': SND.skip(); K.talk('pas', .4); K.pop(e.p, 'ATLADI', 'bad'); return 550
      case 'turn': SND.rev(); K.talk('yon yon2', .5); K.banner('Yön değişti'); return 600
      case 'more': SND.bid(); K.pop(e.p, 'Bir daha!', 'good'); return 420
      case 'pass': SND.pass(); K.pop(e.p, 'Geçti'); return 420
      case 'one': SND.one(); K.talk('tek2', .7); K.pop(e.p, 'TEK KART!', 'gold1'); K.sparks(a[0], a[1], null, 22); return 650
      case 'caught': SND.bad(); K.talk('yaka', .9); K.banner(K.nm(e.by) + ', ' + K.nm(e.p) + ' oyuncusunu yakaladı!'); return 800
      case 'mix': K.banner('Deste karıldı'); return 400
      case 'over': K.pop(e.p, 'BİTTİ!', 'gold1'); K.sparks(a[0], a[1], null, 50); if (e.stuck) K.banner('Deste bitti, eli en hafif olan kazandı'); else if (e.x > 1) { K.banner('Cezalar ×' + e.x + '!', 'xl'); K.flames(a[0], a[1], true) } return 1100
    }
    return 0
  },
  note: function (e, w) {
    switch (e.k) {
      case 'play': return w(e.p, Kagit.chip(e.c) + ' attı', Kagit.chip(e.c) + ' attın') + (e.s >= 0 ? ', renk ' + low(Kagit.NAMES[e.s]) : '')
      case 'draw': return w(e.p, e.n + ' kart çekti', e.n + ' kart çektin')
      case 'skip': return w(e.p, 'sırasını kaçırdı', 'sıranı kaçırdın')
      case 'turn': return 'Yön değişti'
      case 'more': return w(e.p, 'bir daha oynuyor', 'bir daha oynuyorsun')
      case 'pass': return w(e.p, 'geçti', 'geçtin')
      case 'one': return w(e.p, 'tek kart kaldı dedi', 'tek kart dedin')
      case 'caught': return w(e.p, 'tek kart demeyi unuttu', 'tek kart demeyi unuttun')
      case 'over': return w(e.p, 'eli bitirdi', 'eli bitirdin')
    }
  },
  hurt: function (e, p) { return e.p === p && (e.k == 'draw' && e.why != 'turn' || e.k == 'caught') },
  head: function (g) { return K.nm(g.winner) + ' eli bitirdi' + (g.times > 1 ? ', cezalar ×' + g.times : '') },
  did: function (p, g) { return p.cards ? p.cards + ' kart' : 'Bitirdi' },
  joke: function (e) { return { skip: 'skip', turn: 'turn', one: 'one', caught: 'caught', over: 'win' }[e.k] || (e.k == 'draw' && e.n >= 3 ? 'pen' : '') },
  jokes: { pen: ['{p} desteyi eve götürüyor', 'Yedi yedi, {p} yedi', '{p}, poşet ister misin?'], skip: ['{p} çay molasında', 'Sıra {p} oyuncusuna el sallayıp geçti'], turn: ['Navigasyon: geri dönün', 'Rüzgâr değişti'], one: ['{p} kapıda ayakkabılarını giyiyor', 'Dikkat, {p} bavulu topladı'], caught: ['{p} söylemeyi unuttu, komşular duydu', 'Dalgınlık vergisi: 2 kart'], win: ['{p} bulaşıktan kurtuldu', '{p} kumandayı hak etti'] }
}
})
App.act.draw = function () { send({ t: 'act', a: { t: 'draw' } }) }; App.act.pass = function () { send({ t: 'act', a: { t: 'pass' } }) }; App.act.call = function () { send({ t: 'act', a: { t: 'call' } }) }; App.act['catch'] = function () { send({ t: 'act', a: { t: 'catch' } }) }
