// Online oyun: başka evden bağlanan sayfa, online kartı ve sohbet. Bütün oyunların sayfaları kullanır; Android 5 için ES5 yazılır.
// Oyun sayfası isterse şunları verir: Sohbet.tint(renk no), Sohbet.at() (masadaki boş yer {x,y,w,h} ya da null), Sohbet.turn() (sıra bende mi).
var Sohbet = (function () {
  var q = function (k) { var m = new RegExp('[?&]' + k + '=([^&]*)').exec(location.search); return m ? decodeURIComponent(m[1]) : '' }
  var S = { room: q('o'), key: q('k'), chat: true, on: false, open: false, info: null, tint: null, at: null, turn: null }
  /** Başka evdeki sayfa: oyunu kuran cihaza aktarma sunucusu üzerinden bağlanır. */
  S.guest = !!S.room
  S.ws = (location.protocol == 'https:' ? 'wss://' : 'ws://') + location.host + '/ws' + (S.guest ? '?o=' + S.room + '&k=' + S.key : '')
  /** Bu evdeki öteki telefonların okutacağı adres; parola yeniden sorulmaz. */
  S.link = function (x) { return location.origin + location.pathname + '?o=' + S.room + '&k=' + S.key + (x || '') }
  S.exit = function () { if (window.Native) Native.exit(); else location.href = '/' }
  var ID = function (i) { return document.getElementById(i) }, E = function (s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return '&#' + c.charCodeAt(0) + ';' }) }
  var L = [], unread = 0, born = {}, timer = 0, was = false, sent = 0
  var ICON = '<svg viewBox="0 0 24 24"><path d="M5 3h14a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-7l-5 4.500V17H5a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z" fill="#fff"/><circle cx="7.500" cy="10" r="1.500" fill="#5B2BD9"/><circle cx="12" cy="10" r="1.500" fill="#5B2BD9"/><circle cx="16.500" cy="10" r="1.500" fill="#5B2BD9"/></svg>'
  var FAST = ['Hadi, sıra sende!', 'Güzel hamle 👏', 'Yok artık 😂', 'Eyvah 😱', 'Şansa bak 🍀', 'Bir dakika ☕', 'Tebrikler 🎉']
  function brd() { return typeof role == 'string' ? role == 'board' : typeof board == 'boolean' && board }
  function mine() { return typeof V != 'undefined' && V && V.me != null ? V.me : null }
  function col(m) { return S.tint ? S.tint(m.color) : typeof hue == 'function' ? hue(m.color) : '#5B2BD9' }
  function el(id, cls) { var e = ID(id); if (!e) { e = document.createElement('div'); e.id = id; if (cls) e.className = cls; document.body.appendChild(e) } return e }
  function pop() { if (typeof tone == 'function') { tone(620, 0, .09, .07); tone(880, .07, .12, .06) } }

  S.msg = function (m) {
    if (m.t == 'online') { S.info = m.name ? m : null; S.on = !!m.name; if (!S.on && S.open) S.close(); S.draw(); if (window.draw) draw(); return }
    if (m.all) { var old = L.length ? L[L.length - 1].n : 0; L = m.l; if (old) for (var i = 0; i < L.length; i++) if (L[i].n > old) unread++ } else for (i = 0; i < m.l.length; i++) {
      var x = m.l[i]; L.push(x); born[x.n] = Date.now(); if (L.length > 60) L.shift()
      var seen = S.line && !brd() && S.line('<i class="sohk">' + ICON + '</i><b>' + (x.id === mine() ? 'Sen' : E(x.name)) + '</b> ' + E(x.x))
      if (x.id !== mine() && !S.open) { unread++; if (!brd()) pop(); if (!seen) peek(x) }
    }
    S.draw()
  }
  /** Masada yer yoksa kısa balon. */
  function peek(m) { if (S.at && S.at()) return; var p = el('sohp'); p.innerHTML = '<b style="color:' + col(m) + '">' + E(m.name) + '</b> ' + E(m.x); p.className = 'on' + (brd() ? ' tvb' : ''); p.onclick = brd() ? null : tap; clearTimeout(peek.t); peek.t = setTimeout(function () { p.className = '' }, brd() ? 8000 : 5000) }
  function tap(e) { if (e) { e.stopPropagation(); e.preventDefault() } S.show() }

  S.draw = function () {
    var live = S.on && S.chat, b = brd(), can = live && !b && mine() != null, bt = el('sohb')
    bt.className = can && !(S.tab && S.tab()) ? 'on' : ''; bt.innerHTML = can ? ICON + (unread ? '<u>' + (unread > 9 ? '9+' : unread) + '</u>' : '') : ''; bt.onclick = tap
    // Başlıktaki sıra yazısı uzayınca düğme onun soluna çekilir
    var pill = can && (document.querySelector('#hd .tbb') || document.querySelector('#hd .tu')), w = bt.offsetWidth; bt.style.left = bt.style.marginLeft = ''
    if (pill && w) { pill = pill.getBoundingClientRect(); var x = bt.getBoundingClientRect().left; if (pill.top < 60 && x + w + 6 > pill.left) { bt.style.marginLeft = 0; bt.style.left = Math.max(0, pill.left - w - 6) + 'px' } }
    if (window.onChat) onChat(can, unread)
    // Masanın ortasındaki boşluk: sığdığı kadar son mesaj, küçük yazıyla
    var f = el('sohm'), r = live && !S.open && S.at ? S.at() : null, h = '', i, n = 0, now = Date.now()
    if (r && r.h > 0) { var fs = r.fs || Math.max(11, Math.min(14, r.w / 24)), max = Math.min(r.max || 3, Math.floor(r.h / (fs * 1.550))); for (i = L.length - 1; i >= 0 && n < max; i--) { if (now - (born[L[i].n] || 0) > 90000) break; h = '<div><b style="color:' + col(L[i]) + '">' + E(L[i].name) + '</b> ' + E(L[i].x) + '</div>' + h; n++ } f.style.cssText = 'left:' + r.x.toFixed(0) + 'px;top:' + (r.y + (r.low ? r.h - n * fs * 1.550 : 0)).toFixed(0) + 'px;width:' + r.w.toFixed(0) + 'px;font-size:' + fs.toFixed(1) + 'px' }
    if (f.innerHTML != h) f.innerHTML = h; f.className = h ? 'on' + (b ? ' tvb' : '') : ''; f.onclick = can ? tap : null
    if (S.open) list()
  }
  function list() {
    var e = ID('sohl'), h = '', i, m, low = e.scrollHeight - e.scrollTop - e.clientHeight < 60
    for (i = 0; i < L.length; i++) { m = L[i]; h += '<div class="' + (m.id === mine() ? 'me' : '') + '">' + (m.id === mine() || i && L[i - 1].id === m.id ? '' : '<b style="color:' + col(m) + '">' + E(m.name) + '</b>') + '<span>' + E(m.x) + '</span></div>' }
    h = h || '<p>Henüz mesaj yok. İlk mesajı sen yaz.</p>'; if (e.innerHTML != h) { e.innerHTML = h } if (low || list.first) { e.scrollTop = 99999; list.first = false } turn()
  }
  function turn() { var t = !!(S.turn && S.turn()), e = ID('soht'); if (e) e.className = t ? 'on' : ''; was = t }
  function say(x) { x = x.replace(/^\s+|\s+$/g, ''); if (!x || Date.now() - sent < 650) return false; sent = Date.now(); send({ t: 'chat', x: x.slice(0, 120) }); list.first = true; return true }

  /** Sohbet sekmesi. Oyun arkada sürer; sıra gelince üstte uyarı çıkar, dokununca masaya dönülür. */
  S.show = function () {
    if (S.open || !S.on || mine() == null) return; S.open = true; unread = 0; var e = el('soh'), i, h = ''; ID('sohp') && (ID('sohp').className = '')
    for (i = 0; i < FAST.length; i++) h += '<button type="button" data-x="' + E(FAST[i]) + '">' + FAST[i] + '</button>'
    e.innerHTML = '<div id="sohh"><button type="button" id="sohx">‹ Masaya dön</button><b>Sohbet</b></div><button type="button" id="soht">Sıra sende, masaya dön</button><div id="sohl"></div><div id="sohf">' + h + '</div><form id="sohw"><input id="sohi" maxlength="120" autocomplete="off" placeholder="Mesaj yaz"><button type="submit">Gönder</button></form>'
    e.className = 'on'; ID('sohx').onclick = ID('soht').onclick = S.close; list.first = true
    ID('sohf').onclick = function (v) { var x = v.target.getAttribute('data-x'); if (x) say(x) }
    ID('sohw').onsubmit = function (v) { v.preventDefault(); if (say(ID('sohi').value)) ID('sohi').value = ''; return false }
    e.onkeydown = function (v) { v.stopPropagation() }; S.draw()
  }
  S.close = function () { S.open = false; var e = ID('soh'); if (e) { e.className = ''; e.innerHTML = '' } S.draw() }

  /** Bekleme ekranındaki kart: kuran evde ad ve parola, uzak evde yalnız ad. */
  S.card = function () {
    var i = S.info; if (!i) return ''
    if (S.guest) return '<div class="onc"><b>' + E(i.name) + '</b><span>Online oyun. Kuran ev başlatacak.</span></div>'
    return '<div class="onc' + (i.on ? '' : ' off') + '"><b>' + E(i.name) + '</b><span>' + (i.on ? 'Online listede. Parola <b>' + E(i.pin) + '</b>' : E(i.err || 'Online sunucuya bağlanılıyor')) + '</span></div>'
  }
  /** Oyunu kuran kapattı. */
  S.ended = function () { clearInterval(timer); S.over = true; var e = el('sohe'); e.className = 'on'; e.innerHTML = '<div><h2>Oyun kapandı</h2><p>Oyunu kuran kişi online oyunu kapattı.</p><button type="button" class="btn f p">Tamam</button></div>'; e.getElementsByTagName('button')[0].onclick = S.exit; e.getElementsByTagName('button')[0].focus() }
  S.start = function () {
    var ab = window.appBack; window.appBack = function () { if (S.open) { S.close(); return true } if (S.over) { S.exit(); return true } return ab ? ab() : false }
    if (S.guest && brd()) document.documentElement.setAttribute('data-izle', '1')
    // Aktarma sunucusu nabzı oyunu uyandırmadan cevaplar
    timer = setInterval(function () { if (S.guest) send({ t: 'p' }) }, 5000); setInterval(function () { if (S.on) S.draw() }, 1000); window.addEventListener('resize', function () { setTimeout(function () { if (S.on) S.draw() }, 120) })
  }
  return S
})()
