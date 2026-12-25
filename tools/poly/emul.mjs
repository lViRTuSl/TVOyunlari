// Android TV öykünücüsündeki gerçek uygulama + bu makinedeki tarayıcılardan oyuncular: node emul.mjs <çıktı> <apk>
import { execFileSync } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium, webkit, devices } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], P = 'com.virtus.tombala', U = 'http://127.0.0.1:8770'; fs.mkdirSync(out, { recursive: true }); let fail = 0; const lines = []
const sleep = ms => new Promise(r => setTimeout(r, ms)), adb = (...a) => { try { return execFileSync('adb', a, { timeout: 60000, maxBuffer: 3e7 }) } catch (e) { return Buffer.from('') } }, note = s => { lines.push(s); console.log(s); fs.writeFileSync(out + '/sonuc.txt', lines.join('\n') + '\n') }, ok = (c, m) => { if (!c) fail++; note((c ? 'TAMAM ' : 'HATA  ') + m) }
const key = async (...k) => { for (const x of k) { adb('shell', 'input', 'keyevent', x); await sleep(500) } }, shot = n => { const b = adb('exec-out', 'screencap', '-p'); if (b.length) fs.writeFileSync(`${out}/${n}.png`, b) }
const info = async () => { try { return await (await fetch(U + '/info', { signal: AbortSignal.timeout(3000) })).json() } catch (e) { return null } }, until = async (f, ms) => { const t = Date.now(); while (Date.now() - t < ms) { const x = await f(); if (x) return x; await sleep(500) } return null }
try {
  note(adb('install', '-r', process.argv[3]).toString().trim()); adb('logcat', '-c'); adb('shell', 'am', 'start', '-W', '-n', P + '/.MainActivity'); await sleep(+process.env.YAVAS || 7000); shot('t1-secim')
  await key('DPAD_RIGHT', 'DPAD_CENTER'); await sleep(8000); shot('t2-multipoly'); adb('forward', 'tcp:8770', 'tcp:8770'); ok(await until(info, 20000), 'televizyondaki sunucu cevap veriyor')
  const eski = process.env.ONCEKI ? ((await info()) || { rooms: [] }).rooms.length : 0; if (process.env.ONCEKI) { ok(eski == 1, 'önceki sürümde kurulan oyun güncellemeden sonra listede'); await key('DPAD_UP') }
  await key('DPAD_CENTER'); await sleep(1500); shot('t3-kurulum'); await key('DPAD_CENTER'); const i1 = await until(async () => { const i = await info(); return i && i.rooms.length > eski ? { rooms: i.rooms.sort((a, b) => b.at - a.at) } : null }, 8000); ok(i1, 'kumandayla oturum kuruldu'); await sleep(1500); shot('t4-bekleme')
  let pin = ''; const cr = await chromium.launch({ channel: 'chrome' }), wk = await webkit.launch().catch(() => cr), id = i1.rooms[0].id
  // Şifre televizyon ekranında yazıyor; QR'dan okunur
  const qr = await until(async () => { shot('t4-bekleme'); try { return execFileSync('zbarimg', ['-q', '--raw', out + '/t4-bekleme.png']).toString().trim() } catch { return null } }, 30000); pin = new URL(qr).searchParams.get('p'); ok(/^\d{4}$/.test(pin), 'QR ekrandan okundu')
  const ps = []; for (const [b, d, n] of [[wk, 'iPhone 14', 'Ayşe'], [cr, 'Pixel 7', 'Can']]) { const p = await (await b.newContext(devices[d])).newPage(); await p.goto(`${U}/?s=${id}&p=${pin}`); await p.waitForSelector('#pname'); await p.fill('#pname', n); await p.click('[data-a=join]'); await p.waitForSelector('#g'); ps.push(p) }
  await sleep(800); shot('t5-iki-oyuncu'); await ps[0].click('[data-a=start]'); await sleep(2500)
  const step = p => p.evaluate(() => V && V.g ? V.g.step : -1), play = async ms => { const t = Date.now(); while (Date.now() - t < ms) { for (const p of ps) { const b = p.locator('#bar .btns .btn.p:not([disabled])').first(); if (await b.count()) await b.click({ timeout: 600 }).catch(() => { }) } await sleep(150) } }
  await play(25000); shot('t6-oyun'); const s1 = await step(ps[0]); ok(s1 > 8, `televizyonda ${s1} hamle oynandı`)
  await key('MENU'); await key('DPAD_CENTER'); await sleep(1200); shot('t7-menu'); await key('BACK'); await sleep(800)
  await key('HOME'); await sleep(1500); await play(14000); await sleep(3000); const s2 = await step(ps[0]); ok(s2 > s1, `televizyonda Ana ekrana çıkılınca oyun sürüyor (${s1} → ${s2})`); shot('t8-ana-ekran')
  adb('shell', 'am', 'force-stop', P); await sleep(3500); ok(await ps[0].evaluate(() => document.getElementById('net').className == 'on'), 'uygulama kapanınca telefon bağlantıyı arıyor')
  adb('shell', 'am', 'start', '-W', '-n', P + '/.MainActivity'); await sleep(6000); await key('DPAD_RIGHT', 'DPAD_CENTER'); await sleep(9000); shot('t9-yarim-oyun'); const bagli = await until(async () => await ps[0].evaluate(() => document.getElementById('net').className == '' && !!V).catch(() => false), 15000); const s3 = await step(ps[0]); ok(bagli && s3 == s2, `${bagli} ${s2} → ${s3}: ` + 'uygulama yeniden açılınca telefonlar kendiliğinden döndü, oyun aynı yerde')
  await key('DPAD_CENTER'); await sleep(4000); shot('t10-devam'); await play(8000); ok(await step(ps[0]) > s2, 'oyun devam ediyor'); shot('t11-devam')
  await key('BACK'); await sleep(1000); shot('t12-geri-sorusu')
  // Aynı cihaz bir de oyuncu olarak bağlanır: eski WebView'de oyuncu sayfası
  await ps[1].close(); await sleep(1500); adb('shell', 'am', 'start', '-a', 'android.intent.action.VIEW', '-d', `'multipoly://127.0.0.1:8770/?s=${id}&p=${pin}'`, P); await sleep(5000); shot('t13-katil'); await key('DPAD_CENTER'); await sleep(2500); shot('t14-kim'); await key('DPAD_CENTER'); await sleep(4000); shot('t15-oyuncu')
} catch (e) { fail++; note('HATA  ' + e.stack.slice(0, 600)); shot('t99') }
note('cihaz: ' + adb('devices').toString().trim().replace(/\s+/g, ' ')); note(adb('shell', 'logcat', '-d').toString().split('\n').filter(l => /FATAL|AndroidRuntime|lowmemory|has died|Fatal signal|Killing \d+|ANR in|chromium.*(Uncaught|Error)/.test(l)).slice(0, 25).join('\n')); process.exit(0)
