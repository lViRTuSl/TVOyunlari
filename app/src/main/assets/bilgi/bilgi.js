// Çok Bilmiş ekranları. Kurallar ve süre sunucudadır (quiz/Quiz.kt); sayfa durumu gösterir, düğmeleri iletir.
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır, çeviri gerekmez.
(function () {
'use strict'
function $(id) { return document.getElementById(id) }
function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return '&#' + c.charCodeAt(0) + ';' }) }
var N = window.Native || null, SEARCH = location.search, LOCAL = location.hostname == '127.0.0.1', TV = N ? N.kind() == 'tv' : /[?&]tv=1/.test(SEARCH)
var store = { get: function (k) { try { return localStorage.getItem('cb.' + k) } catch (e) { return null } }, set: function (k, v) { try { localStorage.setItem('cb.' + k, v) } catch (e) { } } }
function newDev() { var s = ''; while (s.length < 32) s += 'abcdef0123456789'.charAt(Math.floor(Math.random() * 16)); return s }
var ck = /mpdev=([0-9a-zA-Z]+)/.exec(document.cookie), fromUrl = /[?&]d=([0-9a-zA-Z]{16,64})/.exec(SEARCH), dev = N ? N.dev() : fromUrl ? fromUrl[1] : store.get('dev') || (ck ? ck[1] : newDev()); store.set('dev', dev)
/** Soruyu gösteren ekran mı? Televizyonda hep öyle; uygulamalı telefonda sorulur. */
var board = /[?&]r=board/.test(SEARCH) || (LOCAL && N && TV), ask = LOCAL && N && !TV && !board
var V = null, W = null, form = { name: store.get('name') || '', color: -1 }, sheet = null, endAt = 0, frozen = 0, lastStep = '', lastNo = 0, tickS = -1, busyPick = -1

// Ses: tarayıcıda üretilir
var ac = null
function ctx() { if (!ac) { var A = window.AudioContext || window.webkitAudioContext; if (A) ac = new A() } if (ac && ac.resume && ac.state != 'running') { var p = ac.resume(); if (p && p['catch']) p['catch'](function () { }) } return ac }
function tone(f, t, d, v, type) { try { if (!ctx() || ac.state && ac.state != 'running') return; var a = ac.currentTime + t, o = ac.createOscillator(), g = ac.createGain(); o.type = type || 'triangle'; o.frequency.value = f; g.gain.setValueAtTime(.0001, a); g.gain.exponentialRampToValueAtTime(v || .15, a + .012); g.gain.exponentialRampToValueAtTime(.0001, a + d); o.connect(g); g.connect(ac.destination); o.start(a); o.stop(a + d + .03) } catch (e) { } }
function tune(l, step, d, v, type) { for (var i = 0; i < l.length; i++) tone(l[i], i * step, d, v, type) }
var SND = { ask: function () { tune([523, 784], .1, .22) }, tick: function () { tone(880, 0, .07, .09, 'square') }, lock: function () { tone(660, 0, .09, .12) }, good: function () { tune([659, 784, 1047], .09, .24, .17) }, bad: function () { tune([247, 185], .16, .3, .14, 'sawtooth') }, show: function () { tune([523, 659, 784, 1047], .06, .3, .12) }, win: function () { tune([523, 659, 784, 1047, 784, 1047, 1319], .14, .32, .18) } }
function buzz() { try { if (N) N.buzz(); else if (navigator.vibrate) navigator.vibrate(80) } catch (e) { } }

// Bağlantı
var ws = null, wsOk = false, tries = 0, heard = 0, retry = 0
function send(m) { if (ws && ws.readyState == 1) ws.send(JSON.stringify(m)) }
function connect() {
  if (ws) { ws.onclose = ws.onmessage = null; try { ws.close() } catch (e) { } }
  var w = ws = new WebSocket('ws://' + location.host + '/ws'); wsOk = false; heard = Date.now()
  w.onopen = function () { send({ t: 'hello', board: board, dev: dev }) }
  w.onmessage = function (e) { heard = Date.now(); if (!wsOk) { wsOk = true; tries = 0; net() } var m = JSON.parse(e.data); if (m.t == 'view') view(m); else if (m.t == 'who') { W = m; V = null; draw(); if (m.err) toast(m.err) } else if (m.t == 'err' || m.t == 'note') toast(m.x) }
  w.onclose = function () { if (w === ws) lost() }
}
function lost() { wsOk = false; tries++; clearTimeout(retry); if (tries > 1) net(); retry = setTimeout(connect, Math.min(400 * tries, 2000)) }
setInterval(function () { if (wsOk && Date.now() - heard > 9500 && ws) { ws.onclose = null; ws.close(); lost() } }, 1000)
function wake() { if (document.hidden || ask) return; if (!ws || ws.readyState > 1 || Date.now() - heard > 5000) { clearTimeout(retry); tries = 0; connect() } }
document.addEventListener('visibilitychange', wake); window.addEventListener('pageshow', wake); window.addEventListener('online', wake)
function net() { var on = !wsOk && tries > 1; $('net').className = on ? 'on' : ''; if (on) $('net').innerHTML = '<div class="bx"><div class="spin"></div><h2>Bağlantı aranıyor</h2><p class="dim" style="margin-top:.5em">Yerin ve puanın duruyor.' + (tries > 5 && !board ? ' Televizyonda oyun açık mı ve telefon aynı ağda mı, bak.' : '') + '</p></div>' }
function toast(x) { var d = document.createElement('div'); d.className = 'toast'; d.textContent = x; $('toasts').appendChild(d); setTimeout(function () { $('toasts').removeChild(d) }, 3500) }

// Çizimler
var ICONS = [
  '<path d="M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"/><path d="M9 19h6v1.2A1.8 1.8 0 0 1 13.200 22h-2.400A1.800 1.800 0 0 1 9 20.200z"/>',
  '<circle cx="12" cy="12" r="9" fill="none" stroke="#fff" stroke-width="2"/><path d="M3 12h18M12 3c-6 5-6 13 0 18M12 3c6 5 6 13 0 18" fill="none" stroke="#fff" stroke-width="2"/>',
  '<circle cx="12" cy="12" r="2.300"/><g fill="none" stroke="#fff" stroke-width="1.800"><ellipse cx="12" cy="12" rx="10" ry="4"/><ellipse cx="12" cy="12" rx="10" ry="4" transform="rotate(60 12 12)"/><ellipse cx="12" cy="12" rx="10" ry="4" transform="rotate(120 12 12)"/></g>',
  '<path d="M11 6C9 4.500 6 4 2 4v14c4 0 7 .5 9 2zM13 6c2-1.500 5-2 9-2v14c-4 0-7 .5-9 2z"/>',
  '<path d="M9 5l11-2.500V15a3 2.600 0 1 1-2-2.500V7L11 8.600V18a3 2.600 0 1 1-2-2.500z"/>',
  '<circle cx="12" cy="12" r="9.500"/><path d="M12 7.500l4.300 3.100-1.600 5H9.300l-1.600-5z" fill="#2B1650"/><path d="M12 7.500V3M16.300 10.600l4.400-1.400M14.700 15.600l2.700 3.600M9.300 15.600l-2.700 3.600M7.700 10.600L3.300 9.200" stroke="#2B1650" stroke-width="1.500"/>']
function icon(k) { return '<svg class="ic" viewBox="0 0 24 24" fill="#fff">' + ICONS[k] + '</svg>' }
function hue(i) { return 'hsl(' + Math.round(i * 137.500 % 360) + ',' + (i % 2 ? 62 : 74) + '%,' + (i % 3 == 1 ? 46 : 54) + '%)' }
function av(p) { return '<span class="av" style="background:' + hue(p.color) + '">' + esc(p.name.charAt(0).toLocaleUpperCase('tr')) + '</span>' }
function dots(n) { return String(n).replace(/\B(?=(\d{3})+$)/g, '.') }
function btn(a, t, c, d) { return '<button class="btn f ' + (c || '') + '" data-a="' + a + '" data-k="' + a + '" ' + (d || '') + '>' + t + '</button>' }
function pill(k) { return '<span class="pill k' + k + '">' + icon(k) + esc(V.names[k]) + '</span>' }
function mark(ok) { return '<svg class="mk" viewBox="0 0 24 24"><circle cx="12" cy="12" r="11" fill="' + (ok ? '#17B26F' : '#E8456B') + '"/><path d="' + (ok ? 'M6.500 12.500l3.800 3.800 7.200-8' : 'M8 8l8 8M16 8l-8 8') + '" fill="none" stroke="#fff" stroke-width="2.600" stroke-linecap="round" stroke-linejoin="round"/></svg>' }
function medal(i) { var c = [['#FFD65A', '#C98A0C'], ['#E4EAF3', '#8492A8'], ['#F0B07C', '#9C5524']][i]; return '<svg class="md" viewBox="0 0 24 24"><path d="M7 1h4l2 7H9zM17 1h-4l-2 7h4z" fill="' + ['#E8456B', '#2F7DE8', '#17996B'][i] + '"/><circle cx="12" cy="15" r="7.500" fill="' + c[1] + '"/><circle cx="12" cy="15" r="6" fill="' + c[0] + '"/><text x="12" y="18" text-anchor="middle" font-size="8.500" font-weight="700" fill="#3A2300" font-family="Fredoka">' + (i + 1) + '</text></svg>' }
var AB = 'ABCD', LOGO = '<div class="logo">Çok <i>Bilmiş</i></div>'

/** Yalnız değişen parça yazılır: canlandırmalar baştan başlamaz, kumandanın durduğu düğme yerinde kalır. */
var memo = {}
function put(id, html) {
  var el = $(id); if (!el || memo[id] && memo[id].el === el && memo[id].html === html) return
  var f = document.activeElement, k = f && el.contains(f) ? f.getAttribute('data-k') : null, inp = f && f.tagName == 'INPUT' && el.contains(f)
  el.innerHTML = html; memo[id] = { el: el, html: html }
  if (k) { var n = el.querySelector('[data-k="' + k + '"]'); if (n) { n.focus(); if (inp) n.selectionStart = n.selectionEnd = n.value.length } }
}
function frame(kind, html) { var a = $('app'); if (a.getAttribute('data-f') != kind) { a.setAttribute('data-f', kind); memo = {}; a.innerHTML = html; return true } }
function size() {
  var w = window.innerWidth, h = window.innerHeight, wide = w > h * 1.120, c = document.documentElement
  c.className = (TV ? 'tv ' : '') + (wide ? 'wide' : 'nar'); if (!board && !wide) c.className = c.className.replace('nar', 'dik')
  c.style.fontSize = document.body.style.fontSize = (board && wide ? Math.min(h / 40, w / 68) : Math.max(14, Math.min(22, Math.min(w, h) / (wide ? 21 : 23)))) + 'px'
}
window.addEventListener('resize', function () { size(); draw() })

// Durum
function view(m) {
  var step = m.step, first = !V || lastStep != step || lastNo != m.no; V = m; W = null
  endAt = Date.now() + m.left; frozen = m.paused ? m.left : -1
  if (first) {
    busyPick = -1; tickS = -1; $('fx').innerHTML = ''; if (sheet && (step == 'OVER' || step == 'LOBBY')) closeSheet()
    if (step == 'ASK') { SND.ask(); if (!board) buzz() }
    if (step == 'SHOW') { if (board) SND.show(); else SND[m.mine == m.a ? 'good' : 'bad']() }
    if (step == 'OVER') { SND.win(); confetti() }
  }
  lastStep = step; lastNo = m.no; draw(); if (first && TV) focusMain()
}
function confetti() { if (N && N.weak && N.weak()) return; var h = ''; for (var i = 0; i < 46; i++) h += '<i style="left:' + Math.random() * 100 + '%;background:' + hue(i) + ';-webkit-animation-delay:' + -Math.random() * 4 + 's;animation-delay:' + -Math.random() * 4 + 's"></i>'; $('fx').innerHTML = h; setTimeout(function () { if (lastStep == 'OVER') $('fx').innerHTML = '' }, 14000) }
function me() { for (var i = 0; V && i < V.players.length; i++) if (V.players[i].id == V.me) return V.players[i]; return null }

function draw() {
  if (ask) return drawAsk()
  if (!V && !W) { frame('wait', '<div class="rdy"><div class="spin"></div></div>'); return }
  if (W) return drawWho()
  if (board) (({ LOBBY: lobby, OVER: over })[V.step] || game)(); else phone()
}

function drawAsk() {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>')
  put('pg', '<div class="mid" style="margin:2em 0 1.500em">' + LOGO + '<p class="dim" style="margin-top:.5em">Sorular büyük ekranda, cevaplar telefonda</p></div>' + (N.canScan() ? btn('scan', 'Televizyondaki oyuna katıl', 'p w') + '<p class="dim sm mid" style="margin-top:.6em">Televizyonda Çok Bilmiş açıkken çıkan QR kodu okutursun.</p>' : '') + btn('host', 'Soruları bu cihaz göstersin', 'w') + '<p class="dim sm mid" style="margin-top:.6em">Televizyon yoksa bu ekran ortada durur, ötekiler QR ile katılır.</p>' + btn('exit', 'Oyun seçimi', 's w'))
}

function drawWho() {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>')
  var h = '<div class="mid" style="margin:1.200em 0">' + LOGO + '</div><div class="card" style="padding:1.200em"><h2 style="margin-bottom:.6em">Adın ne?</h2><input class="inp" id="nm" data-k="nm" maxlength="14" autocomplete="off" value="' + esc(form.name) + '" placeholder="Adını yaz">' + btn('join', 'Oyuna katıl', 'p w') + '</div>'
  if (W.gone.length) { h += '<h3 class="dim" style="margin:1.300em 0 .2em">Bağlantın koptuysa adını seç</h3>'; for (var i = 0; i < W.gone.length; i++) h += '<button class="btn w f" style="text-align:left" data-a="claim" data-v="' + W.gone[i].id + '">' + av(W.gone[i]) + ' &nbsp;' + esc(W.gone[i].name) + '</button>' }
  put('pg', h)
}

// Büyük ekran
function lobby() {
  var i, t = '', p = '', n = V.players.length
  frame('lob', '<div class="lob"><div class="l" id="ll"></div><div class="r" id="lr"></div></div>')
  for (i = 0; i < 6; i++) t += '<div class="tp"><button class="f k' + i + (V.topics.indexOf(i) >= 0 ? ' on' : '') + '" data-a="topic" data-v="' + i + '" data-k="tp' + i + '"><span class="fb">' + icon(i) + '<span><b>' + esc(V.names[i]) + '</b><small>' + (V.counts ? dots(V.counts[i]) + ' soru' : '') + '</small></span></span></button></div>'
  var seg = ''; [10, 15, 20, 30].forEach(function (x) { seg += '<button class="f' + (V.total == x ? ' on' : '') + '" data-a="total" data-v="' + x + '" data-k="n' + x + '">' + x + '</button>' })
  put('ll', LOGO + '<p class="dim" style="font-size:1.150em;margin-top:.4em">Doğruyu ilk bilen en çok puanı alır.</p><h3>Konular</h3><div class="tps">' + t + '</div><div class="row" style="margin-top:1em"><h3 style="margin:0 1em 0 0">Soru sayısı</h3><div class="seg">' + seg + '</div></div><div style="margin-top:1.500em">' + btn('start', n ? 'Oyunu başlat' : 'Oyuncu bekleniyor', n ? 'p' : '', V.failed ? 'disabled' : '') + ' &nbsp;' + (N ? btn('exit', 'Oyun seçimi', '') : '') + '</div>')
  for (i = 0; i < n; i++) p += '<span class="pp' + (V.players[i].on ? '' : ' off') + '">' + av(V.players[i]) + esc(V.players[i].name) + '</span>'
  put('lr', (V.url ? QR.svg(V.url) + '<p style="margin-top:.7em;font-weight:700">Telefonunla okut, katıl</p><p class="gold" style="font-weight:700">' + esc(V.url.replace(/^http:\/\/|\/$/g, '')) + '</p>' : '<div class="card" style="padding:1.500em">Televizyon ev ağına bağlı değil. Wi-Fi ya da kabloyu bağla.</div>') + '<div class="ppl">' + p + '</div>'); $('lr').className = 'r' + (n > 8 ? ' many' : '')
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
  put('hd', av(p) + '<b class="grow cut" style="font-size:1.150em">' + esc(p.name) + '</b>' + (lob ? '' : '<span class="dim" style="margin-right:.8em">' + p.rank + '. sıra</span><b class="gold" style="font-size:1.200em">' + dots(p.score) + '</b>'))
  $('bar').style.visibility = v.step == 'ASK' ? 'visible' : 'hidden'
  if (lob || v.step == 'READY') b = '<div class="res">' + (lob ? '<h1>Hazırsın!</h1><p class="dim" style="margin:.6em 0 1em">Sorular büyük ekranda çıkacak, buradan cevaplayacaksın.</p>' + (boss ? btn('start', 'Oyunu başlat', 'p w') : '<p>Oyunun başlaması bekleniyor</p>') + btn('leave', 'Ayrıl', 's') : '<h1>Soru ' + v.no + '</h1><p style="margin-top:.8em">' + pill(v.topic) + '</p>') + '</div>'
  else if (v.step == 'ASK') {
    var sel = v.mine >= 0 ? v.mine : busyPick; b = '<div class="q' + (v.q.length > 110 ? ' l' : '') + '">' + esc(v.q) + '</div><div class="two">'
    for (i = 0; i < 4; i++) b += '<button class="pk f a' + i + (sel < 0 ? '' : sel == i ? ' sel' : ' no') + '" data-a="pick" data-v="' + i + '"' + (sel < 0 ? '' : ' disabled') + '><span class="fb"><span class="h">' + AB.charAt(i) + '</span><span class="grow">' + esc(v.c[i]) + '</span></span></button>'
    b += '</div><p class="mid dim sm" style="margin-top:.7em">' + (v.paused ? 'Oyun durdu' : sel < 0 ? 'Hızlı olan daha çok puan alır' : 'Cevabın alındı, ötekiler bekleniyor') + '</p>'
  } else if (v.step == 'SHOW') {
    var ok = v.mine == v.a; b = '<div class="res">' + mark(ok) + '<h1>' + (ok ? 'Doğru!' : v.mine < 0 ? 'Süre bitti' : 'Yanlış') + '</h1>' + (ok ? '<div class="pt">+' + p.gain + '</div>' : '<p style="margin-top:.6em">Doğru cevap: <b>' + esc(v.c[v.a]) + '</b></p>') + '</div>' + (boss ? '<div class="row"><div class="grow">' + btn('bad', 'Soru hatalı', 's w bad') + '</div><div style="width:.6em"></div><div class="grow">' + btn('next', v.no < v.total ? 'Sıradaki soru' : 'Sonuçlar', 's w p') + '</div></div>' : '')
  } else b = '<div class="res">' + (p.rank < 4 ? medal(p.rank - 1).replace('md', 'mk') : '') + '<h1>' + (p.rank == 1 ? 'Kazandın!' : p.rank + '. oldun') + '</h1><div class="pt">' + dots(p.score) + ' puan</div><p class="dim" style="margin:.6em 0 1em">' + v.no + ' soruda ' + p.right + ' doğru</p>' + (boss ? btn('again', 'Yeni oyun', 'p w') : '') + btn('leave', 'Ayrıl', 's') + '</div>'
  put('bd', b); time()
}

// Süre
function time() {
  if (!V || V.step != 'ASK' && V.step != 'SHOW') return
  var l = V.step == 'SHOW' ? 0 : Math.max(0, frozen >= 0 ? frozen : endAt - Date.now()), f = l / V.dur, s = Math.ceil(l / 1000), hot = V.step == 'ASK' && s <= 5
  if ($('arc')) { $('ring').className = 'ring' + (hot ? ' hot' : ''); $('ring').style.visibility = V.step == 'SHOW' ? 'hidden' : 'visible'; $('arc').setAttribute('stroke-dashoffset', 270.200 * (1 - f)); $('arc').setAttribute('stroke', hot ? '#FF6B7C' : '#FFCB47'); $('sec').textContent = s }
  if ($('fill')) { $('fill').style.width = f * 100 + '%'; $('bar').className = 'bar' + (hot ? ' hot' : '') }
  if (hot && s != tickS && s > 0 && frozen < 0) { tickS = s; if (board) SND.tick() }
}
setInterval(time, 100)

// Düğmeler
/** Pencere açıkken süre durur; vazgeçilince sürer. Yetkisi olmayan telefonun isteğini sunucu yok sayar. */
var heldBy = false
function openSheet(t, x, l) { sheet = l; if (V && !V.held) { heldBy = true; send({ t: 'hold', on: true }) } $('sheet').innerHTML = '<div class="bx"><h2>' + t + '</h2><p class="dim" style="margin-top:.5em">' + x + '</p>' + l + '</div>'; $('sheet').className = 'on'; focusMain() }
function closeSheet() { sheet = null; $('sheet').className = ''; $('sheet').innerHTML = ''; focusMain() }
function home() { location.href = N ? N.home() : '/' }
var ACT = {
  scan: function () { N.scan() }, host: function () { ask = false; board = true; size(); connect(); draw() }, exit: function () { if (N) N.exit() },
  join: function () { form.name = $('nm').value.trim(); if (!form.name) { $('nm').focus(); return toast('Adını yaz') } store.set('name', form.name); ctx(); send({ t: 'join', name: form.name }) }, claim: function (v) { send({ t: 'claim', id: +v }) },
  topic: function (v) { send({ t: 'set', topic: +v }) }, total: function (v) { send({ t: 'set', total: +v }) }, start: function () { send({ t: 'start' }) }, next: function () { send({ t: 'next' }) }, again: function () { send({ t: 'again' }) }, leave: function () { send({ t: 'leave' }) },
  hold: function () { send({ t: 'hold', on: !V.held }) }, bad: function () { openSheet('Soru çıkarılsın mı?', 'Bu soru bir daha çıkmaz. Verilen puan geri alınır, yerine yeni soru gelir.', btn('badok', 'Soruyu çıkar', 'p') + btn('shut', 'Vazgeç', '')) }, badok: function () { heldBy = false; closeSheet(); send({ t: 'bad' }) }, shut: function () { if (heldBy) send({ t: 'hold', on: false }); heldBy = false; closeSheet() },
  pick: function (v) { if (V.mine >= 0 || busyPick >= 0) return; busyPick = +v; SND.lock(); send({ t: 'pick', c: +v, no: V.no }); draw() },
  finish: function () { heldBy = false; closeSheet(); send({ t: 'finish' }) }, quit: function () { closeSheet(); if (board && LOCAL && N && TV) N.exit(); else home() }
}
document.addEventListener('click', function (e) { var b = e.target; while (b && b !== document && !(b.getAttribute && b.getAttribute('data-a'))) b = b.parentNode; if (!b || b === document || b.disabled) return; ctx(); if ($('nm')) form.name = $('nm').value; ACT[b.getAttribute('data-a')](b.getAttribute('data-v')) })
document.addEventListener('input', function (e) { if (e.target.id == 'nm') form.name = e.target.value })

// Kumanda
function spots() { var r = sheet ? $('sheet') : $('app'), l = r.querySelectorAll('.f'), o = []; for (var i = 0; i < l.length; i++) if (!l[i].disabled && l[i].offsetParent) o.push(l[i]); return o }
function focusMain() { if (TV) setTimeout(function () { var l = spots(), b = null, i; for (i = 0; i < l.length; i++) if (/ p\b/.test(l[i].className)) b = l[i]; if (!b) for (i = 0; i < l.length; i++) if (l[i].getAttribute('data-a') == 'hold') b = l[i]; b = b || l[0]; if (b) b.focus() }, 30) }
document.addEventListener('keydown', function (e) {
  var d = { 37: [-1, 0], 39: [1, 0], 38: [0, -1], 40: [0, 1] }[e.keyCode]
  if (e.keyCode == 13 && e.target.id == 'nm') { e.preventDefault(); return ACT.join() }
  if (!d || e.target.tagName == 'INPUT' && d[0]) return
  var l = spots(), f = document.activeElement, best = null, bs = 1e9; if (!l.length) return; e.preventDefault(); if (l.indexOf(f) < 0) return focusMain()
  var a = f.getBoundingClientRect(), ax = (a.left + a.right) / 2, ay = (a.top + a.bottom) / 2
  l.forEach(function (n) { if (n === f) return; var r = n.getBoundingClientRect(), x = (r.left + r.right) / 2 - ax, y = (r.top + r.bottom) / 2 - ay, m = x * d[0] + y * d[1], s = d[0] ? Math.max(0, Math.abs(y) - a.height / 3) : Math.max(0, Math.abs(x) - a.width / 3); if (m < 8) return; var c = m + s * 2.500; if (c < bs) { bs = c; best = n } })
  if (best) best.focus()
})
window.appBack = function () {
  if (sheet) { ACT.shut(); return true }
  if (ask) return false
  if (board && (!V || V.step == 'LOBBY')) { if (TV) return false; home(); return true }
  openSheet('Çıkmak istiyor musunuz?', board ? (V.step == 'OVER' ? 'Sonuçlar kapanır.' : 'Oyun kaldığı yerde durur, geri dönünce aynı sorudan sürer.') : 'Puanın durur, istediğin zaman aynı yerine dönebilirsin.', btn('shut', 'Hayır, kal', 'p') + btn('quit', 'Evet, çık', '') + (board && V.step != 'OVER' ? btn('finish', 'Oyunu bitir, kürsüyü göster', '') : '')); return true
}
window.scanned = function (t) { var m = /^http:\/\/((?:\d+\.){3}\d+:\d+)\/$/.exec(t); if (!m) return toast('Bu bir Çok Bilmiş kodu değil'); location.href = t }
size(); draw(); if (!ask) connect()
})()
