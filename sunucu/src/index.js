// TV Oyunları aktarma sunucusu. Oyunu kuran cihaz yürütür; burası yalnız açık oyunların listesini tutar, parolayı denetler
// ve kuranla uzaktan katılanlar arasında mesaj taşır. Oyunun kuralını, elini, kartını bilmez ve hiçbir mesajı saklamaz.
//
// Kuran:   POST /api/kur {yeni:1,kod,sahip,game,name,ver,q,lock,hide} → {id,key,kod};  WS /kuran?id=&key=
// Katılan: GET /api/odalar;  GET /api/kod?k=<6 rakam> → {id,k,game,q,name};  POST /api/gir {id,pin} → {k,game,q};  WS /ws?o=<id>&k=<k>
// Davet bağlantısı: /k/<6 rakam>. Şifreyi ve kimin gireceğini kuran cihaz denetler (poly/Door.kt).
// 1.22 ve öncesi parolayı buraya bildirir (pin); o oyunların parolası eskisi gibi burada denetlenir.
// Kuranla konuşma, ilk satırı başlık olan düz yazıdır. Kurana: "+3" katıldı, "-3" ayrıldı, "3\n<mesaj>" 3'ün mesajı.
// Kurandan: "3\n<mesaj>" ya da "3,4\n<mesaj>" o kişilere, "!\n{json}" sunucuya (info, bye, close).
import { DurableObject } from 'cloudflare:workers'
import salon from './salon.html'

const AD = { tombala: 'Tombala', poly: 'MultiPoly', bilgi: 'Çok Bilmiş', uno: 'TVuno', okey: 'Okey', scrub: 'scrubTV', 'scrub-en': 'scrubTV English', batak: 'Batak', pis: 'Pis Yedili', tabu: 'TabuTV' }, GAMES = Object.keys(AD)
const DAY = 86400e3, MIN = 60e3, MAX_ROOMS = 300, MAX_PER_IP = 12, MAX_GUESTS = 24
/** Sayfanın nabzı: sunucuyu uyandırmadan cevaplanır, bu yüzden boş duran oyun ücretsiz süreyi harcamaz. */
const BEAT = '{"t":"p"}'
const ANY = { 'Access-Control-Allow-Origin': '*' }
const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', ...ANY } })
const key = (n = 24) => [...crypto.getRandomValues(new Uint8Array(n))].map(b => 'abcdefghjkmnpqrstuvwxyz23456789'[b % 31]).join('')
const clean = (s, n) => String(s ?? '').replace(/[\u0000-\u001f<>]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, n)
const hash = async s => [...new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s)))].map(b => b.toString(16).padStart(2, '0')).join('')
const okPin = p => /^\d{4,8}$/.test(p), okKod = k => /^\d{6}$/.test(k || '')
/** Oyunun adresine eklenenler; davetle gelen sayfa kodu da bilir, bağlantı koparsa oyunu yeniden onunla bulur. */
const query = a => `o=${a.id}&k=${a.k}&c=${a.kod}${a.q ? '&' + a.q : ''}`

export default {
  async fetch(req, env) {
    const u = new URL(req.url), p = u.pathname, ip = req.headers.get('CF-Connecting-IP') || 'yerel'
    const list = () => env.LISTE.get(env.LISTE.idFromName('liste')), room = id => /^[a-z0-9]{10}$/.test(id || '') ? env.ODA.get(env.ODA.idFromName(id)) : null
    if (req.method == 'OPTIONS') return new Response(null, { headers: { ...ANY, 'Access-Control-Allow-Methods': 'GET, POST', 'Access-Control-Allow-Headers': 'Content-Type' } })
    try {
      if (p == '/' || p == '/online') return new Response(salon, { headers: { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-cache' } })
      if (p == '/api/odalar') return json({ rooms: await list().open() })
      if (p == '/api/kod' || /^\/k\/[^/]*$/.test(p)) {
        const web = p != '/api/kod', kod = web ? p.slice(3) : u.searchParams.get('k'), f = okKod(kod) ? await list().find(kod, await hash('ip' + ip)) : { err: 'Kod 6 rakam olmalı', code: 400 }
        let a = f; if (f.id) { a = await room(f.id).ticket(); a.kod = kod }
        if (!web) return json(a, a.err ? a.code : 200)
        if (a.err || a.old || a.game == 'tombala') return new Response(null, { status: 302, headers: { Location: '/?' + (a.err ? 'yok=1' : a.old ? 'eski=' + a.id : 'izle=1'), 'Cache-Control': 'no-store' } })
        return new Response(davet(a), { headers: { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store', 'Referrer-Policy': 'no-referrer' } })
      }
      if (p == '/api/kur' && req.method == 'POST') {
        const m = await body(req), pin = String(m.pin ?? ''), old = !m.yeni
        if (!GAMES.includes(m.game)) return json({ err: 'Bu oyun online oynanmıyor' }, 400)
        if (old && !okPin(pin)) return json({ err: 'Parola 4 ile 8 rakam arasında olmalı' }, 400)
        const id = key(10), k = key(), o = { id, game: m.game, name: clean(m.name, 24) || 'TV Oyunları', ver: clean(m.ver, 12), step: 'LOBBY', n: 0, at: Date.now(), ...(old ? { old: true } : { lock: !!m.lock, hide: !!m.hide }) }
        const a = await list().add(o, await hash('ip' + ip), okKod(m.kod) ? m.kod : '', m.sahip ? await hash('sahip' + m.sahip) : ''); if (a.err) return json({ err: a.err }, 429)
        if (a.was) await room(a.was).replace()
        o.kod = a.kod; await room(id).make(o, old ? pin : '', k, clean(m.q, 200)); return json({ id, key: k, kod: a.kod })
      }
      if (p == '/api/gir' && req.method == 'POST') { const m = await body(req), r = room(m.id); if (!r) return json({ err: 'Bu oyun kapanmış' }, 404); const a = await r.enter(String(m.pin ?? ''), await hash('ip' + ip)); return json(a, a.k ? 200 : a.code) }
      if (p == '/ws' || p == '/kuran') {
        if (req.headers.get('Upgrade')?.toLowerCase() != 'websocket') return json({ err: 'WebSocket gerekiyor' }, 426)
        const r = room(u.searchParams.get(p == '/ws' ? 'o' : 'id')); return r ? r.fetch(req) : new Response(null, { status: 404 })
      }
      if (p.startsWith('/oyun/') && (req.method == 'GET' || req.method == 'HEAD')) return page(req, env, p.slice(6))
    } catch (e) { console.error(e); return json({ err: 'Sunucuda bir sorun oldu, biraz sonra yeniden dene' }, 500) }
    return new Response('Bulunamadı', { status: 404, headers: { 'Content-Type': 'text/plain; charset=utf-8' } })
  }
}

async function body(req) { const t = await req.text(); if (t.length > 2000) throw new Error('uzun istek'); return JSON.parse(t || '{}') }

/** Davet bağlantısının sayfası: mesajda oyunun adı görünür, tarayıcı hemen oyuna geçer. */
const davet = a => `<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${AD[a.game]} daveti</title><meta property="og:title" content="${AD[a.game]} oynuyoruz, gel!"><meta property="og:description" content="Dokun, adını yaz, telefonundan katıl. Uygulama gerekmez."><meta property="og:site_name" content="TV Oyunları"><style>body{background:#1B1446;color:#fff;font:18px system-ui;text-align:center;padding-top:40vh}a{color:#FFD04A}</style></head><body><a href="/oyun/${a.game}/?${query(a).replace(/&/g, '&amp;')}">${AD[a.game]} açılıyor</a><script>location.replace(${JSON.stringify(`/oyun/${a.game}/?${query(a)}`).replace(/</g, '\\u003c')})</script></body></html>`

/** Oyun sayfası. Ortak dosyalar, uygulamadaki sırayla öteki oyunların klasöründe aranır. */
async function page(req, env, path) {
  const [game, ...rest] = path.split('/'), dir = game == 'scrub-en' ? 'scrub' : game, name = rest.join('/') || 'index.html'
  if (!GAMES.includes(game) || game == 'tombala' || /\.\.|\.(bin|tsv|txt|tam|kok|ekli|kart|bilinen)$/.test(name)) return new Response('Bulunamadı', { status: 404 })
  if (!rest.length) return Response.redirect(new URL('/oyun/' + game + '/' + new URL(req.url).search, req.url), 302)
  for (const d of [...new Set([dir, 'iskambil', 'bilgi', 'poly', 'uno', 'okey', 'tabu'])]) {
    const r = await env.SAYFA.fetch(new Request(new URL('/' + d + '/' + name, req.url), { method: req.method, headers: req.headers }))
    if (r.status == 404) continue
    const h = new Headers(r.headers); h.set('Cache-Control', /\.(ttf|mp3)$/.test(name) ? 'public, max-age=86400' : 'no-cache'); h.set('Referrer-Policy', 'no-referrer')
    return new Response(r.body, { status: r.status, headers: h })
  }
  return new Response('Bulunamadı', { status: 404 })
}

/** Açık online oyunların listesi. Oyuncu adı tutulmaz. */
export class Liste extends DurableObject {
  constructor(ctx, env) { super(ctx, env); const q = ctx.storage.sql; this.miss = new Map()
    q.exec('CREATE TABLE IF NOT EXISTS oda (id TEXT PRIMARY KEY, ip TEXT, up INTEGER, m TEXT)'); q.exec('CREATE TABLE IF NOT EXISTS kod (kod TEXT PRIMARY KEY, id TEXT, sahip TEXT)')
  }
  /** Gizli (tek başına oynanan) oyunlar listede görünmez, koduyla bulunur. */
  open() { return this.ctx.storage.sql.exec('SELECT m FROM oda WHERE up = 1').toArray().map(r => JSON.parse(r.m)).filter(o => !o.hide).sort((a, b) => b.at - a.at) }
  /** Odayı ekler ve kodunu verir. Aynı cihaz aynı kodla yeniden kurarsa eski odası ([was]) yerini yenisine bırakır. */
  add(o, ip, want, sahip) {
    const q = this.ctx.storage.sql; let was = null
    if (want) { const r = q.exec('SELECT id, sahip FROM kod WHERE kod = ?', want).toArray()[0]; if (r) { if (sahip && r.sahip == sahip) { was = r.id; this.del(r.id) } else want = '' } }
    if (q.exec('SELECT COUNT(*) n FROM oda WHERE ip = ?', ip).one().n >= MAX_PER_IP) return { err: 'Bu evden çok sayıda oyun açık, önce birini kapat' }
    if (q.exec('SELECT COUNT(*) n FROM oda').one().n >= MAX_ROOMS) return { err: 'Şu an çok fazla oyun açık, biraz sonra dene' }
    while (!want || q.exec('SELECT 1 FROM kod WHERE kod = ?', want).toArray().length) want = String(100000 + crypto.getRandomValues(new Uint32Array(1))[0] % 900000)
    o.kod = want; q.exec('INSERT INTO oda VALUES (?, ?, 0, ?)', o.id, ip, JSON.stringify(o)); q.exec('INSERT INTO kod VALUES (?, ?, ?)', want, o.id, sahip || ''); return { kod: want, was }
  }
  /** Kodun odası. Rastgele kod deneyen adres bir süre bekletilir. */
  find(kod, ip) {
    const t = Date.now(), a = this.miss.get(ip) || { n: 0, t }; if (t - a.t > MIN) { a.n = 0; a.t = t }
    if (a.n >= 20) return { err: 'Çok fazla yanlış kod girildi, bir dakika bekle', code: 429 }
    const r = this.ctx.storage.sql.exec('SELECT id FROM kod WHERE kod = ?', kod).toArray()[0]; if (r) return { id: r.id }
    a.n++; if (this.miss.size > 500) this.miss.clear(); this.miss.set(ip, a); return { err: 'Bu kodla açık oyun yok', code: 404 }
  }
  put(o, up) { this.ctx.storage.sql.exec('UPDATE oda SET up = ?, m = ? WHERE id = ?', up ? 1 : 0, JSON.stringify(o), o.id) }
  del(id) { const q = this.ctx.storage.sql; q.exec('DELETE FROM oda WHERE id = ?', id); q.exec('DELETE FROM kod WHERE id = ?', id) }
}

/** Bir online oyun: kuranın bağlantısı ve uzaktan katılanlar. */
export class Oda extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env); this.rate = new Map()
    ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair(BEAT, BEAT))
    ctx.blockConcurrencyWhile(async () => { this.m = await ctx.storage.get('m') })
  }
  list() { return this.env.LISTE.get(this.env.LISTE.idFromName('liste')) }
  host() { return this.ctx.getWebSockets('kuran').find(w => w.readyState == 1) }
  guests() { return this.ctx.getWebSockets('uzak').filter(w => w.readyState == 1) }
  save() { return this.ctx.storage.put('m', this.m) }
  tell(up = !!this.host()) { return this.list().put(this.m.o, up) }

  async make(o, pin, k, q) {
    const salt = key(); this.m = { o, salt, pin: pin && await hash(salt + pin), key: await hash(k), k: key(), q, last: Date.now(), lost: Date.now(), bad: 0, until: 0, ips: {}, i: 0 }
    await this.save(); await this.ctx.storage.setAlarm(Date.now() + MIN)
  }

  /** Kodla gelene giriş anahtarı; eski uygulamanın kurduğu oyun parolasını yine ister. */
  ticket() { const m = this.m; if (!m || !this.host()) return { err: 'Bu oyun şu an kapalı', code: 404 }; const o = m.o, a = { id: o.id, game: o.game, name: o.name }; return o.old ? { ...a, old: true } : { ...a, k: m.k, q: m.q, lock: !!o.lock } }
  /** Aynı cihaz oyunu yeniden kurdu: ekranlar kapanmaz, koduyla yeni odayı bulur. */
  async replace() { for (const w of this.ctx.getWebSockets()) this.shut(w, 4000, 'yeniden'); this.m = null; await this.ctx.storage.deleteAlarm(); await this.ctx.storage.deleteAll() }

  /** Doğru parolaya giriş anahtarı verir. Parolasız oyuna herkes ulaşır, kimin gireceğini kuran seçer. Art arda yanlış girenin bekleme süresi her seferinde ikiye katlanır. */
  async enter(pin, ip) {
    const m = this.m, t = Date.now(); if (!m || !this.host()) return { err: 'Bu oyun şu an kapalı', code: 404 }
    const a = m.ips[ip] || { n: 0, until: 0 }, wait = Math.max(a.until, m.until) - t
    if (wait > 0) return { err: 'Çok fazla yanlış parola girildi, biraz bekle', wait: Math.ceil(wait / 1000), code: 429 }
    if (!m.pin || okPin(pin) && await hash(m.salt + pin) == m.pin) { delete m.ips[ip]; await this.save(); return { k: m.k, game: m.o.game, ver: m.o.ver, q: m.q } }
    a.n++; if (a.n >= 5) a.until = t + Math.min(30, 2 ** (a.n - 5)) * MIN
    // Adres değiştirerek deneyenlere karşı oyunun tamamı için de sınır vardır
    if (++m.bad >= 40 && m.bad % 10 == 0) m.until = t + MIN
    m.ips[ip] = a; const l = Object.keys(m.ips); if (l.length > 200) delete m.ips[l[0]]
    await this.save(); return { err: a.n >= 5 ? 'Parola yanlış, biraz bekleyip yeniden dene' : 'Parola yanlış', wait: a.until > t ? Math.ceil((a.until - t) / 1000) : 0, code: 403 }
  }

  async fetch(req) {
    const u = new URL(req.url), m = this.m, host = u.pathname == '/kuran'
    if (!m) return new Response(null, { status: 404 })
    if (host ? await hash(u.searchParams.get('key') || '') != m.key : u.searchParams.get('k') != m.k) return new Response(null, { status: 403 })
    if (!host && !this.host()) return new Response(null, { status: 503 })
    if (!host && this.guests().length >= MAX_GUESTS) return new Response(null, { status: 429 })
    const [a, b] = Object.values(new WebSocketPair())
    if (host) {
      // Kuran yeniden bağlandı: ekranlar da yeniden bağlanıp kendini tanıtır
      for (const w of this.ctx.getWebSockets()) this.shut(w, 4000, 'yeniden')
      this.ctx.acceptWebSocket(b, ['kuran']); b.serializeAttachment({ at: Date.now() }); m.lost = 0; await this.save(); await this.tell(true)
    } else {
      const i = ++m.i; this.ctx.acceptWebSocket(b, ['uzak']); b.serializeAttachment({ i, at: Date.now() }); m.last = Date.now(); await this.save(); this.host()?.send('+' + i)
    }
    await this.plan(); return new Response(null, { status: 101, webSocket: a })
  }

  shut(w, code, why) { try { w.serializeAttachment({ ...w.deserializeAttachment(), off: true }); w.close(code, why) } catch { } }

  async webSocketMessage(w, t) {
    if (typeof t != 'string' || t == BEAT) return
    const { i } = w.deserializeAttachment() || {}
    if (i) {
      if (t.length > 16384) return this.shut(w, 1009, 'uzun')
      // Bir ekran saniyede en çok 60 mesaj yollayabilir
      const s = Math.floor(Date.now() / 1000), r = this.rate.get(i); if (r?.s == s) { if (++r.n > 60) return this.shut(w, 1008, 'hız') } else this.rate.set(i, { s, n: 1 })
      return this.host()?.send(i + '\n' + t)
    }
    const c = t.indexOf('\n'), to = t.slice(0, c), x = t.slice(c + 1)
    if (to == '!') return this.order(JSON.parse(x))
    const ids = new Set(to.split(',').map(Number)); for (const g of this.guests()) if (ids.has(g.deserializeAttachment().i)) try { g.send(x) } catch { }
  }

  async order(x) {
    if (x.t == 'close') return this.end()
    if (x.t == 'bye') { const g = this.guests().find(g => g.deserializeAttachment().i == x.i); if (g) this.shut(g, 1000, 'çıkarıldı'); return }
    if (x.t == 'info') { const o = this.m.o; if (x.n > 0) this.m.last = Date.now(); const y = { n: x.n | 0, step: clean(x.step, 10), ...(o.old ? {} : { name: clean(x.name, 24), lock: !!x.lock, hide: !!x.hide }) }; if (Object.keys(y).some(k => o[k] !== y[k])) { Object.assign(o, y); await this.save(); await this.tell() } else if (x.n > 0) await this.save() }
  }

  async webSocketClose(w, code) { try { w.close(code == 1005 || code == 1006 ? 1000 : code) } catch { } await this.gone(w) }
  async webSocketError(w) { await this.gone(w) }
  async gone(w) {
    const a = w.deserializeAttachment() || {}; if (a.gone || !this.m) return; try { w.serializeAttachment({ ...a, gone: true }) } catch { }
    if (a.i) { this.rate.delete(a.i); this.m.last = Date.now(); await this.save(); this.host()?.send('-' + a.i) }
    else if (!this.host()) { for (const g of this.guests()) this.shut(g, 4001, 'kuran koptu'); this.m.lost = Date.now(); await this.save(); await this.tell(false); await this.plan() }
  }

  /** Sonraki denetim: biri bağlıyken ya da kuran koptuysa sık, boş beklerken seyrek. */
  async plan() { await this.ctx.storage.setAlarm(Date.now() + (!this.host() || this.guests().length ? 20e3 : 5 * MIN)) }

  async alarm() {
    const m = this.m, t = Date.now(); if (!m) return
    // Kapanmadan kaybolan ekranlar (fişi çekilen televizyon, ağı giden telefon) nabızlarından anlaşılır
    for (const w of this.ctx.getWebSockets()) { const a = w.deserializeAttachment() || {}, h = Math.max(a.at || 0, this.ctx.getWebSocketAutoResponseTimestamp(w)?.getTime() || 0); if (w.readyState == 1 && t - h > 35e3) { this.shut(w, 1001, 'ses yok'); await this.gone(w) } }
    if (!this.host() && t - (m.lost || t) > 3 * MIN) return this.end()
    if (!this.guests().length && t - m.last > DAY) return this.end()
    await this.plan()
  }

  async end() {
    const id = this.m?.o.id; this.m = null
    for (const w of this.ctx.getWebSockets()) { try { w.send('{"t":"closed"}') } catch { } this.shut(w, 4004, 'kapandı') }
    if (id) await this.list().del(id); await this.ctx.storage.deleteAlarm(); await this.ctx.storage.deleteAll()
  }
}
