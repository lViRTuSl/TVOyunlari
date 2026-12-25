// Oyunu gerçek tarayıcıda baştan sona oynar ve görüntü alır: node ekran.mjs <çıktı> <java komutu…>
import { spawn, execFileSync } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium, devices } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], cmd = process.argv.slice(3), U = 'http://127.0.0.9:8790', T = fs.mkdtempSync('/tmp/cb-'); fs.mkdirSync(out, { recursive: true })
const sleep = ms => new Promise(r => setTimeout(r, ms)); let fail = 0; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m) }
let srv; const start = async () => { srv = spawn(cmd[0], [...cmd.slice(1), 'EkranKt', '127.0.0.9', T], { stdio: ['ignore', 'pipe', 'inherit'] }); let l = ''; srv.stdout.on('data', d => l += d); while (!l.includes('hazir')) await sleep(50) }
const b = await chromium.launch({ channel: 'chrome' }), errs = []
async function page(opt, url, name) { const c = await b.newContext({ locale: 'tr-TR', ...opt }), p = await c.newPage(); p.on('pageerror', e => errs.push(name + ': ' + e.message)); await p.goto(url); p.ad = name; return p }
const shot = async (p, n) => { await sleep(900); await p.screenshot({ path: `${out}/${n}.png` }) }
const fits = p => p.evaluate(() => { const bad = []; for (const e of document.querySelectorAll('.btn,.an > div,.pk,#qs .t,.tp button,.pl,.pp,.rs > div,.pc,.sq')) { const r = e.getBoundingClientRect(); if (r.width && (r.right > innerWidth + 1 || r.bottom > innerHeight + 1 || r.left < -1 || r.top < -1)) bad.push(e.textContent.slice(0, 24)) } for (const e of document.querySelectorAll('#qs,.an > div,.pk,.rst,.ls,.pod')) if (e.scrollHeight > e.clientHeight + 2) bad.push('taşan: ' + e.textContent.slice(0, 24)); return bad })
const iphone = devices['iPhone 14'], pixel = devices['Pixel 7'], land = devices['Pixel 7 landscape']
try {
  await start(); const t = await page({ viewport: { width: 1920, height: 1080 } }, U + '/?r=board&tv=1', 'tv')
  await t.waitForSelector('.qr'); await shot(t, '01-tv-bekleme-bos')
  const link = execFileSync('zbarimg', ['-q', '--raw', `${out}/01-tv-bekleme-bos.png`]).toString().trim(); ok(link == U + '/', 'QR okunuyor: ' + link)
  const A = await page(iphone, link, 'iphone'), B = await page(pixel, link, 'android'), C = await page(land, link, 'yatay'); await shot(A, '02-telefon-ad')
  for (const [p, n] of [[A, 'Ayşe'], [B, 'Can'], [C, 'Zeynep']]) { await p.fill('#nm', n); await p.click('[data-a=join]'); await p.waitForSelector('#hd') }
  // Kalabalık görünüm: on yedi kişi daha
  const extra = await b.newContext(), X = await extra.newPage(); await X.goto(U); await X.evaluate(async () => { window.w = []; const n = ['Mehmet', 'Elif', 'Babaanne', 'Çağrı', 'Gülşah', 'İrem', 'Oğuzhan', 'Dede', 'Şule', 'Burak', 'Ece Nur', 'Kerem', 'Defne', 'Ümit', 'Işıl', 'Uzun İsimli Bey', 'Naz']; for (let i = 0; i < 17; i++) { const s = new WebSocket('ws://' + location.host + '/ws'), dev = ('k' + i).padEnd(32, 'z'); w.push(s); await new Promise(r => s.onopen = r); s.send(JSON.stringify({ t: 'hello', dev })); s.send(JSON.stringify({ t: 'join', name: n[i] })); s.onmessage = e => { const m = JSON.parse(e.data); if (m.t == 'view' && m.step == 'ASK' && m.mine < 0 && s.no != m.no) { s.no = m.no; setTimeout(() => s.send(JSON.stringify({ t: 'pick', no: m.no, c: Math.floor(Math.random() * 4) })), 300 + Math.random() * 1500) } } } })
  await shot(t, '03-tv-bekleme-20'); ok(!(await fits(t)).length, 'bekleme ekranı sığıyor ' + await fits(t))
  // Kumanda: konu kapat, soru sayısını 10 yap, başlat
  await t.focus('[data-k=tp0]'); await t.keyboard.press('ArrowRight'); ok(await t.evaluate(() => document.activeElement.dataset.k) == 'tp1', 'kumanda sağa gidiyor'); await t.keyboard.press('Enter'); await sleep(200); ok(await t.locator('.tp button.on').count() == 5, 'konu kapanıyor'); await t.keyboard.press('Enter'); await sleep(200)
  await t.click('[data-k=n10]'); await t.focus('[data-a=start]'); await t.keyboard.press('Enter')
  await t.waitForSelector('.rdy'); await shot(t, '04-tv-hazir')
  const taps = async (p, i) => { try { await p.locator('.pk').nth(i).click({ timeout: 3000 }) } catch (e) { ok(false, p.ad + ' cevap veremedi') } }
  for (let k = 1; k <= 10; k++) {
    await t.waitForSelector('#an', { timeout: 20000 }); await A.waitForSelector('.pk:not([disabled])', { timeout: 20000 })
    if (k == 1) { await sleep(700); await shot(t, '05-tv-soru'); await shot(A, '06-telefon-cevap'); await shot(C, '07-telefon-yatay') }
    const f = [...await fits(t), ...await fits(A), ...await fits(B), ...await fits(C)]; if (f.length) ok(false, `soru ${k} sığmıyor: ${f}`); ok(!await A.evaluate(() => /yes/.test(document.body.innerHTML)), `soru ${k}: cevap önceden görünmüyor`)
    if (k == 3) { await B.reload(); await B.waitForSelector('.pk'); ok(true, 'kopan telefon aynı soruya döndü') }
    if (k == 4) { srv.kill('SIGKILL'); await sleep(2500); await shot(A, '08-telefon-baglanti'); await start(); await X.reload(); await A.waitForFunction(() => !document.getElementById('net').className, null, { timeout: 15000 }); await sleep(300); await A.waitForSelector('.pk:not([disabled])', { timeout: 30000 }); ok((await t.innerText('#top')).includes('Soru 4'), 'televizyon kapanıp açılınca aynı sorudan sürüyor') }
    await taps(A, 0); if (k == 1) await shot(A, '09-telefon-kilitli'); await taps(B, 1); await taps(C, 2)
    await t.waitForSelector('.yes', { timeout: 25000 }); if (k < 3) { await shot(t, `10-tv-cevap-${k}`); await shot(A, `11-telefon-sonuc-${k}`); await shot(B, `11-telefon-sonuc-b-${k}`) }
    if (k == 2) { await t.click('[data-a=bad]'); await shot(t, '12-tv-hatali'); await sleep(8500); ok(await t.locator('#sheet.on').count() == 1 && (await t.innerText('#top')).includes('Soru 2'), 'pencere açıkken oyun bekliyor'); await t.click('[data-a=badok]'); await t.waitForSelector('.rdy', { timeout: 5000 }); ok((await t.innerText('.rdy')).includes('Soru 2'), 'hatalı sorunun yerine aynı numarayla yenisi geliyor'); await t.waitForSelector("#an", { timeout: 9000 }); await A.waitForSelector(".pk:not([disabled])"); await taps(A, 0); await taps(B, 1); await taps(C, 2); await t.waitForSelector('.yes', { timeout: 25000 }); }
    await t.focus('[data-a=next]'); await t.keyboard.press('Enter'); await t.waitForSelector(k < 10 ? '.rdy' : '.pod', { timeout: 9000 })
  }
  await sleep(1500); await shot(t, '13-tv-kursu'); await shot(A, '14-telefon-son'); ok(!(await fits(t)).length, 'kürsü sığıyor ' + await fits(t))
  await t.keyboard.press('Enter'); await t.waitForSelector('.lob'); ok(true, 'yeni oyun bekleme ekranına dönüyor')
  const D = await page(pixel, U + '/?r=board', 'dik'); await D.waitForSelector('.lobs'); await shot(D, '15-telefon-tahta')
} catch (e) { ok(false, e.stack) }
ok(!errs.length, 'sayfa hatası yok ' + errs.join(' | ')); srv.kill('SIGKILL'); await b.close(); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); process.exit(fail ? 1 : 0)
