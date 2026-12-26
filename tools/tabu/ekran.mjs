// TabuTV'yi gerçek tarayıcıda oynar, görüntü alır; taşan ve üst üste binen yazı arar: node ekran.mjs <çıktı> <java komutu…>
import { spawn, execFileSync } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], cmd = process.argv.slice(3); fs.mkdirSync(out, { recursive: true })
const sleep = ms => new Promise(r => setTimeout(r, ms)); let fail = 0; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m) }, kids = []
const start = async (ip, dir, seed) => { const s = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', ip, dir, seed], { stdio: ['ignore', 'pipe', 'inherit'] }); kids.push(s); let l = ''; s.stdout.on('data', d => l += d); for (let i = 0; i < 300 && !l.includes('hazir'); i++) await sleep(50); return s }
const b = await chromium.launch({ channel: 'chrome' }), errs = [], D = { width: 360, height: 780 }, Y = { width: 780, height: 360 }, TV = { width: 1920, height: 1080 }
const page = async (url, vp, tv) => { const c = await b.newContext({ locale: 'tr-TR', viewport: vp, deviceScaleFactor: tv ? 1 : 2, hasTouch: !tv, isMobile: !tv }), p = await c.newPage(); p.on('pageerror', e => errs.push(url + ': ' + e.message)); await p.goto(url); return p }
const look = p => p.evaluate(() => {
  const L = [], bad = [], w = document.createTreeWalker(document.getElementById('app'), NodeFilter.SHOW_TEXT)
  while (w.nextNode()) {
    const n = w.currentNode, e = n.parentElement; if (!n.data.trim() || e.closest('svg,script,style,#say,.tag,.bck,.tlogo,strong,.kt small,.kt b') || e.closest('.cut') && e.scrollWidth > e.clientWidth) continue; const s = getComputedStyle(e); if (s.visibility == 'hidden' || !e.getClientRects().length) continue
    const g = document.createRange(); g.selectNodeContents(n); for (const r of g.getClientRects()) {
      if (r.width < 2) continue; let k = { l: r.left, r: r.right, t: r.top, b: r.bottom, x: n.data.trim().slice(0, 24), n }; const box = e.closest('button,.yb,.pq,.mb,.ch,.pn,.lr,.pil,.spx,.nx,.un,.stp,.kt')
      if (box && !box.matches('.stp')) { const q = box.getBoundingClientRect(); if (r.right > q.right + 2 || r.left < q.left - 2 || r.bottom > q.bottom + 3 || r.top < q.top - 3) bad.push('taşan: ' + k.x) }
      for (let a = e; a && a != document.body; a = a.parentElement) if (getComputedStyle(a).overflow != 'visible') { const q = a.getBoundingClientRect(); k.l = Math.max(k.l, q.left); k.r = Math.min(k.r, q.right); k.t = Math.max(k.t, q.top); k.b = Math.min(k.b, q.bottom) }
      if (k.r - k.l < 1 || k.b - k.t < 1) continue; if (k.r > innerWidth + 1 || k.l < -1 || k.b > innerHeight + 1 || k.t < -1) bad.push('ekran dışı: ' + k.x); L.push(k)
    }
  }
  for (let i = 0; i < L.length; i++) for (let j = i + 1; j < L.length; j++) if (L[i].n != L[j].n && Math.min(L[i].r, L[j].r) - Math.max(L[i].l, L[j].l) > 5 && Math.min(L[i].b, L[j].b) - Math.max(L[i].t, L[j].t) > 5) bad.push('üst üste: ' + L[i].x + ' / ' + L[j].x)
  for (const e of document.querySelectorAll('button.f,.btn,.kc,.pn,.dud')) { if (e.closest('.scr,#sc,.nxt,.ows')) continue; const r = e.getBoundingClientRect(); if (r.width && (r.right > innerWidth + 1 || r.left < -1 || r.bottom > innerHeight + 1 || r.top < -1)) bad.push('ekran dışı kutu: ' + e.textContent.trim().slice(0, 20)) }
  return [...new Set(bad)].slice(0, 9)
})
const shot = async (p, n, w = 900) => { await sleep(w); await p.screenshot({ path: `${out}/${n}.png` }); const r = await look(p); ok(!r.length, `${n} ${r.join(' | ')}`) }
const both = async (p, n) => { await p.setViewportSize(D); await shot(p, n + '-dikey', 700); await p.setViewportSize(Y); await shot(p, n + '-yatay', 700); await p.setViewportSize(D); await sleep(200) }
const role = (ps, r) => Promise.all(ps.map(p => p.evaluate(() => V && V.role))).then(l => ps.filter((_, i) => l[i] == r))
const tap = (p, a) => p.evaluate(a => { const e = document.querySelector(a); if (!e) throw new Error('düğme yok ' + a); e.click() }, a)
const cmdTv = (t, m) => t.evaluate(m => send(m), m)
/** Sahte oyuncular: yalnız katılır, sırası gelirse süreyi başlatır. */
const crowd = async (U, names) => { const c = await b.newContext(), p = await c.newPage(); await p.goto(U); await p.evaluate(async names => { window.w = []; for (let i = 0; i < names.length; i++) { const s = new WebSocket('ws://' + location.host + '/ws'); w.push(s); await new Promise(r => s.onopen = r); s.send(JSON.stringify({ t: 'hello', dev: ('k' + i).padEnd(32, 'z') })); s.send(JSON.stringify({ t: 'join', name: names[i] })); s.onmessage = e => { const m = JSON.parse(e.data); if (m.t == 'view' && m.role == 'tell') { if (m.step == 'READY') setTimeout(() => s.send('{"t":"ready"}'), 400); if (m.step == 'PLAY' && m.card && s.no != m.no) { s.no = m.no; setTimeout(() => s.send(JSON.stringify({ t: m.no % 4 ? 'yes' : 'pass', no: m.no })), 500) } } } } }, names); return p }
async function main() {
  const dir = fs.mkdtempSync('/tmp/tb-'), ip = '127.0.0.21', U = `http://${ip}:8820`; let srv = await start(ip, dir, '7')
  const t = await page(U + '/?r=board&tv=1', TV, true); await t.waitForSelector('.qr'); await shot(t, '01-tv-bos')
  const link = execFileSync('zbarimg', ['-q', '--raw', `${out}/01-tv-bos.png`]).toString().trim(); ok(link == U + '/', 'QR okunuyor')
  const N = ['Zeynep', 'Ayşe', 'Erdem', 'Mehmet', 'Didem', 'Demir'], P = []
  for (const n of N) { const p = await page(link, D); await p.fill('#nm', n); await tap(p, '[data-a=join]'); await p.waitForSelector('.tch'); P.push(p) }
  await shot(t, '02-tv-kurulum'); await both(P[0], '03-telefon-takim')
  await tap(P[2], '[data-a=own]'); await P[2].fill('#ow', 'Dedemin şapkası'); await P[2].fill('#ob', 'baş, eski, yün, bere'); await tap(P[2], '[data-a=word]'); await sleep(500); await shot(P[2], '04-telefon-kelime'); ok(await t.evaluate(() => V.topics.some(x => x.n == 'Bizim kelimeler')), 'eklenen kelime konu olarak çıkıyor'); await tap(P[2], '[data-a=shut]')
  await t.focus('[data-k=start]'); await t.keyboard.press('Enter'); await t.waitForSelector('.rd1'); await shot(t, '05-tv-sira')
  let [A] = await role(P, 'tell'), G = await role(P, 'guess'), C = await role(P, 'check'); await both(A, '06-telefon-hazir'); await shot(G[0], '07-telefon-bekle')
  await tap(A, '[data-a=ready]'); await A.waitForSelector('#sw1'); await sleep(500)
  const w = await A.evaluate(() => V.card.w); ok(await C[0].evaluate(() => V.card.w) == w, 'kart denetleyende de var'); ok(!(await t.content()).includes(w) && !(await G[0].content()).includes(w) && !await t.evaluate(w => JSON.stringify(V).includes('"w":"' + w), w), 'kelime televizyonda ve tahmin edende yok')
  await both(A, '08-anlatan'); await both(C[0], '09-denetleyen'); await both(G[0], '10-tahmin-eden')
  for (let i = 0; i < 2; i++) { await tap(A, '[data-a=yes]'); await sleep(600) } await tap(G[0], '[data-a=emo][data-v="0"]'); await tap(G[1], '[data-a=emo][data-v="1"]'); await tap(A, '[data-a=pass]'); await sleep(600); await tap(A, '[data-a=yes]'); await shot(t, '11-tv-bildi'); await both(G[0], '12-tahmin-bildi')
  await tap(C[1], '.yb'); await t.waitForSelector('#big.on'); await shot(t, '13-tv-tabu', 450); await both(C[1], '14-denetleyen-tabu'); ok(await t.evaluate(() => V.sides[V.cur].score) == 2, 'puan: 3 bilindi, 1 tabu')
  await tap(C[1], '.un button'); await sleep(500); ok(await t.evaluate(() => V.sides[V.cur].score) == 3, 'düdük geri alınıyor'); await sleep(800); await tap(C[1], '.dud'); await sleep(700)
  // Televizyon uygulaması kapanıp açılır: aynı kart, aynı puan
  const k = await A.evaluate(() => V.card.w); srv.kill('SIGKILL'); await sleep(900); srv = await start(ip, dir, '8'); await A.waitForFunction(() => wsOk && V.card, null, { timeout: 15000 }); ok(await A.evaluate(() => V.card.w) == k && await t.evaluate(() => V.sides[V.cur].score) == 2, 'kapanıp açılınca kaldığı yerden sürüyor')
  await A.context().setOffline(true); await A.evaluate(() => ws.close()); await sleep(1500); await shot(t, '15-tv-koptu', 300); await A.context().setOffline(false); await A.waitForFunction(() => wsOk && V.card, null, { timeout: 15000 }); ok(true, 'kopan anlatan aynı karta döndü')
  await cmdTv(t, { t: 'skip' }); await t.waitForSelector('.smx'); await shot(t, '16-tv-tur-sonu'); await both(A, '17-anlatan-tur-sonu'); await both(C[0], '18-denetleyen-tur-sonu')
  await t.keyboard.press('Escape'); await t.evaluate(() => appBack()); await sleep(300); ok(await t.locator('#sheet.on').count() == 1, 'geri tuşu soruyor'); await t.screenshot({ path: `${out}/19-tv-cikis.png` }); await t.evaluate(() => App.act.shut())
  await cmdTv(t, { t: 'finish' }); await t.waitForSelector('.pod'); await shot(t, '20-tv-kursu', 2500); await both(A, '21-telefon-son')
  await tap(t, '[data-a=again]'); await t.waitForSelector('.lob'); await cmdTv(t, { t: 'rules', v: { mode: 3 } }); await cmdTv(t, { t: 'start' }); await t.waitForSelector('#wh'); await shot(t, '22-tv-cark', 3600); [A] = await role(P, 'tell'); await tap(A, '[data-a=ready]'); await A.waitForSelector('#sw1'); C = await role(P, 'check'); await both(A, '23-cark-anlatan'); await both(C[0], '24-cark-denetleyen'); await shot(t, '25-tv-cark-tur')
  await cmdTv(t, { t: 'finish' }); await t.waitForSelector('.pod'); await tap(t, '[data-a=again]'); await cmdTv(t, { t: 'rules', v: { mode: 2 } }); await cmdTv(t, { t: 'start' }); await t.waitForSelector('.rd1'); [A] = await role(P, 'tell'); C = await role(P, 'check'); await tap(A, '[data-a=ready]'); await A.waitForSelector('#sw1'); await both(A, '26-usta-anlatan'); await both(C[0], '27-usta-denetleyen'); await tap(A, '[data-a=yes]'); await shot(t, '28-tv-usta'); srv.kill()
}
async function many() {
  const dir = fs.mkdtempSync('/tmp/tb-'), ip = '127.0.0.22', U = `http://${ip}:8820`; await start(ip, dir, '3'); const t = await page(U + '/?r=board&tv=1', TV, true); await t.waitForSelector('.qr'); await cmdTv(t, { t: 'rules', v: { teams: 4 } }); await cmdTv(t, { t: 'rules', v: { mode: 1 } }); await cmdTv(t, { t: 'rules', v: { goal: 1 } })
  await crowd(U, ['Mehmet', 'Elif', 'Babaanne', 'Çağrı', 'Gülşah', 'İrem', 'Oğuzhan', 'Dede', 'Şule', 'Burak', 'Ece Nur', 'Kerem', 'Defne', 'Ümit', 'Işıl', 'Uzun İsimli Bey', 'Naz', 'Can', 'Lale', 'Tarık']); await sleep(500); await shot(t, '30-tv-kurulum-20')
  await cmdTv(t, { t: 'rules', v: { teams: 2 } }); await cmdTv(t, { t: 'shuffle' }); await shot(t, '31-tv-kurulum-20-2takim'); await cmdTv(t, { t: 'rules', v: { teams: 4 } }); await cmdTv(t, { t: 'shuffle' }); await cmdTv(t, { t: 'start' }); await sleep(8000); await shot(t, '32-tv-4-takim'); await cmdTv(t, { t: 'skip' }); await shot(t, '33-tv-4-takim-tur-sonu')
  for (let i = 0; i < 6; i++) { await cmdTv(t, { t: 'next' }); await sleep(1700 + i * 300); await cmdTv(t, { t: 'skip' }); await sleep(200) } await cmdTv(t, { t: 'finish' }); await shot(t, '34-tv-kursu-20', 2500)
}
async function phones() {
  const dir = fs.mkdtempSync('/tmp/tb-'), ip = '127.0.0.23', U = `http://${ip}:8820`; await start(ip, dir, '4'); const t = await page(U + '/?r=board', D); await t.waitForSelector('.qr'); await cmdTv(t, { t: 'rules', v: { teams: 0 } }); await crowd(U, ['Ayşe', 'Mehmet', 'Zeynep']); await both(t, '40-telefon-masa-kurulum')
  ok(await t.evaluate(() => { const e = document.querySelector('[data-a=start]').getBoundingClientRect(); return e.bottom <= innerHeight + 1 && e.top > 0 }), 'başlat düğmesi altta görünüyor'); await cmdTv(t, { t: 'start' }); await sleep(5000); await both(t, '41-telefon-masa-tur'); await cmdTv(t, { t: 'skip' }); await both(t, '42-telefon-masa-tur-sonu'); await cmdTv(t, { t: 'finish' }); await both(t, '43-telefon-masa-kursu')
}
const run = f => f().catch(e => ok(false, f.name + ' ' + e.stack.slice(0, 500)))
await Promise.all([run(main), run(many), run(phones)])
ok(!errs.length, 'sayfa hatası yok ' + errs.join(' | ')); kids.forEach(k => k.kill('SIGKILL')); await b.close(); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); process.exit(fail ? 1 : 0)
