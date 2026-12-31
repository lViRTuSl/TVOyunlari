// İskambil kartları: hepsi burada çizilir, hazır görsel yoktur. Kart numarası kart/Kart.kt'deki gibidir. ES5 kalır.
var Kagit = (function () {
  var RED = '#D3223A', INK = '#171C33', NAMES = ['Maça', 'Kupa', 'Sinek', 'Karo'], TON = ['#3B57C4', '#D23B55', '#1F8A5B', '#E28A1B'], TON2 = ['#1D2C72', '#8E1B34', '#0F5236', '#A3570A']
  var PATH = ['M0-10.500C7.500-3.500 10.200 0 10.200 3.600A4.900 4.900 0 0 1 1.300 6.300Q1.700 9 4 10.500H-4Q-1.700 9-1.300 6.300A4.900 4.900 0 0 1-10.200 3.600C-10.200 0-7.500-3.500 0-10.500z', 'M0 10C-8.500 3-10.300-.5-10.300-4.200A5.300 5.300 0 0 1 0-5.800 5.300 5.300 0 0 1 10.300-4.200C10.300-.5 8.500 3 0 10z', 'M-1.200 3.400A4.800 4.800 0 1 1-4-3.600 4.700 4.700 0 1 1 4-3.600 4.800 4.800 0 1 1 1.200 3.400Q1.600 8.500 4 10.500H-4Q-1.600 8.500-1.200 3.400z', 'M0-10.800Q3.200-4.200 8.300 0 3.200 4.200 0 10.800-3.200 4.200-8.300 0-3.200-4.200 0-10.800z']
  function suit(c) { c %= 54; return c >= 52 ? -1 : Math.floor(c / 13) }
  function rank(c) { c %= 54; return c >= 52 ? 0 : c % 13 + 2 }
  function ink(s) { return s == 1 || s == 3 ? RED : INK }
  function sym(s, x, y, k, f, r) { return '<path transform="translate(' + x + ' ' + y + ') scale(' + (r ? -k : k) + ')" d="' + PATH[s] + '" fill="' + (f || ink(s)) + '"/>' }
  function letter(r) { return { 11: 'J', 12: 'Q', 13: 'K', 14: 'A' }[r] || String(r) }
  function text(x, y, z, t, f, m) { return '<text x="' + x + '" y="' + y + '" font-size="' + z + '" font-weight="700" font-family="Fredoka" text-anchor="' + (m || 'middle') + '" fill="' + f + '"' + (t == '10' ? ' letter-spacing="-3"' : '') + '>' + t + '</text>' }
  // Sayı kartlarındaki simgelerin yerleri: [sütun -1..1, satır 0..1]
  var PIP = { 2: [[0, 0], [0, 1]], 3: [[0, 0], [0, .5], [0, 1]], 4: [[-1, 0], [1, 0], [-1, 1], [1, 1]], 5: [[-1, 0], [1, 0], [0, .5], [-1, 1], [1, 1]], 6: [[-1, 0], [1, 0], [-1, .5], [1, .5], [-1, 1], [1, 1]], 7: [[-1, 0], [1, 0], [0, .25], [-1, .5], [1, .5], [-1, 1], [1, 1]], 8: [[-1, 0], [1, 0], [0, .25], [-1, .5], [1, .5], [0, .75], [-1, 1], [1, 1]], 9: [[-1, 0], [1, 0], [-1, .333], [1, .333], [0, .5], [-1, .667], [1, .667], [-1, 1], [1, 1]], 10: [[-1, 0], [1, 0], [0, .167], [-1, .333], [1, .333], [-1, .667], [1, .667], [0, .833], [-1, 1], [1, 1]] }
  /** Resimli kartın yarısı; öteki yarısı aynısının tersidir. */
  function half(s, r) {
    var a = TON[s], b = TON2[s], g = '#F2B632', sk = '#F6CFA8', hair = ['#2A2338', '#7A3B1D', '#1E1E22', '#B06A1E'][s], h = ''
    h += '<path d="M24 75Q25 56 40 52L50 58 60 52Q75 56 76 75z" fill="' + a + '"/><path d="M40 52L50 75 60 52 50 58z" fill="#fff"/><path d="M45 56L50 62 55 56 50 75z" fill="' + b + '"/><path d="M24 75Q25 60 33 55L38 75z" fill="' + b + '"/><path d="M76 75Q75 60 67 55L62 75z" fill="' + b + '"/>'
    h += '<circle cx="30" cy="69" r="1.700" fill="' + g + '"/><circle cx="70" cy="69" r="1.700" fill="' + g + '"/><circle cx="50" cy="66" r="1.500" fill="' + g + '"/><circle cx="50" cy="71.500" r="1.500" fill="' + g + '"/>'
    if (r == 12) h += '<path d="M36 40Q34 24 50 23T64 40Q68 52 62 57L59 44H41L38 57Q32 52 36 40z" fill="' + hair + '"/>'
    if (r == 11) h += '<path d="M38 44Q35 28 50 27T62 44L60 47H40z" fill="' + hair + '"/>'
    if (r == 13) h += '<path d="M39 42Q37 28 50 28T61 42L61 50Q58 61 50 61T39 50z" fill="' + hair + '"/>'
    h += '<path d="M41 37Q41 31 50 31T59 37V43Q58 52 50 53 42 52 41 43z" fill="' + sk + '"/><circle cx="46" cy="41" r="1.400" fill="#22202E"/><circle cx="54" cy="41" r="1.400" fill="#22202E"/><path d="M43.500 37.500Q46 36 48 37.500M52 37.500Q54 36 56.500 37.500" fill="none" stroke="' + hair + '" stroke-width="1.200" stroke-linecap="round"/>'
    if (r == 13) h += '<path d="M42 45Q46 44 50 46 54 44 58 45 58 55 50 57 42 55 42 45z" fill="' + hair + '"/><path d="M46.500 48.500Q50 50.500 53.500 48.500" fill="none" stroke="#E88" stroke-width="1.500" stroke-linecap="round"/>'
      + '<path d="M36 33L33 17 42 24 50 12 58 24 67 17 64 33Q50 28 36 33z" fill="' + g + '" stroke="#B97B0B" stroke-width="1"/><circle cx="33" cy="17" r="2.200" fill="' + a + '"/><circle cx="50" cy="12" r="2.500" fill="' + a + '"/><circle cx="67" cy="17" r="2.200" fill="' + a + '"/><circle cx="50" cy="25" r="2" fill="#fff"/>'
    else h += '<path d="M46.500 47Q50 49.500 53.500 47" fill="none" stroke="#D2495C" stroke-width="' + (r == 12 ? 2.200 : 1.400) + '" stroke-linecap="round"/>'
    if (r == 12) h += '<path d="M38 31Q50 25 62 31L61 24 56 27 50 18 44 27 39 24z" fill="' + g + '" stroke="#B97B0B" stroke-width=".9"/><circle cx="50" cy="18" r="2" fill="' + a + '"/><circle cx="43.500" cy="45.500" r="1.900" fill="#F29C9C" opacity=".7"/><circle cx="56.500" cy="45.500" r="1.900" fill="#F29C9C" opacity=".7"/><path d="M40.500 48v4M59.500 48v4" stroke="' + g + '" stroke-width="2" stroke-linecap="round"/>'
    if (r == 11) h += '<path d="M35 34Q34 22 52 21 66 21 65 32 50 27 35 34z" fill="' + a + '"/><path d="M35 34Q50 27 65 32L65 35Q50 31 35 37z" fill="' + b + '"/><path d="M60 24Q66 10 76 12 74 22 62 27z" fill="' + g + '"/><path d="M62 25Q67 17 73 14" fill="none" stroke="#fff" stroke-width="1"/>'
    return h
  }
  var memo1 = {}
  function face(c) {
    if (memo1[c]) return memo1[c]
    var s = suit(c), r = rank(c), h = '<svg class="kt" viewBox="0 0 100 150"><rect width="100" height="150" rx="9" fill="#fff"/><rect x=".8" y=".8" width="98.400" height="148.400" rx="8.200" fill="none" stroke="#C9CFDD" stroke-width="1.600"/>', i, l
    if (s < 0) {
      var big = c % 54 == 53, k = big ? RED : INK; for (i = 0; i < 5; i++) h += text(13, 24 + i * 15, 15, 'JOKER'.charAt(i), k)
      h += '<g transform="translate(56 78)"><path d="M-26-10Q-34-34-16-34-6-34 0-16 6-34 16-34 34-34 26-10 14-20 0-16-14-20-26-10z" fill="' + k + '"/><path d="M0-16Q6-34 16-34 34-34 26-10 14-20 0-16z" fill="#F2B632"/><circle cx="-27" cy="-9" r="4" fill="#F2B632"/><circle cx="27" cy="-9" r="4" fill="' + k + '"/><circle r="18" cy="4" fill="#F6CFA8"/><circle cx="-6.500" cy="1" r="2.300" fill="#22202E"/><circle cx="6.500" cy="1" r="2.300" fill="#22202E"/><circle cy="6" r="3" fill="#E5484D"/><path d="M-9 10Q0 19 9 10" fill="none" stroke="#22202E" stroke-width="2.300" stroke-linecap="round"/><path d="M-22 26Q0 14 22 26L14 40 6 31 0 42-6 31-14 40z" fill="' + k + '"/></g>'
      return memo1[c] = h + '</svg>'
    }
    var t = letter(r), f = ink(s), cor = text(t == '10' ? 14 : 15, 27, 27, t, f) + sym(s, 15, 41, .95)
    h += cor + '<g transform="rotate(180 50 75)">' + cor + '</g>'
    if (r == 14) h += '<circle cx="50" cy="75" r="30" fill="none" stroke="' + f + '" stroke-width="1" opacity=".25"/><circle cx="50" cy="75" r="26" fill="' + TON[s] + '" opacity=".12"/>' + sym(s, 50, 75, 2.350) + '<path d="M50 41v-8M50 109v8M23 57l-6-4M77 57l6-4M23 93l-6 4M77 93l6 4" stroke="' + TON[s] + '" stroke-width="2.500" stroke-linecap="round" opacity=".7"/>'
    else if (r > 10) h += '<rect x="26" y="13" width="48" height="124" rx="5" fill="' + TON[s] + '" opacity=".10"/><g>' + half(s, r) + '</g><g transform="rotate(180 50 75)">' + half(s, r) + '</g><path d="M24 75H76" stroke="#fff" stroke-width="1.500"/>'
    else for (l = PIP[r], i = 0; i < l.length; i++) h += sym(s, 50 + l[i][0] * 16.500, 28 + l[i][1] * 94, .95, null, l[i][1] > .5)
    return memo1[c] = h + '</svg>'
  }
  /** Kart arkası: baklava örgü ve küçük televizyon. */
  function back(a, b) {
    var h = '<svg class="kt" viewBox="0 0 100 150"><rect width="100" height="150" rx="9" fill="#fff"/><rect x="5" y="5" width="90" height="140" rx="6" fill="' + a + '"/><g stroke="' + b + '" stroke-width="1.600" opacity=".55">', i
    for (i = 0; i < 9; i++) h += '<path d="M' + (5 + i * 11.250) + ' 5L5 ' + (5 + i * 11.250) + 'M95 ' + (5 + i * 11.250) + 'L' + (5 + i * 11.250) + ' 95M' + (5 + i * 11.250) + ' 55L5 ' + (55 + i * 11.250) + 'M95 ' + (55 + i * 11.250) + 'L' + (5 + i * 11.250) + ' 145M5 ' + (5 + i * 11.250) + 'L' + (95 - i * 11.250) + ' 95M' + (5 + i * 11.250) + ' 5L95 ' + (95 - i * 11.250) + 'M5 ' + (55 + i * 11.250) + 'L' + (95 - i * 11.250) + ' 145M' + (5 + i * 11.250) + ' 55L95 ' + (145 - i * 11.250) + '"/>'
    return h + '</g><rect x="9" y="9" width="82" height="132" rx="4" fill="none" stroke="#F2C450" stroke-width="1.500"/><circle cx="50" cy="75" r="23" fill="' + a + '" stroke="#F2C450" stroke-width="2.500"/><path d="M43 57L50 65 57 57" fill="none" stroke="#fff" stroke-width="2.500" stroke-linecap="round"/><rect x="35" y="64" width="30" height="22" rx="4.500" fill="#fff"/><rect x="38" y="67" width="24" height="16" rx="2.500" fill="' + a + '"/>' + sym(0, 50, 75.500, .55, '#F2C450') + '</svg>'
  }
  function icon(s, c) { return '<svg class="sy" viewBox="-12 -12 24 24"><path d="' + PATH[s] + '" fill="' + (c || ink(s)) + '"/></svg>' }
  function say(c) { var s = suit(c), r = rank(c); return s < 0 ? 'Joker' : NAMES[s] + ' ' + ({ 11: 'vale', 12: 'kız', 13: 'papaz', 14: 'as' }[r] || r) }
  /** Yazı içinde kart: ♥ 10 gibi, beyaz zeminde. */
  function chip(c) { var s = suit(c); return s < 0 ? '<i class="kc">Joker</i>' : '<i class="kc" style="color:' + ink(s) + '">' + icon(s) + letter(rank(c)) + '</i>' }
  return { face: face, back: back(App.key == 'pi' ? '#7A1F3D' : '#14503A', App.key == 'pi' ? '#C2476B' : '#2E8A65'), suit: suit, rank: rank, icon: icon, ink: ink, name: say, chip: chip, NAMES: NAMES, TON: TON, letter: letter }
})()
