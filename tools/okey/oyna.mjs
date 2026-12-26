// Sanal televizyondaki Okey masasına dört sahte telefon: 101'de herkes önerilen hamleyi oynar, bir el biter.
const t0 = Date.now(), log = s => console.log(((Date.now() - t0) / 1000).toFixed(1), s)
const join = (name, dev) => new Promise((ok, no) => { const w = new WebSocket('ws://127.0.0.1:8810/ws'); w.onerror = () => no(Error('bağlanamadı')); w.onopen = () => { w.send(JSON.stringify({ t: 'hello', dev })); w.send(JSON.stringify({ t: 'join', name })); ok(w) } })
const L = [], send = (w, m) => w.send(JSON.stringify(m)); for (const [n, c] of [['Ayşe', 'a'], ['Can', 'b'], ['Ece', 'c'], ['Demir', 'd']]) L.push(await join(n, c.repeat(32))); let n = 0, went = false
send(L[0], { t: 'rules', v: { yuzbir: true } })
for (const w of L) w.onmessage = e => { const m = JSON.parse(e.data); if (m.t == 'err') log('uyarı ' + m.x); if (m.t != 'view') return
  if (m.step == 'LOBBY' && w == L[0] && !went && m.players.length == 4 && m.rules.yuzbir) { went = true; setTimeout(() => send(w, { t: 'start' }), 3000) }
  if ((m.step == 'ROUND' || m.step == 'OVER') && w == L[0]) { log('el bitti: ' + m.players.map(p => p.name + ' ' + p.last).join(', ')); process.exit(0) }
  if (m.step != 'PLAY' || m.paused || !m.my || !m.my.turn || !m.my.tip || w.rev === m.g.rev) return; w.rev = m.g.rev; log('hamle ' + ++n); setTimeout(() => send(w, { t: 'act', a: m.my.tip.a }), 350) }
setTimeout(() => { log('SÜRE DOLDU, hamle ' + n); process.exit(1) }, 200000)
