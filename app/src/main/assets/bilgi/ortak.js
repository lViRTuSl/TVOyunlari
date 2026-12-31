// Telefon ve televizyonla oynanan oyunların ortak sayfa parçaları: kimlik, bağlantı, ses, çizim ve kumanda.
// Android 5'in tarayıcısı da açsın diye eski JavaScript diliyle (ES5) yazılır. Oyun sayfası önce App'i tanımlar, sonra
// App.view (sunucudan gelen durum), draw() ve appBack() işlevlerini verir; düğmeleri App.act'e ekler. V son durumdur.
var V = null, W = null
function $(id) { return document.getElementById(id) }
function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return '&#' + c.charCodeAt(0) + ';' }) }
/** [guest]: başka evden, aktarma sunucusu üzerinden bağlı sayfa; yalnız oynar ya da izler. */
var guest = !!(window.Sohbet && Sohbet.guest)
var N = window.Native || null, SEARCH = location.search, LOCAL = !guest && location.hostname == '127.0.0.1', TV = N ? N.kind() == 'tv' : /[?&]tv=1/.test(SEARCH)
var store = { get: function (k) { try { return localStorage.getItem(App.key + '.' + k) } catch (e) { return null } }, set: function (k, v) { try { localStorage.setItem(App.key + '.' + k, v) } catch (e) { } } }
function newDev() { var s = ''; while (s.length < 32) s += 'abcdef0123456789'.charAt(Math.floor(Math.random() * 16)); return s }
var ck = /mpdev=([0-9a-zA-Z]+)/.exec(document.cookie), fromUrl = /[?&]d=([0-9a-zA-Z]{16,64})/.exec(SEARCH), dev = N ? N.dev() : fromUrl ? fromUrl[1] : store.get('dev') || (ck ? ck[1] : newDev()); store.set('dev', dev)
/** Ortak ekran mı? Televizyonda hep öyle. Oyunu kuran telefon ise oynar ([own]), isterse o da yalnız masa olur. */
var board = /[?&]r=board/.test(SEARCH) || !!(LOCAL && N && (TV || App.nohost)), own = !board && (/[?&]r=own/.test(SEARCH) || !!(LOCAL && N))
/** [auto]: adı ve avatarı bilinen oyuncu uygulamada yeniden sorulmadan masaya oturur. */
var form = { name: Davet.prof.name }, sheet = null, auto = !!N
if (fromUrl && window.history && history.replaceState) history.replaceState(null, '', location.href.replace(/([?&])d=[0-9a-zA-Z]+&?/, '$1').replace(/[?&]$/, ''))

// Ses: tarayıcıda üretilir
var ac = null
function ctx() { if (!ac) { var A = window.AudioContext || window.webkitAudioContext; if (A) ac = new A() } if (ac && ac.resume && ac.state != 'running') { var p = ac.resume(); if (p && p['catch']) p['catch'](function () { }) } return ac }
function tone(f, t, d, v, type) { try { if (!ctx() || ac.state && ac.state != 'running') return; var a = ac.currentTime + t, o = ac.createOscillator(), g = ac.createGain(); o.type = type || 'triangle'; o.frequency.value = f; g.gain.setValueAtTime(.0001, a); g.gain.exponentialRampToValueAtTime(v || .15, a + .012); g.gain.exponentialRampToValueAtTime(.0001, a + d); o.connect(g); g.connect(ac.destination); o.start(a); o.stop(a + d + .03) } catch (e) { } }
function tune(l, step, d, v, type) { for (var i = 0; i < l.length; i++) tone(l[i], i * step, d, v, type) }
/** Kayıtlı sesler (ses/*.mp3). Yüklenmemişse false döner, çağıran kendi sesini çalar. */
var smp = {}
function load(l) { var i = 0; (function next() { var n = l[i++]; if (!n) return; if (smp[n] != null || !ctx()) return next(); smp[n] = 0; var x = new XMLHttpRequest(); x.open('GET', 'ses/' + n + '.mp3'); x.responseType = 'arraybuffer'; x.onload = function () { if (x.status == 200) try { ac.decodeAudioData(x.response, function (b) { smp[n] = b }, function () { }) } catch (e) { } next() }; x.onerror = next; x.send() })() }
function sample(n, v, at) { try { if (!smp[n] || !ctx() || ac.state && ac.state != 'running') return false; var s = ac.createBufferSource(), g = ac.createGain(); s.buffer = smp[n]; g.gain.value = v || 1; s.connect(g); g.connect(ac.destination); s.start(ac.currentTime + (at || 0)); return true } catch (e) { return false } }
function buzz() { try { if (N) N.buzz(); else if (navigator.vibrate) navigator.vibrate(80) } catch (e) { } }

// Bağlantı
var ws = null, wsOk = false, tries = 0, heard = 0, retry = 0
function send(m) { if (ws && ws.readyState == 1) ws.send(JSON.stringify(m)) }
function connect() {
  if (ws) { ws.onclose = ws.onmessage = null; try { ws.close() } catch (e) { } }
  var w = ws = new WebSocket(window.Sohbet ? Sohbet.ws : 'ws://' + location.host + '/ws'); wsOk = false; heard = Date.now()
  w.onopen = function () { send({ t: 'hello', board: board, host: own, dev: dev, pin: Davet.pin }) }
  w.onmessage = function (e) { heard = Date.now(); if (!wsOk) { wsOk = true; tries = 0; net() } var m = JSON.parse(e.data); if (m.t == 'wait' || m.t == 'pin' || m.t == 'no') { V = null; W = W || { gone: [] } } if (Davet.msg(m)) return; if (m.t == 'view') { var was = V && V.step; if (guest && !/^https/.test(m.url || '')) m.url = Sohbet.link(); App.view(m); Davet.fresh(); if (window.Sohbet) Sohbet.draw(); if (own && was != m.step && (was == 'LOBBY' || m.step == 'LOBBY')) { size(); draw() } } else if (m.t == 'who') { if (m.left) { auto = false; Davet.close(); if (own) { toast(m.err); return role(false) } } W = m; V = null; if (m.err && !m.left) toast(m.err); if (auto && !board && !m.err && !m.gone.length && form.name && Davet.prof.av >= 0) { auto = false; return App.act.join() } auto = false; draw() } else if (m.t == 'err' || m.t == 'note') toast(m.x); else if (window.Sohbet && m.t == 'chat') Sohbet.msg(m); else if (guest && m.t == 'closed') { ws.onclose = null; ws = null; wsOk = false; Sohbet.ended() } else if (App.msg) App.msg(m) }
  w.onclose = function () { if (w === ws) lost() }
}
function lost() { if (window.Sohbet && Sohbet.over) return; wsOk = false; tries++; clearTimeout(retry); if (tries > 1) net(); if (!LOCAL) Davet.lost(tries); retry = setTimeout(connect, Math.min(400 * tries, 2000)) }
setInterval(function () { if (wsOk && Date.now() - heard > (guest ? 16000 : 9500) && ws) { ws.onclose = null; ws.close(); lost() } }, 1000)
function wake() { if (document.hidden || window.Sohbet && Sohbet.over) return; if (!ws || ws.readyState > 1 || Date.now() - heard > 5000) { clearTimeout(retry); tries = 0; connect() } }
document.addEventListener('visibilitychange', wake); window.addEventListener('pageshow', wake); window.addEventListener('online', wake)
function net() { var on = !wsOk && tries > 1; $('net').className = on ? 'on' : ''; if (on) $('net').innerHTML = '<div class="bx"><div class="spin"></div><h2>Bağlantı aranıyor</h2><p class="dim" style="margin-top:.5em">' + (guest ? 'Oyunu kuran evin bağlantısı bekleniyor. ' : '') + App.safe + (tries > 5 && !board && !guest ? ' Televizyonda oyun açık mı ve telefon aynı ağda mı, bak.' : '') + '</p>' + (guest && tries > 3 ? '<button class="btn f p" style="margin-top:1em" data-a="exit">Çık</button>' : '') + '</div>'; if (on && guest && tries > 3) focusMain() }
function toast(x) { var d = document.createElement('div'); d.className = 'toast'; d.textContent = x; $('toasts').appendChild(d); setTimeout(function () { $('toasts').removeChild(d) }, 3500) }

// Çizimler
function hue(i) { return 'hsl(' + Math.round(i * 137.500 % 360) + ',' + (i % 2 ? 62 : 74) + '%,' + (i % 3 == 1 ? 46 : 54) + '%)' }
var ROBOT = '<svg viewBox="0 0 24 24"><g fill="#fff"><rect x="3" y="7" width="18" height="13" rx="4"/><rect x="11" y="2" width="2" height="5"/><circle cx="12" cy="2.500" r="2"/></g><circle cx="8.500" cy="13" r="2" fill="#4A6184"/><circle cx="15.500" cy="13" r="2" fill="#4A6184"/></svg>'
/** Oyuncunun yuvarlağı: baş harfi, bilgisayarsa kendi renginde robot. */
function av(p) { return !p.bot && Davet.pic(p) ? '<span class="av avv" style="background:' + hue(p.color) + '">' + Davet.pic(p) + '</span>' : p.bot ? '<span class="av rbt" style="background:' + hue(p.color) + '">' + ROBOT + '</span>' : '<span class="av" style="background:' + hue(p.color) + '">' + esc(p.name.charAt(0).toLocaleUpperCase('tr')) + '</span>' }
function dots(n) { return String(n).replace(/\B(?=(\d{3})+$)/g, '.') }
function btn(a, t, c, d) { return '<button class="btn f ' + (c || '') + '" data-a="' + a + '" data-k="' + a + '" ' + (d || '') + '>' + t + '</button>' }
function medal(i) { var c = [['#FFD65A', '#C98A0C'], ['#E4EAF3', '#8492A8'], ['#F0B07C', '#9C5524']][i]; return '<svg class="md" viewBox="0 0 24 24"><path d="M7 1h4l2 7H9zM17 1h-4l-2 7h4z" fill="' + ['#E8456B', '#2F7DE8', '#17996B'][i] + '"/><circle cx="12" cy="15" r="7.500" fill="' + c[1] + '"/><circle cx="12" cy="15" r="6" fill="' + c[0] + '"/><text x="12" y="18" text-anchor="middle" font-size="8.500" font-weight="700" fill="#3A2300" font-family="Fredoka">' + (i + 1) + '</text></svg>' }

/** Yalnız değişen parça yazılır: canlandırmalar baştan başlamaz, kumandanın durduğu düğme yerinde kalır. */
var memo = {}
function put(id, html) {
  var el = $(id); if (!el || memo[id] && memo[id].el === el && memo[id].html === html) return
  var f = document.activeElement, k = f && el.contains(f) ? f.getAttribute('data-k') : null, inp = f && f.tagName == 'INPUT' && el.contains(f)
  el.innerHTML = html; memo[id] = { el: el, html: html }
  if (k) { var n = el.querySelector('[data-k="' + k + '"]'); if (n) { n.focus(); if (inp) n.selectionStart = n.selectionEnd = n.value.length } }
}
function frame(kind, html) { var a = $('app'); if (a.getAttribute('data-f') != kind) { a.setAttribute('data-f', kind); memo = {}; a.innerHTML = html; return true } }
/** Ekranın eni ve boyu. innerWidth telefon dönerken taşan içerikle birlikte büyüyebilir. */
function vw() { return document.documentElement.clientWidth || window.innerWidth }
function vh() { return document.documentElement.clientHeight || window.innerHeight }
function size() {
  var w = vw(), h = vh(), wide = w > h * 1.120, c = document.documentElement
  c.className = (TV ? 'tv ' : '') + (wide ? 'wide' : 'nar'); var ob = board || App.tab || own && (!V || V.step == 'LOBBY'); if (!ob && !wide) c.className = c.className.replace('nar', 'dik')
  // Telefon masa olunca (sml) kurulum yazıları telefon boyunda durur, masa ekranı kendi ölçüsünü verebilir
  var m = Math.min(w, h), sml = ob && !TV && m < 600, f = sml && (!V || V.step == 'LOBBY') ? Math.max(13, Math.min(18, m / 25)) : sml && App.fs ? App.fs(w, h, wide) : 0; if (sml) c.className += ' sml'
  c.style.fontSize = document.body.style.fontSize = (f || (board && wide ? Math.min(h / 40, w / 68) : Math.max(14, Math.min(22, Math.min(w, h) / (wide ? 21 : 23))))) + 'px'
}
function small() { return document.documentElement.className.indexOf('sml') >= 0 }
/** Telefonda kurulum: başlık, QR ve ayarlar kayar, başlatma düğmesi altta hep görünür. */
function smallLobby(head, side, main, foot) { frame('lobs', '<div class="lobs"><div id="sc"><div id="lh" class="row"></div><div id="lr"></div><div id="ll"></div></div><div id="lg"></div></div>'); put('lh', head); put('lr', side); put('ll', main); put('lg', foot) }
window.addEventListener('resize', function () { size(); if (window.draw) draw() })
function confetti() { if (N && N.weak && N.weak()) return; var h = ''; for (var i = 0; i < 46; i++) h += '<i style="left:' + Math.random() * 100 + '%;background:' + hue(i) + ';-webkit-animation-delay:' + -Math.random() * 4 + 's;animation-delay:' + -Math.random() * 4 + 's"></i>'; $('fx').innerHTML = h; setTimeout(function () { if (V && V.step == 'OVER') $('fx').innerHTML = '' }, 14000) }
function me() { for (var i = 0; V && i < V.players.length; i++) if (V.players[i].id == V.me) return V.players[i]; return null }

/** Adın yuvarlağı menüyü de açar: davet, masadakiler, masadan kalkma. */
function face(p) { return own || V && V.mt ? '<button class="mnb" data-a="menu" aria-label="Menü">' + av(p) + '<i></i></button>' : av(p) }
/** Oyunu yürüten telefon masa mı olacak, oyuncu mu? */
function roles() { return LOCAL && !TV && !App.nohost && (board || own) }
function role(p) { if (p == own) return; if (own && V && V.step == 'LOBBY') send({ t: 'leave' }); auto = p; own = p; board = !p; App.tab = false; V = W = null; if (sheet) closeSheet(); size(); connect(); draw() }
/** Bekleme ekranının davet köşesi: QR, kod, paylaşma, şifre; altında bu telefonun işi. */
function invite() { return Davet.side(own && me()) + (roles() ? '<div class="seg rls"><button class="f' + (own ? ' on' : '') + '" data-a="own" data-k="own">Ben de oynuyorum</button><button class="f' + (own ? '' : ' on') + '" data-a="host" data-k="host">Yalnız masa</button></div>' : '') }
function botRow(t) { return V.botMax == null ? '' : Davet.bots(V.bots || 0, V.botMax, t) }
/** Hazır bekleyen oyuncunun telefonunda: adı, avatarı ve davet. */
function ready(p) { return '<div>' + Davet.meRow(p) + '</div>' + btn('invite', 'Arkadaşını çağır', 'w') + '<div style="height:.7em"></div>' }
/** Adını yazma ekranı; [extra] oyunun kendi sorusu. Kapıdayken bekleme, şifre ya da ret ekranı. */
function drawWho(extra) {
  frame('page', '<div class="page"><div class="in" id="pg"></div></div>'); if (Davet.W) return put('pg', Davet.gate(App.logo))
  var i, h = '<div class="mid" style="margin:1.200em 0">' + App.logo + '</div><div class="card" style="padding:1.200em"><h2 style="margin-bottom:.6em">Adın ne?</h2><input class="inp f" id="nm" data-k="nm" maxlength="14" autocomplete="off" value="' + esc(form.name) + '" placeholder="Adını yaz">' + Davet.grid() + (typeof extra == 'string' ? extra : '') + btn('join', own ? 'Masaya otur' : 'Oyuna katıl', 'p w') + '</div>'
  if (W.left) return put('pg', '<div class="mid dvg">' + App.logo + '</div><div class="card dvc"><h2>' + esc(W.err) + '</h2><p class="dvs">' + (App.norobot ? 'Oyun sensiz sürüyor.' : 'Yerine robot oynuyor.') + ' Dönmek istersen kuran seni yeniden alır.</p>' + btn('join', 'Yeniden katıl', 'p w') + '</div>' + (N || guest ? btn('dexit', 'Çık', 's w') : ''))
  if (W.gone.length) { h += '<h3 class="dim" style="margin:1.300em 0 .2em">Bağlantın koptuysa adını seç</h3>'; for (i = 0; i < W.gone.length; i++) h += '<button class="btn w f" style="text-align:left" data-a="claim" data-v="' + W.gone[i].id + '">' + av(W.gone[i]) + ' &nbsp;' + esc(W.gone[i].name) + '</button>' }
  put('pg', h + (own ? btn('host', 'Oynamayacağım, yalnız masa olsun', 's w') : Davet.app()))
}
/** Masadakiler penceresinin bilgisi. */
function folk() {
  if (!V || !V.mt) return null; var l = [], i, p = me(), n = 0, free = false
  for (i = 0; i < V.players.length; i++) { var x = V.players[i], w = x.at != null && x.at < 0; if (!x.bot && !w) n++; if (x.bot) free = true; l.push({ id: x.id, name: x.name, av: x.av, bot: x.bot, on: x.on, wait: w }) }
  return { l: l, me: V.me, boss: !guest && (board || V.boss === V.me && V.me != null), up: !!p && !(p.at != null && p.at < 0) && n > 1, free: free, robot: !App.norobot }
}
/** Oyun sürerken menüye eklenen düğmeler. */
function masaBtn() { var f = folk(); return f ? btn('folk', 'Masadakiler', '') + (f.up ? btn('rise', 'Masadan kalk', '') : '') + (board && roles() && f.free ? btn('own', 'Ben de oynayayım', '') : '') : '' }
Davet.host = { title: App.title, folk: folk, dev: dev, send: send, connect: connect, me: me, draw: function () { if (window.draw && (V || W)) draw() }, lan: function () { return V && V.url }, board: function () { return board }, tone: function () { tune([784, 1047], .12, .25, .2) } }
App.hi = App.hi || function (m) { return m }

// Düğmeler
/** Pencere açıkken süre durur; vazgeçilince sürer. Yetkisi olmayan telefonun isteğini sunucu yok sayar. */
var heldBy = false
function openSheet(t, x, l) { sheet = l; if (V && !V.held) { heldBy = true; send({ t: 'hold', on: true }) } $('sheet').innerHTML = '<div class="bx"><h2>' + t + '</h2><p class="dim" style="margin-top:.5em">' + x + '</p>' + l + '</div>'; $('sheet').className = 'on'; focusMain() }
function closeSheet() { sheet = null; $('sheet').className = ''; $('sheet').innerHTML = ''; focusMain() }
function home() { if (guest) Sohbet.exit(); else if (N) N.exit(); else if (!board && !own) toast('Sekmeyi kapatabilirsin, yerin durur'); else location.href = '/' }
App.act = {
  own: function () { role(true) }, host: function () { role(false) }, menu: function () { window.appBack() },
  invite: function () { if (sheet) App.act.shut(); Davet.invite() }, folk: function () { if (sheet) App.act.shut(); Davet.table() }, rise: function () { if (sheet) App.act.shut(); Davet.rise() }, exit: function () { if (guest) Sohbet.exit(); else if (N) N.exit() },
  join: function () { if ($('nm')) form.name = $('nm').value.trim(); if (!form.name) { $('nm').focus(); return toast('Adını yaz') } Davet.save(form.name, Davet.avNow()); ctx(); Davet.join(App.hi({ t: 'join', name: form.name, av: Davet.prof.av })) }, claim: function (v) { Davet.join({ t: 'claim', id: +v }) },
  start: function () { send({ t: 'start' }) }, next: function () { send({ t: 'next' }) }, again: function () { send({ t: 'again' }) }, leave: function () { send({ t: 'leave' }) }, hold: function () { send({ t: 'hold', on: !V.held }) },
  shut: function () { if (heldBy) send({ t: 'hold', on: false }); heldBy = false; closeSheet() },
  finish: function () { heldBy = false; closeSheet(); send({ t: 'finish' }) }, quit: function () { closeSheet(); home() }
}
for (var da in Davet.acts) App.act[da] = Davet.acts[da]
document.addEventListener('click', function (e) { var b = e.target; while (b && b !== document && !(b.getAttribute && b.getAttribute('data-a'))) b = b.parentNode; if (!b || b === document || b.disabled) return; ctx(); if ($('nm')) form.name = $('nm').value; App.act[b.getAttribute('data-a')](b.getAttribute('data-v')) })
document.addEventListener('input', function (e) { if (e.target.id == 'nm') form.name = e.target.value })

// Kumanda. App.rows açıksa önce aynı sıradaki (yukarı ve aşağıda aynı sütundaki) düğmeye gidilir
function spots() { var top = Davet.top(), r = top ? top : sheet ? $('sheet') : guest && $('net').className ? $('net') : $('app'), l = r.querySelectorAll('.f'), o = []; for (var i = 0; i < l.length; i++) if (!l[i].disabled && l[i].offsetParent && !(guest && board && V && !top && !sheet && l[i].getAttribute('data-a') != 'exit')) o.push(l[i]); return o }
function focusMain() { if (TV) setTimeout(function () { var l = spots(), b = null, i; for (i = 0; i < l.length; i++) if (/ p\b/.test(l[i].className)) b = l[i]; if (!b) for (i = 0; i < l.length; i++) if (l[i].getAttribute('data-a') == 'hold') b = l[i]; b = b || l[0]; if (b) b.focus() }, 30) }
document.addEventListener('keydown', function (e) {
  var d = { 37: [-1, 0], 39: [1, 0], 38: [0, -1], 40: [0, 1] }[e.keyCode]
  if (e.keyCode == 13 && (e.target.id == 'nm' || e.target.id == 'dnm')) { e.preventDefault(); return App.act[e.target.id == 'nm' ? 'join' : 'dsave']() }
  // Kumandada seçili düğme yoksa Tamam önce seçer
  if (TV && e.keyCode == 13 && spots().indexOf(document.activeElement) < 0 && e.target.tagName != 'INPUT') { e.preventDefault(); return focusMain() }
  if (!d || e.target.tagName == 'INPUT' && d[0]) return
  var l = spots(), f = document.activeElement, best = null, bs = 1e9; if (!l.length) return; e.preventDefault(); if (l.indexOf(f) < 0) return focusMain()
  var a = f.getBoundingClientRect(), ax = (a.left + a.right) / 2, ay = (a.top + a.bottom) / 2
  l.forEach(function (n) { if (n === f) return; var r = n.getBoundingClientRect(), x = (r.left + r.right) / 2 - ax, y = (r.top + r.bottom) / 2 - ay, m = x * d[0] + y * d[1], s = d[0] ? Math.max(0, Math.abs(y) - a.height / 3) : Math.max(0, Math.abs(x) - a.width / 3); if (m < 8) return; var c = m + s * 2.500; if (App.rows && Math.abs(d[0] ? y : x) > (d[0] ? a.height + r.height : a.width + r.width) / 2) c += 3000; if (c < bs) { bs = c; best = n } })
  if (best) best.focus()
})
window.scanned = function (t) { var m = /^http:\/\/((?:\d+\.){3}\d+:\d+)\/$/.exec(t) || /^https:\/\/[^\/]+\/(k\/\d{6}|oyun\/[a-z-]+\/\?o=[a-z0-9]+&k=[a-z0-9]+.*)$/.exec(t); if (!m) return toast('Bu bir ' + App.title + ' kodu değil'); location.href = t }
