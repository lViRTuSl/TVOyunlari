// Kapının kısa denemesi, tarayıcısız ve internetsiz: node tools/online/kapi.mjs <java komutu…>. Her oyunda kur, bot ekle, katıl, onayla, reddet, dön, şifre, kodla bul.
import { spawn } from 'node:child_process'; import fs from 'node:fs'; import net from 'node:net'; import os from 'node:os'
const cmd = process.argv.slice(2), sleep = ms => new Promise(r => setTimeout(r, ms)); let fail = 0; const ok = (c, m) => { if (!c) fail++; console.log((c ? 'TAMAM ' : 'HATA  ') + m) }
const kid = spawn(cmd[0], [...cmd.slice(1), 'MasaKt', '-', fs.mkdtempSync('/tmp/kapi-'), Object.values(os.networkInterfaces()).flat().find(x => x.family == 'IPv4' && !x.internal).address], { stdio: ['pipe', 'pipe', 'ignore'] }); let txt = ''; kid.stdout.on('data', d => txt += d)
setTimeout(() => { console.log('HATA süre doldu'); kid.kill('SIGKILL'); process.exit(1) }, 60000).unref()
for (let i = 0; i < 100 && !/hazir/.test(txt); i++) await sleep(100)
const lan = /hazir (\S+)/.exec(txt)[1], code = Object.fromEntries([...txt.matchAll(/(\w+)=(\d{6})/g)].map(m => [m[1], m[2]])), dev = c => c.repeat(32)
// Ağdaki başka cihaz gibi görünmek için bağlantı ev adresinden çıkar
const far = {}; for (const p of [8800, 8810, 8830, 8790, 8820, 8770]) net.createServer(c => { const o = net.connect({ host: lan, port: p, localAddress: lan }); c.pipe(o); o.pipe(c); c.on('error', () => o.destroy()); o.on('error', () => c.destroy()) }).listen(0, '127.0.0.1', function () { far[p] = this.address().port })
const open = (host, port) => new Promise((ok, no) => { const w = new WebSocket(`ws://127.0.0.1:${host == lan ? far[port] : port}/ws`), l = []; w.onmessage = e => { const m = JSON.parse(e.data); if (m.t != 'p') l.push(m) }; w.onerror = no; w.onopen = () => ok({ l, send: m => w.send(JSON.stringify(m)), close: () => w.close(), last: t => l.filter(m => m.t == t).pop(), wait: async f => { for (let i = 0; i < 60; i++) { const m = l.filter(f).pop(); if (m) return m; await sleep(50) } return null } }) })
for (const [g, port] of [['uno', 8800], ['okey', 8810], ['scrub', 8830], ['bilgi', 8790], ['tabu', 8820], ['poly', 8770]]) {
  const h = await open('127.0.0.1', port); let s = ''
  if (g == 'poly') { h.send({ t: 'home', dev: dev('a') }); await h.wait(m => m.t == 'home'); h.send({ t: 'create', name: 'x', rules: {}, bots: 0, dev: dev('a') }); s = (await h.wait(m => m.t == 'opened')).s }
  const hi = (x, o) => x.send({ t: 'hello', s, role: o.board ? 'board' : 'play', ...o }), P = m => m && (m.players || m.seats), names = m => P(m).filter(p => !p.bot).map(p => p.name)
  if (g == 'tabu') { hi(h, { board: true, dev: dev('a') }) } else { hi(h, { host: true, dev: dev('a') }); ok(await h.wait(m => m.t == 'who'), g + ' kuran adını yazar'); h.send({ t: 'join', name: 'Kuran', av: 3 }) }
  const v = await h.wait(m => m.t == 'view'); ok(v && (g == 'tabu' || P(v)[0].av == 3), g + ' kuranın yeri ve avatarı'); ok((await h.wait(m => m.t == 'online' && m.boss && m.code))?.code == code[g], g + ' kod kuranda')
  if (g != 'tabu') { h.send({ t: 'bots', n: 2 }); const b = await h.wait(m => m.t == 'view' && (g == 'poly' ? P(m).filter(p => p.bot).length == 2 : m.bots == 2)); ok(b, g + ' iki bilgisayar'); h.send({ t: 'bots', n: 0 }); await sleep(100) }
  const a = await open(lan, port); hi(a, { dev: dev('b') }); await a.wait(m => m.t == 'who'); a.send({ t: 'join', name: 'Ahmet', av: 5 }); ok(await a.wait(m => m.t == 'wait') && !a.last('view'), g + ' yeni gelen kapıda bekler')
  let k = await h.wait(m => m.t == 'knock' && m.l.length); ok(k?.l[0].name == 'Ahmet' && k.l[0].av == 5, g + ' kurana sorulur'); h.send({ t: 'let', id: k.l[0].id, ok: true }); ok(await a.wait(m => m.t == 'view'), g + ' alınca girer')
  a.close(); await sleep(150); const a2 = await open(lan, port); hi(a2, { dev: dev('b') }); ok(await a2.wait(m => m.t == 'view'), g + ' dönünce yeniden sorulmaz')
  h.l.length = 0; const c = await open(lan, port); hi(c, { dev: dev('c') }); await c.wait(m => m.t == 'who'); c.send({ t: 'join', name: 'Yabancı', av: -1 }); k = await h.wait(m => m.t == 'knock' && m.l.length); h.send({ t: 'let', id: k.l[0].id, ok: false }); ok(await c.wait(m => m.t == 'no') && !c.last('view'), g + ' reddedilen giremez')
  c.send({ t: 'start' }); c.send({ t: 'lock', v: '9999' }); if (g != 'tabu') a2.send({ t: 'lock', v: '9999' }); h.send({ t: 'lock', v: '1234' }); await sleep(100); ok(h.last('online').lock == '1234' && (g == 'tabu' || a2.last('online').lock === true), g + ' şifreyi yalnız kuran koyar')
  const d = await open(lan, port); hi(d, { dev: dev('d') }); ok(await d.wait(m => m.t == 'pin'), g + ' şifre sorulur'); hi(d, { dev: dev('d'), pin: '1111', lock: '1111' }); ok(await d.wait(m => m.t == 'pin' && m.bad), g + ' yanlış şifre'); hi(d, { dev: dev('d'), pin: '1234', lock: '1234' }); ok(await d.wait(m => m.t == 'who'), g + ' doğru şifre'); h.send({ t: 'lock', v: '' })
  const t = await open(lan, port); hi(t, { dev: dev('e'), board: true }); h.l.length = 0; k = await h.wait(m => m.t == 'knock' && m.l.some(x => x.board)) || { l: [{}] }; h.send({ t: 'let', id: (k.l.find(x => x.board) || {}).id, ok: true }); ok(await t.wait(m => m.t == 'view'), g + ' ikinci televizyon onayla görür')
  ok(names(h.last('view')).includes('Ahmet') && !names(h.last('view')).includes('Yabancı'), g + ' masada: ' + names(h.last('view')))
  txt = ''; kid.stdin.write(`bul ${code[g]}\n`); for (let i = 0; i < 40 && !/bulundu/.test(txt); i++) await sleep(50); ok(txt.includes(`${g}|http://${lan}:${port}/`), g + ' ağda koduyla bulunur')
  for (const x of [a2, c, d, t]) x.close()
}
kid.kill('SIGKILL'); console.log(fail ? fail + ' HATA' : 'HEPSİ TAMAM'); process.exit(fail ? 1 : 0)
