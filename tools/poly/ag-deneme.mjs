// Kopma, geri dönme, devralma: node tools/poly/ag-deneme.mjs <java komutu…>
import { spawn } from 'node:child_process'; import fs from 'node:fs'
const cmd = process.argv.slice(2), T = fs.mkdtempSync('/tmp/mp-'), all = ['127.0.0.2', '127.0.0.3', '127.0.0.4']; const procs = {}
const bitir = () => { for (const p of Object.values(procs)) p.kill('SIGKILL'); process.exit() }; process.on('uncaughtException', e => { console.log('HATA  ' + e.stack); process.exitCode = 1; bitir() }); setTimeout(() => { console.log('HATA  süre doldu'); process.exitCode = 1; bitir() }, 150000)
const sleep = ms => new Promise(r => setTimeout(r, ms)); const ok = (c, m) => { console.log((c ? 'TAMAM ' : 'HATA  ') + m); if (!c) process.exitCode = 1 }
async function node(ip, kind) {
  const p = spawn(cmd[0], [...cmd.slice(1), ip, `${T}/${ip}`, kind, 'app/src/main/assets/poly', all.filter(x => x != ip).join(',')], { stdio: ['pipe', 'pipe', 'inherit'] })
  procs[ip] = p; p.log = ''; p.stdout.on('data', d => p.log += d); while (!p.log.includes('hazir')) await sleep(50); return p
}
class C { // bir telefon sayfası
  constructor(dev, role = 'play') { this.dev = dev; this.role = role; this.msgs = [] }
  open(url, s, pin) { this.url = url; this.s = s ?? this.s; this.pin = pin ?? this.pin; this.ws?.close(); const w = this.ws = new WebSocket(url.replace('http', 'ws') + '/ws'); this.v = null; this.last = null
    w.onmessage = e => { if (w !== this.ws) return; const m = JSON.parse(e.data); if (m.t == 'p') return; this.last = m; this.msgs.push(m.t); if (m.t == 'view') this.v = m; if (m.t == 'err') this.err = m.x; if (m.t == 'wait') setTimeout(() => w === this.ws && this.open(this.url), 700); if (m.t == 'moved') { this.movedTo = m.url; this.open(m.url) } }
    w.onclose = () => { if (w === this.ws) this.down = true }; w.onerror = () => { }
    return new Promise((res) => { w.onopen = () => { this.down = false; this.send(this.s ? { t: 'hello', s: this.s, dev: this.dev, pin: this.pin, role: this.role } : { t: 'home', dev: this.dev }); res(true) }; setTimeout(() => res(false), 2000) }) }
  send(m) { this.ws.send(JSON.stringify(m)) }
  async until(f, ms = 4000) { const t = Date.now(); while (Date.now() - t < ms) { if (f(this)) return true; await sleep(30) } return false }
}
const TV = 'http://127.0.0.2:8770'
await node('127.0.0.2', 'tahta')
const tv = new C('dev127x0x0x2aaaaaaaaaaaa', 'board'); await tv.open(TV); await tv.until(c => c.last?.t == 'home'); ok(tv.last.spec.length > 10, 'açılış listesi ve kurallar geldi')
tv.send({ t: 'create', name: 'Salon', pin: '4821', dev: tv.dev, rules: {} }); await tv.until(c => c.last.t == 'opened'); const id = tv.last.s; await tv.open(TV, id)
await tv.until(c => c.v); ok(tv.v.boss && tv.v.own && tv.v.pin == '4821', 'televizyon oturumu kurdu, yönetiyor')
const [a, b, c] = ['a', 'b', 'c'].map(x => new C(x.repeat(32)))
await a.open(TV, id, '1111'); await a.until(c => c.last); ok(a.last.t == 'pin' && a.last.bad, 'yanlış şifre geri çevrildi')
for (const [x, n] of [[a, 'Ayşe'], [b, 'Can'], [c, 'Can']]) { await x.open(TV, id, '4821'); await x.until(c => c.last?.t == 'who'); x.send({ t: 'join', name: n, color: 0, piece: 0 }); await x.until(c => c.v) }
ok(a.v.me == 1 && b.v.me == 2 && c.v.me == 3 && c.v.seats[2].name == 'Can 2' && new Set(c.v.seats.map(s => s.color)).size == 3, 'tek QR ile gelen üç kişi ayrı yerlere oturdu')

b.send({ t: 'start' }); await sleep(200); ok(!b.v.g, 'sıradan oyuncu başlatamaz'); a.send({ t: 'start' }); await a.until(c => c.v.g); ok(a.v.g.phase == 'ROLL', 'oyun başladı')
ok(a.v.seats[0].cash == 9000 && a.v.seats[1].cash === undefined && tv.v.seats.every(s => s.cash === undefined), 'para yalnız sahibine gidiyor')
const P = [a, b, c], turnOf = v => P[v.g.turn - 1]
async function move(n) { for (let k = 0; k < n; k++) { const live = P.find(p => !p.down && p.v); const v = live.v; if (!v.g || v.g.over) return
  if (v.g.au) { for (const p of P) if (!p.down) p.send({ t: 'act', a: 'pass' }); await sleep(60); continue }
  const w = P[v.g.wait - 1]; if (!w || w.down) { await sleep(100); continue }
  if (v.g.debt) { w.send({ t: 'act', a: 'broke' }); await sleep(40); continue }
  const st = w.v.g.step; w.send({ t: 'act', a: { ROLL: 'roll', BUY: 'buy', CARD: 'ok', END: 'end' }[w.v.g.phase], step: st }); await w.until(c => c.v.g.step != st || c.err, 1500); if (w.err) { w.err = null; w.send({ t: 'act', a: 'decline', step: st }); await sleep(40) } } }
await move(30); ok(a.v.g.owner.some(x => x > 0), 'oyun ilerliyor, tapular alındı')
// Kopma ve dönme
const cash = b.v.seats[1].cash; b.ws.close(); b.down = true; await a.until(c => !c.v.seats[1].on); ok(!a.v.seats[1].on && a.v.notes.at(-1).t == 'gone', 'kopan oyuncu herkeste görünüyor')
await b.open(TV); await b.until(c => c.v); ok(b.v.me == 2 && b.v.seats[1].cash == cash, 'aynı telefon sormadan kendi yerine döndü'); await a.until(c => c.v.notes.at(-1).t == 'back')
const yeni = new C('9'.repeat(32)); await yeni.open(TV, id, '4821'); await yeni.until(c => c.last?.t == 'who'); yeni.send({ t: 'claim', seat: 3 }); await sleep(200); ok(yeni.last.err, 'bağlı oyuncunun yerine girilemiyor: ' + yeni.last.err)
c.ws.close(); c.down = true; await sleep(200); yeni.send({ t: 'claim', seat: 3 }); await yeni.until(c => c.v); ok(yeni.v?.me == 3, 'numarası olmayan telefon ismini seçip döndü'); P[2] = yeni
// Uygulamalı telefon kopya tutar, televizyon kapanınca devralır
const app = await node('127.0.0.3', 'telefon'); const appPage = new C('dev127x0x0x3aaaaaaaaaaaa'); await yeni.ws.close(); yeni.down = true; await sleep(200)
await appPage.open(TV, id, '4821'); await appPage.until(c => c.last?.t == 'who'); appPage.send({ t: 'claim', seat: 3 }); await appPage.until(c => c.v); P[2] = appPage
app.stdin.write(`izle ${id} ${TV} 4821\n`); await a.until(c => c.v.hosts.length); ok(a.v.hosts[0] == 'http://127.0.0.3:8770', 'yedek cihazın adresi herkese gidiyor'); await move(10)
const before = a.v.g.step, own = JSON.stringify(a.v.g.owner); procs['127.0.0.2'].kill('SIGKILL'); P.forEach(p => p.down = true); const t0 = Date.now(); let info
for (;;) { await sleep(500); info = await fetch('http://127.0.0.3:8770/info').then(r => r.json()).catch(() => null); if (info?.rooms.length || Date.now() - t0 > 30000) break }
ok(info?.rooms[0]?.id == id, `televizyon kapandı, telefon ${((Date.now() - t0) / 1000).toFixed(0)} saniyede devraldı`)
for (const p of P) { await p.open('http://127.0.0.3:8770'); await p.until(c => c.v) } ok(P.every(p => p.v) && a.v.g.step == before && JSON.stringify(a.v.g.owner) == own, 'herkes aynı yerden sürüyor'); await move(8); const s2 = a.v.g.step; ok(s2 > before, 'telefon yürütürken oyun ilerledi')
// Televizyon geri gelir ve oyunu geri alır
await node('127.0.0.2', 'tahta'); await sleep(4500); await a.until(c => c.movedTo, 9000); ok(a.movedTo == TV, 'televizyon dönünce oyunu geri aldı'); await a.until(c => c.v); await move(6); ok(a.v.g.step > s2, 'oyun televizyonda ilerliyor')
info = await fetch('http://127.0.0.3:8770/info').then(r => r.json()); ok(!info.rooms.length, 'oturum tek cihazda')
// Herkes gider, televizyon kapanır, sonra yeniden açılır
const s3 = a.v.g.step; P.forEach(p => { p.ws.close(); p.down = true }); procs['127.0.0.3'].kill('SIGKILL'); await sleep(600); procs['127.0.0.2'].kill('SIGKILL'); await sleep(300); await node('127.0.0.2', 'tahta'); await sleep(2500)
await tv.open(TV); tv.s = null; tv.send({ t: 'home', dev: tv.dev }); await tv.until(c => c.last?.t == 'home'); ok(tv.last.rooms[0]?.id == id && tv.last.rooms[0].started, 'yarım oyun açılış listesinde'); await tv.open(TV, id); await tv.until(c => c.v)
await a.open(TV); await a.until(c => c.v); ok(a.v.gather && a.v.g.step == s3, 'yarım oyun aynı yerden açıldı, diğerleri bekleniyor'); await b.open(TV); await b.until(c => c.v); await sleep(700); ok(b.v.gather && b.v.gatherLeft > 0, 'bir kişi eksik, geri sayım başladı')
{ const g0 = Date.now(); while (b.v.gather && Date.now() - g0 < 52000) await sleep(500); ok(!b.v.gather, 'kimse düğmeye basmadan ' + Math.round((Date.now() - g0) / 1000) + ' saniyede oyun sürdü') }
// Kapatma
a.send({ t: 'close' }); await sleep(200); ok(a.err, 'kuran olmayan kapatamaz'); tv.send({ t: 'close' }); await a.until(c => c.last.t == 'closed'); ok(a.last.t == 'closed', 'kuran kapattı')
await node('127.0.0.3', 'telefon'); await sleep(2500); const h = new C('dev127x0x0x3aaaaaaaaaaaa'); await h.open('http://127.0.0.3:8770'); await h.until(c => c.last?.t == 'home'); ok(!h.last.rooms.length, 'kapanan oturum telefondaki kopyadan da silindi')
// Listeden silme: kuran başka cihazdan da silebilir, başkası silemez
{ const K = new C('e'.repeat(32)), o = new C('g'.repeat(32)), T3 = 'http://127.0.0.3:8770', kur = async () => { await K.open(TV, ''); K.send({ t: 'create', name: 'Silinecek', pin: '1234', dev: K.dev, rules: {} }); await K.until(c => c.last?.t == 'opened'); const s = K.last.s; for (const [x, n] of [[K, 'Kuran'], [o, 'Öteki']]) { await x.open(TV, s, '1234'); await x.until(c => c.last?.t == 'who'); x.send({ t: 'join', name: n, color: 0, piece: 0 }); await x.until(c => c.v) } K.send({ t: 'start' }); await K.until(c => c.v.g); return s }
  const list = async (x, u) => { await x.open(u, ''); await x.until(c => c.last?.t == 'home') }, row = (x, s) => x.last?.rooms?.find(r => r.id == s), y = new C('h'.repeat(32))
  const s1 = await kur(); await list(y, T3); await y.until(c => row(c, s1), 7000); ok(row(y, s1) && !row(y, s1).mine, 'başkasının listesinde silme hakkı yok'); y.send({ t: 'del', id: s1 }); await y.until(c => c.err); ok(/kuran/.test(y.err) && (await (await fetch(`${TV}/sil?s=${s1}&d=${y.dev}`)).text()) == 'yok' && !o.down && o.v, 'kuran olmayan silemez, oyun sürüyor')
  o.send({ t: 'act', a: 'quit' }); await K.until(c => c.v.g.over); await list(K, T3); await K.until(c => row(c, s1)?.over, 7000); ok(row(K, s1)?.mine && row(K, s1).where == 'net' && row(K, s1).over, 'kuran biten oyunu başka cihazın listesinde görüyor'); K.send({ t: 'del', id: s1 }); await o.until(c => c.last.t == 'closed'); await K.until(c => c.last.t == 'home' && !row(c, s1)); ok(o.last.t == 'closed' && K.msgs.includes('deleted') && !row(K, s1), 'biten oyun başka cihazdan silindi, bağlı oyuncu listeye döndü')
  const s2 = await kur(); await o.ws.close(); await o.open(TV); await o.until(c => c.v); await list(K, TV); ok(row(K, s2)?.mine && row(K, s2).started && !row(K, s2).over, 'yarım oyun kuranın listesinde'); K.send({ t: 'del', id: s2 }); await o.until(c => c.last.t == 'closed'); await K.until(c => c.last.t == 'home' && !row(c, s2)); ok(o.last.t == 'closed' && !row(K, s2), 'yarım oyun silindi, oynayan takılmadı'); await o.open(TV, s2); await o.until(c => c.last); ok(o.last.t == 'closed', 'silinen oyuna sonradan gelen de listeye dönüyor')
  const s3 = await kur(); procs['127.0.0.3'].stdin.write(`izle ${s3} ${TV} 1234\n`); await sleep(1500); procs['127.0.0.2'].kill('SIGKILL'); const t1 = Date.now(); while (Date.now() - t1 < 30000 && !(await fetch(T3 + '/info').then(r => r.json())).rooms.some(r => r.id == s3)) await sleep(500)
  await list(K, T3); K.send({ t: 'del', id: s3 }); await K.until(c => c.last.t == 'home' && !row(c, s3)); await node('127.0.0.2', 'tahta'); await sleep(4000); const kalan = (await fetch(TV + '/info').then(r => r.json())).rooms; ok(!kalan.length, 'televizyon kapalıyken silinen oyun, televizyon açılınca geri gelmedi') }
fs.rmSync(T, { recursive: true, force: true }); bitir()
