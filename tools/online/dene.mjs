// Oyuna girişin tarayıcı denemesi: node dene.mjs <çıktı> <sunucu adresi> <java komutu…>. Her oyunda kur, davet bağlantısıyla katıl, onayla, bilgisayar ekle, başlat, ağ değiştir.
import { spawn } from 'node:child_process'; import fs from 'node:fs'; import os from 'node:os'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], S = process.argv[3], cmd = process.argv.slice(4); fs.mkdirSync(out, { recursive: true })
const sleep = ms => new Promise(r => setTimeout(r, ms)), errs = []; let fail = 0, txt = ''; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m); return c }
const LAN = Object.values(os.networkInterfaces()).flat().find(x => x.family == 'IPv4' && !x.internal).address
const kid = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', S, fs.mkdtempSync('/tmp/on-'), LAN], { stdio: ['pipe', 'pipe', 'inherit'] }); kid.stdout.on('data', d => txt += d)
setTimeout(() => { console.log('HATA  süre doldu'); kid.kill('SIGKILL'); process.exit(1) }, 200000).unref()
const api = async (p, b) => { const r = await fetch(S + p, b ? { method: 'POST', body: JSON.stringify(b) } : {}); return { code: r.status, ...(await r.json()) } }
const b = await chromium.launch({ channel: 'chrome' }), D = { width: 360, height: 780 }, Y = { width: 780, height: 360 }, T = { width: 1920, height: 1080 }
/** [app]: 'telefon' ya da 'tv' ise uygulamanın kendi ekranı gibi davranır. */
const page = async (url, vp = D, app, dev, init) => {
  const c = await b.newContext({ locale: 'tr-TR', viewport: vp, deviceScaleFactor: vp.width > 1000 ? 1 : 2, hasTouch: vp.width < 1000, isMobile: vp.width < 1000 }), p = await c.newPage(); p.on('pageerror', e => errs.push(url.slice(0, 50) + ': ' + e.stack.split('\n').slice(0, 3).join(' ')))
  if (init) await p.addInitScript(init)
  if (app) await p.addInitScript(([app, dev]) => { let prof = localStorage.getItem('uyg') || '{}'; window.Native = { kind: () => app, dev: () => dev, home: () => location.origin + '/', lan: () => null, exit() { window.cikti = true }, buzz() { }, pulse() { }, weak: () => false, joined() { }, left() { }, say() { }, type: () => false, prof: () => prof, setProf(n, a) { prof = JSON.stringify({ name: n, av: a }); localStorage.setItem('uyg', prof) }, share(t) { window.paylas = t }, room() { }, roam(k) { window.ara = k } } }, [app, dev])
  await p.goto(url); return p
}
const shot = (p, ad) => p.screenshot({ path: `${out}/${ad}.png` })
const until = async (p, f, ms, ad) => { try { await p.waitForFunction(f, null, { timeout: ms }); return ok(true, ad) } catch (e) { ok(false, ad + ' olmadı'); await shot(p, 'takildi-' + ad.replace(/[^\wçğıöşü]+/gi, '-')).catch(() => { }); return false } }
const name = async (p, ad, av, ek) => { const i = p.locator('#nm, #pname').first(); await i.waitFor({ timeout: 9000 }); await i.fill(ad); await p.click(`[data-a=dav][data-v="${av}"]`); if (ek) await shot(p, ek); await p.click('[data-a=join]') }
const al = async (h, yes = 1) => { await h.waitForSelector('#kap.on', { timeout: 6000 }); await sleep(700); await h.click(`#kap button[data-i="${yes}"]`) }
const PORT = { uno: 8800, okey: 8810, scrub: 8830, bilgi: 8790, tabu: 8820, poly: 8770 }, people1 = () => (V.seats || []).length == 1, people = () => (V && (V.players || V.seats) || []).filter(p => !p.bot).length == 2
async function game(g) {
  const tv = g == 'tabu', kod = new RegExp(g + '=(\\d{6})').exec(txt)[1], h = await page(`http://127.0.0.1:${PORT[g]}/`, tv ? T : D, tv ? 'tv' : 'telefon', 'ab'.repeat(16))
  if (!tv) await name(h, 'Kuran', 3, g == 'uno' && '01-ad-avatar')
  if (!await until(h, () => V && document.querySelector('.dqr') && Davet.info && Davet.info.link, 12000, g + ' oyun hemen kuruldu, QR ekranda')) return
  await sleep(400); await shot(h, g + '-kurulum'); ok((await h.evaluate(() => Davet.info.link)).endsWith('/k/' + kod), g + ' davet bağlantısı')
  if (!tv) { await h.click(`[data-a=dbot][data-k="bot${g == 'okey' ? '-' : '+'}"]`); await until(h, () => (V.bots || (V.seats || []).filter(p => p.bot).length) >= 1, 3000, g + ' bilgisayar eklendi'); await h.click('[data-a=dshare]'); ok((await h.evaluate(() => window.paylas || '')).includes('/k/' + kod), g + ' paylaşma metni') }
  const z = await page(`${S}/k/${kod}`, D, null, null, g == 'poly' ? () => localStorage.setItem('mp.eski', '1') : null); await name(z, 'Zeynep', 2); await until(z, () => /onayı bekleniyor/.test(document.body.textContent), 5000, g + ' uzaktaki kapıda'); await h.waitForSelector('#kap.on').catch(() => { }); await sleep(200)
  if (g == 'uno') await shot(z, '02-kapida'); await shot(h, g + '-onay'); await al(h); await until(z, tv ? () => V && V.me != null : people, 5000, g + ' onaylanınca girdi'); await sleep(500); await shot(z, g + '-hazir')
  if (tv) { const y = await page(`http://${LAN}:8820/`); await name(y, 'Can', 6); await al(h); const x = await page(`http://${LAN}:8820/`); await name(x, 'Ece', 0); await al(h); await sleep(600); await shot(h, 'tabu-dolu'); return z }
  await h.click('[data-a=start]'); await until(z, () => V && (V.g || V.step != 'LOBBY'), 6000, g + ' başladı'); await sleep(2500); await shot(h, g + '-kuran'); await shot(z, g + '-uzak')
  // Wi-Fi'ye bağlandı: aynı kişi ev adresinden sorulmadan aynı yere döner
  const dev = await z.evaluate(() => dev), s = g == 'poly' ? await z.evaluate(() => 's=' + V.id + '&') : ''; await z.close(); const e = await page(`http://${LAN}:${PORT[g]}/?${s}d=${dev}`); await until(e, () => V && V.me != null && (V.players || V.seats).find(p => p.id == V.me).name == 'Zeynep', 6000, g + ' ağ değişince aynı yerde'); await e.close()
  // Oyun sürerken gelen
  const t = await page(`http://${LAN}:${PORT[g]}/${s ? '?' + s : ''}`); await name(t, 'Mert', 4); await al(h); await until(t, () => V && V.me != null, 5000, g + ' oyun sürerken gelen girdi'); await sleep(500); await shot(t, g + '-sonradan'); await t.close(); return h
}
try {
  for (let i = 0; i < 100 && !/hazir/.test(txt); i++) await sleep(100)
  // 1.22 uygulaması parolayla kurmayı sürdürür
  const E = await api('/api/kur', { game: 'okey', name: 'Eski ev', ver: '1.22.0', pin: '4821', q: '' }); ok(E.id && E.key, '1.22 oyun kurabiliyor'); const ew = new WebSocket(S.replace('http', 'ws') + `/kuran?id=${E.id}&key=${E.key}`); await sleep(700)
  ok((await api('/api/gir', { id: E.id, pin: '1111' })).code == 403 && (await api('/api/gir', { id: E.id, pin: '4821' })).k, '1.22 parolası çalışıyor'); ok((await api('/api/kod?k=000000')).code == 404, 'olmayan kod')
  const poly = game('poly'), tvs = (async () => { await poly; const h = await page('http://127.0.0.1:8770/', T, 'tv', 'cd'.repeat(16)); await sleep(2500); await shot(h, 'poly-tv-liste'); await h.click('[data-a=new]'); await until(h, () => V && !V.g && document.querySelector('.dqr'), 5000, 'poly televizyonda kuruldu'); const z = await page(`http://${LAN}:8770/?s=` + await h.evaluate(() => V.id)); await name(z, 'Nil', 9); await al(h); await until(h, people1, 4000, 'poly televizyondan onay'); await sleep(500); await shot(h, 'poly-tv-kurulum'); await h.close() })()
  const [u] = await Promise.all(['uno', 'okey', 'scrub'].map(game)); await Promise.all([...['bilgi', 'tabu'].map(game), tvs])
  const list = (await api('/api/odalar')).rooms; ok(list.some(r => r.game == 'uno' && r.name == 'Kuran') && !list.some(r => r.game == 'tabu'), 'açık oyunlar: ' + list.map(r => r.game + '/' + r.name + '/' + r.n))
  const salon = await page(S + '/'); await salon.waitForSelector('.r'); await shot(salon, '03-salon'); await u.setViewportSize(Y); await sleep(600); await shot(u, 'uno-yatay')
  // TVuno televizyonda: QR, kod, şifre düğmesi ve kapıdaki istek
  await u.evaluate(() => send({ t: 'finish' })); await sleep(500); await u.evaluate(() => send({ t: 'again' })); await sleep(300); const tv = await page('http://127.0.0.1:8800/', T, 'tv', 'ef'.repeat(16)); await sleep(1200); await shot(tv, 'uno-tv-kurulum'); const q = await page(`http://${LAN}:8800/`); await name(q, 'Ali', 8); await tv.waitForSelector('#kap.on'); await sleep(3600); ok(await tv.evaluate(() => document.activeElement.textContent) == 'Al', 'kumanda onay düğmesinde'); await shot(tv, 'uno-tv-onay'); await tv.keyboard.press('Enter'); await until(q, () => V && V.me != null, 4000, 'televizyondan onay')
  await tv.click('[data-a=dlock]'); await sleep(200); for (const k of '2468') await tv.click(`#dvb [data-v="${k}"]`); await shot(tv, 'uno-tv-sifre'); await tv.click('#dvb [data-v="Tamam"]'); const r = await page(`${S}/k/${/uno=(\d+)/.exec(txt)[1]}`); await until(r, () => /şifreli/.test(document.body.textContent), 5000, 'şifre sorulur'); for (const k of '2468') await r.click(`[data-a=dkey][data-v="${k}"]`); await shot(r, 'uno-sifre-sor'); await r.click('[data-a=dkey][data-v="Tamam"]'); await r.waitForSelector('#nm', { timeout: 4000 }); ok(true, 'doğru şifre ad sayfasını açar')
  // İnternet gitti: evdekiler sürer, uzaktaki öğrenir
  kid.stdin.write('kapat\n'); await sleep(1500); ok(await tv.evaluate(() => wsOk && !Davet.info.link && !!Davet.url()), 'internetsiz ev adresi QR oldu'); ok(!(await api('/api/odalar')).rooms.some(r => r.game == 'uno'), 'liste boşaldı'); ew.close()
} catch (e) { ok(false, 'durdu: ' + e.stack.split('\n').slice(0, 6).join(' ')) }
ok(!errs.length, 'sayfa hatası yok ' + errs.slice(0, 5)); kid.kill('SIGKILL'); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); await b.close(); process.exit(fail ? 1 : 0)
