// Gerçek uygulama sanal cihazda, gerçek sunucuyla: node cihaz.mjs <tv|telefon> <apk> <sunucu>. Kur, uzaktan katıl, onayla, başlat; telefonda paylaşım menüsü; tombala.
import { execFileSync } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright'), [kind, apk, S] = process.argv.slice(2), O = '/tmp/o', P = 'com.virtus.tombala', tv = kind == 'tv'
const sleep = ms => new Promise(r => setTimeout(r, ms)); let fail = 0; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m); return c }
const adb = (...a) => { try { return execFileSync('adb', a, { timeout: 40000, maxBuffer: 3e7 }) } catch (e) { return Buffer.from('') } }, sh = c => adb('shell', c).toString()
const shot = ad => fs.writeFileSync(`${O}/${ad}.png`, adb('exec-out', 'screencap', '-p')), key = async (...k) => { for (const x of k) { sh('input keyevent ' + x); await sleep(700) } }
const tree = () => { sh('uiautomator dump /sdcard/u.xml'); return [...sh('cat /sdcard/u.xml').matchAll(/<node [^>]*?>/g)].map(([n]) => { const g = k => (new RegExp(` ${k}="([^"]*)"`).exec(n) || [])[1] || '', b = g('bounds').match(/\d+/g) || [0, 0, 0, 0]; return { t: g('text') || g('content-desc'), x: (+b[0] + +b[2]) >> 1, y: (+b[1] + +b[3]) >> 1 } }) }
const find = async (re, n = 12) => { for (let i = 0; i < n; i++) { const f = tree().find(x => re.test(x.t)); if (f) return f; await sleep(800) } }
const tap = async re => { const f = await find(re); if (f) { sh(`input tap ${f.x} ${f.y}`); await sleep(1200) } return ok(f, 'dokun ' + re) }
const code = async () => { const f = await find(/\b\d{3} \d{3}\b/, 25); ok(f, 'kod ekranda'); return f && /(\d{3}) (\d{3})/.exec(f.t).slice(1).join('') }
const b = await chromium.launch({ channel: 'chrome' }), guest = async (kod, ad) => { const p = await (await b.newContext({ locale: 'tr-TR', viewport: { width: 360, height: 780 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true })).newPage(); await p.goto(`${S}/k/${kod}`); const i = p.locator('#nm, #pname').first(); await i.waitFor({ timeout: 15000 }); await i.fill(ad); await p.click('[data-a=dav][data-v="6"]'); await p.click('[data-a=join]'); await sleep(2500); return p }
const open = async () => { sh(`am force-stop ${P}`); adb('shell', 'am', 'start', '-W', '-n', P + '/.MainActivity'); await find(/^Oyuna katıl$/, 25) }
adb('install', '-r', '-g', apk); adb('logcat', '-c')
try {
  await open(); await sleep(1500); shot('1-secim'); await tap(tv ? /^TVuno$/ : /^Okey$/); await sleep(6000)
  if (!tv) { shot('2-ad'); const e = tree().find(x => /ismin|adın/i.test(x.t)); console.log('ad alanı', JSON.stringify(e)); const f = /<node [^>]*class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/.exec(sh('cat /sdcard/u.xml')); if (ok(f, 'ad kutusu')) { sh(`input tap ${(+f[1] + +f[3]) >> 1} ${(+f[2] + +f[4]) >> 1}`); await sleep(1500); sh('input text Ayse'); await sleep(500); shot('2-yazi'); await key(66) } await sleep(1500); if (!await find(/\b\d{3} \d{3}\b/, 4)) await tap(/^(Tamam|Devam|Katıl)/) }
  const kod = await code(); shot('3-bekleme')
  if (!tv) { await tap(/^Davet gönder$/); await sleep(2500); shot('4-paylas'); await key(4) }
  if (kod) { const p = await guest(kod, 'Zeynep'); await p.screenshot({ path: O + '/5-kapida.png' }); ok(await find(/Zeynep.*girmek istiyor|girmek istiyor/, 6), 'onay kartı uygulamada'); shot('5-onay'); if (tv) await key(23); else await tap(/^Al$/); await sleep(2000); ok(await p.evaluate(() => V && V.me != null), 'uzaktaki girdi'); shot('6-girdi'); await tap(/başla(t)?$/i); await sleep(6000); shot('7-oyun'); await p.screenshot({ path: O + '/7-uzak.png' }); ok(await p.evaluate(() => !!(V && V.g)), 'oyun başladı') }
  await open(); await tap(/^Tombala$/); await sleep(5000); shot('8-tombala'); const v = await find(/^Davet et$/, 12); if (ok(v, 'tombala daveti')) { sh(`input tap ${v.x} ${v.y}`); await sleep(1500); shot('9-davet'); const k = await code(); await key(4); if (k) { const p = await guest(k, 'Can').catch(async () => null); await sleep(2500); shot('10-tombala-onay'); if (p) await p.screenshot({ path: O + '/10-uzak.png' }) } }
  await open(); await tap(/^Oyuna katıl$/); await sleep(3000); shot('11-katil')
} catch (e) { ok(false, e.stack) }
console.log(sh('pidof ' + P), adb('logcat', '-d').toString().split('\n').filter(x => /FATAL|E AndroidRuntime|CONSOLE.*rror|Uncaught/.test(x)).slice(0, 20).join('\n')); console.log(fail + ' HATA'); await b.close(); process.exit(0)
