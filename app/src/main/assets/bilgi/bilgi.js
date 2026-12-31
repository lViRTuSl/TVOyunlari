// Çok Bilmiş ekranları, ortak parçalar ortak.js'dedir. Kurallar ve süre sunucudadır (quiz/Quiz.kt); sayfa durumu gösterir, düğmeleri iletir.
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır, çeviri gerekmez.
(function () {
'use strict'
var endAt = 0, frozen = 0, lastStep = '', lastNo = 0, tickS = -1, busyPick = -1

var SND = { ask: function () { tune([523, 784], .1, .22) }, tick: function () { tone(880, 0, .07, .09, 'square') }, lock: function () { tone(660, 0, .09, .12) }, good: function () { tune([659, 784, 1047], .09, .24, .17) }, bad: function () { tune([247, 185], .16, .3, .14, 'sawtooth') }, show: function () { tune([523, 659, 784, 1047], .06, .3, .12) }, win: function () { tune([523, 659, 784, 1047, 784, 1047, 1319], .14, .32, .18) } }

// Çizimler
var ICONS = [
  '<path d="M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"/><path d="M9 19h6v1.2A1.8 1.8 0 0 1 13.200 22h-2.400A1.800 1.800 0 0 1 9 20.200z"/>',
  '<circle cx="12" cy="12" r="9" fill="none" stroke="#fff" stroke-width="2"/><path d="M3 12h18M12 3c-6 5-6 13 0 18M12 3c6 5 6 13 0 18" fill="none" stroke="#fff" stroke-width="2"/>',
  '<circle cx="12" cy="12" r="2.300"/><g fill="none" stroke="#fff" stroke-width="1.800"><ellipse cx="12" cy="12" rx="10" ry="4"/><ellipse cx="12" cy="12" rx="10" ry="4" transform="rotate(60 12 12)"/><ellipse cx="12" cy="12" rx="10" ry="4" transform="rotate(120 12 12)"/></g>',
  '<path d="M11 6C9 4.500 6 4 2 4v14c4 0 7 .5 9 2zM13 6c2-1.500 5-2 9-2v14c-4 0-7 .5-9 2z"/>',
  '<path d="M9 5l11-2.500V15a3 2.600 0 1 1-2-2.500V7L11 8.600V18a3 2.600 0 1 1-2-2.500z"/>',
  '<circle cx="12" cy="12" r="9.500"/><path d="M12 7.500l4.300 3.100-1.600 5H9.300l-1.600-5z" fill="#2B1650"/><path d="M12 7.500V3M16.300 10.600l4.400-1.400M14.700 15.600l2.700 3.600M9.300 15.600l-2.700 3.600M7.700 10.600L3.300 9.200" stroke="#2B1650" stroke-width="1.500"/>']
function icon(k) { return '<svg class="ic" viewBox="0 0 24 24" fill="#fff">' + ICONS[k] + '</svg>' }
function pill(k) { return '<span class="pill k' + k + '">' + icon(k) + esc(V.names[k]) + '</span>' }
function mark(ok) { return '<svg class="mk" viewBox="0 0 24 24"><circle cx="12" cy="12" r="11" fill="' + (ok ? '#17B26F' : '#E8456B') + '"/><path d="' + (ok ? 'M6.500 12.500l3.800 3.800 7.200-8' : 'M8 8l8 8M16 8l-8 8') + '" fill="none" stroke="#fff" stroke-width="2.600" stroke-linecap="round" stroke-linejoin="round"/></svg>' }
var AB = 'ABCD', LOGO = App.logo
/** Yarışta tek kişi mi var? */
function solo() { return V.players.length == 1 }
// Durum
App.view = function (m) {
  var step = m.step, first = !V || lastStep != step || lastNo != m.no; V = m; W = null
  endAt = Date.now() + m.left; frozen = m.paused ? m.left : -1
  if (first) {
    if (small()) size()
    busyPick = -1; tickS = -1; $('fx').innerHTML = ''; if (sheet && (step == 'OVER' || step == 'LOBBY')) closeSheet()
    if (step == 'ASK') { SND.ask(); if (!board && !(own && solo())) buzz() }
    if (step == 'SHOW') { if (board) SND.show(); else SND[m.mine == m.a ? 'good' : 'bad']() }
    if (step == 'OVER') { SND.win(); confetti() }
  }
  lastStep = step; lastNo = m.no; draw(); if (first && TV) focusMain()
}

window.draw = function () {
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  if (W) return drawWho()
  if (board || own && V.step == 'LOBBY') (({ LOBBY: lobby, OVER: over })[V.step] || game)(); else phone()
}

// Büyük ekran
function lobby() {
  var i, t = '', p = '', lv = '', n = V.players.length
  for (i = 0; i < 6; i++) t += '<div class="tp"><button class="f k' + i + (V.topics.indexOf(i) >= 0 ? ' on' : '') + '" data-a="topic" data-v="' + i + '" data-k="tp' + i + '"><span class="fb">' + icon(i) + '<span><b>' + esc(V.names[i]) + '</b><small>' + (V.counts ? dots(V.counts[i]) + ' soru' : '') + '</small></span></span></button></div>'
  var seg = ''; [10, 15, 20, 30].forEach(function (x) { seg += '<button class="f' + (V.total == x ? ' on' : '') + '" data-a="total" data-v="' + x + '" data-k="n' + x + '">' + x + '</button>' })
  for (i = 0; i < n; i++) p += '<span class="pp' + (V.players[i].on ? '' : ' off') + '">' + av(V.players[i]) + esc(V.players[i].name) + '</span>'
  for (i = 0; i < V.bots; i++) p += '<span class="pp">' + av({ bot: true, color: 3 + i }) + 'Bilgisayar</span>'
  for (i = 0; i < 3; i++) lv += '<button class="f' + (V.power == i ? ' on' : '') + '" data-a="power" data-v="' + i + '" data-k="w' + i + '">' + ['Kolay', 'Orta', 'Zor'][i] + '</button>'
  var set = '<h3>Konular</h3><div class="tps">' + t + '</div><div class="row cnt" style="margin-top:1em"><h3 style="margin:0 1em 0 0">Soru sayısı</h3><div class="seg">' + seg + '</div></div>', go = btn('start', n ? own && n == 1 ? V.bots ? 'Bilgisayara karşı başla' : 'Tek başına başla' : 'Oyunu başlat' : 'Oyuncu bekleniyor', n ? 'p' : '', V.failed ? 'disabled' : ''), out = N ? btn('exit', 'Oyun seçimi', small() ? 's' : '') : ''
  var side = invite() + '<div class="ppl">' + p + '</div>' + botRow() + (V.bots ? '<div class="seg">' + lv + '</div>' : '')
  if (small()) return smallLobby(LOGO + '<div class="grow"></div>' + out, side, set, go)
  frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
  put('ll', LOGO + '<p class="dim" style="font-size:1.150em;margin-top:.4em">Doğruyu ilk bilen en çok puanı alır.</p>' + set + '<div style="margin-top:1.500em">' + go + ' &nbsp;' + out + '</div>')
  put('lr', side); $('lr').className = 'r' + (n > 8 ? ' many' : '')
}

function game() {
  var i, j, h, v = V, show = v.step == 'SHOW'
  if (v.step == 'READY') { frame('r' + v.no, '<div class="rdy"><div><div class="big in1">' + (v.no == 1 ? 'Hazır mısınız?' : 'Soru ' + v.no) + '</div>' + pill(v.topic) + '<div id="hold" class="dim" style="margin-top:2em;font-size:1.200em"></div></div></div>'); return put('hold', holdText()) }
  frame('g' + v.no, '<div class="gm"><div id="top"></div><div id="qs" class="card in1"></div><div class="ans" id="an"></div><div id="st"></div><div id="ct"></div></div>')
  put('top', '<div class="row">' + pill(v.topic) + '<div class="prg grow"><i style="width:' + v.no * 100 / v.total + '%"></i></div><b style="font-size:1.300em">Soru ' + v.no + '<span class="dim"> / ' + v.total + '</span></b></div>')
  put('qs', '<div class="t' + (v.q.length > 125 ? ' l' : v.q.length > 80 ? ' m' : '') + '">' + esc(v.q) + '</div><div class="ring" id="ring"><svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="43" fill="none" stroke="rgba(255,255,255,.16)" stroke-width="10"/><circle id="arc" cx="50" cy="50" r="43" fill="none" stroke="#FFCB47" stroke-width="10" stroke-linecap="round" stroke-dasharray="270.200" stroke-dashoffset="0"/></svg><b id="sec"></b></div>')
  h = ''
  for (i = 0; i < 4; i++) { var w = ''; if (show) for (j = 0; j < v.players.length; j++) if (v.players[j].pick == i) w += av(v.players[j]); h += '<div class="an"><div class="' + (show ? (i == v.a ? 'yes' : 'a' + i + ' no') : 'a' + i + ' in1') + '"' + (show ? '' : ' style="-webkit-animation-delay:' + (.25 + i * .12) + 's;animation-delay:' + (.25 + i * .12) + 's"') + '><span class="h">' + AB.charAt(i) + '</span><span class="x' + (v.c[i].length > 26 ? ' l' : '') + '">' + esc(v.c[i]) + '</span><span class="who">' + w + '</span></div></div>' }
  put('an', h); h = ''
  for (i = 0; i < v.players.length; i++) { var p = v.players[i]; h += '<span class="pl' + (p.on ? '' : ' off') + ((show ? p.pick == v.a : p.done) ? ' ok' : '') + '">' + av(p) + '<span class="n"><span class="cut" style="display:block">' + esc(p.name) + '</span><small>' + dots(p.score) + '</small></span>' + (show && p.gain ? '<span class="g">+' + p.gain + '</span>' : !show && p.done ? '<span class="g">✓</span>' : '') + '</span>' }
  put('st', '<div class="ls' + (v.players.length > 10 ? ' many' : '') + '">' + h + '</div>' + (v.url ? '<div class="sq">' + QR.svg(v.url) + '</div>' : ''))
  put('ct', '<span class="dim" style="float:left;padding-top:.6em">' + holdText() + '</span>' + (show ? btn('bad', 'Soru hatalı', 's bad') + btn('hold', v.held ? 'Devam et' : 'Duraklat', 's') + btn('next', v.no < v.total ? 'Sıradaki soru' : 'Sonuçlar', 's p') : btn('bad', 'Soru hatalı', 's bad') + btn('hold', v.held ? 'Devam et' : 'Duraklat', 's')))
  time()
}
function holdText() { if (!V.paused) return ''; if (V.held) return 'Oyun duraklatıldı'; for (var i = 0; i < V.players.length; i++) if (V.players[i].on) return ''; return 'Telefonların bağlanması bekleniyor' }

function over() {
  var i, l = V.players, h = '', o = l.length > 2 ? [1, 0, 2] : l.length == 2 ? [1, 0] : [0], r = ''
  frame('over', '<div class="ov" id="ov"><div class="pod" id="pod"></div><div class="rst" id="rs"></div><div class="mid" id="ct" style="margin-top:1em;text-align:center"></div></div>')
  function info(p) { return p.right + ' doğru' + (p.right ? ', ort. ' + (p.ms / 1000).toFixed(1).replace('.', ',') + ' sn' : '') }
  if (l.length) for (i = 0; i < o.length; i++) { var p = l[o[i]]; h += '<div class="pc p' + (o[i] + 1) + '">' + av(p) + '<div class="nm cut">' + esc(p.name) + '</div>' + medal(o[i]) + '<div class="bx"><b>' + dots(p.score) + '</b>' + info(p) + '</div></div>' }
  for (i = 3; i < l.length; i++) r += '<div class="rs"><div><span class="k">' + (i + 1) + '</span>' + av(l[i]) + '<span class="grow cut">' + esc(l[i].name) + '</span><span class="dim sm">' + (l.length > 11 ? l[i].right + ' doğru' : info(l[i])) + '</span><b class="gold" style="margin-left:1em">' + dots(l[i].score) + '</b></div></div>'
  put('pod', h); put('rs', r); $('ov').className = 'ov' + (l.length > 11 ? ' many' : ''); put('ct', btn('again', 'Yeni oyun', 'p') + ' &nbsp;' + (N ? btn('exit', 'Oyun seçimi', '') : ''))
}

// Telefon
function phone() {
  var v = V, p = me(), b = '', i; if (!p) return
  var boss = v.boss == v.me, lob = v.step == 'LOBBY'
  frame('ph', '<div class="ph"><div class="hd row" id="hd"></div><div class="bar" id="bar"><i id="fill"></i></div><div id="bd" style="flex:1;min-height:0;display:flex;flex-direction:column"></div></div>')
  put('hd', face(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (lob ? '' : '<span class="dim" style="margin-right:.8em">' + (solo() ? v.no + ' / ' + v.total : p.rank + '. sıra') + '</span><b class="gold" style="font-size:1.200em">' + dots(p.score) + '</b>'))
  $('bar').style.visibility = v.step == 'ASK' ? 'visible' : 'hidden'
  if (lob || v.step == 'READY') b = '<div class="res">' + (lob ? '<h1>Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">' + (v.tv ? 'Sorular büyük ekranda çıkacak, buradan cevaplayacaksın.' : 'Sorular da şıklar da bu ekranda açılacak.') + '</p>' + ready(p) + (boss ? btn('start', 'Oyunu başlat', 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's') : '<h1>Soru ' + v.no + '</h1><p style="margin-top:.8em">' + pill(v.topic) + '</p>') + '</div>'
  else if (v.step == 'ASK') {
    var sel = v.mine >= 0 ? v.mine : busyPick; b = '<div class="q' + (v.q.length > 110 ? ' l' : '') + '">' + esc(v.q) + '</div><div class="two">'
    for (i = 0; i < 4; i++) b += '<button class="pk f a' + i + (sel < 0 ? '' : sel == i ? ' sel' : ' no') + '" data-a="pick" data-v="' + i + '"' + (sel < 0 ? '' : ' disabled') + '><span class="fb"><span class="h">' + AB.charAt(i) + '</span><span class="grow">' + esc(v.c[i]) + '</span></span></button>'
    b += '</div><p class="mid dim sm" style="margin-top:.7em">' + (v.paused ? 'Oyun durdu' : sel < 0 ? solo() ? 'Ne kadar hızlı, o kadar çok puan' : 'Hızlı olan daha çok puan alır' : solo() ? 'Cevabın alındı' : 'Cevabın alındı, ötekiler bekleniyor') + '</p>'
  } else if (v.step == 'SHOW') {
    var ok = v.mine == v.a; b = '<div class="res">' + mark(ok) + '<h1>' + (ok ? 'Doğru!' : v.mine < 0 ? 'Süre bitti' : 'Yanlış') + '</h1>' + (ok ? '<div class="pt">+' + p.gain + '</div>' : '<p style="margin-top:.6em">Doğru cevap: <b>' + esc(v.c[v.a]) + '</b></p>') + '</div>' + (boss ? '<div class="row"><div class="grow">' + btn('bad', 'Soru hatalı', 's w bad') + '</div><div style="width:.6em"></div><div class="grow">' + btn('next', v.no < v.total ? 'Sıradaki soru' : 'Sonuçlar', 's w p') + '</div></div>' : '')
  } else b = '<div class="res">' + (solo() || !v.tv && vw() > vh() ? '' : p.rank < 4 ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (solo() ? cheer(p.right / Math.max(1, v.no)) : p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') + '</h1><div class="pt">' + dots(p.score) + ' puan</div><p class="dim" style="margin:.6em 0 1em">' + v.no + ' soruda ' + p.right + ' doğru' + (p.right ? ', ortalama ' + (p.ms / 1000).toFixed(1).replace('.', ',') + ' sn' : '') + '</p>' + (v.tv || solo() ? '' : list1()) + (boss ? btn('again', 'Yeni oyun', 'p w') : '') + (!own ? btn('leave', 'Ayrıl', 's') : N ? btn('exit', 'Oyun seçimi', 'w') : '') + '</div>'
  put('bd', b); time()
}

/** Tek kişilik oyunun sonunda doğru oranına göre söz. */
function cheer(r) { return r >= .9 ? 'Çok bilmişsin!' : r >= .7 ? 'Harika!' : r >= .5 ? 'Fena değil!' : r > 0 ? 'Bir daha dene' : 'Isınma turuydu' }
/** Televizyon yoksa sıralama telefonda görünür. */
function list1() { var h = '', i, l = V.players; for (i = 0; i < l.length && i < 8; i++) h += '<div class="row' + (l[i].id == V.me ? ' me1' : '') + '"><i>' + l[i].rank + '</i>' + av(l[i]) + '<b class="grow cut">' + esc(l[i].name) + '</b><span>' + dots(l[i].score) + '</span></div>'; return '<div class="ls1' + (l.length > 5 || vw() > vh() ? ' many1' : '') + '">' + h + '</div>' }

// Süre
function time() {
  if (!V || V.step != 'ASK' && V.step != 'SHOW') return
  var l = V.step == 'SHOW' ? 0 : Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()), f = l / V.dur, s = Math.ceil(l / 1000), hot = V.step == 'ASK' && s <= 5
  if ($('arc')) { $('ring').className = 'ring' + (hot ? ' hot' : ''); $('ring').style.visibility = V.step == 'SHOW' ? 'hidden' : 'visible'; $('arc').setAttribute('stroke-dashoffset', 270.200 * (1 - f)); $('arc').setAttribute('stroke', hot ? '#FF6B7C' : '#FFCB47'); $('sec').textContent = s }
  if ($('fill')) { $('fill').style.width = f * 100 + '%'; $('bar').className = 'bar' + (hot ? ' hot' : '') }
  if (hot && s != tickS && s > 0 && frozen < 0) { tickS = s; if (board || own) SND.tick() }
}
setInterval(time, 100)

// Düğmeler
var ACT = App.act
ACT.topic = function (v) { send({ t: 'set', topic: +v }) }; ACT.total = function (v) { send({ t: 'set', total: +v }) }; ACT.power = function (v) { send({ t: 'set', level: +v }) }
ACT.bad = function () { openSheet('Soru çıkarılsın mı?', 'Bu soru bir daha çıkmaz. Verilen puan geri alınır, yerine yeni soru gelir.', btn('badok', 'Soruyu çıkar', 'p') + btn('shut', 'Vazgeç', '')) }
ACT.badok = function () { heldBy = false; closeSheet(); send({ t: 'bad' }) }
ACT.pick = function (v) { if (V.mine >= 0 || busyPick >= 0) return; busyPick = +v; SND.lock(); send({ t: 'pick', c: +v, no: V.no }); draw() }

window.appBack = function () {
  if (sheet) { ACT.shut(); return true }
  if ((board || own) && (!V || V.step == 'LOBBY')) { if (N) return false; home(); return true }
  var tab = board || own, on = tab && V.step != 'OVER'
  openSheet('Çıkmak istiyor musunuz?', tab ? (V.step == 'OVER' ? 'Sonuçlar kapanır.' : 'Oyun kaldığı yerde durur, geri dönünce aynı sorudan sürer.') : 'Puanın durur, istediğin zaman aynı yerine dönebilirsin.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (!TV && V && V.step != 'OVER' ? btn('invite', 'Arkadaşını çağır', '') : '') + masaBtn() + (on ? btn('finish', own && solo() ? 'Oyunu bitir, sonucu göster' : 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
Sohbet.chat = false; Sohbet.start()
size(); draw(); connect()
})()
