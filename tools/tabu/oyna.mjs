// Sanal televizyondaki TabuTV masasına dört sahte telefon: Hızlı türde herkes bir kez anlatır.
const t0 = Date.now(), log = s => console.log(((Date.now() - t0) / 1000).toFixed(1), s)
const join = (name, dev) => new Promise((ok, no) => { const w = new WebSocket('ws://127.0.0.1:8820/ws'); w.onerror = () => no(Error('bağlanamadı')); w.onopen = () => { w.send(JSON.stringify({ t: 'hello', dev })); w.send(JSON.stringify({ t: 'join', name })); ok(w) } })
const L = []; for (const [n, c] of [['Ayşe', 'a'], ['Can', 'b'], ['Ece', 'c'], ['Demir', 'd']]) L.push(await join(n, c.repeat(32))); let n = 0, went = false, turns = 0; const send = (w, m) => w.send(JSON.stringify(m))
send(L[0], { t: 'rules', v: { mode: 1 } }); send(L[0], { t: 'rules', v: { goal: 1 } })
for (const w of L) w.onmessage = e => { const m = JSON.parse(e.data); if (m.t != 'view') return
  if (m.step == 'LOBBY' && w == L[0] && !went && m.players.length == 4) { went = true; log('kurulumda kart sayisi ' + m.cards); setTimeout(() => send(w, { t: 'start' }), 4000) }
  if (m.step == 'OVER' && w == L[0]) { log('bitti ' + m.sides.map(s => s.name + ' ' + s.score).join(', ')); process.exit(0) }
  if (m.step == 'SUM' && w == L[0] && w.s != turns) { w.s = turns; setTimeout(() => send(w, { t: 'next' }), 3000) }
  if (m.role != 'tell') return; if (m.step == 'READY' && w.r != m.round + '.' + m.cur) { w.r = m.round + '.' + m.cur; w.no = 0; turns++; setTimeout(() => send(w, { t: 'ready' }), 1500) }
  if (m.step == 'PLAY' && m.card && w.no != m.no) { w.no = m.no; log('kart ' + ++n); if (n == 14) return send(L[0], { t: 'finish' }); setTimeout(() => send(w, { t: n % 5 ? 'yes' : 'oops', no: m.no }), 2600) } }
setTimeout(() => { log('SÜRE DOLDU, kart ' + n); process.exit(1) }, 240000)
