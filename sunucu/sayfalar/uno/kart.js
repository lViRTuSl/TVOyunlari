// TVuno kartları: hepsi burada çizilir, dışarıdan resim yoktur. Kart = [tür, renk, sayı, işaret], türler uno/Deck.kt'de.
var Kart = (function () {
'use strict'
var LIGHT = [{ n: 'Kırmızı', c: '#E3303C', d: '#A3131F' }, { n: 'Sarı', c: '#F7B500', d: '#9A6400' }, { n: 'Yeşil', c: '#25A24A', d: '#0F6529' }, { n: 'Mavi', c: '#1C78E5', d: '#0B4596' }]
var DARK = [{ n: 'Pembe', c: '#E8439B', d: '#94195B' }, { n: 'Turuncu', c: '#F27A16', d: '#96430A' }, { n: 'Turkuaz', c: '#0FA9A6', d: '#066361' }, { n: 'Mor', c: '#7C48DC', d: '#45209A' }]
// Renk körü oyuncular için her rengin kendi simgesi: kalp, yıldız, yaprak, damla; karanlık yüzde çiçek, alev, dalga, ay
var SYM = ['M0 8C-9 1-8-7-3.500-7-1-7 0-4.500 0-4.500S1-7 3.500-7C8-7 9 1 0 8z', 'M0-8.500l2.400 5.400 5.900.6-4.400 3.900 1.300 5.800L0 4.200l-5.200 3L-3.900 1.400-8.300-2.500l5.900-.6z', 'M-7 7C-9-4-1-8 8-8 8 2 3 8-4 6.500L-6.500 9-8 7.500l7-8z', 'M0-9C4-3 6.500 0 6.500 3a6.500 6.500 0 0 1-13 0C-6.500 0-4-3 0-9z']
var SYD = ['M0-3a3.600 3.600 0 1 1 3 1.200A3.600 3.600 0 1 1 3.500 4 3.600 3.600 0 1 1-3.500 4 3.600 3.600 0 1 1-3-1.800 3.600 3.600 0 1 1 0-3z', 'M1-9c1 5 6 6 6 11A7 7 0 0 1-7 2c0-3 2-4 2.500-7C-2-3-1-2-1-2S1-4 1-9z', 'M-9 1c3-7 7-7 9-2s5 4 9 0c-2 8-8 9-11 4S-6-1-9 1z', 'M3-8A8.500 8.500 0 1 0 8 5 7 7 0 0 1 3-8z']
var dark = false
function pal(c) { return (dark ? DARK : LIGHT)[c] }
function sym(c, s, fill) { return '<path transform="scale(' + s + ')" fill="' + (fill || '#fff') + '" d="' + (dark ? SYD : SYM)[c] + '"/>' }
function wheel(s) { var h = '', p = dark ? DARK : LIGHT; for (var i = 0; i < 4; i++) h += '<path transform="rotate(' + i * 90 + ')" fill="' + p[i].c + '" stroke="#fff" stroke-width="1.600" stroke-linejoin="round" d="M0 0C-5-11 3-23 17-22 21-10 12-1 0 0z"/>'; return '<g transform="scale(' + s + ')">' + h + '<circle r="3.500" fill="#fff"/></g>' }
function arrow(d, x, y, a, c, w) { return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 5) + '" stroke-linecap="round"/><path transform="translate(' + x + ' ' + y + ') rotate(' + a + ')" fill="' + c + '" d="M-3-8L10 0-3 8z"/>' }
function plus(n, c, s, y) { return '<text y="' + (y == null ? s * .35 : y) + '" text-anchor="middle" font-size="' + s + '" font-weight="700" font-family="Fredoka" fill="' + c + '" stroke="#fff" stroke-width="' + s * .16 + '" stroke-linejoin="round" paint-order="stroke">+' + n + '</text>' }
function people(c) { return '<g fill="' + c + '"><circle cx="-9" cy="-9" r="6"/><circle cx="9" cy="-9" r="6"/><path d="M-20 14c0-20 21-20 21 0zM-1 14c0-20 21-20 21 0z"/></g>' }
function cards(c) { return '<g stroke="#fff" stroke-width="2" fill="' + c + '"><rect x="-17" y="-16" width="20" height="29" rx="4" transform="rotate(-12)"/><rect x="-2" y="-13" width="20" height="29" rx="4" transform="rotate(10)"/></g>' }
/** Türün simgesi, ortası 0,0 ve yarıçapı 22 kadar. */
function icon(k, n, c) {
  switch (k) {
    case 'n': return '<text y="17" text-anchor="middle" font-size="48" font-weight="700" font-family="Fredoka" fill="' + c + '" stroke="#fff" stroke-width="5" paint-order="stroke">' + n + '</text>'
    case 's': return '<circle cy="11" r="6.500" fill="' + c + '"/>' + arrow('M-18 9A18 18 0 0 1 14 -4', 15, -1, 62, c)
    case 's2': return '<circle cx="-8" cy="12" r="5.500" fill="' + c + '"/><circle cx="7" cy="12" r="5.500" fill="' + c + '"/>' + arrow('M-20 8A20 17 0 0 1 15 -3', 17, 0, 62, c)
    case 'r': return '<g>' + arrow('M-15 5A16 16 0 0 1 8 -13', 10, -12, 28, c) + '<g transform="rotate(180)">' + arrow('M-15 5A16 16 0 0 1 8 -13', 10, -12, 28, c) + '</g></g>'
    case 'rs': return icon('r', 0, c) + '<circle r="5.500" fill="' + c + '"/>'
    case 'e': return arrow('M6 -16A17 17 0 1 0 17 2', 17, -1, -88, c) + '<circle cx="-6" cy="1" r="3" fill="' + c + '"/><circle cx="1" cy="1" r="3" fill="' + c + '"/><circle cx="8" cy="1" r="3" fill="' + c + '"/>'
    case 'p': return '<path fill="' + c + '" d="M-22-3A22 20 0 0 1 22-3Q15-9 7.500-3 0-9-7.500-3-15-9-22-3z"/><path d="M-21-2L-2 12M-7.500-2L-1 12M7.500-2L1 12M21-2L2 12" stroke="' + c + '" stroke-width="1.800"/><rect x="-6" y="10" width="12" height="13" rx="2.500" fill="' + c + '" stroke="#fff" stroke-width="1.500"/>'
    case 'f': return '<rect x="-15" y="-19" width="15" height="38" rx="4" fill="' + c + '"/><rect x="1" y="-18" width="14" height="36" rx="4" fill="#fff" stroke="' + c + '" stroke-width="3"/><path d="M-11 0H9M5-5l6 5-6 5" fill="none" stroke="#FFD04A" stroke-width="3.500" stroke-linecap="round" stroke-linejoin="round"/>'
    case 'two': return cards(c)
    case 't': case 'ws': return arrow('M-17 -8H9', 11, -8, 0, c) + '<g transform="rotate(180)">' + arrow('M-17 -8H9', 11, -8, 0, c) + '</g>'
    case 'w': return wheel(1)
    case 'wd': case 'x': case 'wc': return wheel(1.050) + (k == 'wc' ? plus('?', '#16162A', 25) : plus(n, '#16162A', n > 9 ? 23 : 26))
    case 'wr': return '<g opacity=".95">' + wheel(1.050) + '</g><g transform="translate(0 -9) scale(.62)">' + icon('r', 0, '#16162A') + '</g>' + plus(n, '#16162A', 22, 19)
    case 'wz': return (function () { var h = '', p = dark ? DARK : LIGHT; for (var i = 0; i < 4; i++) h += '<path transform="rotate(' + (i * 90 + 45) + ')" fill="' + p[i].c + '" d="M0 0V-20A20 20 0 0 1 20 0z"/>'; return h + '<circle r="20" fill="none" stroke="#fff" stroke-width="2.500"/><circle r="4.500" fill="#fff"/><path d="M-5-25H5L0-15z" fill="#fff" stroke="#16162A" stroke-width="1.500"/>' })()
    case 'ah': return '<path fill="' + c + '" d="M0-22l5 11 11-6-4 12 11 5-11 5 4 12-11-6-5 11-5-11-11 6 4-12-11-5 11-5-4-12 11 6z"/>' + plus(1, '#16162A', 17)
    case 'hf': return '<path fill="#FF7A1A" d="M2-23C4-10 18-8 18 6A18 17 0 0 1-18 6C-18-3-10-7-9-15-4-10-2-7-2-7S3-12 2-23z"/><path fill="#FFD04A" d="M1-6C2 1 9 3 9 10A9 9 0 0 1-9 10C-9 5-5 3-4-1-2 1-1 2-1 2S1-1 1-6z"/>'
    case 'wt': return '<circle r="18" fill="none" stroke="' + c + '" stroke-width="4"/><path d="M0-24V-13M0 13V24M-24 0H-13M13 0H24" stroke="' + c + '" stroke-width="4" stroke-linecap="round"/>' + plus(n, '#16162A', 20)
    case 'm': return people(c)
    case 'td': return people(c) + plus(n, '#16162A', 20, 19)
    case 'd': return plus(n, c, 36)
    case 'd1': case 'wa': return (function () { var h = ''; for (var i = 0; i < 9; i++) h += '<circle r="3" cx="' + (21 * Math.cos(i * .698)).toFixed(1) + '" cy="' + (21 * Math.sin(i * .698)).toFixed(1) + '" fill="' + c + '"/>'; return h + plus(n, k == 'wa' ? '#16162A' : c, 25) })()
    case 'wf': return '<path fill="#FFD04A" stroke="#fff" stroke-width="2" stroke-linejoin="round" d="M5-24L-14 4H-2L-6 24 15-6H3z"/>'
    case 'cl': return '<path fill="' + c + '" d="M-3-20Q0-5 14-2 0 1-3 16-6 1-20-2-6-5-3-20zM14 4q1 7 8 9-7 2-8 9-1-7-8-9 7-2 8-9z"/>'
    case 'gv': return '<g fill="' + c + '"><rect x="-17" y="-4" width="34" height="22" rx="3"/><rect x="-20" y="-11" width="40" height="9" rx="2.500"/></g><path d="M0-11V18" stroke="#FFD04A" stroke-width="5"/><path d="M0-12C-16-14-12-26 0-13 12-26 16-14 0-12" fill="none" stroke="#FFD04A" stroke-width="4"/>'
  }
  return ''
}
var TEXTY = { d: 1, x: 1, wd: 1, wr: 1, wt: 1, td: 1, d1: 1, wa: 1 }
function corner(f) {
  var k = f[0], t = k == 'n' ? String(f[2]) : TEXTY[k] ? '+' + f[2] : ''
  var a = t ? '<text x="' + (t.length > 2 ? 21 : t.length > 1 ? 18.500 : 15.500) + '" y="30" text-anchor="middle" font-size="' + (t.length > 2 ? 19 : t.length > 1 ? 21 : 26) + '" font-weight="700" font-family="Fredoka" fill="#fff" stroke="rgba(0,0,0,.55)" stroke-width="3.500" stroke-linejoin="round" paint-order="stroke">' + t + '</text>' : '<g transform="translate(18 21) scale(.5)">' + icon(k, f[2], '#fff') + '</g>'
  return a + (f[1] >= 0 ? '<g transform="translate(15.500 43)">' + sym(f[1], .75) + '</g>' : '')
}
/** Kartın ön yüzü. [col]: atılan jokerin seçilen rengi. [b]: güçlü ya da öteki yüz, köşede küçük gösterilir. */
function face(f, col, b) {
  var k = f[0], w = f[1] < 0, p = w ? { c: '#1A1A2B', d: '#000' } : pal(f[1]), edge = dark ? '#14101F' : '#fff', band = w ? '#34344D' : '#fff'
  var mid = k == 'n' ? '<text x="50" y="99" text-anchor="middle" font-size="72" font-weight="700" font-family="Fredoka" fill="' + p.c + '" stroke="' + p.d + '" stroke-width="3" paint-order="stroke">' + f[2] + '</text>' + (f[2] == 6 || f[2] == 9 ? '<path d="M37 107H63" stroke="' + p.d + '" stroke-width="4" stroke-linecap="round"/>' : '') : '<g transform="translate(50 75) scale(1.300)">' + icon(k, f[2], w ? '#fff' : p.c) + '</g>'
  var h = '<svg class="kt" viewBox="0 0 100 150"><rect width="100" height="150" rx="13" fill="' + (w && col >= 0 ? pal(col).c : edge) + '"/><rect x="6" y="6" width="88" height="138" rx="8.500" fill="' + p.c + '"/><path d="M6 58L94 24V92L6 126z" fill="' + band + '"/><path d="M6 58L94 24V29L6 63zM6 126L94 92V87L6 121z" fill="' + p.d + '" opacity=".22"/><path d="M14.500 6H60L6 40V14.500A8.500 8.500 0 0 1 14.500 6z" fill="#fff" opacity=".13"/>'
  if (w) for (var i = 0; i < 4; i++) h += '<rect x="' + (60 + i * 8) + '" y="11" width="6" height="6" rx="2" fill="' + pal(i).c + '"/><rect x="' + (10 + i * 8) + '" y="133" width="6" height="6" rx="2" fill="' + pal(i).c + '"/>'
  h += mid + corner(f) + '<g transform="rotate(180 50 75)">' + corner(f) + '</g>'
  if (f[3] && k == 'n') h += '<g transform="translate(79 24)"><circle r="12" fill="#16162A" stroke="#fff" stroke-width="2"/><g transform="scale(.36)">' + (App.mode == 5 ? icon('t', 0, '#fff') : icon('wf', 0, '#fff')) + '</g></g>'
  if (b) { var was = dark; if (App.mode == 2) dark = !dark; h += '<g transform="translate(77 27)"><circle r="16" fill="' + (b[1] < 0 ? '#1A1A2B' : pal(b[1]).c) + '" stroke="' + (App.mode == 2 && !was ? '#14101F' : '#fff') + '" stroke-width="2.500"/>' + (b[0] == 'n' ? '<text y="7" text-anchor="middle" font-size="19" font-weight="700" font-family="Fredoka" fill="#fff">' + b[2] + '</text>' : '<g transform="scale(.5)">' + icon(b[0], b[2], '#fff') + '</g>') + '</g>'; dark = was }
  return h + '</svg>'
}
/** Kart arkası: küçük televizyon ve renkli konfeti. */
var BACK = '<svg class="kt" viewBox="0 0 100 150"><rect width="100" height="150" rx="13" fill="#fff"/><rect x="6" y="6" width="88" height="138" rx="8.500" fill="#182C5C"/><g opacity=".9">' + (function () { var h = '', c = ['#E3303C', '#F7B500', '#25A24A', '#1C78E5'], i; for (i = 0; i < 30; i++) h += '<rect x="' + (11 + i * 31 % 73) + '" y="' + (11 + i * 47 % 123) + '" width="6" height="6" rx="' + (i % 2 ? 3 : 1.500) + '" fill="' + c[i % 4] + '" transform="rotate(' + i * 29 + ' ' + (14 + i * 31 % 73) + ' ' + (14 + i * 47 % 123) + ')"/>'; return h })() + '</g><path d="M38 40L50 54 62 40" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round"/><rect x="21" y="53" width="58" height="45" rx="9" fill="#fff"/><rect x="26" y="58" width="48" height="35" rx="5" fill="#101A33"/><text x="50" y="84" text-anchor="middle" font-size="24" font-weight="700" font-family="Fredoka" fill="#FFD04A">TV</text></svg>'
var INFO = {
  s: ['Pas', 'Sıradaki oyuncu bu turu kaçırır.'], s2: ['Çifte pas', 'Sıradaki iki oyuncu atlanır.'], r: ['Yön değiştir', 'Sıra ters yöne döner.'], rs: ['Dön ve atla', 'Yön değişir, yeni sıradaki oyuncu atlanır.'], e: ['Herkesi atla', 'Sıra yeniden sana gelir.'],
  p: ['Paraşüt', 'Elindeki bu renkten bütün kartlar birlikte iner.'], f: ['Çevir', 'Deste, yer ve bütün eller öteki yüze döner.'], two: ['İkili at', 'Üstüne aynı renkten bir kart daha atabilirsin.'], t: ['El değiş', 'Seçtiğin oyuncuyla elini değişirsin.'], ws: ['El değiş', 'Seçtiğin oyuncuyla elini değişirsin.'],
  w: ['Renk seç', 'Oyun seçtiğin renkle sürer.'], wz: ['Renk ruleti', 'Sıradaki bir renk seçer, o renk gelene kadar çeker.'], wc: ['Renk avı', 'Sıradaki, seçtiğin renk gelene kadar çeker.'], ah: ['Herkese top', 'Senden başka herkese top bir kez ateş eder.'], hf: ['Ateş serbest', 'Kart fırlayana kadar top sıradakine ateş eder.'],
  m: ['Sıra ortağa', 'Sıra ortağına geçer. Oynayamazsa sen 2 çekersin.'], wf: ['Güç çevir', 'Herkesin gücü tersine döner.'], cl: ['Yığını boşalt', 'Bu yığının yükü sıfırlanır.'], gv: ['Hediye', 'Yığın taşarsa kartları ötekiler çeker.'], n: ['', '']
}
function info(f, seven) {
  var k = f[0], n = f[2]
  if (k == 'n') return [(f[1] >= 0 ? pal(f[1]).n + ' ' : '') + n, seven && n == 7 ? 'Bir oyuncuyla elini değişirsin.' : seven && n == 0 ? 'Bütün eller oyun yönünde yana kayar.' : f[3] ? (App.mode == 5 ? 'Ortağınla birer kart değişirsiniz.' : 'Gücün renk değiştirir.') : '']
  if (k == 'd' || k == 'x') return ['+' + n, 'Sıradaki ' + n + ' kart çeker ve sırasını kaybeder.']
  if (k == 'wd') return ['Renk seç +' + n, 'Elinde yerdeki renk yokken atılır. Varsa itiraz edilebilir.']
  if (k == 'wr') return ['Dön +' + n, 'Yön değişir, yeni sıradaki ' + n + ' kart çeker.']
  if (k == 'wt') return ['Hedef +' + n, 'Seçtiğin oyuncu ' + n + ' kart çeker.']
  if (k == 'td') return ['Takıma +' + n, 'Sıradaki ve ortağı ' + n + ' kart çeker.']
  if (k == 'd1' || k == 'wa') return ['Herkese +' + n, 'Senden başka herkes ' + n + ' kart çeker.']
  return INFO[k] || ['', '']
}
return { face: face, back: BACK, info: info, pal: pal, sym: function (c) { return '<svg class="sy" viewBox="-10 -10 20 20">' + sym(c, 1) + '</svg>' }, set: function (d) { dark = !!d }, isDark: function () { return dark }, icon: function (k, n, c) { return '<svg class="ki" viewBox="-26 -26 52 52">' + icon(k, n, c) + '</svg>' } }
})()
var App = { key: 'tu', mode: 0, title: 'TVuno', info: 'Masa büyük ekranda, kartların telefonunda', own: 'Televizyon gerekmez. Tek başına bilgisayara karşı ya da arkadaşlarınla: herkes masayı ve kartlarını kendi telefonunda görür.', invite: 'Kamerayla okutur, sıradaki elde masaya oturur.', host: 'Masayı bu cihaz göstersin', safe: 'Yerin ve kartların duruyor.', logo: '' }
App.logo = '<div class="ulogo"><i class="l0">T</i><i class="l1">V</i><i class="l2">u</i><i class="l3">n</i><i class="l4">o</i></div>'
