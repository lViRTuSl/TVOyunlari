// Okey taşları: hepsi burada çizilir, dışarıdan resim yoktur. Taş numarası 0-105: ikişer eş taş, 104 ve 105 sahte okey (okey/Tiles.kt ile aynı).
var Tas = (function () {
'use strict'
var CN = ['kırmızı', 'sarı', 'mavi', 'siyah'], SUF = ['', "'i", "'yi", "'ü", "'ü", "'i", "'yı", "'yi", "'i", "'u", "'u", "'i", "'yi", "'ü"], okey = -1
// Her rengin ayrı şekli var: renkleri ayırt edemeyen de okur
var MK = ['M12 21.500C-3 12 3 1.500 12 7.500 21 1.500 27 12 12 21.500z', 'M12 1.500l3.200 6.900 7.500.9-5.500 5.200 1.400 7.400L12 18.300l-6.600 3.600 1.400-7.400L1.300 9.300l7.500-.9z', 'M12 1C19 10 20.500 12.500 20.500 15a8.500 8 0 0 1-17 0C3.500 12.500 5 10 12 1z', 'M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z'], M = MK.map(function (d) { return '<svg class="mk1" viewBox="0 0 24 24"><path fill="currentColor" d="' + d + '"/></svg>' })
var BACK = '<svg class="bkv" viewBox="0 0 60 60"><g fill="none" stroke="#C9B88E" stroke-width="5" stroke-linecap="round"><path d="M20 4l10 11L40 4"/><rect x="5" y="17" width="50" height="36" rx="9"/></g></svg>', STAR = '<svg class="fk" viewBox="0 0 40 40"><path fill="#7A3BE0" d="M20 1l3.700 10L33 6.500 29 16l10 4-10 4 4 9.500L23.700 29 20 39l-3.700-10L7 33.500 11 24 1 20l10-4L7 6.500 16.300 11z"/></svg>'
function kind(id) { return id >= 104 ? 52 : id >> 1 }
function real(id) { return id >= 104 ? okey : id >> 1 }
function num(k) { return k % 13 + 1 }
function col(k) { return Math.floor(k / 13) }
function name(k) { return k == 52 ? 'sahte okey' : CN[col(k)] + ' ' + num(k) }
/** Taş. [s] eni (px), [c] ek sınıf, [as] okeyin yerine geçtiği taş, [a] ek özellik. */
function face(id, s, c, as, a) {
  var j = kind(id) === okey, k = as != null && as >= 0 ? as : kind(id), h = '<div class="ts ' + (c || '') + (j ? ' jk' : '') + (k == 52 ? '' : ' c' + col(k)) + '"' + (s ? ' style="font-size:' + s.toFixed(1) + 'px"' : '') + (a || '') + '>'
  return h + (k == 52 ? STAR + '<em>' + (okey >= 0 ? CN[col(okey)] + ' ' + num(okey) : 'sahte') + '</em>' : '<b' + (num(k) > 9 ? ' class="w2"' : '') + '>' + num(k) + '</b>' + M[col(k)]) + '</div>'
}
function back(s, n, c) { return '<div class="ts bk1 ' + (c || '') + '"' + (s ? ' style="font-size:' + s.toFixed(1) + 'px"' : '') + '>' + BACK + (n != null ? '<b>' + n + '</b>' : '') + '</div>' }

/** Dizilen taşlar geçerli bir grup mu? Geçerliyse sayı toplamı, değilse 0. [wrap]: 12-13-1 sayılır. Kurallar Tiles.kt'deki groupOf ile aynıdır. */
function group(l, wrap) {
  var r = [], j = 0, i, c, n = l.length, same = true, lo, hi, p, k; if (n < 3) return 0
  for (i = 0; i < n; i++) if (kind(l[i]) === okey) j++; else r.push(real(l[i])); if (!r.length) return 0
  for (i = 1; i < r.length; i++) if (num(r[i]) != num(r[0])) same = false
  if (same && n <= 4) { p = {}; for (i = 0; i < r.length; i++) { if (p[r[i]]) return 0; p[r[i]] = 1 } return num(r[0]) * n }
  c = col(r[0]); for (i = 1; i < r.length; i++) if (col(r[i]) != c) return 0
  for (k = 0; k < (wrap ? 2 : 1); k++) {
    p = {}; lo = 99; hi = 0; var ok = true, one = false; for (i = 0; i < r.length; i++) { var x = num(r[i]); if (x == 1) { one = true; if (k) x = 14 } if (p[x]) ok = false; p[x] = 1; lo = Math.min(lo, x); hi = Math.max(hi, x) }
    var top = wrap && (k || !one) ? 14 : 13, ex = j - (hi - lo + 1 - r.length); if (!ok || ex < 0) continue
    while (ex--) if (hi < top) hi++; else lo--; if (lo < 1 || hi - lo > 12) continue
    for (c = 0, i = lo; i <= hi; i++) c += (i - 1) % 13 + 1; return c
  }
  return 0
}
function pair(a, b) { return kind(a) === okey || kind(b) === okey || real(a) == real(b) }
return { kind: kind, real: real, num: num, col: col, name: name, face: face, back: back, group: group, pair: pair, mark: function (c) { return M[c] }, acc: function (id) { var k = kind(id); return k === okey ? 'okeyi' : k == 52 ? 'sahte okeyi' : name(k) + SUF[num(k)] }, set: function (o) { okey = o }, okey: function () { return okey }, up: function (s) { return s.charAt(0).toLocaleUpperCase('tr') + s.slice(1) } }
})()
var App = { key: 'ok', rows: true, title: 'Okey', info: 'Masa büyük ekranda, ıstakan telefonunda', host: 'Bu cihaz ortada masa olsun', safe: 'Yerin ve taşların duruyor.', logo: '<div class="tlogo"><i class="c0">O</i><i class="c1">k</i><i class="c2">e</i><i class="c3">y</i></div>' }
