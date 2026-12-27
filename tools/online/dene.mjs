// Online oyunun kısa denemesi: node dene.mjs <çıktı> <sunucu adresi> <java komutu…>. TVuno'da iki ev baştan sona, ötekilerde yalnız bağlantı ve sohbet.
import { spawn } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], S = process.argv[3], cmd = process.argv.slice(4); fs.mkdirSync(out, { recursive: true })
const sleep = ms => new Promise(r => setTimeout(r, ms)), errs = []; let fail = 0; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m) }
const kid = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', S, fs.mkdtempSync('/tmp/on-')], { stdio: ['pipe', 'pipe', 'inherit'] }); setTimeout(() => { console.log('HATA  süre doldu'); kid.kill('SIGKILL'); process.exit(1) }, 150000).unref()
const api = async (p, b) => { const r = await fetch(S + p, b ? { method: 'POST', body: JSON.stringify(b) } : {}); return { code: r.status, ...(await r.json()) } }
const b = await chromium.launch({ channel: 'chrome' }), D = { width: 360, height: 780 }, Y = { width: 780, height: 360 }, T = { width: 1920, height: 1080 }
const page = async (url, vp = D, tv) => { const c = await b.newContext({ locale: 'tr-TR', viewport: vp, deviceScaleFactor: vp.width > 1000 ? 1 : 2, hasTouch: vp.width < 1000, isMobile: vp.width < 1000 }), p = await c.newPage(); p.on('pageerror', e => errs.push(url.slice(0, 50) + ': ' + e.stack.split('\n').slice(0, 3).join(' '))); if (tv) await p.addInitScript(() => { window.Native = { kind: () => 'tv', dev: () => 'fe'.repeat(16), canScan: () => false, home: () => location.href, scan() { }, exit() { window.cikti = true }, buzz() { }, pulse() { }, weak: () => false, joined() { }, left() { }, lan: () => '', type: () => false } }); await p.goto(url); return p }
const shot = (p, ad) => p.screenshot({ path: `${out}/${ad}.png` })
const until = async (p, f, ms, ad) => { try { await p.waitForFunction(f, null, { timeout: ms }); ok(true, ad) } catch (e) { ok(false, ad + ' olmadı'); await shot(p, 'takildi-' + ad.replace(/\W+/g, '-')) } }
const join = async (p, ad) => { await p.waitForSelector('#nm'); await p.fill('#nm', ad); await p.click('[data-a=join]') }
const talk = async (p, x) => { await p.evaluate(() => Sohbet.show()); await p.fill('#sohi', x); await p.click('#sohw button'); await sleep(500) }
try {
  let rooms = []; for (let i = 0; i < 60 && rooms.length < 3; i++) { await sleep(300); rooms = (await api('/api/odalar')).rooms }
  ok(rooms.length == 3, 'listede üç oyun: ' + rooms.map(r => r.game)); const R = g => rooms.find(r => r.game == g)
  const salon = await page(S + '/'); await salon.waitForSelector('.r'); await shot(salon, '01-salon'); await salon.click('.r'); await salon.fill('#p', '1111'); await salon.click('#f .p'); await until(salon, () => /yanlış/.test($('x').textContent), 4000, 'yanlış parola reddedilir'); await salon.close()
  const enter = async g => { const a = await api('/api/gir', { id: R(g).id, pin: '4821' }); ok(a.k, g + ' doğru parola'); return `${S}/oyun/${g}/?o=${R(g).id}&k=${a.k}` }
  // TVuno: kuran evde televizyon ve bir telefon, öteki evde televizyon ve bir telefon
  const U = 'http://127.0.0.1:8800/', url = await enter('uno'), tv = await page(U + '?r=board&tv=1', T), a = await page(U), tv2 = await page(url + '&r=board', T, true), z = await page(url)
  await join(a, 'Ayşe'); await join(z, 'Zeynep'); await until(tv, () => V && V.players.length == 2, 6000, 'iki ev aynı masada'); await until(tv2, () => V && V.players.length == 2, 6000, 'öteki televizyon görüyor'); await sleep(800)
  await shot(tv, '02-tv-kuran-bekleme'); await shot(tv2, '03-tv-uzak-bekleme'); await shot(z, '04-telefon-uzak-bekleme')
  await z.evaluate(() => send({ t: 'start' })); await sleep(600); ok(await tv.evaluate(() => V.step) == 'LOBBY', 'uzaktaki başlatamaz'); await tv.click('[data-a=start]'); await until(z, () => V.step == 'PLAY' && V.hand, 6000, 'uzak telefona kartlar geldi'); await sleep(2500)
  await talk(z, 'Merhaba, biz hazırız!'); await sleep(300); await shot(z, '05-sohbet'); await z.evaluate(() => Sohbet.close()); await until(a, () => $('sohb').querySelector('u'), 4000, 'evdeki telefonda okunmamış sayısı'); await shot(a, '06-telefon-yeni-mesaj'); await a.setViewportSize(Y); await sleep(500); await shot(a, '07-telefon-yatay'); await a.setViewportSize(D)
  await until(tv, () => /hazırız/.test($('sohm').textContent), 3000, 'televizyonda mesaj'); await shot(tv, '08-tv-masa'); await shot(tv2, '09-tv-uzak-masa')
  const move = async () => { for (const p of [a, z]) if (await p.evaluate(() => { const y = V.my; if (!y || !y.wait) return false; const o = V.hand.find(c => c.can); send({ t: 'act', a: o ? { t: 'play', card: o.id, c: 1 } : { t: y.take ? 'take' : y.draw ? 'draw' : 'pass' } }); return true })) return }
  const r0 = await tv2.evaluate(() => V.g.rev); for (let i = 0; i < 6; i++) { await move(); await sleep(500) } ok(await tv2.evaluate(() => V.g.rev) > r0 + 2, 'hamleler iki evde de ilerliyor')
  await z.reload(); await until(z, () => V && V.hand, 6000, 'yenilenen uzak sayfa yerine döner')
  // Okey ve scrubTV: bağlantı ve sohbet
  for (const [g, port] of [['okey', 8810], ['scrub', 8830]]) { const t = await page(`http://127.0.0.1:${port}/?r=board&tv=1`, T), f = await page(await enter(g)); await join(f, 'Zeynep'); await until(t, () => V && V.players.length == 1, 6000, g + ' uzaktan katıldı'); await t.click('[data-a=start]'); await until(f, () => V.step == 'PLAY', 6000, g + ' başladı'); await sleep(2000); await talk(f, 'Selam!'); await f.evaluate(() => Sohbet.close()); await sleep(700); await shot(f, g + '-telefon'); await shot(t, g + '-tv'); await f.setViewportSize(Y); await sleep(500); await shot(f, g + '-telefon-yatay') }
  // MultiPoly: oturum kurulunca listeye girer
  const H = 'http://127.0.0.1:8770/', m = await page(H + '?tv=1', T); await m.waitForSelector('[data-a=create]', { timeout: 8000 }); await shot(m, 'poly-kurulum'); await m.evaluate(() => { setup.role = 'board' }); await m.click('[data-a=create]'); for (let i = 0; i < 20 && !R('poly'); i++) { await sleep(300); rooms = (await api('/api/odalar')).rooms } ok(R('poly'), 'poly listede')
  const pa = await api('/api/gir', { id: R('poly').id, pin: '4821' }), pu = `${S}/oyun/poly/?o=${R('poly').id}&k=${pa.k}&${pa.q}`, f1 = await page(pu), f2 = await page(pu); let i = 0; for (const f of [f1, f2]) { await f.waitForSelector('#pname'); await f.fill('#pname', ['Zeynep', 'Can'][i++]); await f.click('[data-a=join]') } await until(m, () => V && V.seats.length == 2, 6000, 'poly uzaktan iki oyuncu'); await sleep(600); await shot(m, 'poly-tv-bekleme')
  await m.click('[data-a=start]').catch(() => m.evaluate(() => send({ t: 'start' }))); await until(f1, () => V.g, 6000, 'poly başladı'); await sleep(1500); await talk(f1, 'Üsküdar benim!'); await f1.evaluate(() => Sohbet.close()); await sleep(600); await shot(f1, 'poly-telefon'); await shot(f2, 'poly-telefon-yeni'); await shot(m, 'poly-tv')
  // Parola kilidi ve kapanış
  let w = 0; for (let i = 0; i < 6; i++) w = (await api('/api/gir', { id: R('okey').id, pin: '0000' })).code; ok(w == 429, 'art arda yanlış parola bekletir')
  kid.stdin.write('kapat\n'); await until(z, () => Sohbet.over, 6000, 'kuran kapatınca uzak telefon öğrenir'); await shot(z, '10-kapandi'); await sleep(500); ok((await api('/api/odalar')).rooms.length == 0, 'liste boşaldı')
} catch (e) { ok(false, 'durdu: ' + e.stack.split('\n').slice(0, 5).join(' ')) }
ok(!errs.length, 'sayfa hatası yok ' + errs.slice(0, 4)); kid.kill('SIGKILL'); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); await b.close(); process.exit(fail ? 1 : 0)
