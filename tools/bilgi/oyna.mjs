// İki sahte telefon: katılır, başlatır, 10 soruya cevap verir. Soru metnini yazmaz.
const t0 = Date.now(), log = s => console.log(((Date.now() - t0) / 1000).toFixed(1), s)
const join = (name, dev) => new Promise((ok, no) => { const w = new WebSocket('ws://127.0.0.1:8790/ws'); w.onerror = () => no(Error('bağlanamadı')); w.onopen = () => { w.send(JSON.stringify({ t: 'hello', dev })); w.send(JSON.stringify({ t: 'join', name })); ok(w) } })
const a = await join('Ayşe', 'a'.repeat(32)), b = await join('Can', 'b'.repeat(32)); let last = '', n = 0
const send = (w, m) => w.send(JSON.stringify(m)); send(a, { t: 'set', total: 10 })
const tick = setInterval(() => { if (last == '') send(a, { t: 'start' }) }, 700)
b.onmessage = e => { const m = JSON.parse(e.data); if (m.t == 'view' && m.step == 'ASK' && m.mine < 0) setTimeout(() => send(b, { t: 'pick', no: m.no, c: 1 }), 3500) }
a.onmessage = e => { const m = JSON.parse(e.data); if (m.t != 'view') return; const k = m.step + m.no; if (k == last || m.step == 'LOBBY') return; last = k
  if (m.step == 'ASK') { log('soru ' + m.no); setTimeout(() => send(a, { t: 'pick', no: m.no, c: 0 }), 2500) }
  if (m.step == 'SHOW') { log('cevap ' + m.no); setTimeout(() => send(a, { t: 'next' }), 2500) }
  if (m.step == 'OVER') { log('bitti ' + m.players.map(p => p.name + ' ' + p.score + ' ' + p.right).join(', ') + ' paket ' + m.counts.reduce((x, y) => x + y)); clearInterval(tick); process.exit(0) } }
setTimeout(() => { log('SÜRE DOLDU ' + last); process.exit(1) }, 200000)
