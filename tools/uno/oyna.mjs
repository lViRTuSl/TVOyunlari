// Sanal televizyondaki masaya iki sahte telefon: katılır, Acımasız türünde tek el oynar.
const t0 = Date.now(), log = s => console.log(((Date.now() - t0) / 1000).toFixed(1), s)
const join = (name, dev) => new Promise((ok, no) => { const w = new WebSocket('ws://127.0.0.1:8800/ws'); w.onerror = () => no(Error('bağlanamadı')); w.onopen = () => { w.send(JSON.stringify({ t: 'hello', dev })); w.send(JSON.stringify({ t: 'join', name })); ok(w) } })
const L = [await join('Ayşe', 'a'.repeat(32)), await join('Can', 'b'.repeat(32)), await join('Ece', 'c'.repeat(32))]; let n = 0, went = false; const send = (w, m) => w.send(JSON.stringify(m))
send(L[0], { t: 'rules', v: { mode: 1 } }); send(L[0], { t: 'rules', v: { goal: false } })
for (const w of L) w.onmessage = e => { const m = JSON.parse(e.data); if (m.t != 'view') return; if (m.step == 'LOBBY' && w == L[0] && !went && m.players.length == 3) { went = true; log('basladi'); setTimeout(() => send(w, { t: 'start' }), 2000) }
  if (m.step == 'OVER' && w == L[0]) { log('bitti ' + m.players.map(p => p.name + ' ' + p.wins).join(', ')); process.exit(0) }
  if (m.step != 'PLAY' || !m.my || !m.my.wait || w.rev == m.g.rev) return; w.rev = m.g.rev; if (++n % 10 == 0) log('hamle ' + n)
  const a = x => setTimeout(() => send(w, { t: 'act', a: x }), 1600), o = m.hand.find(c => c.can), who = m.players.find(p => p.id != m.me && !p.out)
  if (m.my.ask) a({ t: 'color', c: 2 }); else if (o) { if (m.hand.length == 2) send(w, { t: 'act', a: { t: 'call' } }); a({ t: 'play', card: o.id, c: 1, who: who && who.id }) } else a({ t: m.my.take ? 'take' : m.my.pass ? 'pass' : 'draw' }) }
setTimeout(() => { log('SÜRE DOLDU, hamle ' + n); process.exit(n > 20 ? 0 : 1) }, 150000)
