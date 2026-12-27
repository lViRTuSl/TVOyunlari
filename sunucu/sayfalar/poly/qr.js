// QR kod üretici: bayt kipi, M düzeyi, sürüm 1-10. Dışarıdan hiçbir şey yüklemez.
window.QR = (() => {
  const EC = [0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26], BL = [0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5]
  const TOT = [0, 26, 44, 70, 100, 134, 172, 196, 242, 292, 346]
  const AL = [0, [], [6, 18], [6, 22], [6, 26], [6, 30], [6, 34], [6, 22, 38], [6, 24, 42], [6, 26, 46], [6, 28, 50]]
  const mul = (x, y) => { let z = 0; for (let i = 7; i >= 0; i--) { z = (z << 1) ^ ((z >>> 7) * 0x11d); z ^= ((y >>> i) & 1) * x } return z }
  const gen = n => { const r = Array(n).fill(0); r[n - 1] = 1; let root = 1; for (let i = 0; i < n; i++) { for (let j = 0; j < n; j++) { r[j] = mul(r[j], root); if (j + 1 < n) r[j] ^= r[j + 1] } root = mul(root, 2) } return r }
  const rem = (d, g) => { const r = g.map(() => 0); for (const b of d) { const f = b ^ r.shift(); r.push(0); g.forEach((c, i) => r[i] ^= mul(c, f)) } return r }
  function words(bytes) {
    let v = 1; while (v <= 10 && bytes.length > TOT[v] - EC[v] * BL[v] - (v < 10 ? 2 : 3)) v++
    if (v > 10) throw Error('QR uzun')
    const cap = TOT[v] - EC[v] * BL[v], bits = []; const put = (x, n) => { for (let i = n - 1; i >= 0; i--) bits.push((x >>> i) & 1) }
    put(4, 4); put(bytes.length, v < 10 ? 8 : 16); bytes.forEach(b => put(b, 8)); put(0, Math.min(4, cap * 8 - bits.length)); while (bits.length % 8) bits.push(0)
    const d = []; for (let i = 0; i < bits.length; i += 8) d.push(parseInt(bits.slice(i, i + 8).join(''), 2)); for (let p = 0xec; d.length < cap; p ^= 0xec ^ 0x11) d.push(p)
    const n = BL[v], g = gen(EC[v]), short = Math.floor(cap / n), longs = cap % n, bl = []; let k = 0
    for (let i = 0; i < n; i++) { const x = d.slice(k, k += short + (i >= n - longs ? 1 : 0)); bl.push([x, rem(x, g)]) }
    const out = []; for (let i = 0; i <= short; i++) bl.forEach(b => i < b[0].length && out.push(b[0][i])); for (let i = 0; i < EC[v]; i++) bl.forEach(b => out.push(b[1][i]))
    return [v, out]
  }
  function make(text) {
    const [v, data] = words(Array.from(new TextEncoder().encode(text))), n = 17 + 4 * v
    const m = Array.from({ length: n }, () => Array(n).fill(false)), f = Array.from({ length: n }, () => Array(n).fill(false))
    const set = (x, y, b) => { m[y][x] = b; f[y][x] = true }
    for (let i = 0; i < n; i++) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
    const finder = (cx, cy) => { for (let y = -4; y <= 4; y++) for (let x = -4; x <= 4; x++) { const d = Math.max(Math.abs(x), Math.abs(y)), X = cx + x, Y = cy + y; if (X >= 0 && X < n && Y >= 0 && Y < n) set(X, Y, d != 2 && d != 4) } }
    finder(3, 3); finder(n - 4, 3); finder(3, n - 4)
    const a = AL[v]; a.forEach((x, i) => a.forEach((y, j) => { if ((i == 0 && j == 0) || (i == 0 && j == a.length - 1) || (i == a.length - 1 && j == 0)) return; for (let q = -2; q <= 2; q++) for (let p = -2; p <= 2; p++) set(x + p, y + q, Math.max(Math.abs(p), Math.abs(q)) != 1) }))
    const format = mask => { const d = mask; let r = d; for (let i = 0; i < 10; i++) r = (r << 1) ^ ((r >>> 9) * 0x537); const b = ((d << 10) | r) ^ 0x5412, bit = i => ((b >>> i) & 1) != 0
      for (let i = 0; i <= 5; i++) set(8, i, bit(i)); set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8)); for (let i = 9; i < 15; i++) set(14 - i, 8, bit(i))
      for (let i = 0; i < 8; i++) set(n - 1 - i, 8, bit(i)); for (let i = 8; i < 15; i++) set(8, n - 15 + i, bit(i)); set(8, n - 8, true) }
    format(0)
    if (v >= 7) { let r = v; for (let i = 0; i < 12; i++) r = (r << 1) ^ ((r >>> 11) * 0x1f25); const b = (v << 12) | r; for (let i = 0; i < 18; i++) { const x = n - 11 + i % 3, y = Math.floor(i / 3), on = ((b >>> i) & 1) != 0; set(x, y, on); set(y, x, on) } }
    let i = 0; for (let r = n - 1; r >= 1; r -= 2) { if (r == 6) r = 5; for (let t = 0; t < n; t++) for (let j = 0; j < 2; j++) { const x = r - j, up = ((r + 1) & 2) == 0, y = up ? n - 1 - t : t; if (!f[y][x] && i < data.length * 8) { m[y][x] = ((data[i >>> 3] >>> (7 - (i & 7))) & 1) != 0; i++ } } }
    const M = [(x, y) => (x + y) % 2, (x, y) => y % 2, (x) => x % 3, (x, y) => (x + y) % 3, (x, y) => (Math.floor(x / 3) + Math.floor(y / 2)) % 2, (x, y) => x * y % 2 + x * y % 3, (x, y) => (x * y % 2 + x * y % 3) % 2, (x, y) => ((x + y) % 2 + x * y % 3) % 2]
    const flip = k => { for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) if (!f[y][x] && M[k](x, y) == 0) m[y][x] = !m[y][x] }
    const score = () => { let s = 0, dark = 0; for (const T of [0, 1]) for (let y = 0; y < n; y++) { let run = 0, last = null; for (let x = 0; x < n; x++) { const c = T ? m[x][y] : m[y][x]; if (!T && c) dark++; if (c === last) { run++; if (run == 5) s += 3; else if (run > 5) s++ } else { run = 1; last = c } } }
      for (let y = 0; y < n - 1; y++) for (let x = 0; x < n - 1; x++) if (m[y][x] == m[y][x + 1] && m[y][x] == m[y + 1][x] && m[y][x] == m[y + 1][x + 1]) s += 3; return s + Math.floor(Math.abs(dark * 20 - n * n * 10) / (n * n)) * 10 }
    let best = 0, bs = 1e9; for (let k = 0; k < 8; k++) { flip(k); format(k); const s = score(); if (s < bs) { bs = s; best = k } flip(k) } flip(best); format(best)
    return m
  }
  function svg(text) { const m = make(text), n = m.length; let p = ''; m.forEach((r, y) => r.forEach((c, x) => { if (c) p += `M${x + 3},${y + 3}h1v1h-1z` })); return `<svg class="qr" viewBox="0 0 ${n + 6} ${n + 6}" shape-rendering="crispEdges"><rect width="100%" height="100%" rx="1.5" fill="#fff"/><path d="${p}" fill="#10202E"/></svg>` }
  return { make, svg }
})()
