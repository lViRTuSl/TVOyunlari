// Zor durumları gerçek ekrandan, yalnız düğmelere basarak dener; ardından rastgele basan oyuncularla takılma arar: node senaryo.mjs <çıktı> <java komutu…>
import { spawn, execFileSync } from 'node:child_process'; import fs from 'node:fs'; import { createRequire } from 'node:module'
const { chromium } = createRequire(process.cwd() + '/')('playwright')
const out = process.argv[2], cmd = process.argv.slice(3), IP = '127.0.0.10', U = `http://${IP}:8770`, dir = fs.mkdtempSync('/tmp/ms-'); let fail = 0
const sleep = ms => new Promise(r => setTimeout(r, ms)), ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m); return c }
execFileSync(cmd[0], [...cmd.slice(1), 'Demo', dir, '7', '1', '3', '0'])
const srv = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', IP, dir, 'tahta', process.env.SAYFA || 'app/src/main/assets/poly', ''], { stdio: ['pipe', 'pipe', 'inherit'] }); let l = ''; srv.stdout.on('data', d => l += d); while (!l.includes('hazir')) await sleep(50)
const br = await chromium.launch({ channel: 'chrome' }), errs = []
const open = async (q, vp) => { const c = await br.newContext({ viewport: vp, locale: 'tr-TR' }), p = await c.newPage(); p.on('pageerror', e => errs.push(e.message)); await p.goto(U + q); return p }
const tv = await open('/?tv=1&s=DEMO23&r=board&d=' + 'tv'.repeat(16), { width: 1280, height: 720 })
const P = {}; for (const [n, k] of [[1, 'a'], [2, 'b'], [3, 'c']]) { P[n] = await open('/?s=DEMO23&d=' + k.repeat(32), { width: 390, height: 780 }); await P[n].waitForSelector('#bar'); await P[n].evaluate(s => { prefs.speed = s; usePrefs() }, n == 1 ? 1.8 : 0) }
/** Ekran animasyondan sonra güncellenir; koşul 4 sn içinde doğru olmalı. */
const dogru = async (n, f) => { for (let i = 0; i < 40; i++) { if (await P[n].evaluate(f)) return true; await sleep(100) } return false }
const V = (n, f) => P[n].evaluate(f), bar = n => P[n].locator('#bar').innerText().catch(() => '')
const kur = async m => { srv.stdin.write('kur DEMO23 ' + JSON.stringify(m) + '\n'); await sleep(450) }
const don = async n => { await P[n].goto(U + '/?s=DEMO23&d=' + 'abc'[n - 1].repeat(32)); await P[n].waitForSelector('#bar'); await sleep(500) }
const own = o => { const a = Array(40).fill(-1); for (const k in o) for (const i of o[k]) a[i] = +k; return a }, at = (o, d) => { const a = Array(40).fill(d); for (const k in o) a[k] = o[k]; return a }
/** Düğme [ms] içinde basılabilir olmalı. */
const has = async (n, s, ms = 6000) => P[n].locator(`#bar ${s}:not([disabled])`).first().waitFor({ timeout: ms }).then(() => true, () => false)
const press = async (n, s) => { if (!await has(n, s)) { ok(false, `   ${n}. oyuncuda ${s} düğmesi yok. Ekranı: ${(await bar(n)).replace(/\n/g, ' | ')}`); return false } await P[n].locator(`#bar ${s}:not([disabled])`).first().click(); await sleep(120); return true }
const v = x => `[data-v=${x}]`, son = (n, x, m) => has(n, v(x)).then(async r => ok(r, r ? m : m + ' >> ' + (await bar(n)).replace(/\n/g, ' | ')))
const tapu = async (n, i, a) => { await P[n].evaluate(i => open('sq', { id: i }), i); await P[n].locator(`#sheet [data-v=${a}]:not([disabled])`).click({ timeout: 4000 }).catch(() => ok(false, `   tapuda ${a} yok`)); await P[n].evaluate(() => closeSheet()); await sleep(200) }
const S = [
  ['artırmada herkes çekilir, sıra bırakanda kalır', async () => { await kur({ zar: [[1, 2]] }); await press(1, v('roll')); await press(1, v('decline')); for (const n of [1, 2, 3]) await press(n, v('pass')); await son(1, 'end', 'bırakan kişi sırayı bitirebiliyor'); await press(1, v('end')); await son(2, 'roll', 'sıra sonrakine geçti') }],
  ['bırakan kişi artırmada kazanır', async () => { await kur({ zar: [[1, 2]] }); await press(1, v('roll')); await press(1, v('decline')); await press(1, '[data-a=bid]'); await press(2, '[data-a=bid]'); await press(3, v('pass')); await press(1, '[data-a=bid]'); await press(2, v('pass')); await son(1, 'end', 'sıra yine onda'); ok(await dogru(1, () => V.g.owner[3] == 1), 'tapu en yüksek teklifi verende') }],
  ['çift zardan sonra artırma', async () => { await kur({ zar: [[3, 3]] }); await press(1, v('roll')); await press(1, v('decline')); await press(1, '[data-a=bid]'); await press(2, v('pass')); await press(3, v('pass')); await son(1, 'roll', 'çift atan yeniden atabiliyor') }],
  ['artırmada kimse basmaz, biri de kopar', async () => { await kur({ zar: [[1, 2]] }); await press(1, v('roll')); await press(1, v('decline')); await P[3].goto('about:blank'); const r = await has(1, v('end'), 27000); ok(r, 'süre dolunca oyun sürdü'); await don(3) }],
  ['kira', async () => { await kur({ owner: own({ 2: [3] }), zar: [[1, 2]] }); await press(1, v('roll')); await son(1, 'end', 'kira ödendi, sıra bitirilebiliyor'); ok(await V(1, () => me().cash) == 1496, 'kira doğru') }],
  ['borç, ipotekle ödeme', async () => { await kur({ owner: own({ 2: [3, 1], 1: [39] }), level: at({ 3: 5, 1: 5 }, 0), pl: { 1: { cash: 300 } }, zar: [[1, 2]] }); await press(1, v('roll')); ok(await has(1, '[data-a=raise]'), 'para bul düğmesi çıktı'); await tapu(1, 39, 'mort'); await son(1, 'end', 'borç kapandı, oyun sürüyor') }],
  ['oyuncuya iflas', async () => { await kur({ owner: own({ 2: [37, 39], 1: [6, 8] }), mort: at({ 6: true }, false), level: at({ 39: 5, 37: 5 }, 0), pl: { 1: { cash: 50, pos: 36 } }, zar: [[1, 2]] }); await press(1, v('roll')); await press(1, '[data-a=broke]'); await P[1].locator('#sheet .btn').filter({ hasText: 'İflas et' }).click(); await son(2, 'roll', 'sıra alacaklıya geçti'); ok(await dogru(2, () => V.g.owner[6] == 2 && V.g.owner[8] == 2 && V.g.mort[6]), 'tapular alacaklıda, ipotekli olan ipotekli kaldı'); ok(await V(2, () => me().cash) == 1545, 'ipotek faizi alındı') }],
  ['bankaya iflas, tapular artırmada', async () => { await kur({ owner: own({ 1: [6, 8] }), pl: { 1: { cash: 20 } }, zar: [[1, 3]] }); await press(1, v('roll')); await press(1, '[data-a=broke]'); await P[1].locator('#sheet .btn').filter({ hasText: 'İflas et' }).click(); for (let i = 0; i < 2; i++) { await press(2, '[data-a=bid]'); await press(3, v('pass')) } await son(2, 'roll', 'artırmalar bitti, sıra geçti') }],
  ['zindan: para ile', async () => { await kur({ pl: { 1: { jail: 1, pos: 10 } }, zar: [[5, 5], [1, 2]] }); await press(1, v('payjail')); await press(1, v('roll')); await sleep(800); ok(await dogru(1, () => me().pos == 20), 'çıktı ve yürüdü'); await son(1, 'roll', 'parayla çıkıp çift atan yeniden atıyor') }],
  ['zindan: kart ile', async () => { await kur({ pl: { 1: { jail: 2, pos: 10, free: [7] } }, zar: [[4, 6]] }); await press(1, v('cardjail')); await press(1, v('roll')); await son(1, 'end', 'kartla çıktı') }],
  ['zindan: çift ile', async () => { await kur({ pl: { 1: { jail: 1, pos: 10 } }, zar: [[5, 5]] }); await press(1, v('roll')); await son(1, 'end', 'çiftle çıktı, yeniden atmıyor') }],
  ['zindan: üçüncü deneme', async () => { await kur({ pl: { 1: { jail: 3, pos: 10 } }, zar: [[4, 6]] }); await press(1, v('roll')); await son(1, 'end', '50 TL ödeyip yürüdü'); ok(await dogru(1, () => me().cash == 1450 && me().pos == 20), 'para ve yer doğru') }],
  ['zindan: atamadı', async () => { await kur({ pl: { 1: { jail: 1, pos: 10 } }, zar: [[4, 5]] }); await press(1, v('roll')); await press(1, v('end')); await son(2, 'roll', 'sıra geçti') }],
  ['üçüncü çift', async () => { await kur({ owner: own({ 1: [2, 6, 8, 12] }), zar: [[5, 5], [5, 5], [1, 1]] }); await press(1, v('roll')); await press(1, v('roll')); await press(1, v('roll')); await son(1, 'end', 'üçüncü çiftte zindan, sıra bitiyor'); ok(await dogru(1, () => me().jail == 1 && me().pos == 10), 'zindanda') }],
  ['kart: başka yere git, sahipsiz', async () => { await kur({ phase: 'CARD', card: 1, pl: { 1: { pos: 7 } } }); await press(1, v('ok')); await son(1, 'buy', 'kartla gidilen yer satın alınabiliyor'); await press(1, v('buy')); await son(1, 'end', 'sıra bitiyor') }],
  ['kart: en yakın idare, sahipli', async () => { await kur({ phase: 'CARD', card: 3, owner: own({ 2: [12] }), pl: { 1: { pos: 7 } } }); await press(1, v('ok')); await son(1, 'end', 'yeni zarın 10 katı ödendi'); const c = await V(1, () => 1500 - me().cash); ok(c >= 20 && c <= 120 && c % 10 == 0, `ödenen ${c}`) }],
  ['kart: üç geri', async () => { await kur({ phase: 'CARD', card: 8, pl: { 1: { pos: 7 } } }); await press(1, v('ok')); await son(1, 'end', 'geri gitti, vergi ödendi') }],
  ['kart: zindana git', async () => { await kur({ phase: 'CARD', card: 9, again: true, pl: { 1: { pos: 7 } } }); await press(1, v('ok')); await son(1, 'end', 'zindana gitti, sıra bitiyor') }],
  ['kart: herkes öder, biri borçlu', async () => { await kur({ phase: 'CARD', card: 24, owner: own({ 2: [6] }), pl: { 1: { pos: 2 }, 2: { cash: 5 } } }); await press(1, v('ok')); ok(await has(2, '[data-a=raise]'), 'borçluda para bul var'); await tapu(2, 6, 'mort'); await son(1, 'end', 'sıra sahibine döndü') }],
  ['kendi sırasında teklif kabulü, ipotekli tapu', async () => { await kur({ phase: 'END', owner: own({ 2: [6] }), mort: at({ 6: true }, false), offers: [{ id: 90, from: 2, to: 1, gc: 0, gp: [6], gj: 0, wc: 40, wp: [], wj: 0 }], oid: 90 }); await V(1, () => act('accept', { id: 90 })); await sleep(500); ok(await dogru(1, () => V.g.owner[6] == 1 && me().cash == 1455), 'tapu geçti, yüzde 10 faiz ödendi'); await son(1, 'end', 'sıra sahibinde düğme duruyor') }],
  ['teklif açıkken sıra geçer', async () => { await kur({ phase: 'END', owner: own({ 1: [6] }) }); await V(1, () => act('offer', { to: 2, gc: 0, gp: [6], gj: 0, wc: 60, wp: [], wj: 0 })); await sleep(300); await press(1, v('end')); await son(2, 'roll', 'sıra geçti'); await V(2, () => act('accept', { id: V.g.offers[0].id })); await sleep(400); ok(await V(1, () => V.g.owner[6]) == 2, 'teklif sonradan kabul edildi'); await son(2, 'roll', 'kabul eden sırasını sürdürüyor') }],
  ['ev dikince sıra sürer', async () => { await kur({ phase: 'END', owner: own({ 1: [1, 3] }) }); await tapu(1, 1, 'build'); await tapu(1, 3, 'build'); ok(await dogru(1, () => V.g.level[1] == 1 && V.g.level[3] == 1), 'iki ev dikildi'); await son(1, 'end', 'sıra düğmesi duruyor') }],
  ['bankada son ev', async () => { await kur({ phase: 'END', owner: own({ 1: [1, 3, 11, 13, 14, 21, 23, 24], 2: [6, 8, 9], 3: [31, 32, 34, 37, 39] }), level: at({ 11: 4, 13: 4, 14: 4, 21: 4, 23: 4, 24: 4, 31: 2, 32: 2, 34: 1, 37: 1, 39: 1 }, 0) }); await tapu(1, 1, 'build'); await press(2, '[data-a=bid]'); await press(1, v('pass')); await press(3, v('pass')); await son(1, 'end', 'artırma bitti, sıra sürüyor'); ok(await dogru(1, () => V.g.houses == 0 && [6, 8, 9].some(i => V.g.level[i] == 1)), 'son ev en yüksek teklifi verene dikildi') }],
  ['bağlantısı kopan sıradaki oyuncu', async () => { await kur({ turn: 2, owner: own({ 1: [3] }), zar: [[1, 2]] }); await P[3].goto('about:blank'); const r = await has(1, v('roll'), 48000); ok(r, 'oyun onun yerine zorunlu hamleyi yapıp sürdü'); await don(3) }],
]
for (const [n, f] of S.slice(0, +process.env.ILK || 99)) { console.log('-- ' + n); try { await f() } catch (e) { ok(false, e.message.slice(0, 200)) } }
if (process.env.ILK) { srv.kill('SIGKILL'); process.exit(fail ? 1 : 0) }
await sleep(1500)
// Rastgele oyuncular: hiçbir ekranda [T] sn boyunca basılacak düğme kalmazsa oyun takılmış demektir
await kur({ zar: [] }); for (const n of [1, 2, 3]) await V(n, () => { prefs.speed = 0; usePrefs() })
const t0 = Date.now(); let moves = 0, idle = Date.now(), worst = 0; const s0 = await V(1, () => V.g.step)
while (Date.now() - t0 < 60000) {
  let did = false
  for (const n of [1, 2, 3]) did = await P[n].evaluate(() => {
    if (!V || !V.g || V.g.over) return false; const g = V.g, r = Math.random, m = me(); if (m.out) return false
    const mine = SQ.map((_, i) => i).filter(i => g.owner[i] == m.id), pick = a => a[Math.floor(r() * a.length)]
    if (mine.length && r() < .12) act(pick(['build', 'build', 'mort', 'unmort', 'sell']), { p: pick(mine) })
    if (mine.length && r() < .06) { const o = pick(V.seats.filter(s => s.id != m.id && !s.out)); if (o) act('offer', { to: o.id, gc: 0, gp: [pick(mine)], gj: 0, wc: Math.floor(r() * 200), wp: [], wj: 0 }) }
    for (const o of g.offers) if (o.to == m.id && r() < .5) act(r() < .6 ? 'accept' : 'reject', { id: o.id })
    if (g.debt && g.debt.who == m.id) { const l = mine.filter(i => g.level[i] || !g.mort[i]); if (l.length && r() < .95) act(g.level[pick(l)] ? 'sell' : pick(['mort', 'sell']), { p: pick(l) }); else act('broke'); return true }
    const b = [...document.querySelectorAll('#bar .btn:not([disabled])')].filter(e => e.dataset.a != 'nudge'); if (!b.length) return false
    const e = pick(b); if (e.dataset.a == 'raise') return true; e.click(); return true
  }) || did
  if (did) { moves++; idle = Date.now() } else { const w = Date.now() - idle; worst = Math.max(worst, w); if (w > 12500) { ok(false, 'oyun takıldı: ' + JSON.stringify(await V(1, () => ({ t: V.g.turn, f: V.g.phase, w: V.g.wait, au: V.g.au, d: V.g.debt, me: V.me }))) + (await Promise.all([1, 2, 3].map(bar))).join(' || ')); break } await sleep(40) }
  if (await V(1, () => V.g.over)) { console.log('   oyun bitti, yenisi'); await kur({}); idle = Date.now() }
}
const s1 = await V(1, () => V.g.step); ok(s1 - s0 > 60, `rastgele oyunda ${s1 - s0} hamle, ${moves} basış, en uzun bekleme ${(worst / 1000).toFixed(1)} sn`)
await tv.screenshot({ path: out + '/40-senaryo-tv.png' }); await P[1].screenshot({ path: out + '/41-senaryo-telefon.png' })
ok(!errs.length, 'sayfada hata yok ' + [...new Set(errs)].slice(0, 5).join(' / ')); srv.kill('SIGKILL'); process.exit(fail ? 1 : 0)
