// Kayıtlı masaya deneme eli yerleştirir: 6 çift + okey + tek taş ve atılacak siyah 4; sıra verilen koltukta, taş çekilmiş.
import fs from 'node:fs'
export const T = (s, c = 0) => ('rybk'.indexOf(s[0]) * 13 + +s.slice(1) - 1) * 2 + c, OKEY = T('r5'), AT = T('k4')
export function yerlestir(dir, at, rules = {}) {
  const f = `${dir}/masa-${fs.readFileSync(dir + '/acik.txt', 'utf8').trim()}.json`, m = JSON.parse(fs.readFileSync(f)), g = m.game, el = []
  for (const s of ['k6', 'k7', 'r7', 'y2', 'b1', 'k2']) el.push(T(s), T(s, 1)); el.push(T('b13'), OKEY, AT)
  const kalan = []; for (let i = 0; i < 106; i++) if (i != T('r4') && !el.includes(i)) kalan.push(i); kalan.sort((a, b) => a * 37 % 106 - b * 37 % 106)
  g.ind = T('r4') >> 1; g.hands = g.hands.map((_, i) => i == at ? el : kalan.splice(0, 14)); g.tossed = g.tossed.map(() => [kalan.pop()]); g.deck = kalan; g.cur = at; g.phase = 1; g.taken = g.drawn = g.shown = -1; g.undo = null; g.turns = g.turns.map(() => 1); g.vowed = g.vowed.map(() => false); g.rev += 100; g.over = false; g.winner = -1; g.by = [false, false, false]
  Object.assign(m.rules, rules); m.step = 'PLAY'; fs.writeFileSync(f, JSON.stringify(m))
}
