// Sanal televizyondaki scrubTV masasına iki sahte telefon: önerilen hamleleri oynar, kısa oyun ve mini test biter. oyna.mjs <tr|en>
const t0 = Date.now(), log = s => console.log(((Date.now() - t0) / 1000).toFixed(1), s), P = process.argv[2] == 'en' ? 8840 : 8830
const send = (w, m) => w.send(JSON.stringify(m)), join = (name, dev) => new Promise((ok, no) => { const w = new WebSocket(`ws://127.0.0.1:${P}/ws`); w.onerror = () => no(Error('bağlanamadı')); w.onopen = () => { send(w, { t: 'hello', dev }); send(w, { t: 'join', name }); ok(w) } })
const L = [await join('Ayşe', 'a'.repeat(32)), await join('Can', 'b'.repeat(32))]; let n = 0, went = false; send(L[0], { t: 'rules', v: { help: true, limit: 0, length: 2, size: 3, minitest: true, joke: true } })
for (const w of L) w.onmessage = e => { const m = JSON.parse(e.data); if (m.t == 'err') { log('uyarı ' + m.x); if (/yok|bilmiyor/.test(m.x)) send(w, { t: 'act', a: w.swap ? { t: 'swap', l: w.hand.slice(0, 4) } : { t: 'pass' } }) } if (m.t != 'view') return
  if (m.step == 'LOBBY' && w == L[0] && !went && m.players.length == 2 && m.rules.length == 2) { went = true; setTimeout(() => send(w, { t: 'start' }), 3000) }
  if (m.step == 'QUIZ' && m.exam && m.exam.q && w.i !== m.exam.i) { w.i = m.exam.i; if (!w.i && w == L[0]) log('mini test'); setTimeout(() => send(w, { t: 'ans', i: w.i, v: 1 }), 700) }
  if (m.step == 'OVER' && w == L[0]) { log('oyun bitti: ' + m.g.seats.map(p => p.name + ' ' + p.score).join(', ')); setTimeout(() => process.exit(0), 300) }
  if (m.step != 'PLAY' || m.paused || !m.turn) return; w.hand = m.hand; w.swap = m.swap; const k = m.g.rev + '/' + (m.tip ? m.tip.step : 0); if (w.k === k) return; w.k = k
  if (m.tip && m.tip.step > 2) { log('hamle ' + ++n + ' ' + m.tip.w); setTimeout(() => send(w, { t: 'act', a: { t: 'play', p: m.tip.p } }), 900) } else if (m.tip) send(w, { t: 'act', a: { t: 'hint' } }) }
setTimeout(() => { log('SÜRE DOLDU, hamle ' + n); process.exit(1) }, 200000)
