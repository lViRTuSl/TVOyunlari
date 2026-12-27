'use strict'
// MultiPoly ekranları. Oyun kuralları burada yoktur: sunucu durumu gönderir, sayfa gösterir ve düğmeleri iletir.
const $ = id => document.getElementById(id), N = window.Native || null, A = ART, Y = YER
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c])
/** Fiyat düzeni sunucudan gelir (Market.kt): kareler, ev bedelleri ve sabit tutarlar. [MK.unit]: bir birim kaç bin TL, 0 ise klasik küçük sayılar. [tls] dar yerler için kısadır. */
let MK = { unit: 0, amt: {}, steps: [], station: [25, 50, 100, 200], util: [4, 10] }
const useMarket = m => { MK = m; SQ = m.squares; COST = m.cost; sqMemo = [] }, amt = n => MK.amt[n] ?? n
const binlik = n => String(n).replace(/\B(?=(\d{3})+$)/g, '.'), real = () => MK.unit > 0
const fmt = (n, mn, bin, one, u = MK.unit) => { const s = n < 0 ? '-' : '', a = Math.abs(n), k = a * u; if (!u || !a) return s + binlik(a) + one; if (k < 1000) return s + k + bin; const f = String(Math.round(k % 1000 / 10)).padStart(2, '0').replace(/0+$/, ''); return s + binlik(Math.floor(k / 1000)) + (f ? ',' + f : '') + mn }
const tl = (n, u) => fmt(n, ' milyon TL', ' bin TL', ' TL', u), tls = n => fmt(n, ' mn', ' bin', '')
const half = p => Math.floor(p / 2), faiz = p => Math.floor((half(p) + 9) / 10)
const sleep = ms => new Promise(r => setTimeout(r, ms)), clamp = (x, a, b) => Math.max(a, Math.min(b, x))
const store = { get: k => { try { return localStorage.getItem('mp.' + k) } catch (e) { return null } }, set: (k, v) => { try { localStorage.setItem('mp.' + k, v) } catch (e) { } } }
const q0 = new URLSearchParams(location.search), GUEST = Sohbet.guest, TV = N ? N.kind() == 'tv' : q0.get('tv') == '1' || (!GUEST && store.get('tv') == '1')
const cookie = (document.cookie.match(/mpdev=([0-9a-zA-Z]+)/) || [])[1]
// Oyuncu numarası: uygulamanınki, adresle gelen, kayıttaki ya da sunucunun verdiği çerez
const dev = N ? N.dev() : q0.get('d') || cookie || store.get('dev') || Array.from({ length: 32 }, () => 'abcdef0123456789'[Math.floor(Math.random() * 16)]).join('')
const was = N && q0.get('d') && q0.get('d') != dev ? q0.get('d') : undefined
store.set('dev', dev); if (q0.get('tv') == '1') store.set('tv', '1')
document.documentElement.classList.toggle('tv', TV)
const prefs = Object.assign({ sound: true, speed: 1, theme: 'gece', jokes: false, fancy: true }, JSON.parse(store.get('prefs') || '{}'))
function usePrefs() { store.set('prefs', JSON.stringify(prefs)); document.documentElement.dataset.theme = prefs.theme; document.documentElement.classList.toggle('lite', !prefs.fancy); SND.set(prefs.sound) } usePrefs()

let SQ = [], COST = [], ws = null, tries = 0, lastMsg = 0, wsOk = false
let ses = q0.get('s'), pin = q0.get('p') || '', role = q0.get('r') == 'board' ? 'board' : 'play'
let scr = ses ? 'wait' : 'home', home = null, info = null, V = null, hosts = [], page = 'pl', sheet = null, sent = -1, deadline = 0, turnEnd = 0, gatherEnd = 0
let onlineAsked = false, setup = null, form = { name: store.get('name') || '', piece: +(store.get('piece') || 0), color: +(store.get('color') || 0) }, pinText = '', whoTab = null, pickHome = null
const url = (base, s, p) => `${base}/?s=${s}&d=${dev}${p ? '&p=' + p : ''}${role == 'board' ? '&r=board' : ''}${TV && !N ? '&tv=1' : ''}`
const setUrl = () => { if (GUEST) return; try { history.replaceState(null, '', ses ? `/?s=${ses}${role == 'board' ? '&r=board' : ''}` : '/') } catch (e) { } }

// Bağlantı

function connect() {
  if (ws) { ws.onclose = ws.onmessage = null; ws.close() }
  const w = ws = new WebSocket(Sohbet.ws); wsOk = false; lastMsg = Date.now()
  w.onopen = () => { tries = 0; send(ses ? { t: 'hello', s: ses, dev, pin, role, was } : { t: 'home', dev }) }
  w.onmessage = e => { lastMsg = Date.now(); if (!wsOk) { wsOk = true; net() } const m = JSON.parse(e.data); if (m.t != 'p') on(m) }
  w.onclose = () => { if (w === ws) lost() }
}
function send(m) { if (ws && ws.readyState == 1) { ws.send(JSON.stringify(m)); return true } return false }
let retry = 0
function lost() { if (Sohbet.over) return; wsOk = false; tries++; clearTimeout(retry); if (tries > 1) net(); retry = setTimeout(connect, Math.min(400 * tries, 2000)); if (tries > 2 && ses && !GUEST) seek() }
/** Yürüten cihaz gittiyse oyunu devralan telefonu arar. */
let seeking = false
async function seek() {
  if (seeking) return; seeking = true
  for (const h of hosts) { if (h == location.origin) continue
    try { const c = new AbortController(), t = setTimeout(() => c.abort(), 1500); const i = await (await fetch(h + '/info', { signal: c.signal })).json(); clearTimeout(t); if (i.rooms.some(r => r.id == ses)) { location.replace(url(h, ses, pin)); return } } catch (e) { } }
  seeking = false
}
setInterval(() => { if (wsOk && Date.now() - lastMsg > (GUEST ? 16000 : 9500) && ws) { ws.onclose = null; ws.close(); lost() } }, 1000)
const wake = () => { if (document.hidden || Sohbet.over || !(SQ.length || GUEST)) return; if (!ws || ws.readyState > 1 || Date.now() - lastMsg > 5000) { clearTimeout(retry); tries = 0; connect() } }
addEventListener('visibilitychange', wake); addEventListener('pageshow', wake); addEventListener('online', wake)
function net() { const on = !wsOk && tries > 1; $('net').className = on ? 'on' : ''; if (on) $('net').innerHTML = `<div><div class="spin"></div><h2>Bağlantı aranıyor</h2><p class="dim" style="margin-top:.5em">Yerin duruyor, bağlantı gelince kaldığın yerden sürer.${GUEST ? '<br>Oyunu kuran evin bağlantısı bekleniyor.' + (tries > 3 ? B('exit', 'Çık', 'p w') : '') : tries > 6 ? '<br>Televizyonla aynı ağda olduğundan emin ol ya da QR kodu yeniden okut.' : ''}</p></div>` }

function on(m) {
  switch (m.t) {
    case 'chat': case 'online': return Sohbet.msg(m)
    case 'tahta': useMarket(m.market); SPEC = m.spec; break
    case 'price': if (scr == 'setup') { useMarket(m.market); draw() } break
    case 'home': home = m; if (m.online && !onlineAsked && scr == 'home') { onlineAsked = true; ACT.new({}); setup.name = m.online } if (scr == 'home' || scr == 'setup') draw(); break
    case 'opened': if (m.role) role = m.role; enter(m.s); break
    case 'deleted': toast('Oyun silindi'); break
    case 'go': location.href = url(m.url, m.s, pin); break
    case 'needpin': pickHome = m.id; scr = 'pin'; info = { bad: m.bad }; pinText = ''; draw(); break
    case 'pin': scr = 'pin'; info = m; pinText = ''; draw(); break
    case 'who': scr = 'who'; info = m; if (m.err) toast(m.err, 'err'); draw(); break
    case 'wait': setTimeout(connect, 700); break
    case 'none': leave('Oturum bulunamadı'); break
    case 'closed': if (GUEST) { ws.onclose = null; ws = null; wsOk = false; return Sohbet.ended() } if (N) N.left(ses); leave('Oturum kapatıldı'); break
    case 'moved': location.replace(url(m.url, ses, pin)); break
    case 'other': ws.onclose = null; ws.close(); ws = null; $('net').className = 'on'; $('net').innerHTML = `<div><h2>Oyun başka bir pencerede açıldı</h2><button class="btn p f" data-a="here" style="margin-top:1em">Burada oyna</button></div>`; break
    case 'err': sent = -1; toast(m.x, 'err'); SND.play('bad'); if (V) draw(); break
    case 'view': onView(m)
  }
}
function enter(s) { ses = s; V = null; seen = 0; scr = 'wait'; setUrl(); connect(); draw() }
function leave(msg) { if (GUEST) return Sohbet.exit(); ses = null; V = null; sheet = null; pin = ''; if (msg) store.set('msg', msg); location.href = N ? N.home() : '/' }
/** Yalnız sıradaki hamle basıldığında düğme cevap gelene kadar gizlenir; artırma, ev, ipotek ve teklif düğmeleri sırayı bekletmez. */
function act(a, o) {
  send({ t: 'act', a, step: V.g.step, ...o })
  if (['roll', 'buy', 'decline', 'ok', 'end', 'payjail', 'cardjail'].includes(a)) { const s = sent = V.g.step; drawBar(); setTimeout(() => { if (sent == s) { sent = -1; drawBar() } }, 2500) }
}

// Olaylar ve animasyon

let latest = null, pumping = false, seen = 0, seenNote = 0, pos = {}, rolling = false, faces = [0, 0], money = [], hot = -1, joke = null, jokeT = 0
const me = () => V && V.seats.find(s => s.id == V.me), seat = id => V.seats.find(s => s.id == id), wait = ms => sleep(prefs.speed ? ms / prefs.speed : 0)
function onView(v) {
  if (v.market) useMarket(v.market)
  hosts = v.hosts.length ? v.hosts : hosts; pin = v.pin; if (v.g && v.g.au) deadline = Date.now() + v.g.au.left; turnEnd = v.g && v.g.turnLeft != null ? Date.now() + v.g.turnLeft : 0; gatherEnd = v.gatherLeft != null ? Date.now() + v.gatherLeft : 0
  if (N && !GUEST) N.joined(v.id, location.origin, v.pin, v.me || 0)
  if (scr != 'game') { scr = 'game'; seen = v.g ? Math.max(0, ...v.g.log.map(e => e.n)) : 0; seenNote = Math.max(0, ...v.notes.map(n => n.n)); V = null; if (v.g) resetPos(v); page = role == 'board' || !v.g ? 'bd' : 'pl' }
  for (const n of v.notes) if (n.n > seenNote) { seenNote = n.n; toast(n.x) }
  latest = v; if (!pumping) pump()
}
function resetPos(v) { pos = {}; v.seats.forEach(s => { if (s.pos != null) pos[s.id] = s.pos }); faces = v.g.dice }
async function pump() {
  pumping = true
  while (latest) {
    const v = latest; latest = null
    if (v.g && V && !V.g) { seen = 0; resetPos({ ...v, seats: v.seats.map(s => ({ ...s, pos: 0 })) }); sheet = null; V = v; draw(); gotoPage('bd', true) }
    const evs = v.g ? v.g.log.filter(e => e.n > seen) : []
    if (evs.length && V && V.g && prefs.speed && !document.hidden && evs.length <= 16) for (const e of evs) { seen = e.n; try { await play(e, v) } catch (x) { rolling = false } }
    else if (evs.length && V && V.g && evs.length <= 16) evs.forEach(uyar)
    if (v.g) { seen = Math.max(seen, ...v.g.log.map(e => e.n)); resetPos(v) } else seen = 0
    const old = V; V = v; sent = -1; rolling = false
    // Çizimde beklenmedik bir hata olsa da ekran bir sonraki durumla sürer, oyun donmaz
    try { draw(); if (old && old.g && v.g) { groups(old, v); alerts(old, v) } } catch (x) { console.error('Çizim hatası: ' + (x && x.stack || x)) }
  }
  pumping = false
}
const tlf = n => real() ? tls(n) : tl(n)
function float(id, txt, neg) { const m = { p: pos[id], txt, neg, k: Math.random() }; money.push(m); drawMoney(); setTimeout(() => { money = money.filter(x => x !== m); drawMoney() }, 1500) }
/** Paranın neden geldiğini ya da neden ödenmediğini söyleyen uyarı; tahtada da oyuncu sayfasında da görünür. */
function uyar(e) {
  const s = seat(e.p), m = e.p == V.me, x = e.t == 'salary' ? `${m ? "Başlangıç'tan geçtin" : `${esc(s.name)} Başlangıç'tan geçti`}, <i>+${tl(e.amt)}</i>` : e.t == 'own' ? (m ? 'Burası senin, kira yok' : `${esc(s.name)} kendi yerinde, kira yok`) : ''; if (!s || !x) return
  let b = $('uy'); if (!b) { b = document.createElement('div'); b.id = 'uy'; document.body.append(b) }
  const d = document.createElement('div'); d.innerHTML = `${A.piece(s.piece, s.color)}<b>${x}</b>`; b.append(d); setTimeout(() => d.remove(), 3400)
}
/** Banknotlar ödeyenden alana uçar. */
function fly(a, b) { const f = $('fl'); if (!f || !G || !prefs.fancy || pos[a] == null || pos[b] == null) return; const P = i => { const [x, y, w, h] = G.at(pos[i]); return [x + w / 2, y + h / 2] }, [ax, ay] = P(a), [bx, by] = P(b); for (let i = 0; i < 4; i++) { const d = document.createElement('div'); d.className = 'bnk'; d.style.transform = `translate(${ax}px,${ay}px) rotate(${i * 25}deg)`; f.append(d); setTimeout(() => { d.style.transform = `translate(${bx + i * 4 - 6}px,${by + i * 3 - 5}px) rotate(${360 + i * 20}deg)`; d.style.opacity = .2 }, 30 + i * 70); setTimeout(() => d.remove(), 900 + i * 70) } }
/** Satılan kareye yeni sahibinin mührü basılır. */
function stamp(i, id) { const f = $('fl'), s = seat(id); if (!f || !G || !s || !prefs.fancy) return; const [x, y, w, h] = G.at(i), d = document.createElement('div'); d.className = 'stm'; d.style.left = x + w / 2 + 'px'; d.style.top = y + h / 2 + 'px'; d.innerHTML = A.piece(s.piece, s.color); f.append(d); setTimeout(() => d.remove(), 1300) }
const GN = ['Kahverengi', 'Mavi', 'Pembe', 'Turuncu', 'Kırmızı', 'Sarı', 'Yeşil', 'Lacivert']
function groups(o, v) { for (let g = 0; g < 8; g++) { const l = SQ.map((_, i) => i).filter(i => SQ[i].group == g), w = v.g.owner[l[0]]; if (w >= 0 && l.every(i => v.g.owner[i] == w) && !l.every(i => o.g.owner[i] == w)) { toast(`${seat(w).name}, ${GN[g].toLocaleLowerCase('tr')} grubu tamamladı. Kira iki kat!`, 'win', '', 4500); SND.play('win'); burst(l) } } }
function burst(l) { const f = $('fl'); if (!f || !G || !prefs.fancy) return; for (const i of l) for (let k = 0; k < 9; k++) { const [x, y, w, h] = G.at(i), d = document.createElement('i'); d.className = 'spk'; d.style.cssText = `left:${x + w / 2}px;top:${y + h / 2}px;background:${A.COLORS[k % 8]};--dx:${Math.cos(k * .7) * G.u * .9}px;--dy:${Math.sin(k * .7) * G.u * .9}px`; f.append(d); setTimeout(() => d.remove(), 1200) } }
async function play(e, v) {
  if (prefs.jokes) say(e, v)
  switch (e.t) {
    case 'dice': rolling = true; drawCtr(); SND.play('dice'); await wait(850); rolling = false; faces = e.d; drawCtr(); await wait(450); break
    case 'move': { const n = Math.abs(e.k), d = Math.sign(e.k); const fast = n > 12; for (let i = 0; i < n; i++) { pos[e.p] = (pos[e.p] + d + 40) % 40; drawTok(fast ? .09 : .19); if (!fast || i % 3 == 0) SND.play('step'); await wait(fast ? 85 : 200) } hot = pos[e.p]; markHot(); await wait(260); break }
    case 'jail': SND.play('jail'); pos[e.p] = 10; drawTok(.8); await wait(950); break
    case 'pay': float(e.p, '-' + tlf(e.amt), true); if (e.to >= 0) { fly(e.p, e.to); await wait(350); float(e.to, '+' + tlf(e.amt)) } SND.play(e.p == V.me ? 'pay' : 'cash'); await wait(650); break
    case 'salary': case 'own': uyar(e); if (e.t == 'salary') { float(e.p, '+' + tlf(e.amt)); SND.play('cash') } await wait(1000); break
    case 'gain': case 'pot': float(e.p, '+' + tlf(e.amt)); SND.play('cash'); await wait(600); break
    case 'card': SND.play('card'); V = { ...V, g: { ...V.g, card: { deck: e.deck, id: e.card, x: e.x.slice(e.x.indexOf(': ') + 2) } } }; drawCtr(); await wait(700); break
    case 'buy': case 'sold': hot = e.sq; markHot(); stamp(e.sq, e.p); SND.play(e.t == 'buy' ? 'buy' : 'gavel'); await wait(500); break
    case 'build': hot = e.sq; markHot(); SND.play('build'); await wait(350); break
    case 'auction': hot = e.sq; markHot(); SND.play('gavel'); await wait(300); break
    case 'bid': SND.play('bid'); break
    case 'trade': SND.play('buy'); toast(e.x); await wait(300); break
    case 'turn': case 'start': if (e.p) { banner(e.p); await wait(500) } break
    case 'broke': SND.play('bad'); toast(e.x); await wait(900); break
    case 'reject': if (e.to == V.me) toast(e.x, 'err'); break
    case 'over': SND.play('win'); break
  }
}
/** Sıra değişince her ekranda kısa süre büyük yazıyla sıradaki oyuncu görünür. */
function banner(id) { const s = seat(id); if (!s) return; let d = $('ban'); if (d) d.remove(); d = document.createElement('div'); d.id = 'ban'; d.innerHTML = `${A.piece(s.piece, s.color)}<b>${id == V.me ? 'Sıra sende!' : `Sıra: ${esc(s.name)}`}</b>`; document.body.append(d); setTimeout(() => d.remove(), 1700) }
function alerts(o, v) {
  const g = v.g, my = v.me
  if (!my) return
  const old = new Set(o.g.offers.map(x => x.id))
  for (const f of g.offers) if (f.to == my && !old.has(f.id)) { SND.play('offer'); buzz([80, 60, 80]); toast(`${esc(seat(f.from).name)} teklif verdi`, 'ask', `<button class="btn g s" data-a="see" data-id="${f.id}">Gör</button>`, 9000) }
  const mine = x => x.g.wait == my && !x.gather
  if (mine(v) && (!mine(o) || o.g.debt != null != (g.debt != null))) { SND.play('turn'); buzz(120) }
}
const buzz = p => { try { if (N) N.buzz(); else if (navigator.vibrate) navigator.vibrate(p) } catch (e) { } }
let toastId = 0
function toast(t, cls = '', extra = '', ms = 3200) { const d = document.createElement('div'); d.className = 'toast ' + cls; d.id = 't' + ++toastId; d.innerHTML = `<span>${extra ? t : esc(t)}</span>${extra}`; $('toasts').append(d); while ($('toasts').children.length > 3) $('toasts').firstChild.remove(); setTimeout(() => d.remove(), ms) }

// Şakacı mod: olay numarasına göre seçilir, bütün ekranlarda aynı espri çıkar
const J = {
  dice: ['Zar da İstanbul trafiği gibi, nereye gideceği belli olmuyor.', 'Zarı böyle atan kesin tavlacıdır.', 'Bu zar bugün izinli gibi.'],
  buy: ['Hayırlı olsun, emlakçı komisyonunu sonra ister.', 'Tapu alındı, kaynana odası da hazır mı?', 'Deniz görüyor mu? Tuvalet penceresinden, uzanırsan.', 'Metroya beş dakika. Koşarsan.'],
  pay: ['Kiracılık zor, ev sahibi daha zor.', 'Aidat hariç, haberin olsun.', 'Cüzdandan bir rüzgâr esti.', 'Bu parayla iki simit bir çay gelirdi. Eskiden.'],
  jail: ['Zindanda çay var ama ince belli yok.', 'Merak etme, börek getiririz.', 'Yedikule manzaralı, kirası yok.'],
  build: ['Usta "yarın bitiyor" dedi. Hangi yarın, söylemedi.', 'Çatıya anten, balkona salça kovası.', 'Komşular tozdan şikâyetçi.'],
  salary: ['Maaş yattı, üç saniye sevindik.', 'Ay sonunu gören var mı?'], broke: ['Üzülme, para gider dostluk kalır. Bir de borç.', 'Bakkal defteri kapanmıştır.'],
  decline: ['Beğenmedi, asansörü yokmuş.', 'Dışarıdan bakıp geçti, camdan el salladılar.'], auction: ['Açık artırma başladı, kaşını oynatan alır!'], trade: ['El sıkışıldı, çaylar kimden?', 'İki taraf da kendini kazançlı sanıyor.'], three: ['Üç çift üst üste! Bu kadar şans polisin dikkatini çeker.'],
}
function say(e) { const l = J[e.t]; if (!l || (e.t == 'dice' && e.n % 7) || (e.t == 'pay' && e.n % 2) || (e.t == 'salary' && e.n % 2)) return; joke = l[(e.n * 7 + e.t.length) % l.length]; clearTimeout(jokeT); jokeT = setTimeout(() => { joke = null; drawCtr() }, 5000) }

// Çizim

const memo = {}
/** Yalnız değişen parçayı yazar; kumandanın durduğu düğme yerinde kalır. */
function put(id, html) {
  const el = $(id); if (!el) return
  if (memo[id] && memo[id].el === el && memo[id].html === html) return
  const f = document.activeElement, k = f && el.contains(f) ? f.dataset.k || f.dataset.a : null, sc = el.scrollTop, ic = el.querySelector('.scroll'), ist = ic ? ic.scrollTop : 0, iid = ic ? ic.id : '', inp = f && f.tagName == 'INPUT' && el.contains(f) ? [f.value, f.selectionStart] : null
  el.innerHTML = html; memo[id] = { el, html }; el.scrollTop = sc; if (ist && iid) { const n = el.querySelector('.scroll'); if (n && n.id == iid) n.scrollTop = ist }
  if (k) { const n = el.querySelector(`[data-k="${k}"],[data-a="${k}"]`); if (n) { n.focus({ preventScroll: true }); if (inp) { n.value = inp[0]; try { n.setSelectionRange(inp[1], inp[1]) } catch (e) { } } } }
}
const B = (a, t, cls = '', d = '') => `<button class="btn f ${cls}" data-a="${a}" ${d}>${t}</button>`
const wide = () => innerWidth > innerHeight * 1.12 && innerWidth >= 560
function draw() {
  document.documentElement.classList.toggle('wide', wide())
  const r = Math.min(innerWidth, innerHeight); document.documentElement.style.fontSize = document.body.style.fontSize = (TV ? innerHeight / 40 : wide() ? clamp(innerHeight / 27, 13, 24) : clamp(r / 24.5, 14, 22)) + 'px'
  const f = { home: Home, setup: Setup, pin: Pin, who: Who, wait: () => '<div class="scroll"><div class="page" style="justify-content:center"><div class="spin"></div></div></div>' }[scr]
  if (f) put('app', f()); else Game()
  Sheet(); if (TV && (!document.activeElement?.closest?.('button,input') || (!moved && scr == 'home' && !sheet))) focusFirst(!moved)
}
const LOGO = '<div class="logo">Multi<i>Poly</i></div>'
/** Bilgisayar oyuncusunun işareti. */
const RBT = '<svg class="rbt" viewBox="0 0 24 24"><g fill="#9FC3D6"><rect x="3" y="7" width="18" height="13" rx="4"/><rect x="11" y="2" width="2" height="5"/><circle cx="12" cy="2.500" r="2"/></g><circle cx="8.500" cy="13" r="2" fill="#16303F"/><circle cx="15.500" cy="13" r="2" fill="#16303F"/></svg>'
const back = (a, t) => `<div class="row"><button class="iconb f" data-a="${a}" aria-label="Geri">${A.icon('back')}</button><h2 class="grow" style="font-size:1.35em">${t}</h2></div>`

function Home() {
  const rs = home ? home.rooms : null, msg = store.get('msg'); if (msg) { store.set('msg', ''); setTimeout(() => toast(msg), 50) }
  const item = r => `<div class="srow"><button class="sess f" data-a="open" data-id="${r.id}" data-k="r${r.id}"><div class="grow"><div class="b big cut">${esc(r.name)}</div><div class="dim sm cut">${r.names.length ? esc(r.names.join(', ')) : 'Henüz oyuncu yok'}</div></div><span class="st">${r.where == 'copy' ? 'Kayıtlı' : r.over ? 'Bitti' : r.started ? (r.on ? `${r.on} kişi oynuyor` : 'Yarım kaldı') : 'Oyuncu bekliyor'}</span></button>${r.mine ? B('del', 'Sil', 's bad', `data-id="${r.id}" data-k="x${r.id}"`) : ''}</div>`
  const list = !rs ? '<div class="spin"></div>' : rs.length ? `<h3 class="dim">Açık oyunlar</h3>${rs.map(item).join('')}` : '<div class="card mid dim">Açık oyun yok. Yeni bir oyun kurabilirsin.</div>'
  const btns = B('new', 'Yeni oyun kur', 'p w', 'data-k="new"') + (N && N.canScan() ? B('scan', A.icon('qr') + 'QR kod okut', 'w') : '')
  const qr = home && home.url && (TV || (N && wide())) ? `<div class="col" style="width:15em;flex:none"><div class="qrbox">${QR.svg(home.url + '/')}</div><div class="mid dim sm">Telefonunla okut, oyunu telefondan da kurabilirsin</div></div>` : ''
  const body = `<div>${LOGO}<div class="dim">İstanbul'da al, sat, kirala</div></div>`
  return `<div class="scroll"><div class="page" style="${TV ? 'max-width:62em;justify-content:center' : ''}">${body}${qr ? `<div class="row" style="gap:3em;align-items:flex-start;margin-top:1.5em">${`<div class="col grow">${btns}${list}</div>`}${qr}</div>` : `<div class="col" style="margin-top:.8em">${btns}</div><div class="col">${list}</div>`}<div class="row" style="justify-content:center;margin-top:auto">${B('prefs', 'Ayarlar', 's')}${B('help', 'Nasıl oynanır', 's')}${N ? B('exit', 'Oyun seçimi', 's') : ''}</div></div></div>`
}
/** Bilgisayarın gücü: kurulumda ve bekleme sayfasında. */
const power = (v, a, dis) => { const r = home0().find(x => x.key == 'botLevel'); return r ? seg(a, r.key, r.choices.map(c => [c.v, c.t]), v.botLevel, dis) : '' }
const MODES = [['classic', 'Klasik'], ['timed', 'Süreli'], ['custom', 'Özel']]
function newSetup() { const d = {}; home.spec.forEach(r => d[r.key] = r.def); return { role: TV ? 'board' : 'play', mode: 'classic', bots: 0, v: d, pin: String(1000 + Math.floor(Math.random() * 9000)), name: `${new Date().toLocaleDateString('tr-TR', { day: 'numeric', month: 'long' })} oyunu` } }
const changed = v => home0().some(r => r.key != 'botLevel' && v[r.key] != r.def), home0 = () => (home && home.spec) || SPEC
const seg = (a, k, choices, v, dis) => `<div class="seg">${choices.map(c => `<button class="f ${c[0] == v ? 'on' : ''}" ${dis ? 'disabled' : ''} data-a="${a}" data-k="${a}${k}${c[0]}" data-key="${k}" data-v="${c[0]}">${c[1]}</button>`).join('')}</div>`
/** Piyasa ayarı: en ucuz yer, en pahalı yer ve başlangıç parası adım adım seçilir, birkaç yerin fiyatı hemen görünür. Değerler 100 bin TL cinsindendir. */
const MKEYS = [['mMin', 'En ucuz yer'], ['mMax', 'En pahalı yer'], ['mStart', 'Başlangıç parası']], spec = k => home0().find(r => r.key == k)
const mNext = (v, k, d) => { if (k == 'mStart') { const now = v[k] || MK.start / 10, l = spec(k).choices.map(c => c.v).filter(c => c && (d > 0 ? c > now : c < now)); return l.length ? (d > 0 ? Math.min(...l) : Math.max(...l)) : null } const l = spec(k).choices.map(c => c.v), x = l[l.indexOf(v[k]) + d]; return x == null || (k == 'mMin' && x >= v.mMax) || (k == 'mMax' && x <= v.mMin) ? null : x }
function market(v, dis) {
  if (!v.money || !spec('mMin') || !real()) return ''; const st = v.mStart * 10, lands = SQ.filter(s => s.kind == 'LAND')
  const row = ([k, t]) => { const b = d => dis ? '' : `<button class="iconb f" data-a="mstep" data-key="${k}" data-v="${d}" data-k="${k}${d}" ${mNext(v, k, d) == null ? 'disabled' : ''} aria-label="${d < 0 ? 'Azalt' : 'Artır'}">${d < 0 ? '−' : '+'}</button>`; return `<div class="mrow"><span class="grow">${t}</span>${b(-1)}<b class="gold mid">${k == 'mStart' ? tl(MK.start) + (st ? '' : '<small>otomatik</small>') : tl(v[k], 100)}</b>${b(1)}</div>` }
  const bad = st && st < MK.auto * .45 ? 'Bu para az: çoğu yer alınamaz.' : st > MK.auto * 3 ? 'Bu para çok fazla: kimse kolay batmaz, oyun bitmek bilmez.' : ''
  return `<div class="card col mk"><h3>İstanbul piyasası</h3><p class="dim sm">Fiyat ve kiralar 2026 semt ortalamalarından gelir. Uçları değiştirirsen aradaki yerleri, kiraları ve bütün tutarları oyun ayarlar.</p>${MKEYS.map(row).join('')}${bad ? `<p class="badc sm">${bad} Önerilen: ${tl(MK.auto)}.</p>` : ''}${st && !dis ? B('mauto', 'Önerileni seç', 's') : ''}<div class="mpre">${[0, 7, 14, 21].map(i => lands[i]).map(s => `<div><div class="${Y.cls(s.pic)}"></div><b>${s.name}</b><span>${tls(s.price)}</span><span class="dim">kira ${tls(s.rent[0])}</span></div>`).join('')}</div>${!dis && MKEYS.some(([k]) => v[k] != spec(k).def) ? B('mreset', 'Piyasaya dön', 's') : ''}</div>`
}
const ruleList = (v, a, dis, skip) => home0().filter(r => r.info && !(v.money && r.key == 'startCash')).map(r => `<div class="rule ${v[r.key] != r.def ? 'chg' : ''}"><h3>${r.title}</h3><p class="dim sm">${r.info}</p>${seg(a, r.key, r.choices.map(c => [c.v, r.key == 'startCash' ? tl(c.v, 0) : r.money ? tl(amt(c.v)) : c.t]), v[r.key], dis)}</div>`).join('')
function Setup() {
  const s = setup
  return `<div class="scroll" id="su"><div class="page">${back('home', 'Yeni oyun kur')}
  <div class="pick2"><button class="opt f ${s.role == 'board' ? 'on' : ''}" data-a="srole" data-v="board">${A.icon('board')}<b>Sadece tahta</b><span class="dim sm">Bu ekran yalnız tahtayı gösterir. Herkes kendi telefonundan oynar.</span></button><button class="opt f ${s.role == 'play' ? 'on' : ''}" data-a="srole" data-v="play">${A.icon('me')}<b>Oyuncu + tahta</b><span class="dim sm">Sen de bu cihazdan oynarsın, tahta öteki sayfada durur.</span></button></div>
  <div class="card col"><div class="row">${RBT}<h3 class="grow">Bilgisayar rakip</h3></div><p class="dim sm">Tek başına oynamak ya da masayı kalabalıklaştırmak için. Zar atar, yer alır, artırmaya girer, teklif verir.</p>${seg('sbots', 'b', [[0, 'Yok'], [1, '1'], [2, '2'], [3, '3'], [5, '5']], s.bots)}${s.bots ? power(s.v, 'srule') : ''}</div>
  ${home && home.online ? `<div class="card"><h3>Online oyun: ${esc(home.online)}</h3><p class="dim sm">Kurunca online listede görünür. Başka evden, belirlediğin parolayla girilir.</p></div>` : ''}<div class="card col" ${home && home.online ? 'style="display:none"' : ''}><label class="col" style="gap:.3em"><span class="dim sm">Oyunun adı</span><input class="inp f" id="sname" data-k="sname" maxlength="24" value="${esc(s.name)}"></label>
  <div class="row"><div class="grow"><div class="dim sm">Şifre (4 rakam)</div><div class="pinline">${s.pin}</div></div>${B('spin', 'Değiştir', 's')}${B('spinr', 'Rastgele', 's')}</div></div>
  <div><h3 class="dim" style="margin-bottom:.4em">Kurallar</h3>${seg('smode', 'm', MODES, s.mode)}<p class="dim sm" style="margin:.5em .2em 0">${{ classic: 'Orijinal kurallar. Son kalan oyuncu kazanır.', timed: 'Orijinal kurallar, süre dolunca en zengin oyuncu kazanır.', custom: 'Her ayarı kendin seçersin. Klasikten farklı olanlar sarı görünür.' }[s.mode]}</p></div>
  ${s.mode == 'timed' ? `<div class="card">${seg('srule', 'minutes', [[60, '60 dakika'], [90, '90 dakika'], [120, '120 dakika']], s.v.minutes)}</div>` : ''}
  ${s.mode == 'custom' ? `<div class="card">${ruleList(s.v, 'srule')}${changed(s.v) ? B('sclassic', 'Klasiğe dön', 's w') : ''}</div>` : ''}
  ${market(s.v)}
  ${B('create', 'Oyunu kur', 'p w')}</div></div>`
}
function keypad() { return `<div class="keys">${[1, 2, 3, 4, 5, 6, 7, 8, 9, 'Sil', 0, 'Tamam'].map(k => `<button class="btn f ${k == 'Tamam' ? 'p' : ''}" data-a="key" data-k="key${k}" data-v="${k}" ${k == 'Tamam' && pinText.length != 4 ? 'disabled' : ''}>${k}</button>`).join('')}</div>` }
const dots = () => `<div class="mid pinline" style="font-size:2.4em">${(pinText + '••••').slice(0, 4)}</div>`
const Pin = () => `<div class="scroll"><div class="page" style="justify-content:center">${LOGO}<div class="card col mid"><h2>${esc(info.name || 'Oyunun şifresi')}</h2><p class="${info.bad ? 'badc' : 'dim'}">${info.bad ? 'Şifre yanlış, yeniden dene.' : 'Televizyonda ya da kuran kişinin telefonunda yazan 4 haneli şifreyi gir.'}</p>${dots()}${keypad()}</div>${B('list', 'Oyun listesi', 's')}</div></div>`
const pieces = (sel, used) => `<div class="pcs">${A.P.map((p, i) => `<button class="f ${sel == i ? 'on' : ''}" ${used.includes(i) ? 'disabled' : ''} data-a="piece" data-k="pc${i}" data-v="${i}">${A.piece(i, form.color)}${p[0]}</button>`).join('')}</div>`
const colors = (sel, used) => `<div class="pcs cols">${A.COLORS.map((c, i) => `<button class="f ${sel == i ? 'on' : ''}" ${used.includes(i) ? 'disabled' : ''} data-a="color" data-k="cl${i}" data-v="${i}" aria-label="Renk"><i style="background:${c}"></i></button>`).join('')}</div>`
function free(list) { const up = list.map(s => s.piece), uc = list.map(s => s.color); if (up.includes(form.piece)) form.piece = A.P.findIndex((_, i) => !up.includes(i)); if (uc.includes(form.color)) form.color = A.COLORS.findIndex((_, i) => !uc.includes(i)); return [up, uc] }
function Who() {
  const gone = info.seats.filter(s => !s.on), can = !info.started && !info.full, tab = whoTab || (info.seats.length && !can ? 'old' : gone.length ? null : 'new')
  const old = `<div class="col">${info.seats.map(s => `<button class="sess f" data-a="claim" data-id="${s.id}" ${s.on ? 'disabled style="opacity:.4"' : ''}>${A.piece(s.piece, s.color)}<b class="grow big cut">${esc(s.name)}</b><span class="st">${s.on ? 'Bağlı' : 'Bu benim'}</span></button>`).join('')}</div>`
  let b
  if (tab == null) b = `<h2 class="mid">Yeni oyuncu musun, geri mi dönüyorsun?</h2>${B('wtab', 'Yeni oyuncuyum', 'p w', 'data-v="new"')}${B('wtab', 'Geri dönüyorum', 'g w', 'data-v="old"')}`
  else if (tab == 'old') b = `<h2>Hangisi sensin?</h2>${info.seats.length ? old : ''}${info.started && !gone.length ? '<p class="dim">Oyun başladı ve bütün oyuncular bağlı. Yalnız tahtayı izleyebilirsin.</p>' : ''}${can ? B('wtab', 'Yeni oyuncuyum', 's', 'data-v="new"') : ''}`
  else { const [up, uc] = free(info.seats); b = `<input class="inp f" id="pname" data-k="pname" maxlength="14" placeholder="Adını yaz" value="${esc(form.name)}" autocomplete="off"><h3 class="dim">Piyonun</h3>${pieces(form.piece, up)}<h3 class="dim">Rengin</h3>${colors(form.color, uc)}${B('join', 'Oyuna katıl', 'p w')}${gone.length ? B('wtab', 'Geri dönüyorum', 's', 'data-v="old"') : ''}` }
  return `<div class="scroll"><div class="page"><div class="mid">${LOGO}<div class="dim">${esc(info.name)}</div></div><div class="card col">${b}</div>${B('watch', A.icon('board') + 'Yalnız tahtayı göster', 's')}</div></div>`
}

// Oyun

const played = {}
function Game() {
  const v = V; if (!v) return put('app', '<div class="spin" style="margin-top:40vh"></div>')
  const bd = role == 'board', sp = !bd && wide(), key = bd ? 'b' : sp ? 's' : 'p'
  if (!$('g') || $('g').dataset.k != key) {
    const top = '<div class="top" id="top"></div>', bar = '<div class="bar" id="bar"></div>'
    const pgs = `<div class="pg bd"><div class="boardw" id="bw"><div class="board" id="board"><div id="sqs"></div><div class="ctr" id="ctr"></div><div id="owns"></div><div id="toks"></div><div id="fl"></div></div></div></div>`
    put('app', bd ? `<div class="game" id="g" data-k="b"><div class="pages" id="pages">${pgs}</div></div>` : sp ? `<div class="game split" id="g" data-k="s"><div class="pages grow" id="pages">${pgs}</div><div class="right">${top}<div class="pg pl" id="pl"></div>${bar}</div></div>`
      : `<div class="game" id="g" data-k="p">${top}<div class="pages" id="pages">${pgs}<div class="pg pl" id="pl"></div></div>${bar}<div class="tabs" id="tabs"></div></div>`)
    const ps = $('pages'); if (key == 'p') { ps.addEventListener('scroll', () => { if (Date.now() < going) return; const p = ps.scrollLeft > ps.clientWidth / 2 ? 'pl' : 'bd'; if (p != page) { page = p; drawTabs() } }, { passive: true }); requestAnimationFrame(() => gotoPage(page, true)) }
    geoKey = ''
  }
  if (!bd) { Top(); drawBar(); if (!sp) drawTabs(); put('pl', v.g ? Player() : Lobby()) }
  drawBoard(); confetti(v.g && v.g.over)
}
let going = 0
/** Düğmeyle geçiş anında olur (kaydırarak geçiş telefonun kendi kaydırmasıdır); yavaş telefonda sayfa yarıda kalmasın diye bir kez daha oturtulur. */
function gotoPage(p) {
  page = p; const ps = $('pages'); if (!ps || $('g').dataset.k != 'p') return; const go = () => { ps.scrollLeft = p == 'pl' ? ps.clientWidth : 0 }
  going = Date.now() + 250; go(); drawTabs(); setTimeout(() => { if (page == p) go() }, 200)
}
function Top() {
  const v = V, m = me(); put('top', `${m ? A.piece(m.piece, m.color) : ''}<div class="grow"><div class="b cut">${esc(m ? m.name : v.name)}</div>${m && v.g ? `<div class="cash">${m.cash != null ? tl(m.cash) : ''}</div>` : `<div class="dim sm cut">${esc(v.name)}</div>`}</div>${v.rules.minutes && v.g ? `<span class="dim sm b" data-clock></span>` : ''}<button class="iconb f" data-a="invite" aria-label="QR kod">${A.icon('qr')}</button><button class="iconb f" data-a="menu" aria-label="Menü">${A.icon('menu')}</button>`)
}
function drawTabs() {
  if (!$('tabs') || !V) return; const n = V.g ? V.g.offers.filter(o => o.to == V.me).length : 0, my = V.g && V.g.wait == V.me && !V.g.over && page == 'bd'
  put('tabs', `<button class="${page == 'bd' ? 'on' : ''}" data-a="page" data-v="bd">${A.icon('board')}Tahta</button><button class="${page == 'pl' ? 'on' : ''}" data-a="page" data-v="pl">${A.icon('me')}Oyuncu${n ? `<span class="bdg">${n}</span>` : ''}</button>${chatOn ? `<button data-a="chat">${A.icon('chat')}Sohbet${chatN ? `<span class="bdg">${chatN}</span>` : ''}</button>` : ''}`)
}
const nm = id => { const s = seat(id); return s ? esc(s.name) : '' }
/** Sıradaki iş: ne olduğu ve basılacak düğmeler. İki sayfada da görünür. */
function todo() {
  const v = V, g = v.g, m = me(), r = v.rules
  if (!g) { const k = v.seats.filter(s => !s.bot).length, c = v.seats.length - k; if (v.boss && k == 1) return { say: c ? 'Arkadaşını bekle ya da hemen başla' : 'Arkadaşını bekle ya da tek başına oyna', b: c ? B('start', c > 1 ? `${c} bilgisayara karşı başla` : 'Bilgisayara karşı başla', 'p') : B('solo', '3 bilgisayara karşı başla', 'p') } }
  if (!g) return v.boss ? { say: v.seats.some(s => !s.bot) ? `${v.seats.length} oyuncu hazır` : 'Başlamak için bir oyuncu telefonuyla katılmalı', b: B('start', 'Oyunu başlat', 'p', v.seats.some(s => !s.bot) ? '' : 'disabled') } : { say: 'Oyunu kuran başlatınca oyun açılacak' }
  if (g.over) return { say: `Kazanan: ${nm(g.rank[0])}`, b: v.boss ? B('again', 'Aynı kadroyla yeni oyun', 'p') : '' }
  if (v.gather) { const w = v.seats.filter(s => !s.on && !s.out).map(s => esc(s.name)); return { say: `Beklenen: ${w.join(', ')}${gatherEnd ? '<div class="dim sm" data-ge></div>' : ''}`, b: B('go', 'Beklemeden devam et', 'p') } }
  if (m && m.out) return { say: 'Oyundan çıktın, tahtayı izleyebilirsin' }
  if (g.debt) { const d = g.debt; if (d.who == v.me) return { mine: 1, say: `<span class="badc b">${tl(d.amt)} ödemen gerekiyor</span> (${esc(d.why)}). Eksik: ${tl(d.amt - m.cash)}`, b: B('raise', 'Para bul', 'p') + B('broke', 'İflas et', 'bad') }; return { say: `${nm(d.who)} borcu için para arıyor: ${tl(d.amt)}` } }
  if (g.au) {
    const a = g.au, s = SQ[a.sq], cd = '<b data-cd></b>', say = `${a.house ? `Bankadaki son ${g.level[a.sq] == r.hotelAt ? 'otel' : 'ev'}` : `Açık artırma: <b>${s.name}</b>`} ${a.by >= 0 ? `, ${nm(a.by)} ${tl(a.high)}` : ''} ${cd}`
    if (!m) return { say }; if (a.by == v.me) return { say: `En yüksek teklif senin: ${tl(a.high)} ${cd}` }; if (a.passed.includes(v.me)) return { say: `${say}. Çekildin` }
    const inc = real() ? MK.steps : a.high < 100 ? [10, 25, 50] : [10, 50, 100], b = inc.filter(i => a.high + i <= m.cash).map(i => B('bid', `${real() ? tls(a.high + i) : tl(a.high + i)}${a.high ? `<small>+${tls(i)}</small>` : ''}`, 'p', `data-v="${a.high + i}" data-k="bid${i}"`))
    if (!b.length && a.high < m.cash) b.push(B('bid', tl(m.cash), 'p', `data-v="${m.cash}"`)); return { mine: 1, say, b: b.join('') + B('act', 'Çekil', '', 'data-v="pass"') }
  }
  const c = seat(g.turn)
  if (g.turn != v.me) return { say: `<span class="who">${A.piece(c.piece, c.color)}<b>${nm(g.turn)}</b></span> ${c.on ? { ROLL: c.jail ? 'zindandan çıkmayı deniyor' : 'zar atacak', BUY: `${SQ[c.pos].name} için karar veriyor`, CARD: 'kartını okuyor' }[g.phase] || 'sırasını bitiriyor' : c.away ? 'sırada, uygulaması arka planda' : 'sırada, bağlantısı yok'}`, b: g.idle && m && c.on ? B('nudge', `${nm(g.turn)} yerine zorunlu hamleyi yap`) : '' }
  if (sent == g.step || (pumping && latest == null && rolling)) return { mine: 0, say: '…' }
  const X = (a, t, cls, dis) => B('act', t, cls, `data-v="${a}" data-k="x${a}" ${dis ? 'disabled' : ''}`)
  if (g.phase == 'ROLL') return m.jail ? { mine: 1, say: `Zindandasın, ${m.jail}. deneme. Çift atarsan çıkarsın`, b: X('roll', 'Zar at', 'p') + X('payjail', tl(amt(r.jailFine)) + ' öde', '', m.cash < amt(r.jailFine)) + (m.free ? X('cardjail', 'Kartı kullan') : '') } : { mine: 1, say: g.dice[0] == g.dice[1] && g.dice[0] && g.log.some(e => e.t == 'dice' && e.p == v.me && e.n > lastTurn(g)) ? 'Çift attın, bir daha!' : '<b class="gold">Sıra sende</b>', b: X('roll', 'Zar at', 'p') }
  if (g.phase == 'BUY') { const s = SQ[m.pos]; return { mine: 1, say: `<b>${s.name}</b> sahipsiz${m.cash < s.price ? '. <span class="badc">Paran yetmiyor</span>' : ''}`, b: X('buy', `Satın al, ${tl(s.price)}`, 'p', m.cash < s.price) + X('decline', r.auction ? 'Açık artırmaya bırak' : 'Alma') } }
  if (g.phase == 'CARD') return { mine: 1, say: page == 'pl' || wide() ? esc(g.card.x) : 'Kartını oku', b: X('ok', 'Tamam', 'p') }
  return { mine: 1, say: '<b class="gold">Sıra hâlâ sende.</b> Ev dikebilir, teklif verebilirsin', b: X('end', 'Sırayı bitir', 'p') }
}
const lastTurn = g => { const t = g.log.filter(e => e.t == 'turn' || e.t == 'start'); return t.length ? t[t.length - 1].n : 0 }
function drawBar() { if (!$('bar') || !V) return; const t = todo(); $('bar').classList.toggle('mine', !!t.mine); put('bar', `<div class="say">${t.say}${turnEnd && t.mine ? ' <b class="gold" data-te></b>' : ''}</div>${t.b ? `<div class="btns">${t.b}</div>` : ''}`); tickers() }

function plRow(s) {
  const g = V.g, n = g ? g.owner.filter(o => o == s.id).length : 0
  return `<div class="plr ${g && g.wait == s.id ? 'on' : ''} ${s.out ? 'out' : ''}">${A.piece(s.piece, s.color)}<b class="grow cut">${esc(s.name)}</b>${s.bot ? RBT : ''}${s.out ? '<span class="tag">Çıktı</span>' : s.jail ? '<span class="tag">Zindanda</span>' : !s.on ? `<span class="tag">${s.away ? 'Arka planda' : 'Bağlı değil'}</span>` : ''}${g ? `<span class="cnt">${n} tapu</span>` : ''}</div>`
}
const link = () => GUEST ? Sohbet.link(`&s=${V.id}&p=${V.pin}`) : `${location.hostname == '127.0.0.1' || location.hostname == 'localhost' ? (N && N.lan()) || location.origin : location.origin}/?s=${V.id}&p=${V.pin}`
const qrCard = () => `<div class="qrbox">${QR.svg(link())}</div>`

// Tahta çizimi

let geoKey = '', G = null
function geo() {
  const w = $('bw'), W0 = w.clientWidth, H0 = w.clientHeight, bd = role == 'board'; if (!W0 || !H0) return null
  const p = TV ? 14 : 6; let W = W0 - 2 * p, H = H0 - 2 * p, cw, ch
  const ratio = W / H
  if (ratio > 1.3) { if (!bd) W = Math.min(W, H * 1.45); cw = W * .105; ch = H * .142 } else if (ratio < .85) { H = Math.min(H, W * 1.72); cw = W * .168; ch = W * .205 } else { cw = W * .135; ch = H * .135 }
  const tw = (W - 2 * cw) / 9, th = (H - 2 * ch) / 9, u = Math.min(tw, th * 1.25, cw), fs = clamp(Math.min(cw / 6.3, th / 2.5), 6.5, 30), gap = clamp(u * .035, 1, 4)
  const at = i => { const k = i % 10, s = Math.floor(i / 10); if (s == 0) return k == 0 ? [W - cw, H - ch, cw, ch] : [W - cw - k * tw, H - ch, tw, ch]; if (s == 1) return k == 0 ? [0, H - ch, cw, ch] : [0, H - ch - k * th, cw, th]; if (s == 2) return k == 0 ? [0, 0, cw, ch] : [cw + (k - 1) * tw, 0, tw, ch]; return k == 0 ? [W - cw, 0, cw, ch] : [W - cw, ch + (k - 1) * th, cw, th] }
  return { W, H, cw, ch, tw, th, u, fs, gap, at, vert: tw < fs * 4.3 }
}
const KIC = { START: 'start', STATION: 'train', UTILITY: 'bolt', TAX: 'tax', LUCK: 'luck', LOCAL: 'local', JAIL: 'jail', PARK: 'tea', GOJAIL: 'jail' }
const sicon = i => i == 28 ? 'drop' : i == 25 || i == 35 ? 'ferry' : i == 30 ? 'go' : KIC[SQ[i].kind]
let sqMemo = []
/** Bir kare: üstte mekânın çizimi, altında ad şeridi, iç kenarda renk grubu, çizimin üstünde evler. Sahibi [drawOwn] gösterir. */
function tile(g, st, o, s, i) {
  const [x, y, w0, h0] = g.at(i), gp = g.gap / 2, w = w0 - 2 * gp, h = h0 - 2 * gp, sd = Math.floor(i / 10), cor = i % 10 == 0, side = sd % 2 == 1 && !cor, narrow = !cor && !side && w < 46, land = s.kind == 'LAND', own = o && o[i] >= 0 ? seat(o[i]) : null, lv = st ? st.level[i] : 0, mo = st && st.mort[i]
  const inner = ['top', 'right', 'bottom', 'left'][sd], bw = land ? Math.max(side ? w * .13 : h * (narrow ? .17 : .2), 7) : 0, pad = { top: 0, right: 0, bottom: 0, left: 0 }; if (land) pad[inner] = bw
  const W = w - pad.left - pad.right, words = s.name.split(' '), two = words.length > 1 && !side && !narrow || (cor && words.length > 1), len = two ? Math.max(...words.map(z => z.length)) : s.name.length
  const fs = narrow ? 0 : Math.min(g.fs * (cor ? 1 : 1.02), W * .94 / (len * .585), (h - pad.top - pad.bottom) * (two ? .2 : side ? (lv ? .27 : .34) : .24)), rw = own ? 1 + g.u * .05 : 1, low = sd == 0 || side || i == 10 ? rw : 0, sh = narrow ? 0 : fs * (two ? 2.25 : 1.32) + low
  const band = land ? `<div class="band" style="${inner == 'top' || inner == 'bottom' ? 'left:0;right:0;height' : 'top:0;bottom:0;width'}:${bw}px;${inner}:0;--g:${A.GROUPS[s.group]};"></div>` : ''
  // Evler çizim alanını doldurur: dar karede ikişerli iki sıra, ötekilerde yan yana
  const nb = lv == 5 ? 1 : lv, cols = narrow ? Math.min(nb, 2) : nb, aw = w - pad.left - pad.right, ah = h - pad.top - pad.bottom - sh, hs = nb ? Math.min((aw - 6) / cols, (ah - 3) / Math.ceil(nb / cols), g.u * (lv == 5 ? .85 : .66)) : 0
  const homes = nb ? `<div class="hsb" style="top:${pad.top}px;right:${pad.right}px;left:${pad.left}px;bottom:${pad.bottom + sh}px;align-items:${['flex-start', 'center', 'flex-end', 'center'][sd]};--hs:${hs.toFixed(1)}px"><div style="width:${(hs * cols + 4).toFixed(1)}px">${lv == 5 ? A.build(1) : A.build(0).repeat(lv)}</div></div>` : ''
  const price = nb ? '' : s.price && !cor ? (mo ? 'İpotekli' : tls(s.price)) : i == 20 && st && st.pot ? tls(st.pot) : '', pf = narrow ? Math.min(g.fs * .8, w / (price.length * .66)) : Math.max(fs * .74, 7), out = sd == 3 ? 'right' : 'left'
  return [`left:${x + gp}px;top:${y + gp}px;width:${w}px;height:${h}px;${own ? `--o:${A.COLORS[own.color]}` : ''}`, `${cor ? 'corner' : ''} ${mo ? 'mort' : ''} ${own ? 'owned' : ''} ${sd == 0 || cor ? '' : ''}`,
    `<div class="${Y.cls(SQ[i].pic)}" style="top:${pad.top}px;right:${pad.right}px;left:${pad.left}px;bottom:${pad.bottom + sh}px;background-position:${Y.focus(SQ[i].pic)}% 50%"></div>${band}${sh ? `<div class="nm" style="height:${sh}px;padding-bottom:${low}px;bottom:${pad.bottom}px;left:${pad.left}px;right:${pad.right}px;font-size:${fs.toFixed(1)}px">${two ? words.join('<br>') : s.name}</div>` : ''}${price ? `<div class="pr ${mo ? 'ip' : ''}" style="font-size:${pf.toFixed(1)}px;${narrow ? `left:0;right:0;bottom:${pad.bottom + low}px` : `${out}:${pad[out] + 3}px;top:${pad.top + 3}px`}" ${narrow ? 'data-n' : ''}>${price}</div>` : ''}${homes}<div class="ring"></div>`]
}
/** Televizyon sade başlar; akıcıysa süslemeler açılır, yavaşlarsa geri kapanır. Ayarlar'da "Tam" seçilirse karışılmaz. */
let measured = false
const lite = on => document.documentElement.classList.toggle('lite', on || !prefs.fancy)
/** Uygulama daha önce bellek yüzünden kapandıysa süslemeler baştan kapalı. Yavaşlık tek başına kaliteyi düşürmez; yalnız oynanamayacak kadar yavaşsa kapanır. */
const weak = !!(N && N.weak && N.weak()); if (weak) lite(true)
const frames = ms => new Promise(r => { let n = 0; const t = performance.now(), f = () => { n++; if (performance.now() - t < ms) requestAnimationFrame(f); else r(n * 1000 / (performance.now() - t)) }; requestAnimationFrame(f) })
async function measure() {
  if (measured || prefs.full || !prefs.fancy) return; measured = true; if (weak) return lite(true)
  await sleep(6000); if (!document.hidden && await frames(3000) < 4) lite(true)
}
function drawBoard() {
  const g = geo(); if (!g) return; G = g; measure(); const el = $('board'); const k = [g.W, g.H].join()
  if (k != geoKey) { geoKey = k; el.style.width = g.W + 'px'; el.style.height = g.H + 'px'; el.style.setProperty('--u', g.u + 'px'); el.style.setProperty('--fs', g.fs + 'px'); el.style.setProperty('--ts', wide() ? .74 : .86); const c = $('ctr'), m = g.gap * 1.5; Object.assign(c.style, { left: g.cw + m + 'px', top: g.ch + m + 'px', width: g.W - 2 * g.cw - 2 * m + 'px', height: g.H - 2 * g.ch - 2 * m + 'px' }); c.style.setProperty('--cf', (role == 'board' ? clamp((g.H - 2 * g.ch) / 31, 9, 30) : clamp(Math.min((g.W - 2 * g.cw) / 19, (g.H - 2 * g.ch) / 17), 9, 24)) + 'px') }
  const st = V.g, o = st ? st.owner : null
  const box = $('sqs'); if (box.children.length != 40) { box.innerHTML = SQ.map((_, i) => `<div data-a="sq" data-id="${i}" id="q${i}"></div>`).join(''); sqMemo = [] }
  SQ.forEach((s, i) => { const [style, cls, html] = tile(g, st, o, s, i), k = style + cls + html; if (sqMemo[i] === k) return; sqMemo[i] = k; const e = $('q' + i); e.setAttribute('style', style); e.className = 'sq ' + cls; e.innerHTML = html })
  $('ctr').style.setProperty('--in', st ? ownD() * 1.25 + 'px' : '0px'); drawOwn(); markHot(); drawTok(); drawCtr(); drawMoney()
}
/** Sahip etiketi: tahtanın iç kenarında, kareye bitişik, sahibinin renginde ve piyonuyla. */
const ownD = () => G.u * (wide() ? .54 : .76)
let ownMemo = ''
function drawOwn() {
  const el = $('owns'), g = V && V.g; if (!el || !G) return; const d = ownD(), dik = G.at(11)[3] > G.at(1)[2]
  const h = !g ? '' : g.owner.map((o, i) => {
    const s = o >= 0 ? seat(o) : null; if (!s) return ''; let [x, y, w, ht] = G.at(i); const sd = Math.floor(i / 10), v = sd % 2 == 1
    // Köşede iki kenarın etiketi üst üste binmesin: geniş olan kenarınki içeri kayar
    if ((i % 10 == 1 || i % 10 == 9) && v == dik) { const ileri = (i % 10 == 1) == (sd > 1); if (v) { ht -= d; if (ileri) y += d } else { w -= d; if (ileri) x += d } }
    const l = Math.min((v ? ht : w) * .94, d * 1.9), [px, py] = [[x + w / 2 - l / 2, y - d], [x + w, y + ht / 2 - l / 2], [x + w / 2 - l / 2, y + ht], [x - d, y + ht / 2 - l / 2]][sd]
    return `<div class="own o${sd} ${g.mort[i] ? 'm' : ''}" style="left:${px.toFixed(1)}px;top:${py.toFixed(1)}px;width:${(v ? d : l).toFixed(1)}px;height:${(v ? l : d).toFixed(1)}px;--o:${A.COLORS[s.color]};--p:${(d * .94).toFixed(1)}px">${A.piece(s.piece, s.color)}</div>`
  }).join('')
  if (ownMemo !== h || !el.firstChild) { ownMemo = h; el.innerHTML = h }
}
/** Piyonlar yer adını kapatmasın diye karenin iç kenarında durur; sahip etiketi varsa onun önünde. Kalabalıkta ortaya doğru dizilir. */
function center(i, k = 0, n = 1) {
  const [x, y, w, h] = G.at(i), sz = G.u * (wide() ? .74 : .86), sd = Math.floor(i / 10), cor = i % 10 == 0, per = Math.min(n, 3), row = Math.floor(k / 3), inRow = Math.min(per, n - row * 3), al = (k % 3 - (inRow - 1) / 2) * sz * .66, dep = row * sz * .74 + (V && V.g && V.g.owner[i] >= 0 ? ownD() + sz * .3 : 0)
  if (cor) { const sx = i == 10 || i == 20 ? 1 : -1, sy = i == 20 || i == 30 ? 1 : -1; return [x + w / 2 + sx * (w * .3 + dep) - sz / 2 + al * .8, y + h / 2 + sy * h * .32 - sz / 2 - al * .8 * sx * sy] }
  const [px, py] = [[x + w / 2 + al, y - dep], [x + w + dep, y + h / 2 + al], [x + w / 2 + al, y + h + dep], [x - dep, y + h / 2 + al]][sd]; return [px - sz / 2, py - sz / 2]
}
function drawTok(sec) {
  const t = $('toks'); if (!t || !G) return; const L = V && V.g ? V.seats.filter(s => pos[s.id] != null && !s.out) : []
  for (const c of Array.from(t.children)) if (!L.some(s => 'k' + s.id == c.id)) c.remove()
  for (const s of L) {
    let e = $('k' + s.id); if (!e) { e = document.createElement('div'); e.id = 'k' + s.id; e.innerHTML = A.piece(s.piece, s.color); t.append(e) }
    const same = L.filter(z => pos[z.id] == pos[s.id]), [x, y] = center(pos[s.id], same.indexOf(s), same.length); e.className = `tok ${V.g.turn == s.id && !V.g.over ? 'turn' : ''} ${s.on ? '' : 'off'}`; e.style.setProperty('--mv', (sec || .3) / (prefs.speed || 9) + 's'); e.style.transform = `translate(${x}px,${y}px)`
  }
}
function markHot() { document.querySelectorAll('.sq.hot').forEach(e => e.classList.remove('hot')); const h = V && V.g ? V.g.au ? V.g.au.sq : V.g.phase == 'BUY' ? (seat(V.g.turn) || {}).pos : hot : -1; if (h >= 0 && $('q' + h)) $('q' + h).classList.add('hot'); hot = -1 }
function drawMoney() { const f = $('fl'); if (!f || !G) return; for (const c of Array.from(f.children)) if (c.id && !money.some(m => 'm' + m.k == c.id)) c.remove(); for (const m of money) if (!$('m' + m.k) && m.p != null) { const [x, y, w, h] = G.at(m.p), d = document.createElement('div'); d.className = 'money ' + (m.neg ? 'neg' : ''); d.id = 'm' + m.k; d.textContent = m.txt; d.style.left = clamp(x + w / 2, G.fs * 4, G.W - G.fs * 4) + 'px'; d.style.top = y + h / 2 + 'px'; f.append(d) } }
const dice = () => `<div class="dice ${rolling ? 'rolling' : ''}">${(rolling ? [0, 1].map(k => `<div class="tum">${[3, 6, 2, 5].map((_, j, l) => A.cube(l[(j + k) % 4], k)).join('')}</div>`) : (faces[0] ? faces : [6, 5]).map(A.cube)).join('')}</div>`
/** Kısmet ve Muhtarlık kartı: desenli arka yüzden döner, her kartın kendi çizimi vardır. */
let flipped = ''
const kart = c => { const k = c.id + ':' + V.g.step, first = flipped != k; flipped = k; return `<div class="kart3 ${c.deck ? 'mu' : 'ki'} ${first ? 'new' : ''}"><div class="kin"><div class="kf"><div class="kt">${c.deck ? 'Muhtarlık' : 'Kısmet'}</div><div class="kp ${Y.card(c.id)}"></div><div class="kx">${esc(c.x)}</div><div class="kn">MultiPoly</div></div><div class="kb"><span>${A.icon(c.deck ? 'local' : 'luck')}</span></div></div></div>` }
const podium = () => { const r = V.g.rank, o = [r[1], r[0], r[2]].filter(x => x != null); return `<div class="pod">${o.map(id => { const s = seat(id), k = r.indexOf(id); return `<div>${A.piece(s.piece, s.color)}<b>${esc(s.name)}</b>${s.worth ? `<span class="sm gold b">${tl(s.worth)}</span>` : ''}<div class="st" style="height:${[4.6, 3.3, 2.4][k]}em;background:linear-gradient(${['#FFE08A,#E0A020', '#F2F7FA,#9DB2C0', '#F0BE95,#B06A38'][k]})">${k + 1}</div></div>` }).join('')}</div>` }
function drawCtr() {
  if (!$('ctr') || !V) return; const v = V, g = v.g, bd = role == 'board', bub = joke ? `<div class="bub">${esc(joke)}</div>` : ''
  const lgo = '<div class="lgo">Multi<i>Poly</i></div>', mid = !g ? '' : g.over ? podium() : g.card && !rolling ? kart(g.card) : dice()
  if (!bd) return put('ctr', `${A.skyline(1)}<div class="in">${g ? `${mid}${bub}${g.over || wide() ? '' : `<div class="lg" style="width:100%">${g.log.slice(-3).reverse().map(e => `<div>${esc(e.x)}</div>`).join('')}</div>`}${wide() || g.over ? '' : lgo}` : `${lgo}<div class="dim">${v.seats.length} oyuncu hazır</div>`}</div>`), tickers()
  const t = todo(), menu = `<div class="row wrap" style="justify-content:center">${t.b || ''}${B('menu', A.icon('menu') + 'Menü', 's')}</div>`
  const inv = `<div class="col" style="gap:.35em"><div class="qrbox" style="width:min(100%,11.5em);margin:0 auto">${QR.svg(link())}</div><div class="mid sm">Okut ve katıl${Sohbet.info ? '' : `. Şifre <b class="gold" style="letter-spacing:.12em">${v.pin}</b>`}</div></div>`
  if (!g) return put('ctr', `${A.skyline(1)}<div class="lobby"><div style="width:15em" class="col"><div class="qrbox">${QR.svg(link())}</div>${Sohbet.info ? Sohbet.card() : `<div class="mid">Şifre <span class="pinline">${v.pin}</span></div>`}</div><div class="col"><div class="lgo" style="font-size:2.4em">Multi<i>Poly</i></div><div class="big">${v.seats.length ? 'Katılanlar' : 'Telefonunla kodu okut, oyuna katıl'}</div><div style="display:grid;grid-template-columns:1fr 1fr;gap:.5em">${v.seats.map(plRow).join('')}</div><div class="dim">${t.say}</div>${menu.replace('justify-content:center', '')}</div></div>`)
  put('ctr', `${A.skyline(1)}<div class="tv3"><div><div class="pls">${v.seats.map(plRow).join('')}</div></div><div style="align-items:center;justify-content:center;text-align:center">${v.rules.minutes && !g.over ? '<div class="dim b" data-clock></div>' : ''}${mid}${g.au ? auBox(g.au) : ''}${bub}<div class="big b">${t.say}</div>${menu}</div><div>${inv}<div class="lg grow">${g.log.slice(-8).reverse().map(e => `<div>${esc(e.x)}</div>`).join('')}</div></div></div>`); tickers()
}
const auBox = a => `<div class="kart au"><div class="kp ${Y.cls(SQ[a.sq].pic)}"></div><h3>${A.icon('gavel')}${a.house ? 'Son ev kimin?' : 'Açık artırma'}</h3><div class="big">${SQ[a.sq].name}</div><div style="font-size:2em" class="aup">${a.by >= 0 ? tl(a.high) : 'Teklif bekleniyor'}</div>${a.by >= 0 ? nm(a.by) : ''}</div>`
function tickers() {
  document.querySelectorAll('[data-cd]').forEach(e => { e.textContent = V && V.g && V.g.au ? Math.max(0, Math.ceil((deadline - Date.now()) / 1000)) + ' sn' : '' }); document.querySelectorAll('[data-ge]').forEach(e => { e.textContent = `Oyun ${Math.max(0, Math.ceil((gatherEnd - Date.now()) / 1000))} sn sonra kendiliğinden sürer` }); document.querySelectorAll('[data-te]').forEach(e => { e.textContent = Math.max(0, Math.ceil((turnEnd - Date.now()) / 1000)) + ' sn' })
  document.querySelectorAll('[data-clock]').forEach(e => { const m = Math.max(0, Math.ceil(V.rules.minutes - V.ms / 60000)); e.textContent = m ? `${m} dk kaldı` : 'Son tur' })
}
setInterval(() => { if (scr == 'game' && V && V.g) tickers() }, 250)
function confetti(on) { let c = $('cf'); if (!on) { if (c) c.remove(); return } if (c || !prefs.speed) return; c = document.createElement('div'); c.id = 'cf'; c.innerHTML = Array.from({ length: 40 }, (_, i) => `<i class="conf" style="left:${(i * 37) % 100}%;background:${A.COLORS[i % 8]};animation-duration:${3 + (i % 7) * .5}s;animation-delay:${-(i % 11) * .4}s"></i>`).join(''); document.body.append(c); setTimeout(() => c.remove(), 15000) }

// Oyuncu sayfası

const gcol = i => SQ[i].group >= 0 ? A.GROUPS[SQ[i].group] : '#3E6478'
const deed = (i, x = '') => { const g = V.g, s = SQ[i], l = g.level[i], full = s.set.length > 1 && s.set.every(j => g.owner[j] == g.owner[i]); return `<button class="deed f ${g.mort[i] ? 'm' : ''} ${full && s.kind == 'LAND' ? 'full' : ''} ${x.includes('sel') ? 'sel' : ''} ${x.includes('no') ? 'no' : ''}" data-a="${x.includes('t:') ? 'tpick' : 'sq'}" data-id="${i}" data-k="d${i}" style="--g:${gcol(i)}"><span class="dp ${Y.cls(SQ[i].pic)}" style="background-position:${Y.focus(SQ[i].pic)}% 60%"><span class="hs">${l == 5 ? A.build(1) : A.build(0).repeat(l)}</span></span><span class="n">${s.name}</span><span class="r">${g.mort[i] ? 'ipotekli' : 'kira ' + rentText(i)}</span></button>` }
function rentNow(i) { const g = V.g, s = SQ[i], o = g.owner[i], same = s.set.filter(j => g.owner[j] == o).length; return s.kind == 'STATION' ? MK.station[same - 1] : s.kind == 'UTILITY' ? null : g.level[i] ? s.rent[g.level[i]] : s.rent[0] * (same == s.set.length ? 2 : 1) }
const rentText = i => { const r = rentNow(i); if (r != null) return tls(r); const k = MK.util[SQ[i].set.every(j => V.g.owner[j] == V.g.owner[i]) ? 1 : 0]; return real() ? `zar x ${tls(k)}` : `zar x${k}` }
const mineOf = id => SQ.map((_, i) => i).filter(i => V.g.owner[i] == id).sort((a, b) => (SQ[a].group < 0 ? 9 : SQ[a].group) - (SQ[b].group < 0 ? 9 : SQ[b].group) || SQ[a].kind.localeCompare(SQ[b].kind) || a - b)
function offerBox(o) {
  const g = V.g, inc = o.to == V.me, a = inc ? o.from : o.to, side = (c, p, j) => { const l = p.map(i => `<div class="row" style="gap:.4em"><i style="width:.8em;height:.8em;border-radius:.25em;flex:none;background:${SQ[i].group >= 0 ? A.GROUPS[SQ[i].group] : '#7F98A8'}"></i>${SQ[i].name}${g.mort[i] ? ' (ipotekli)' : ''}</div>`); if (c) l.push(`<b class="gold">${tl(c)}</b>`); if (j) l.push(`${j > 1 ? j + ' ' : ''}Zindandan çıkış kartı`); return l.join('') || '<span class="dim">Hiçbir şey</span>' }
  const G1 = side(o.gc, o.gp, o.gj), W1 = side(o.wc, o.wp, o.wj)
  return `<div class="offer"><b>${inc ? `${nm(a)} teklif ediyor` : `${nm(a)} için teklifin`}</b><div class="give"><div><h4>Sen verirsin</h4>${inc ? W1 : G1}</div><div><h4>Sen alırsın</h4>${inc ? G1 : W1}</div></div><div class="row">${inc ? B('oacc', 'Kabul et', 'g s grow', `data-id="${o.id}"`) + B('ocnt', 'Karşı teklif', 's grow', `data-id="${o.id}"`) + B('orej', 'Reddet', 's', `data-id="${o.id}"`) : B('orej', 'Geri çek', 's', `data-id="${o.id}"`)}</div></div>`
}
function Player() {
  const v = V, g = v.g, m = me(); if (!m) return ''
  const mine = mineOf(m.id), chips = v.seats.filter(s => s.id != m.id).map(s => `<button class="chip f ${g.wait == s.id ? 'on' : ''} ${s.on && !s.out ? '' : 'off'}" data-a="pl" data-id="${s.id}" data-k="p${s.id}">${A.piece(s.piece, s.color)}${esc(s.name)}${s.bot ? RBT : ''}</button>`).join('')
  const over = g.over ? `<div class="sec card"><h2>Sonuç</h2>${g.rank.map((id, i) => `<div class="row" style="padding:.3em 0"><b class="gold">${i + 1}.</b><b class="grow">${nm(id)}</b><span>${seat(id).worth ? tl(seat(id).worth) : 'İflas'}</span></div>`).join('')}</div>` : ''
  return `<div class="wallet note">${A.note()}${A.piece(m.piece, m.color)}<div class="grow"><div class="m">${tl(m.cash)}</div><div class="dim sm">Toplam servet ${tl(m.worth)}${m.free ? `, ${m.free} çıkış kartı` : ''}</div></div>${m.jail ? '<span class="tagj">Zindanda</span>' : ''}</div>${over}
  ${g.card && g.turn == m.id ? `<div class="sec" style="display:flex;justify-content:center">${kart(g.card)}</div>` : ''}${g.phase == 'BUY' && g.turn == m.id && !g.debt && !g.au ? `<div class="sec">${tapu(m.pos)}</div>` : ''}
  ${g.offers.length ? `<div class="sec"><h2>Teklifler</h2>${g.offers.map(offerBox).join('')}</div>` : ''}
  <div class="sec"><h2>Diğer oyuncular${g.over || m.out ? '' : B('trade', A.icon('swap') + 'Teklif ver', 'g s')}</h2><div class="chips">${chips}</div></div>
  <div class="sec"><h2><span>Tapularım (${mine.length})</span></h2>${mine.length ? `<div class="deeds">${mine.map(i => deed(i)).join('')}</div>` : '<div class="card dim">Henüz tapun yok. Sahipsiz bir yere gelince satın alabilirsin.</div>'}</div>
  <div class="sec"><h2>Son olanlar</h2><div class="lg">${g.log.slice(-10).reverse().map(e => `<div>${esc(e.x)}</div>`).join('')}</div></div>`
}
function Lobby() {
  const v = V, m = me(), oth = v.seats.filter(s => s != m), n = home0().filter(r => r.key != 'botLevel' && v.rules[r.key] != r.def), nb = v.seats.filter(s => s.bot).length
  if (m && !pumping) { form.piece = m.piece; form.color = m.color }
  return `<div class="row card">${`<div style="width:7.5em;flex:none">${qrCard()}</div>`}<div class="grow"><div class="b big">Arkadaşlarını çağır</div><div class="dim sm">Aynı ağdaki telefonla okutsunlar.</div><div style="margin-top:.3em">Şifre <span class="pinline">${v.pin}</span></div></div></div>
  <div class="sec"><h2>Oyuncular (${v.seats.length})</h2><div class="pls">${v.seats.map(s => `<div class="plr">${A.piece(s.piece, s.color)}<b class="grow cut">${esc(s.name)}${s == m ? ' (sen)' : ''}</b>${s.bot ? RBT : ''}${s.on ? '' : '<span class="tag">Bağlı değil</span>'}${v.boss && s != m ? `<button class="btn s f" data-a="kick" data-id="${s.id}">Çıkar</button>` : ''}</div>`).join('')}</div>${v.boss ? `<div class="card col" style="margin-top:.6em"><div class="mrow">${RBT}<b class="grow">Bilgisayar rakip</b><button class="iconb f" data-a="bots" data-v="${nb - 1}" data-k="bt-" ${nb ? '' : 'disabled'} aria-label="Azalt">−</button><b class="gold mid" style="min-width:1.5em">${nb}</b><button class="iconb f" data-a="bots" data-v="${nb + 1}" data-k="bt+" ${v.seats.length < 8 ? '' : 'disabled'} aria-label="Artır">+</button></div>${nb ? power(v.rules, 'rset') : ''}</div>` : ''}</div>
  ${m ? `<div class="sec card col"><div class="row"><b class="grow">Piyonun ve rengin</b>${B('ren', 'Adını değiştir', 's')}</div>${pieces(m.piece, oth.map(s => s.piece))}${colors(m.color, oth.map(s => s.color))}</div>` : ''}
  <div class="sec card"><div class="row"><div class="grow"><b>Kurallar: ${n.length ? n.length == 1 && v.rules.minutes ? 'Süreli' : 'Özel' : 'Klasik'}</b><div class="dim sm">${n.length ? n.map(r => `${r.title}: ${r.choices.find(c => c.v == v.rules[r.key]).t}`).join(', ') : 'Orijinal kurallar, son kalan kazanır.'}</div></div>${B('rules', v.boss ? 'Değiştir' : 'Bak', 's')}</div></div>`
}
function tapu(i) {
  const s = SQ[i], g = V.g, row = (a, b) => `<tr><td>${a}</td><td>${b}</td></tr>`, o = g && g.owner[i] >= 0 ? nm(g.owner[i]) : null, h = V.rules.hotelAt
  let t = ''
  if (s.kind == 'LAND') t = row('Arsa kirası', tl(s.rent[0])) + row('Bütün renk grubu tek kişide', tl(s.rent[0] * 2)) + s.rent.slice(1, h + 1).map((r, k) => row(`<span class="hs">${A.build(0).repeat(k + 1)}</span>`, tl(r))).join('') + row(`<span class="hs">${A.build(1)}</span> Otel`, tl(s.rent[5])) + row('Ev ya da otel dikmek', tl(COST[s.group]))
  else if (s.kind == 'STATION') t = [1, 2, 3, 4].map(n => row(`Sahibinde ${n} tane varsa`, tl(MK.station[n - 1]))).join('')
  else if (s.kind == 'UTILITY') t = row('Tek idare', real() ? `Zar x ${tl(MK.util[0])}` : 'Zarın 4 katı') + row('İki idare', real() ? `Zar x ${tl(MK.util[1])}` : 'Zarın 10 katı')
  return `<div class="tapu" style="--g:${gcol(i)}"><div class="tin"><div class="${Y.cls(SQ[i].pic)} tp"></div><div class="tb"><small>Tapu senedi</small><b>${s.name}</b></div><table class="rent">${t}${row('Fiyatı', tl(s.price))}${row('İpotek değeri', tl(half(s.price)))}${o ? row('Sahibi', o) : ''}</table><div class="seal">${A.seal(o && g ? seat(g.owner[i]) : null)}</div></div></div>`
}
const ABOUT = { START: 'Buradan her geçişte para alırsın.', TAX: 'Buraya gelen vergisini öder.', LUCK: 'Buraya gelen bir Kısmet kartı çeker.', LOCAL: 'Buraya gelen bir Muhtarlık kartı çeker.', JAIL: 'Zara denk gelip buraya konan yalnız ziyaretçidir. Zindana gönderilen çift atarak, para ödeyerek ya da kartla çıkar.', PARK: 'Çayını iç, dinlen. Burada bir şey ödenmez.', GOJAIL: 'Buraya gelen doğruca zindana gider.' }

// Pencereler

const open = (k, o) => { sheet = { k, ...o }; Sheet(); if (TV) focusFirst(true) }
const closeSheet = () => { sheet = null; Sheet(); if (TV) focusFirst() }
function Sheet() {
  const e = $('sheet'); if (!sheet) { e.className = ''; put('sheet', ''); return }
  const c = SH[sheet.k](sheet); if (!c) { sheet = null; e.className = ''; put('sheet', ''); return }
  if (!$('shi')) { e.innerHTML = '<div class="bk" data-a="shut"></div><div class="sh"><div class="hd"><h2 id="sht"></h2><button class="iconb f" data-a="shut" aria-label="Kapat"></button></div><div id="shi" class="col"></div></div>'; delete memo.sheet; e.querySelector('.iconb').innerHTML = A.icon('x') }
  e.className = 'on'; put('sht', c[0]); put('shi', c[1])
}
const SH = {
  sq: ({ id }) => {
    const s = SQ[id], g = V && V.g; if (!s) return
    if (!s.price || !s.set.length) return [s.name, `<div class="${Y.cls(SQ[id].pic)} tp big1"></div><p>${ABOUT[s.kind]}${s.kind == 'TAX' ? ` Tutar: <b>${tl(s.price)}</b>.` : ''}${id == 20 && V && V.rules.pool ? ` Bu oyunda ortada biriken parayı alırsın${g ? `: <b>${tl(g.pot)}</b>` : ''}.` : ''}</p>`]
    let b = ''; const m = me()
    if (g && m && g.owner[id] == m.id && !g.over) {
      const l = g.level[id], X = (a, t, dis) => B('do', t, 's grow', `data-v="${a}" data-id="${id}" data-k="do${a}" ${dis ? 'disabled' : ''}`), set = s.set.every(j => g.owner[j] == m.id), any = s.set.some(j => g.level[j])
      b = `<div class="row wrap">${s.kind == 'LAND' ? X('build', `${l == V.rules.hotelAt ? 'Otel' : 'Ev'} dik, ${tl(COST[s.group])}`, !set || l == 5 || g.debt || g.au) + (l ? X('sell', `Yapı sat, +${tl(half(COST[s.group]))}`) : '') : ''}${g.mort[id] ? X('unmort', `İpoteği kaldır, ${tl(half(s.price) + faiz(s.price))}`, g.debt || g.au) : X('mort', `İpotek et, +${tl(half(s.price))}`, any && s.kind == 'LAND')}</div>${s.kind == 'LAND' && !set ? '<p class="dim sm">Ev dikmek için aynı renkteki bütün yerler senin olmalı.</p>' : ''}`
    } else if (g && m && !m.out && g.owner[id] >= 0 && !g.over) b = B('want', A.icon('swap') + 'Bu yer için teklif ver', 'g', `data-id="${id}"`)
    return [g && g.mort[id] ? 'Tapu (ipotekli)' : 'Tapu', tapu(id) + b]
  },
  pl: ({ id }) => { const s = seat(id), g = V.g; if (!s || !g) return; const l = mineOf(id); return [esc(s.name), `<p class="dim">${SQ[s.pos].name}${s.jail ? ', zindanda' : ''}${s.free ? `, ${s.free} çıkış kartı var` : ''}</p>${l.length ? `<div class="deeds">${l.map(i => deed(i)).join('')}</div>` : '<p class="dim">Tapusu yok.</p>'}${s.out || g.over || !me() || me().out ? '' : B('tradeto', A.icon('swap') + 'Teklif ver', 'g', `data-id="${id}"`)}`] },
  trade: s => {
    const g = V.g, m = me(); if (!g || !m || g.over) return; const oth = V.seats.filter(x => x.id != m.id && !x.out)
    if (!s.to) return ['Kime teklif vereceksin?', oth.map(x => `<button class="sess f" data-a="tto" data-id="${x.id}">${A.piece(x.piece, x.color)}<b class="grow">${esc(x.name)}</b><span class="dim sm">${mineOf(x.id).length} tapu</span></button>`).join('')]
    const t = seat(s.to); if (!t || t.out) return
    const can = i => SQ[i].kind != 'LAND' || !SQ[i].set.some(j => g.level[j]), L = (id, k) => { const l = mineOf(id); return l.length ? `<div class="deeds">${l.map(i => can(i) ? deed(i, 't:' + (s[k].includes(i) ? 'sel' : '')).replace('data-a="tpick"', `data-a="tpick" data-v="${k}"`) : deed(i, 't:no').replace('data-a="tpick"', 'disabled')).join('')}</div>` : '<p class="dim sm">Tapu yok</p>' }
    const st = real() ? MK.steps : [10, 50, 100], step = (k, n, max) => `<button class="btn s f grow" data-a="tcash" data-key="${k}" data-v="${n}" ${n > 0 ? `data-max="${max}"` : ''} data-k="${k}${n}" ${n < 0 ? (s[k] ? '' : 'disabled') : s[k] >= max ? 'disabled' : ''}>${n > 0 ? '+' : ''}${tls(n)}</button>`
    const M = (k, max) => `<b class="big gold mid">${tl(s[k])}</b><div class="row">${st.map(n => step(k, n, max)).join('')}</div><div class="row">${st.map(n => step(k, -n, max)).join('')}</div>`
    const F = (k, n) => n ? `<button class="btn s f ${s[k] ? 'g' : ''}" data-a="tcard" data-key="${k}" data-k="${k}">Zindandan çıkış kartı${s[k] ? ' eklendi' : ''}</button>` : '', empty = !(s.gc || s.wc || s.gp.length || s.wp.length || s.gj || s.wj)
    return [`${s.re ? 'Karşı teklif' : 'Teklif'}: ${esc(t.name)}`, `<div class="card col"><h3>Sen verirsin</h3>${L(m.id, 'gp')}${M('gc', m.cash)}${F('gj', m.free)}</div><div class="card col"><h3>${esc(t.name)} verir</h3>${L(t.id, 'wp')}${M('wc', 99999)}${F('wj', t.free)}</div>${[...s.gp, ...s.wp].some(i => g.mort[i]) ? '<p class="dim sm">İpotekli yeri alan, ipotek değerinin yüzde 10\'unu hemen bankaya öder.</p>' : ''}${B('tsend', 'Teklifi gönder', 'p', empty ? 'disabled' : '')}`]
  },
  offer: ({ id }) => { const o = V.g && V.g.offers.find(x => x.id == id); return o ? ['Teklif', offerBox(o)] : null },
  invite: () => ['Oyuna davet et', `<div style="width:min(100%,19em);margin:0 auto">${qrCard()}</div><p class="mid big">Şifre <span class="pinline">${V.pin}</span></p><p class="mid dim">Aynı ağdaki telefonun kamerasıyla okutun. Bağlantısı kopan da aynı kodla yerine döner.</p>${androidLink()}`],
  menu: () => { const g = V.g; return ['Menü', `${B('invite', A.icon('qr') + 'QR kod ve şifre')}${g && me() && !me().out && !g.over ? B('trade', A.icon('swap') + 'Teklif ver') : ''}${B('rules', 'Oyunun kuralları ve ayarları')}${B('prefs', 'Ses, hız ve görünüm')}${B('help', 'Nasıl oynanır')}${role == 'board' ? B('play', A.icon('me') + 'Oyuncu olarak katıl') : ''}${B('list', 'Oyun listesine dön')}${me() && !g ? B('left', 'Bu oyundan ayrıl', 'bad') : ''}${me() && g && !me().out && !g.over ? B('quit', 'Oyundan çekil', 'bad') : ''}${V.own ? B('close', 'Oturumu kapat', 'bad') : '<p class="dim sm mid">Oturumu yalnız kuran kişi kapatabilir.</p>'}`] },
  rules: () => { const g = V.g, e = V.boss && !g; return ['Kurallar', `${g ? '<p class="dim">Oyun başladığı için kurallar kilitli.</p>' : e ? '' : '<p class="dim">Kuralları oyunu kuran değiştirebilir.</p>'}${market(V.rules, !e)}<div class="card">${ruleList(V.rules, 'rset', !e)}</div>${e && home0().some(r => r.key != 'botLevel' && V.rules[r.key] != r.def) ? B('rclassic', 'Klasiğe dön') : ''}`] },
  prefs: () => ['Ayarlar', `<div class="card"><div class="rule"><h3>Ses</h3>${seg('pref', 'sound', [[1, 'Açık'], [0, 'Kapalı']], prefs.sound ? 1 : 0)}</div><div class="rule"><h3>Animasyon hızı</h3>${seg('pref', 'speed', [[.7, 'Yavaş'], [1, 'Normal'], [1.8, 'Hızlı'], [0, 'Kapalı']], prefs.speed)}</div><div class="rule"><h3>Görünüm</h3>${seg('pref', 'theme', [['gece', 'Boğaz gecesi'], ['gunduz', 'Gündüz'], ['erguvan', 'Erguvan']], prefs.theme)}</div><div class="rule"><h3>Süslemeler</h3><p class="dim sm">Televizyon yavaşlarsa Az seç: hareketli manzara ve efektler kapanır.</p>${seg('pref', 'fancy', [[1, 'Tam'], [0, 'Az']], prefs.fancy ? 1 : 0)}</div><div class="rule"><h3>Şakacı mod</h3><p class="dim sm">Oyunun olaylarına kısa espriler ekler.</p>${seg('pref', 'jokes', [[1, 'Açık'], [0, 'Kapalı']], prefs.jokes ? 1 : 0)}</div></div><p class="dim sm mid">Bu ayarlar yalnız bu cihaz için geçerlidir.</p>`],
  help: () => ['Nasıl oynanır', HELP.map(([h, t]) => `<div><b class="gold">${h}</b><p>${t}</p></div>`).join('')],
  ask: s => [s.t, `<p>${s.x}</p><div class="row">${B('yes', s.y, (s.bad ? 'bad' : 'p') + ' grow')}${B('shut', 'Vazgeç', (s.bad ? 'p ' : '') + 'grow')}</div>`],
  pin: () => ['Yeni şifre', dots() + keypad()],
  name: () => ['Adın', `<input class="inp f" id="nname" data-k="nname" maxlength="14" value="${esc(form.name)}">${B('nsave', 'Kaydet', 'p')}`],
}
const HELP = [['Tek başına', 'Oyunu telefonunda kur, "Oyuncu + tahta"yı ve kaç bilgisayar rakip istediğini seç. Rakipler alır, satar, artırmaya girer, teklif verir ve teklifine cevap yazar. Sen iflas edersen oyun biter.'], ['Amaç', 'Yer al, kira topla, ev ve otel dik. Diğerleri iflas edince ya da süre dolunca en zengin oyuncu kazanır.'], ['Sıra sende', 'Telefonundan zar at. Çift gelirse bir daha atarsın, üst üste üçüncü çift zindana gönderir.'], ['Satın alma', 'Sahipsiz yere gelince satın alabilirsin. Almazsan açık artırma başlar ve herkes fiyat verebilir.'], ['Kira', 'Başkasının yerine gelince kira kendiliğinden ödenir. Aynı renkteki bütün yerler bir kişideyse arsa kirası iki katıdır.'], ['Ev ve otel', 'Renk grubunu tamamlayınca tapuna dokunup ev dikersin. Dört evden sonra otel gelir.'], ['Teklif', 'İstediğin an bir oyuncuya tapu, para ya da çıkış kartı önerebilirsin. Karşı taraf kabul eder, reddeder ya da karşı teklif verir.'], ['Para bitince', 'Yapılarını yarı fiyatına sat, tapularını ipotek et ya da teklif ver. Yine yetmezse iflas edersin.'], ['Bağlantı koparsa', 'Yerin durur. Sıran gelince kısa süre beklenir, sonra oyun yalnız zorunlu hamleyi yapar. Dönünce kaldığın yerden oynarsın.']]
const androidLink = () => !N && /Android/.test(navigator.userAgent) ? `<a class="btn s" href="intent://${location.host}/?s=${ses}&p=${V.pin}&d=${dev}#Intent;scheme=multipoly;package=com.virtus.tombala;S.browser_fallback_url=${encodeURIComponent(location.href)};end">Uygulamada aç</a>` : ''
const ask = (t, x, y, f, bad) => { open('ask', { t, x, y, f, bad }) }

// Dokunmalar

/** Kurulumda seçimleri ekranda tutar ve fiyatları sunucuya sorar; kurulmuş oyunda sunucuya bildirir. */
function setRules(v) { if (scr == 'setup') { Object.assign(setup.v, v); send({ t: 'price', rules: setup.v }); draw() } else send({ t: 'rules', v }) }
const ACT = {
  shut: closeSheet, yes: () => { const f = sheet.f; closeSheet(); f() }, here: () => { $('net').className = ''; connect() },
  new: () => { setup = newSetup(); scr = 'setup'; setRules({}); if (TV) focusFirst(true) }, home: () => { scr = 'home'; draw() }, list: () => leave(), scan: () => N.scan(), exit: () => GUEST ? Sohbet.exit() : N.exit(),
  del: d => { const r = home.rooms.find(x => x.id == d.id); if (!r) return; const st = r.over ? 'Bu oyun bitti.' : r.started ? `Bu oyun yarım, daha bitmedi.${r.on ? ` Şu an ${r.on} kişi oynuyor, oyun onlar için de kapanır.` : ''}` : 'Bu oyun henüz başlamadı.'; ask('Emin misin?', `<b>${esc(r.name)}</b> silinsin mi? ${st} Silinen oyun geri getirilemez.${r.where == 'copy' ? ' Oyunu yürüten cihaz şu an ağda değil; ikiniz aynı ağdayken oradan da silinir.' : ''}`, 'Sil', () => send({ t: 'del', id: r.id }), 1) },
  open: d => { const r = home.rooms.find(x => x.id == d.id); if (!r) return; role = TV ? 'board' : 'play'; if (r.where == 'copy') return ask('Oyunu buradan sürdür?', 'Bu oyunu yürüten cihaz şu an ağda görünmüyor. Kayıtlı kopyasıyla bu telefondan devam edebilirsin.', 'Buradan sürdür', () => send({ t: 'open', id: r.id })); send({ t: 'open', id: r.id, role }) },
  sbots: d => { setup.bots = +d.v; draw() }, bots: d => send({ t: 'bots', n: +d.v }), solo: () => send({ t: 'start', bots: 3 }),
  srole: d => { setup.role = d.v; draw() }, smode: d => { setup.mode = d.v; const { money, mMin, mMax, mStart, botLevel } = setup.v, def = { ...newSetup().v, money, mMin, mMax, mStart, botLevel }; if (d.v == 'classic') setup.v = def; if (d.v == 'timed') setup.v = { ...def, minutes: 60 }; setRules({}) }, mstep: d => { const v = scr == 'setup' ? setup.v : V.rules, x = mNext(v, d.key, +d.v); if (x != null) setRules({ [d.key]: x }) }, mauto: () => setRules({ mStart: 0 }), mreset: () => setRules({ mMin: spec('mMin').def, mMax: spec('mMax').def, mStart: 0 }), srule: d => setRules({ [d.key]: +d.v }), sclassic: () => setRules(newSetup().v),
  spin: () => { pinText = ''; open('pin', { f: p => { setup.pin = p; draw() } }) }, spinr: () => { setup.pin = newSetup().pin; draw() },
  create: () => { role = setup.role; const n = $('sname') ? $('sname').value : setup.name; send({ t: 'create', name: n, pin: setup.pin, rules: setup.v, bots: setup.bots, role, dev }) },
  key: d => { if (d.v == 'Sil') pinText = pinText.slice(0, -1); else if (d.v == 'Tamam') { if (pinText.length != 4) return; const p = pinText; pinText = ''; if (sheet && sheet.k == 'pin') { const f = sheet.f; closeSheet(); return f(p) } pin = p; if (pickHome) { send({ t: 'open', id: pickHome, pin: p, role }); scr = 'home' } else send({ t: 'hello', s: ses, dev, pin, role }); return } else if (pinText.length < 4) { pinText += d.v; if (pinText.length == 4 && scr == 'pin' && !sheet) return ACT.key({ v: 'Tamam' }) } draw() },
  wtab: d => { whoTab = d.v; draw(); if (TV) focusFirst(true) }, claim: d => send({ t: 'claim', seat: +d.id }), watch: () => { role = 'board'; setUrl(); scr = 'wait'; connect() },
  join: () => { form.name = $('pname').value.trim(); store.set('name', form.name); store.set('piece', form.piece); store.set('color', form.color); if (!form.name) { $('pname').focus(); return toast('Adını yaz') } send({ t: 'join', ...form }) },
  piece: d => { form.piece = +d.v; if (scr == 'game') send({ t: 'edit', piece: form.piece }); else { keep(); draw() } }, color: d => { form.color = +d.v; if (scr == 'game') send({ t: 'edit', color: form.color }); else { keep(); draw() } },
  chat: () => Sohbet.show(),
  play: () => { closeSheet(); role = 'play'; setUrl(); scr = 'wait'; V = null; whoTab = null; connect() }, page: d => gotoPage(d.v), invite: () => open('invite'), menu: () => open('menu'), rules: () => open('rules'), prefs: () => open('prefs'), help: () => open('help'), sq: d => open('sq', { id: +d.id }), pl: d => open('pl', { id: +d.id }), see: d => { document.querySelectorAll('.toast.ask').forEach(e => e.remove()); open('offer', { id: +d.id }) },
  start: () => send({ t: 'start' }), go: () => send({ t: 'go' }), again: () => send({ t: 'again' }), nudge: () => send({ t: 'nudge' }), kick: d => send({ t: 'kick', seat: +d.id }), rset: d => send({ t: 'rules', v: { [d.key]: +d.v } }), rclassic: () => send({ t: 'rules', classic: true }),
  act: d => act(d.v), bid: d => act('bid', { v: +d.v }), do: d => act(d.v, { p: +d.id }), oacc: d => { act('accept', { id: +d.id }); if (sheet && sheet.k == 'offer') closeSheet() }, orej: d => { act('reject', { id: +d.id }); if (sheet && sheet.k == 'offer') closeSheet() },
  ocnt: d => { const o = V.g.offers.find(x => x.id == d.id); open('trade', { to: o.from, re: o.id, gc: o.wc, gp: [...o.wp], gj: o.wj, wc: o.gc, wp: [...o.gp], wj: o.gj }) },
  trade: () => { const l = V.seats.filter(s => s.id != V.me && !s.out); open('trade', { to: l.length == 1 ? l[0].id : 0, gc: 0, gp: [], gj: 0, wc: 0, wp: [], wj: 0 }) }, tradeto: d => open('trade', { to: +d.id, gc: 0, gp: [], gj: 0, wc: 0, wp: [], wj: 0 }), tto: d => { sheet.to = +d.id; Sheet() }, want: d => open('trade', { to: V.g.owner[d.id], gc: 0, gp: [], gj: 0, wc: 0, wp: [+d.id], wj: 0 }),
  tpick: d => { const l = sheet[d.v], i = +d.id; sheet[d.v] = l.includes(i) ? l.filter(x => x != i) : [...l, i]; Sheet() }, tcash: d => { sheet[d.key] = clamp(sheet[d.key] + +d.v, 0, d.max != null ? +d.max : 99999); Sheet() }, tcard: d => { sheet[d.key] = sheet[d.key] ? 0 : 1; Sheet() },
  tsend: () => { const s = sheet; act('offer', { to: s.to, re: s.re || -1, gc: s.gc, gp: s.gp, gj: s.gj, wc: s.wc, wp: s.wp, wj: s.wj }); closeSheet(); toast('Teklif gönderildi') },
  raise: () => { gotoPage('pl'); toast('Bir tapuna dokun: yapı sat ya da ipotek et. Teklif de verebilirsin.', '', '', 5000) }, broke: () => ask('İflas ediyor musun?', 'Tapuların ve paran alacaklıya geçer, oyundan çıkarsın.', 'İflas et', () => act('broke')), quit: () => ask('Oyundan çekiliyor musun?', 'Tapuların satışa çıkar ve bu oyuna dönemezsin. Yalnız ara vermek istiyorsan sayfayı kapatman yeter, yerin durur.', 'Çekil', () => act('quit')),
  left: () => { closeSheet(); send({ t: 'leave' }) }, close: () => ask('Oturum kapansın mı?', 'Oyun herkes için biter ve kaydı silinir. Sonra devam etmek istiyorsanız kapatma, yalnız listeden çık.', 'Oturumu kapat', () => send({ t: 'close' })),
  ren: () => { form.name = me().name; open('name') }, nsave: () => { form.name = $('nname').value.trim(); store.set('name', form.name); send({ t: 'edit', name: form.name }); closeSheet() },
  pref: d => { const k = d.key; prefs[k] = k == 'theme' ? d.v : k == 'speed' ? +d.v : d.v == '1'; if (k == 'fancy') prefs.full = prefs.fancy; usePrefs(); Sheet(); SND.play('step') },
}
const keep = () => { if ($('pname')) form.name = $('pname').value }
document.addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (!b || b.disabled) return; if (setup && $('sname')) setup.name = $('sname').value; keep(); const f = ACT[b.dataset.a]; if (f) f(b.dataset) })
document.addEventListener('input', e => { if (e.target.id == 'pname') form.name = e.target.value; if (e.target.id == 'sname') setup.name = e.target.value })
addEventListener('resize', () => { geoKey = ''; draw(); if (scr == 'game' && $('g') && $('g').dataset.k == 'p') gotoPage(page, true) })

// Kumanda

const layer = () => $('net').className ? $('net') : sheet ? $('sheet') : $('app')
const focusables = () => Array.from(layer().querySelectorAll('button.f:not([disabled]),input.f,.keys button:not([disabled])')).filter(e => e.offsetParent)
/** Kumandayla gezinme başlamadıysa liste geldiğinde açık oyun seçilir. */
let moved = false
function focusFirst(force) { setTimeout(() => { const l = focusables(); if (l.length && (force || !l.includes(document.activeElement))) ((scr == 'home' && !sheet && l.find(e => e.dataset.a == 'open')) || l.find(e => e.classList.contains('p')) || l.find(e => e.dataset.a != 'shut') || l[0]).focus() }, 30) }
document.addEventListener('keydown', e => {
  const D = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key]
  if (!D) { if (e.key == 'Enter' && TV && document.activeElement === document.body) { focusFirst(true); return setTimeout(() => document.activeElement !== document.body && document.activeElement.click(), 80) } if (e.key == 'Enter' && e.target.tagName == 'INPUT') { const i = e.target; if (N && N.type && i.dataset.k && N.type(i.dataset.k, i.placeholder || { sname: 'Oyunun adı', nname: 'Adın' }[i.dataset.k] || '', i.value, i.maxLength)) return e.preventDefault(); e.target.blur(); focusFirst(true) } if (/^\d$/.test(e.key) && e.target.tagName != 'INPUT' && (scr == 'pin' || (sheet && sheet.k == 'pin'))) ACT.key({ v: e.key }); return }
  if (e.target.tagName == 'INPUT' && D[0]) return
  moved = true; const l = focusables(), f = document.activeElement; if (!l.length) return; e.preventDefault(); if (!l.includes(f)) return focusFirst(true)
  const r = f.getBoundingClientRect(); let best = null, bs = 1e9
  for (const x of l) { if (x === f) continue; const q = x.getBoundingClientRect(); const dx = Math.max(q.left - r.right, r.left - q.right, 0), dy = Math.max(q.top - r.bottom, r.top - q.bottom, 0), cx = (q.left + q.right - r.left - r.right) / 2, cy = (q.top + q.bottom - r.top - r.bottom) / 2; const fw = D[0] ? cx * D[0] : cy * D[1], sd = D[0] ? dy : dx, gap = D[0] ? dx : dy; if (fw <= 2 || (D[0] ? dy > 0 && dx == 0 : dx > 0 && dy == 0)) continue; const s = gap + sd * 2.5 + Math.abs(D[0] ? cy : cx) * .15; if (s < bs) { bs = s; best = x } }
  if (best) { best.focus({ preventScroll: true }); best.scrollIntoView({ block: 'nearest' }) }
})
window.appBack = () => { if (sheet) { closeSheet(); return true } if (scr == 'setup' || (scr == 'pin' && pickHome)) { pickHome = null; scr = 'home'; draw(); return true } if (scr == 'home') return false; ask('Oyun listesine dönülsün mü?', 'Oturum açık kalır, istediğin zaman geri gelebilirsin.', 'Listeye dön', () => leave()); return true }
/** Uygulamanın yazı penceresinden gelen metin. */
window.typed = (k, t) => { const i = document.querySelector(`input[data-k="${k}"]`); if (i) { i.value = t; i.dispatchEvent(new Event('input', { bubbles: true })); i.focus() } }
/** Uygulamadaki tarayıcı QR'ı okudu. */
window.scanned = t => { if (/^https:\/\/[^/]+\/oyun\/poly\/\?o=[a-z0-9]+&k=[a-z0-9]+&s=\w+&p=\d+$/.test(t)) { location.href = t; return } const m = /^http:\/\/((?:\d+\.){3}\d+:\d+)\/(?:\?(.*))?$/.exec(t); if (!m) return toast('Bu bir MultiPoly kodu değil', 'err'); const q = new URLSearchParams(m[2] || ''); role = 'play'; location.href = q.get('s') ? url('http://' + m[1], q.get('s'), q.get('p')) : `http://${m[1]}/?d=${dev}` }

let SPEC = [], chatOn = false, chatN = 0
// Sohbet: televizyonda tahtanın ortasındaki boşlukta, telefonda üçüncü sekme
window.onChat = (on, n) => { if (on == chatOn && n == chatN) return; chatOn = on; chatN = n; drawTabs() }
Sohbet.tint = c => A.COLORS[c]; Sohbet.turn = () => V && V.g && !V.g.over && !V.gather && V.g.wait == V.me; Sohbet.tab = () => !!$('tabs')
Sohbet.at = () => { const c = $('ctr'); if (!c || !V || !V.g || V.g.over) return null; const r = c.getBoundingClientRect(); if (role != 'board') { const l = c.querySelector('.lgo'); if (!l || page != 'bd' || wide() || sheet) return null; const y = l.getBoundingClientRect().bottom + 8; return { x: r.left + r.width * .05, y, w: r.width * .9, h: r.bottom - y - 10, max: 3 } } return { x: r.left + r.width * .31, y: r.top + r.height * .8, w: r.width * .38, h: r.height * .14, fs: r.height / 27, max: 3 } }
Sohbet.start()
if (GUEST) { connect(); draw() } else fetch('tahta.json').then(r => r.json()).then(d => { useMarket(d.market); SPEC = d.spec; setUrl(); connect(); draw(); addEventListener('load', () => draw()); if (document.fonts) document.fonts.ready.then(() => { geoKey = ''; draw() }) })
