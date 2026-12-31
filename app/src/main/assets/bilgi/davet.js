// Oyuna girişin ortak parçaları: ad ve avatar, davet (QR, kod, paylaşma), kuranın onayı, şifre ve bilgisayar sayısı. Bütün oyunların sayfaları
// (MultiPoly de) kullanır; Android 5 için ES5 yazılır. Denetim oyunu yürüten cihazdadır (poly/Door.kt), sayfa yalnız sorar ve gösterir.
// Oyun sayfası Davet.host = { title, send, draw, connect, lan(), board(), me(), tone() } verir, Davet.acts'i kendi düğmelerine ekler.
var Davet = (function () {
  /** On avatar, hepsi bizim çizimimiz: kadın, erkek, prenses, kral, kuş, kedi, köpek, aslan, yıldız, taç. Sıra kayıtlarda kullanılır, değiştirme. */
  var EYE = '<g fill="#2B2140"><circle cx="19" cy="26" r="2"/><circle cx="29" cy="26" r="2"/></g>', BLUSH = '<g fill="#FF8A8A" opacity=".55"><circle cx="15.500" cy="30" r="2.200"/><circle cx="32.500" cy="30" r="2.200"/></g>'
  var SMILE = '<path d="M20 31q4 4 8 0" fill="none" stroke="#8A3B3B" stroke-width="1.800" stroke-linecap="round"/>', NOSE = '<path d="M21.500 29h5l-2.500 2.800z" fill="#3A2430"/><path d="M24 31.500q-3 3.500-6 1M24 31.500q3 3.500 6 1" fill="none" stroke="#3A2430" stroke-width="1.500" stroke-linecap="round"/>'
  var AV = [
    ['Kadın', '<path d="M10 25C9 11 16 6 24 6s15 5 14 19c0 7 1 10 3 13H7c2-3 3-6 3-13z" fill="#6B3A22"/><path d="M9 48c0-8 7-11 15-11s15 3 15 11z" fill="#FF6FA3"/><path d="M20 32h8v7q-4 3-8 0z" fill="#EDB48E"/><ellipse cx="24" cy="26" rx="10" ry="11" fill="#FFD2AE"/><path d="M13.500 25c0-9 6-11 13-12 1 5 5 7 8 8 1-9-4-13-10.500-13S12.500 13 13.500 25z" fill="#7E4629"/>' + EYE + BLUSH + SMILE],
    ['Erkek', '<path d="M8 48c0-8 7-11 16-11s16 3 16 11z" fill="#2F7DE8"/><path d="M20 32h8v7q-4 4-8 0z" fill="#D99B72"/><circle cx="13.500" cy="26" r="2.600" fill="#F0B98F"/><circle cx="34.500" cy="26" r="2.600" fill="#F0B98F"/><path d="M14 22c0-7 4-10 10-10s10 3 10 10v5c0 7-4 11-10 11s-10-4-10-11z" fill="#F6C7A0"/><path d="M12.500 23C10 11 17 6 25 6c8 0 12 6 10.500 17-1-5-3-7-5-7.500-5 1.500-10 1.500-13 .5-2 1-4 3-5 7z" fill="#2E2430"/><path d="M17 22.500h4M27 22.500h4" stroke="#2E2430" stroke-width="1.600" stroke-linecap="round"/>' + EYE + SMILE],
    ['Prenses', '<path d="M9 27C8 14 15 9 24 9s16 5 15 18c0 8 2 12 4 15H5c2-3 4-7 4-15z" fill="#F6C343"/><path d="M9 48c0-8 7-11 15-11s15 3 15 11z" fill="#B45CF0"/><path d="M20 32h8v7q-4 3-8 0z" fill="#EDB48E"/><ellipse cx="24" cy="27" rx="10" ry="10.500" fill="#FFDCC0"/><path d="M13.500 27c0-8 5-11 10.500-11s10.500 3 10.500 11c-3-1-6-4-7-7-3 4-9 6-14 7z" fill="#FFD766"/><path d="M14 14l-1-9 6 4 5-7 5 7 6-4-1 9q-10-3-20 0z" fill="#FF8FC4"/><circle cx="24" cy="9.500" r="1.800" fill="#fff"/><circle cx="16.500" cy="10.500" r="1.200" fill="#fff"/><circle cx="31.500" cy="10.500" r="1.200" fill="#fff"/>' + EYE.replace(/26/g, '28') + '<g transform="translate(0 1.500)">' + BLUSH + SMILE + '</g>'],
    ['Kral', '<path d="M7 48c0-9 7-12 17-12s17 3 17 12z" fill="#C93F4E"/><path d="M13 36q11 7 22 0l1 6q-12 6-24 0z" fill="#fff"/><path d="M13 22h22v8c0 8-5 13-11 13S13 38 13 30z" fill="#E9E2DA"/><path d="M15 20h18v7c0 4-4 5.500-9 5.500S15 31 15 27z" fill="#FFD2AE"/><path d="M17 31q3.500-3.500 7-.8 3.500-2.700 7 .8-3.500 2.600-7 .8-3.500 1.800-7-.8z" fill="#CFC5BA"/><path d="M11 20L9 6l8 5 7-9 7 9 8-5-2 14z" fill="#FFC531"/><path d="M11 20h26v3H11z" fill="#E09A12"/><circle cx="24" cy="15" r="2.200" fill="#E8456B"/><circle cx="16" cy="16" r="1.500" fill="#2F7DE8"/><circle cx="32" cy="16" r="1.500" fill="#2F7DE8"/><g fill="#2B2140"><circle cx="19.500" cy="26" r="1.900"/><circle cx="28.500" cy="26" r="1.900"/></g>'],
    ['Kuş', '<path d="M22 8c-2-4 0-6 2-6 0 2 2 2 3 5z" fill="#1787D8"/><circle cx="24" cy="26" r="18" fill="#35B4F5"/><path d="M24 44c-8 0-13-5-13-10 4-5 8-5 13-1 5-4 9-4 13 1 0 5-5 10-13 10z" fill="#E8F7FF"/><circle cx="17" cy="22" r="5" fill="#fff"/><circle cx="31" cy="22" r="5" fill="#fff"/><circle cx="18" cy="22.500" r="2.400" fill="#2B2140"/><circle cx="30" cy="22.500" r="2.400" fill="#2B2140"/><path d="M19.500 28h9L24 34.500z" fill="#FFA726"/><path d="M6 26c-4 4-3 10 2 12 2-3 1-8-2-12zM42 26c4 4 3 10-2 12-2-3-1-8 2-12z" fill="#1787D8"/>'],
    ['Kedi', '<path d="M8 22L9 5l11 7zM40 22L39 5l-11 7z" fill="#F08A2C"/><path d="M11 17l.5-7 5 3.500zM37 17l-.5-7-5 3.500z" fill="#FFC9A3"/><ellipse cx="24" cy="27" rx="17" ry="15.500" fill="#FF9F40"/><path d="M24 11.500v6M19 12.500l1 5M29 12.500l-1 5" stroke="#D86F14" stroke-width="2.200" stroke-linecap="round"/><ellipse cx="24" cy="33" rx="8.500" ry="6.500" fill="#FFE9D2"/><g fill="#2B2140"><ellipse cx="17" cy="25" rx="2.300" ry="2.900"/><ellipse cx="31" cy="25" rx="2.300" ry="2.900"/></g>' + NOSE + '<path d="M4 28l8 1.500M4 34l8-1.500M44 28l-8 1.500M44 34l-8-1.500" stroke="#8A4A18" stroke-width="1.200" stroke-linecap="round"/>'],
    ['Köpek', '<ellipse cx="24" cy="26" rx="15" ry="17" fill="#C98B55"/><path d="M11 13C4 13 3 24 6 33c4 1 8-3 8-9zM37 13c7 0 8 11 5 20-4 1-8-3-8-9z" fill="#7A4A28"/><path d="M24 9c5 0 6 6 5 12h-10c-1-6 0-12 5-12z" fill="#F7E3CC"/><ellipse cx="24" cy="33" rx="9.500" ry="7.500" fill="#F7E3CC"/><g fill="#2B2140"><circle cx="17.500" cy="23.500" r="2.300"/><circle cx="30.500" cy="23.500" r="2.300"/></g><path d="M22 36h4v3.500a2 2 0 0 1-4 0z" fill="#FF7A8A"/><path d="M20 28.500h8q0 4-4 4t-4-4z" fill="#3A2430"/><path d="M24 32v2.500M18.500 34.500q3 3 5.500 0 2.500 3 5.500 0" fill="none" stroke="#3A2430" stroke-width="1.500" stroke-linecap="round"/>'],
    ['Aslan', '<path d="M24 2l5 4 6-1 2 6 6 2-1 6 4 5-4 5 1 6-6 2-2 6-6-1-5 4-5-4-6 1-2-6-6-2 1-6-4-5 4-5-1-6 6-2 2-6 6 1z" fill="#B5541C"/><circle cx="13" cy="14" r="4" fill="#F2A93B"/><circle cx="35" cy="14" r="4" fill="#F2A93B"/><circle cx="24" cy="25" r="13.500" fill="#FFC35A"/><ellipse cx="24" cy="31" rx="7.500" ry="5.500" fill="#FFF0D2"/><g fill="#2B2140"><circle cx="18.500" cy="22.500" r="2.100"/><circle cx="29.500" cy="22.500" r="2.100"/></g><g transform="translate(0 -1.500)">' + NOSE + '</g>'],
    ['Yıldız', '<path d="M24 3l6.300 13.200 14.500 1.900-10.600 10 2.700 14.400L24 35.500 11.100 42.500l2.700-14.400-10.600-10 14.500-1.900z" fill="#FFD23F" stroke="#F0A30A" stroke-width="2.500" stroke-linejoin="round"/><g fill="#2B2140"><circle cx="19.500" cy="22.500" r="2"/><circle cx="28.500" cy="22.500" r="2"/></g><path d="M19.500 27.500q4.500 4.500 9 0" fill="none" stroke="#8A5200" stroke-width="2" stroke-linecap="round"/><g fill="#FF8A5C" opacity=".6"><circle cx="16.500" cy="26.500" r="1.900"/><circle cx="31.500" cy="26.500" r="1.900"/></g>'],
    ['Taç', '<path d="M7 36L3 13l11 8L24 7l10 14 11-8-4 23z" fill="#FFC531" stroke="#E09A12" stroke-width="1.500" stroke-linejoin="round"/><path d="M7 35h34v7H7z" fill="#E09A12"/><circle cx="3.500" cy="12.500" r="2.500" fill="#FF6FA3"/><circle cx="24" cy="6.500" r="3" fill="#35B4F5"/><circle cx="44.500" cy="12.500" r="2.500" fill="#FF6FA3"/><path d="M24 22l4 5-4 5-4-5z" fill="#E8456B"/><circle cx="14" cy="38.500" r="1.800" fill="#fff"/><circle cx="24" cy="38.500" r="1.800" fill="#fff"/><circle cx="34" cy="38.500" r="1.800" fill="#fff"/>']
  ]
  var N = window.Native || null, D = { info: null, waits: [], pin: '', last: null, host: {}, AV: AV }
  var ID = function (i) { return document.getElementById(i) }, E = function (s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return '&#' + c.charCodeAt(0) + ';' }) }
  var Q = function (k) { var m = new RegExp('[?&]' + k + '=([^&]*)').exec(location.search); return m ? decodeURIComponent(m[1]) : '' }
  var TV = N ? N.kind() == 'tv' : /[?&]tv=1/.test(location.search), GUEST = !!Q('o'), code = Q('c')
  function el(id) { var e = ID(id); if (!e) { e = document.createElement('div'); e.id = id; document.body.appendChild(e) } return e }
  function btn(a, t, c, v) { return '<button type="button" class="btn f ' + (c || '') + '" data-a="' + a + '" data-k="' + a + (v == null ? '' : v) + '"' + (v == null ? '' : ' data-v="' + v + '"') + '>' + t + '</button>' }
  function svg(i) { return '<svg viewBox="0 0 48 48">' + AV[i][1] + '</svg>' }
  D.svg = svg
  /** Avatarın çizimi; seçilmemişse boş döner, sayfa baş harfi gösterir. */
  D.pic = function (p) { return !p.bot && p.av != null && p.av >= 0 && AV[p.av] ? svg(p.av) : '' }

  // Ad ve avatar: uygulamada tek yerde, tarayıcıda bütün oyunların ortak kaydında durur
  function read() {
    var p = null, i, k; try { p = JSON.parse(N && N.prof ? N.prof() : localStorage.getItem('tvo.prof')) } catch (e) { } p = p || {}
    // 1.22 ve öncesi adı oyun oyun saklıyordu
    if (!p.name) try { for (i = 0; i < localStorage.length && !p.name; i++) { k = localStorage.key(i); if (/^\w+\.name$/.test(k)) p.name = localStorage.getItem(k) } } catch (e) { }
    return { name: String(p.name || '').slice(0, 14), av: p.av >= 0 && AV[p.av] ? +p.av : -1 }
  }
  D.prof = read()
  D.save = function (name, av) { if (name) D.prof.name = name; if (av != null) D.prof.av = +av; try { if (N && N.setProf) N.setProf(D.prof.name, D.prof.av); else localStorage.setItem('tvo.prof', JSON.stringify(D.prof)) } catch (e) { } }
  D.avNow = function () { if (D.prof.av < 0) D.prof.av = Math.floor(Math.random() * AV.length); return D.prof.av }
  D.grid = function () { var h = '', i, s = D.avNow(); for (i = 0; i < AV.length; i++) h += '<button type="button" class="avp f' + (i == s ? ' on' : '') + '" data-a="dav" data-v="' + i + '" data-k="av' + i + '" aria-label="' + AV[i][0] + '"><span>' + svg(i) + '</span></button>'; return '<div class="avs">' + h + '</div>' }
  /** Ad penceresinde ve giriş ekranında aynı seçim. */
  function choose(v) { D.prof.av = +v; var l = document.querySelectorAll('.avp'), i; for (i = 0; i < l.length; i++) l[i].className = 'avp f' + (l[i].getAttribute('data-v') == v ? ' on' : '') }

  // Davet: QR, 6 haneli kod ve bağlantı
  D.code = function () { return D.info && D.info.code || code }
  function pretty(k) { return k ? k.slice(0, 3) + ' ' + k.slice(3) : '' }
  /** QR'ın adresi: internet varken her yerden açılan davet bağlantısı, yokken ev adresi. */
  D.url = function () { return D.info && D.info.link || D.host.lan && D.host.lan() || null }
  D.boss = function () { return !!(D.info && D.info.boss) }
  function qr() { var u = D.url(); return u ? '<div class="dqr">' + QR.svg(u) + '</div>' : '' }
  function codeRow() { return D.code() && D.info && D.info.code ? '<p class="dvk">Kod <b>' + pretty(D.code()) + '</b></p>' : '' }
  function state() { var i = D.info; return !i ? '' : i.link ? 'Aynı evden ya da uzaktan, okutan gelir' : D.url() ? 'İnternet yok, aynı Wi-Fi\'dekiler katılabilir' : 'Ağ yok. Arkadaşların için Wi-Fi\'yi aç' }
  /** Bekleme ekranındaki davet kutusu. [own]: bu cihazdaki oyuncu, adını buradan değiştirir. */
  D.side = function (own) {
    var i = D.info || {}, b = D.boss()
    return '<div class="dvt">' + qr() + '<div class="dvx">' + codeRow() + '<p class="dvs">' + state() + '</p>' + (TV ? '' : btn('dshare', 'Davet gönder', 'p s')) + (b ? btn('dlock', i.lock ? 'Şifre: ' + E(i.lock) : 'Şifre koy', 's') : i.lock ? '<p class="dvs">Şifreli oyun</p>' : '') + '</div></div>' + (own ? D.meRow(own) : '')
  }
  D.meRow = function (p) { return '<button type="button" class="dme f" data-a="dprof" data-k="dprof"><span>' + (D.pic(p) || svg(D.avNow())) + '</span><b>' + E(p.name) + '</b><small>Değiştir</small></button>' }
  D.bots = function (n, max, title) { return '<div class="dvb"><i>' + D.robot + '</i><b>' + (title || 'Bilgisayar oyuncu') + '</b><button type="button" class="f" data-a="dbot" data-v="' + (n - 1) + '" data-k="bot-"' + (n > 0 ? '' : ' disabled') + ' aria-label="Azalt">−</button><u>' + n + '</u><button type="button" class="f" data-a="dbot" data-v="' + (n + 1) + '" data-k="bot+"' + (n < max ? '' : ' disabled') + ' aria-label="Artır">+</button></div>' }
  D.robot = '<svg viewBox="0 0 24 24"><g fill="#fff"><rect x="3" y="7" width="18" height="13" rx="4"/><rect x="11" y="2" width="2" height="5"/><circle cx="12" cy="2.500" r="2"/></g><circle cx="8.500" cy="13" r="2" fill="#4A6184"/><circle cx="15.500" cy="13" r="2" fill="#4A6184"/></svg>'
  function text() { var k = D.code(), u = D.url(); return D.host.title + ' oynuyoruz, gel!' + (k ? '\nKod: ' + pretty(k) : '') + (u ? '\n' + u : '') }
  function share() {
    if (!D.url()) return say('Önce Wi-Fi\'yi ya da mobil interneti aç')
    D.host.send({ t: 'invite' })
    if (N && N.share) N.share(text()); else if (navigator.share) { var p = navigator.share({ text: text() }); if (p && p['catch']) p['catch'](function () { }) } else copy()
  }
  function copy() { var a = document.createElement('textarea'); a.value = text(); a.style.cssText = 'position:fixed;left:0;top:0;opacity:0'; document.body.appendChild(a); a.focus(); a.select(); try { a.setSelectionRange(0, 999); document.execCommand('copy'); say('Davet kopyalandı, istediğin yere yapıştır') } catch (e) { say(D.url()) } document.body.removeChild(a) }
  function say(x) { if (window.toast) toast(x) }

  // Kendi penceresi: oyunun penceresinden bağımsızdır, kumandayla da gezilir
  var focusBack = null
  function box(h) { var e = el('dvb'); if (!e.className) focusBack = document.activeElement; e.innerHTML = '<div>' + h + '</div>'; e.className = 'on'; focus(e) }
  D.close = function () { var e = ID('dvb'); onTable = ''; if (!e || !e.className) return false; e.className = ''; e.innerHTML = ''; back(); return true }
  function back() { if (TV && focusBack && focusBack.focus && document.body.contains(focusBack)) focusBack.focus(); focusBack = null }
  function focus(e) { if (TV) setTimeout(function () { var b = e.querySelector('.p.f') || e.querySelector('.f'); if (b) b.focus() }, 30) }
  /** Kumandanın gezeceği en üstteki parça. */
  D.top = function () { var e = ID('dvb'), k = ID('kap'); return e && e.className ? e : TV && k && k.className ? k : null }
  D.invite = function () { D.host.send({ t: 'invite' }); box('<h2>Arkadaşını çağır</h2><p class="dvs">' + state() + '. İçeri almadan önce sana sorulur.</p>' + qr() + codeRow() + (TV ? '' : btn('dshare', 'Davet gönder', 'p w')) + btn('dclose', 'Tamam', TV ? 'p' : 'w')) }
  D.profile = function () { box('<h2>Adın ve avatarın</h2><input class="inp f" id="dnm" data-k="dnm" maxlength="14" autocomplete="off" placeholder="Adını yaz" value="' + E(D.prof.name) + '">' + D.grid() + btn('dsave', 'Kaydet', 'p w') + btn('dclose', 'Vazgeç', 'w')) }

  // Masa: kim oturuyor, kim bekliyor. Kuran kaldırır ve bekleyeni oturtur, herkes kendi yerinden kalkar. Oyun sayfası host.folk() ile listeyi verir
  var onTable = ''
  function rows() {
    var f = D.host.folk && D.host.folk(), h = '', w = '', i; if (!f) return ''
    for (i = 0; i < f.l.length; i++) { var p = f.l[i], r = '<div class="dmr' + (p.bot ? ' rb' : '') + '"><span>' + (p.bot ? D.robot : D.pic(p) || '<u>' + E(p.name.charAt(0)) + '</u>') + '</span><b>' + E(p.name) + (p.id === f.me ? ' (sen)' : '') + '</b>' + (p.bot ? '<small>Robot</small>' : p.wait ? '<small>Bekliyor</small>' : p.on ? '' : '<small>Bağlı değil</small>') + (!f.boss || p.bot || p.id === f.me ? '' : p.wait ? btn('dsit', 'Oturt', 's p', p.id) : btn('dkick', 'Kaldır', 's', p.id)) + '</div>'; if (p.wait) w += r; else h += r }
    return '<h2>Masadakiler</h2>' + h + (w ? '<h3 class="dmh">Bekleyenler</h3>' + w : '') + '<p class="dvs">' + (f.boss ? w && !f.free ? 'Boş yer yok. Birini kaldırınca bekleyeni oturtabilirsin.' : f.robot ? 'Kaldırdığın kişinin yerine, eli ve puanıyla robot oturur. Yeni gelen robotun yerini alır.' : 'Kaldırdığın kişinin sırasını takım arkadaşı alır.' : 'Oyuncuları yalnız kuran kaldırabilir.') + '</p>' + (f.up ? btn('drise', 'Masadan kalk', 'w bad') : '') + btn('dclose', 'Tamam', 'p w')
  }
  D.table = function () { var h = rows(); if (h) { box(h); onTable = h } }
  /** Liste açıkken masa değişirse yenilenir, kumandanın durduğu düğme yerinde kalır. */
  D.fresh = function () { if (!onTable) return; var h = rows(), e = ID('dvb'), f = document.activeElement, k = f && e.contains(f) && f.getAttribute('data-k'); if (h === onTable) return; if (!h) return D.close(); onTable = h; e.firstChild.innerHTML = h; if (TV) { var b = k && e.querySelector('[data-k="' + k + '"]'); if (b) b.focus(); else focus(e) } }
  function nameOf(id) { var f = D.host.folk(), i; for (i = 0; i < f.l.length; i++) if (f.l[i].id == id) return f.l[i].name; return '' }
  function kick(v) { onTable = ''; box('<h2>' + E(nameOf(v)) + ' masadan kaldırılsın mı?</h2><p class="dvs">' + (D.host.folk().robot ? 'Oyun sürer, yerine robot oturur.' : 'Oyundan çıkar, takımı boşalırsa oyun biter.') + ' Geri gelmek isterse sana yeniden sorulur.</p>' + btn('dfolk', 'Vazgeç', 'p w') + btn('dkickok', 'Evet, kaldır', 'w bad', v)) }
  /** Kalkmadan önce iki kez sorulur. */
  D.rise = function () { onTable = ''; box('<h2>Masadan kalkmak istiyor musun?</h2><p class="dvs">' + (D.host.folk().robot ? 'Oyun sensiz sürer, yerine robot oturur.' : 'Oyun sensiz sürer. Takımında kimse kalmazsa oyun biter.') + ' Yalnız ara vereceksen kalkma, yerin zaten durur.</p>' + btn('dclose', 'Hayır, kal', 'p w') + btn('drise2', 'Evet, kalkacağım', 'w')) }
  function rise2() { box('<h2>Emin misin?</h2><p class="dvs">' + (D.host.folk().robot ? 'Elin ve puanın robota geçer.' : 'Yerin boşalır.') + ' Dönmek istersen kuranın seni yeniden alması gerekir.</p>' + btn('dclose', 'Vazgeç', 'p w') + btn('drise3', 'Masadan kalk', 'w bad')) }

  // Şifre: isteyen koyar. Rakamlar düğmeyle girilir, televizyonda klavye gerekmez
  var typed = ''
  function keys() { var h = '', l = ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'Sil', '0', 'Tamam'], i; for (i = 0; i < 12; i++) h += '<button type="button" class="btn f' + (l[i] == 'Tamam' ? ' p' : '') + '" data-a="dkey" data-v="' + l[i] + '" data-k="dk' + l[i] + '">' + l[i] + '</button>'; return '<p class="dvn">' + (typed || '• • • •') + '</p><div class="dky">' + h + '</div>' }
  function lockBox() { box('<h2>Oyuna şifre koy</h2><p class="dvs">4 ile 8 rakam. Yeni gelen önce şifreyi yazar, sonra sen onaylarsın.</p>' + keys() + (D.info && D.info.lock ? btn('dnolock', 'Şifreyi kaldır', 'w') : '') + btn('dclose', 'Vazgeç', 'w')) }
  function key(v) {
    var f = document.activeElement, k = f && f.getAttribute && f.getAttribute('data-k')
    if (v == 'Sil') typed = typed.slice(0, -1); else if (v == 'Tamam') { if (typed.length < 4) return say('En az 4 rakam'); var p = typed; typed = ''; if (D.W) { D.pin = p; D.W = null; D.host.connect() } else { D.host.send({ t: 'lock', v: p }); D.close() } return } else if (typed.length < 8) typed += v
    if (D.W) D.host.draw(); else lockBox(); if (TV && k) setTimeout(function () { var b = document.querySelector('#' + (D.W ? 'app' : 'dvb') + ' [data-k="' + k + '"]'); if (b) b.focus() }, 40)
  }

  // Kapıda bekleyenin ekranı
  D.gate = function (logo) {
    var w = D.W; if (!w) return ''
    var h = '<div class="mid dvg">' + logo + '</div><div class="card dvc">'
    if (w.t == 'wait') h += '<div class="spin"></div><h2>Kuranın onayı bekleniyor</h2><p class="dvs">Seni içeri alınca oyun kendiliğinden açılır.</p>' + btn('dcancel', 'Vazgeç', 'w')
    else if (w.t == 'pin') h += '<h2>Bu oyun şifreli</h2><p class="dvs">' + E(w.x || (w.bad ? 'Şifre yanlış, yeniden dene.' : 'Şifreyi oyunu kurandan iste.')) + '</p>' + keys()
    else h += '<h2>İçeri alınmadın</h2><p class="dvs">' + E(w.x || '') + '</p>' + btn('dagain', 'Yeniden iste', 'p w')
    return h + '</div>' + btn('dexit', 'Çık', 's w')
  }
  /** Sunucudan gelen giriş mesajı buradaysa doğru döner. */
  D.msg = function (m) {
    if (m.t == 'online') { D.info = m; if (m.code) { code = m.code; if (N && N.room) N.room(m.code) } if (window.Sohbet) Sohbet.msg(m); else D.host.draw(); return true }
    if (m.t == 'knock') { D.waits = m.l; door(); return true }
    if (m.t == 'wait' || m.t == 'pin' || m.t == 'no') { D.W = m; if (m.t == 'no') D.last = null; if (m.t != 'pin') typed = ''; watch(false); D.host.draw(); focus(ID('app')); return true }
    if (m.t == 'view') { D.W = null; D.last = null; typed = ''; watch(true) }
    // Onay beklerken bağlantı değişti: istek kendiliğinden yenilenir
    if (m.t == 'who') { D.W = null; watch(false); if (D.last && !m.err) { D.host.send(D.last); return true } D.last = null }
    return false
  }
  D.join = function (m) { D.last = m; D.host.send(m) }
  /** Uzak evin televizyonu yalnız izler: masayı yöneten düğmeler gizlenir, kapıdayken görünür. */
  function watch(on) { if (GUEST && D.host.board()) { if (on) document.documentElement.setAttribute('data-izle', '1'); else document.documentElement.removeAttribute('data-izle') } }

  // Kuranın ekranında: "Ahmet girmek istiyor". Oyun durmaz
  var shownAt = 0, shownId = -1, keep = null, drawn = ''
  function door() {
    var e = el('kap'), w = D.waits[0]
    if (!w) { if (e.className) { e.className = ''; e.innerHTML = ''; shownId = -1; if (TV && keep && document.body.contains(keep)) keep.focus(); keep = null } return }
    var h = '<div><span class="kav">' + (w.board ? '<svg viewBox="0 0 24 24"><rect x="2" y="4" width="20" height="13" rx="2" fill="#fff"/><path d="M8 20h8" stroke="#fff" stroke-width="2" stroke-linecap="round"/></svg>' : D.pic(w) || '<b>' + E(w.name.charAt(0)) + '</b>') + '</span><p><b>' + (w.board ? 'Başka bir televizyon' : E(w.name)) + '</b> ' + (w.board ? 'masayı göstermek istiyor' : 'girmek istiyor') + '<small>' + (w.far ? 'İnternetten bağlanıyor' : 'Aynı ağdan bağlanıyor') + (D.waits.length > 1 ? ', ' + (D.waits.length - 1) + ' kişi daha bekliyor' : '') + '</small></p><button type="button" class="f p" data-i="1">Al</button><button type="button" class="f" data-i="0">Alma</button></div>'
    // Yalnız değişince çizilir, seçili düğme kaybolmaz
    if (drawn != h || !e.innerHTML) { var no = e.contains(document.activeElement) && document.activeElement.getAttribute('data-i') == '0'; drawn = h; e.innerHTML = h; if (TV && no) e.querySelector('button[data-i="0"]').focus() }
    if (TV && shownId == w.id && D.top() == e && !e.contains(document.activeElement)) e.querySelector('.p').focus()
    if (shownId != w.id) { shownId = w.id; shownAt = Date.now(); if (!e.className) keep = document.activeElement; e.className = 'on'; if (D.host.tone) D.host.tone(); if (N && N.buzz && !TV) N.buzz(); if (TV) setTimeout(function () { var b = e.querySelector('.p'); if (b) b.focus() }, 30) }
    e.onclick = function (v) { var i = v.target.getAttribute && v.target.getAttribute('data-i'); v.stopPropagation(); if (i == null || Date.now() - shownAt < 500) return; D.host.send({ t: 'let', id: w.id, ok: i == '1' }); D.waits = D.waits.slice(1); door() }
  }

  /** Bağlantı koptu: uygulama önce ev ağına, sonra internete bakar; tarayıcı oyunu koduyla internetten bulur. */
  D.lost = function (n) {
    var k = D.code(); if (!k) return
    if (N && N.roam) { if (n == 3 || n > 3 && n % 5 == 0) N.roam(k); return }
    if (n % 4 != 3) return
    var l = D.info && D.info.link, base = GUEST ? location.origin : l ? l.replace(/\/k\/.*$/, '') : ''; if (!base) return
    var x = new XMLHttpRequest(); x.open('GET', base + '/api/kod?k=' + k); x.timeout = 6000; x.onload = function () { var a = null; try { a = JSON.parse(x.responseText) } catch (e) { } if (!a || !a.k || GUEST && a.id == Q('o')) return; location.replace(base + '/oyun/' + a.game + '/?o=' + a.id + '&k=' + a.k + '&c=' + k + (a.q ? '&' + a.q : '') + (GUEST ? '' : '&d=' + D.host.dev) + (D.host.board() ? '&r=board' : '')) }; x.send()
  }
  /** Android tarayıcısından uygulamaya geçiş. */
  D.app = function () { return !N && /Android/.test(navigator.userAgent) && D.code() ? '<a class="btn s w" style="display:block;text-decoration:none;color:inherit" href="intent://k/' + D.code() + '#Intent;scheme=tvoyunlari;package=com.virtus.tombala;end">Uygulama varsa orada aç</a>' : '' }
  D.exit = function () { if (N) N.exit(); else location.href = GUEST ? '/' : '/?' }
  D.acts = {
    dav: choose, dshare: share, dclose: function () { typed = ''; D.close() }, dprof: D.profile, dinvite: function () { D.invite() }, dkey: key, dexit: D.exit,
    dlock: function () { typed = ''; lockBox() }, dnolock: function () { D.host.send({ t: 'lock', v: '' }); D.close() }, dbot: function (v) { D.host.send({ t: 'bots', n: +v }) },
    dsave: function () { var n = ID('dnm').value.replace(/^\s+|\s+$/g, ''); if (!n) { ID('dnm').focus(); return say('Adını yaz') } D.save(n, D.prof.av); D.host.send({ t: D.host.edit || 'me', name: n, av: D.prof.av }); D.close() },
    dfolk: function () { D.table() }, dkick: kick, dkickok: function (v) { D.host.send({ t: 'kick', id: +v, seat: +v }); D.table() }, dsit: function (v) { D.host.send({ t: 'sit', id: +v }) }, drise: function () { D.rise() }, drise2: rise2, drise3: function () { D.close(); D.host.send({ t: 'quit' }) },
    dcancel: function () { D.last = null; D.W = null; D.host.connect() }, dagain: function () { D.W = null; D.host.connect() }
  }
  // Pencerenin düğmeleri oyunun dinleyicisine düşer; geri tuşu önce onu kapatır
  window.addEventListener('load', function () { var ab = window.appBack; window.appBack = function () { if (D.close()) { typed = ''; return true } if (D.W) { D.exit(); return true } return ab ? ab() : false } })
  return D
})()
