// Üretilmiş dosya: poly/qr.js'in eski tarayıcı dili
if (!Array.from) Array.from = function (a, f) { var r = [], n = a.length >>> 0; for (var i = 0; i < n; i++) r.push(f ? f(a[i], i) : a[i]); return r }
if (!Array.prototype.fill) Array.prototype.fill = function (v) { for (var i = 0; i < this.length; i++) this[i] = v; return this }
if (!window.TextEncoder) window.TextEncoder = function () { this.encode = function (t) { return unescape(encodeURIComponent(t)).split('').map(function (c) { return c.charCodeAt(0) }) } }
var __values = (this && this.__values) || function(o) {
    var s = typeof Symbol === "function" && Symbol.iterator, m = s && o[s], i = 0;
    if (m) return m.call(o);
    if (o && typeof o.length === "number") return {
        next: function () {
            if (o && i >= o.length) o = void 0;
            return { value: o && o[i++], done: !o };
        }
    };
    throw new TypeError(s ? "Object is not iterable." : "Symbol.iterator is not defined.");
};
var __read = (this && this.__read) || function (o, n) {
    var m = typeof Symbol === "function" && o[Symbol.iterator];
    if (!m) return o;
    var i = m.call(o), r, ar = [], e;
    try {
        while ((n === void 0 || n-- > 0) && !(r = i.next()).done) ar.push(r.value);
    }
    catch (error) { e = { error: error }; }
    finally {
        try {
            if (r && !r.done && (m = i["return"])) m.call(i);
        }
        finally { if (e) throw e.error; }
    }
    return ar;
};
window.QR = (function () {
    var EC = [0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26], BL = [0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5];
    var TOT = [0, 26, 44, 70, 100, 134, 172, 196, 242, 292, 346];
    var AL = [0, [], [6, 18], [6, 22], [6, 26], [6, 30], [6, 34], [6, 22, 38], [6, 24, 42], [6, 26, 46], [6, 28, 50]];
    var mul = function (x, y) { var z = 0; for (var i = 7; i >= 0; i--) {
        z = (z << 1) ^ ((z >>> 7) * 0x11d);
        z ^= ((y >>> i) & 1) * x;
    } return z; };
    var gen = function (n) { var r = Array(n).fill(0); r[n - 1] = 1; var root = 1; for (var i = 0; i < n; i++) {
        for (var j = 0; j < n; j++) {
            r[j] = mul(r[j], root);
            if (j + 1 < n)
                r[j] ^= r[j + 1];
        }
        root = mul(root, 2);
    } return r; };
    var rem = function (d, g) {
        var e_1, _a;
        var r = g.map(function () { return 0; });
        var _loop_1 = function (b) {
            var f = b ^ r.shift();
            r.push(0);
            g.forEach(function (c, i) { return r[i] ^= mul(c, f); });
        };
        try {
            for (var d_1 = __values(d), d_1_1 = d_1.next(); !d_1_1.done; d_1_1 = d_1.next()) {
                var b = d_1_1.value;
                _loop_1(b);
            }
        }
        catch (e_1_1) { e_1 = { error: e_1_1 }; }
        finally {
            try {
                if (d_1_1 && !d_1_1.done && (_a = d_1.return)) _a.call(d_1);
            }
            finally { if (e_1) throw e_1.error; }
        }
        return r;
    };
    function words(bytes) {
        var v = 1;
        while (v <= 10 && bytes.length > TOT[v] - EC[v] * BL[v] - (v < 10 ? 2 : 3))
            v++;
        if (v > 10)
            throw Error('QR uzun');
        var cap = TOT[v] - EC[v] * BL[v], bits = [];
        var put = function (x, n) { for (var i = n - 1; i >= 0; i--)
            bits.push((x >>> i) & 1); };
        put(4, 4);
        put(bytes.length, v < 10 ? 8 : 16);
        bytes.forEach(function (b) { return put(b, 8); });
        put(0, Math.min(4, cap * 8 - bits.length));
        while (bits.length % 8)
            bits.push(0);
        var d = [];
        for (var i = 0; i < bits.length; i += 8)
            d.push(parseInt(bits.slice(i, i + 8).join(''), 2));
        for (var p = 0xec; d.length < cap; p ^= 0xec ^ 0x11)
            d.push(p);
        var n = BL[v], g = gen(EC[v]), short = Math.floor(cap / n), longs = cap % n, bl = [];
        var k = 0;
        for (var i = 0; i < n; i++) {
            var x = d.slice(k, k += short + (i >= n - longs ? 1 : 0));
            bl.push([x, rem(x, g)]);
        }
        var out = [];
        var _loop_2 = function (i) {
            bl.forEach(function (b) { return i < b[0].length && out.push(b[0][i]); });
        };
        for (var i = 0; i <= short; i++) {
            _loop_2(i);
        }
        var _loop_3 = function (i) {
            bl.forEach(function (b) { return out.push(b[1][i]); });
        };
        for (var i = 0; i < EC[v]; i++) {
            _loop_3(i);
        }
        return [v, out];
    }
    function make(text) {
        var _a = __read(words(Array.from(new TextEncoder().encode(text))), 2), v = _a[0], data = _a[1], n = 17 + 4 * v;
        var m = Array.from({ length: n }, function () { return Array(n).fill(false); }), f = Array.from({ length: n }, function () { return Array(n).fill(false); });
        var set = function (x, y, b) { m[y][x] = b; f[y][x] = true; };
        for (var i_1 = 0; i_1 < n; i_1++) {
            set(6, i_1, i_1 % 2 == 0);
            set(i_1, 6, i_1 % 2 == 0);
        }
        var finder = function (cx, cy) { for (var y = -4; y <= 4; y++)
            for (var x = -4; x <= 4; x++) {
                var d = Math.max(Math.abs(x), Math.abs(y)), X = cx + x, Y = cy + y;
                if (X >= 0 && X < n && Y >= 0 && Y < n)
                    set(X, Y, d != 2 && d != 4);
            } };
        finder(3, 3);
        finder(n - 4, 3);
        finder(3, n - 4);
        var a = AL[v];
        a.forEach(function (x, i) { return a.forEach(function (y, j) { if ((i == 0 && j == 0) || (i == 0 && j == a.length - 1) || (i == a.length - 1 && j == 0))
            return; for (var q = -2; q <= 2; q++)
            for (var p = -2; p <= 2; p++)
                set(x + p, y + q, Math.max(Math.abs(p), Math.abs(q)) != 1); }); });
        var format = function (mask) {
            var d = mask;
            var r = d;
            for (var i_2 = 0; i_2 < 10; i_2++)
                r = (r << 1) ^ ((r >>> 9) * 0x537);
            var b = ((d << 10) | r) ^ 0x5412, bit = function (i) { return ((b >>> i) & 1) != 0; };
            for (var i_3 = 0; i_3 <= 5; i_3++)
                set(8, i_3, bit(i_3));
            set(8, 7, bit(6));
            set(8, 8, bit(7));
            set(7, 8, bit(8));
            for (var i_4 = 9; i_4 < 15; i_4++)
                set(14 - i_4, 8, bit(i_4));
            for (var i_5 = 0; i_5 < 8; i_5++)
                set(n - 1 - i_5, 8, bit(i_5));
            for (var i_6 = 8; i_6 < 15; i_6++)
                set(8, n - 15 + i_6, bit(i_6));
            set(8, n - 8, true);
        };
        format(0);
        if (v >= 7) {
            var r = v;
            for (var i_7 = 0; i_7 < 12; i_7++)
                r = (r << 1) ^ ((r >>> 11) * 0x1f25);
            var b = (v << 12) | r;
            for (var i_8 = 0; i_8 < 18; i_8++) {
                var x = n - 11 + i_8 % 3, y = Math.floor(i_8 / 3), on = ((b >>> i_8) & 1) != 0;
                set(x, y, on);
                set(y, x, on);
            }
        }
        var i = 0;
        for (var r = n - 1; r >= 1; r -= 2) {
            if (r == 6)
                r = 5;
            for (var t = 0; t < n; t++)
                for (var j = 0; j < 2; j++) {
                    var x = r - j, up = ((r + 1) & 2) == 0, y = up ? n - 1 - t : t;
                    if (!f[y][x] && i < data.length * 8) {
                        m[y][x] = ((data[i >>> 3] >>> (7 - (i & 7))) & 1) != 0;
                        i++;
                    }
                }
        }
        var M = [function (x, y) { return (x + y) % 2; }, function (x, y) { return y % 2; }, function (x) { return x % 3; }, function (x, y) { return (x + y) % 3; }, function (x, y) { return (Math.floor(x / 3) + Math.floor(y / 2)) % 2; }, function (x, y) { return x * y % 2 + x * y % 3; }, function (x, y) { return (x * y % 2 + x * y % 3) % 2; }, function (x, y) { return ((x + y) % 2 + x * y % 3) % 2; }];
        var flip = function (k) { for (var y = 0; y < n; y++)
            for (var x = 0; x < n; x++)
                if (!f[y][x] && M[k](x, y) == 0)
                    m[y][x] = !m[y][x]; };
        var score = function () {
            var e_2, _a;
            var s = 0, dark = 0;
            try {
                for (var _b = __values([0, 1]), _c = _b.next(); !_c.done; _c = _b.next()) {
                    var T = _c.value;
                    for (var y = 0; y < n; y++) {
                        var run = 0, last = null;
                        for (var x = 0; x < n; x++) {
                            var c = T ? m[x][y] : m[y][x];
                            if (!T && c)
                                dark++;
                            if (c === last) {
                                run++;
                                if (run == 5)
                                    s += 3;
                                else if (run > 5)
                                    s++;
                            }
                            else {
                                run = 1;
                                last = c;
                            }
                        }
                    }
                }
            }
            catch (e_2_1) { e_2 = { error: e_2_1 }; }
            finally {
                try {
                    if (_c && !_c.done && (_a = _b.return)) _a.call(_b);
                }
                finally { if (e_2) throw e_2.error; }
            }
            for (var y = 0; y < n - 1; y++)
                for (var x = 0; x < n - 1; x++)
                    if (m[y][x] == m[y][x + 1] && m[y][x] == m[y + 1][x] && m[y][x] == m[y + 1][x + 1])
                        s += 3;
            return s + Math.floor(Math.abs(dark * 20 - n * n * 10) / (n * n)) * 10;
        };
        var best = 0, bs = 1e9;
        for (var k = 0; k < 8; k++) {
            flip(k);
            format(k);
            var s = score();
            if (s < bs) {
                bs = s;
                best = k;
            }
            flip(k);
        }
        flip(best);
        format(best);
        return m;
    }
    function svg(text) { var m = make(text), n = m.length; var p = ''; m.forEach(function (r, y) { return r.forEach(function (c, x) { if (c)
        p += "M".concat(x + 3, ",").concat(y + 3, "h1v1h-1z"); }); }); return "<svg class=\"qr\" viewBox=\"0 0 ".concat(n + 6, " ").concat(n + 6, "\" shape-rendering=\"crispEdges\"><rect width=\"100%\" height=\"100%\" rx=\"1.5\" fill=\"#fff\"/><path d=\"").concat(p, "\" fill=\"#10202E\"/></svg>"); }
    return { make: make, svg: svg };
})();
