// Öteki altı oyunda masadan kalkma, geri dönme ve kaldırmayı düğmelere basarak dener: node oteki.mjs <çıktı> <java komutu…>. Masaları tools/online/Masa.kt açar.
import { spawn } from 'node:child_process'; import fs from 'node:fs'; import os from 'node:os'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], cmd = process.argv.slice(3); fs.mkdirSync(out, { recursive: true })
const sleep = ms => new Promise(r => setTimeout(r, ms)), errs = []; let fail = 0, txt = ''; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m); return c }
const LAN = Object.values(os.networkInterfaces()).flat().find(x => x.family == 'IPv4' && !x.internal).address
const kid = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', '-', fs.mkdtempSync('/tmp/ot-'), LAN], { stdio: ['pipe', 'pipe', 'inherit'] }); kid.stdout.on('data', d => txt += d); setTimeout(() => { console.log('HATA  süre doldu'); kid.kill('SIGKILL'); process.exit(1) }, 150000).unref()
const b = await chromium.launch({ channel: 'chrome' }), D = { width: 360, height: 780 }, T = { width: 1920, height: 1080 }, PORT = { uno: 8800, okey: 8810, scrub: 8830, bilgi: 8790, tabu: 8820, poly: 8770 }
const page = async (url, vp, app) => { const c = await b.newContext({ locale: 'tr-TR', viewport: vp, deviceScaleFactor: vp.width > 1000 ? 1 : 2, hasTouch: vp.width < 1000, isMobile: vp.width < 1000 }), p = await c.newPage(); p.on('pageerror', e => errs.push(url + ': ' + e.stack.split('\n').slice(0, 3).join(' ')))
  if (app) await p.addInitScript(app => { window.Native = { kind: () => app, dev: () => 'ab'.repeat(16), home: () => location.origin + '/', lan: () => null, exit() { }, buzz() { }, pulse() { }, weak: () => false, joined() { }, left() { }, say() { }, type: () => false, canScan: () => false, scan() { }, share() { } } }, app); await p.goto(url); return p }
const until = async (p, f, ms, ad) => { try { await p.waitForFunction(f, null, { timeout: ms }); return ok(true, ad) } catch (e) { ok(false, ad + ' olmadı'); await p.screenshot({ path: `${out}/takildi-${ad.replace(/[^\wçğıöşü]+/gi, '-')}.png` }).catch(() => { }) } }
const name = async (p, ad) => { const i = p.locator('#nm, #pname').first(); await i.waitFor({ timeout: 9000 }); await i.fill(ad); await p.click('[data-a=dav][data-v="2"]'); await p.click('[data-a=join]') }
const al = async h => { await h.waitForSelector('#kap.on', { timeout: 6000 }); await sleep(700); await h.click('#kap button[data-i="1"]') }
async function game(g) {
  const tv = g == 'tabu', h = await page(`http://127.0.0.1:${PORT[g]}/`, tv ? T : D, tv ? 'tv' : 'phone'); if (g == 'poly') { await h.waitForSelector('[data-a=new], #pname', { timeout: 12000 }); if (await h.$('[data-a=new]')) await h.click('[data-a=new]') } if (!tv) await name(h, 'Kuran'); await h.waitForFunction(() => V, null, { timeout: 12000 })
  const l = []; for (const n of tv ? ['Zeynep', 'Can', 'Ece', 'Ali'] : ['Zeynep']) { const z = await page(`http://${LAN}:${PORT[g]}/`, D); await name(z, n); await al(h); await z.waitForFunction(() => V && V.me != null, null, { timeout: 6000 }); l.push(z) } const z = l[0]
  await sleep(400); await h.evaluate(() => send({ t: 'start' })); if (!await until(h, () => V.mt, 8000, g + ' başladı, masa yönetimi açık')) return; await sleep(1500)
  await z.click('[data-a=menu]'); await sleep(400); await z.screenshot({ path: `${out}/${g}-1-menu.png` }); await z.click(g == 'poly' ? '[data-a=kalk]' : '[data-a=rise]'); await z.click('[data-a=drise2]'); await z.click('[data-a=drise3]'); await sleep(900); await z.screenshot({ path: `${out}/${g}-2-kalkti.png` })
  await until(h, tv ? () => !V.players.some(p => p.name == 'Zeynep') : () => !(V.players || V.seats).some(p => p.name == 'Zeynep') && (V.players || V.seats).some(p => p.bot), 4000, g + ' kalkanın yeri değişti'); ok(await h.evaluate(() => V.mt), g + ' oyun sürüyor')
  if (g == 'poly') await name(z, 'Zeynep'); else await z.click('[data-a=join]'); await al(h); await until(z, () => V && V.me != null && (V.players || V.seats).some(p => p.id == V.me), 6000, g + ' onayla geri döndü'); await sleep(500)
  await h.evaluate(() => Davet.table()); await sleep(400); await h.screenshot({ path: `${out}/${g}-3-masadakiler.png` }); await h.click('.dmr:has-text("Zeynep") [data-a=dkick]'); await sleep(200); await h.click('[data-a=dkickok]'); await until(h, () => !(V.players || V.seats).some(p => p.name == 'Zeynep'), 4000, g + ' kuran kaldırdı'); await sleep(500); await z.screenshot({ path: `${out}/${g}-4-kaldirildi.png` })
}
for (let i = 0; i < 200 && !txt.includes('hazir'); i++) await sleep(50)
await Promise.all(Object.keys(PORT).map(g => game(g).catch(e => ok(false, g + ' durdu: ' + e.stack.split('\n').slice(0, 6).join(' ')))))
ok(!errs.length, 'sayfa hatası yok ' + errs.slice(0, 4).join(' ~ ')); kid.kill('SIGKILL'); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); await b.close(); process.exit(fail ? 1 : 0)
