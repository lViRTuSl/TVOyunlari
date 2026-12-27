// Üretilmiş dosya, elle değiştirme: tools/poly/eski.mjs
// Eski tarayıcıda olmayan işlevler
(function () {
  function def(o, n, f) { if (o && !o[n]) Object.defineProperty(o, n, { value: f, configurable: true, writable: true }) }
  var A = Array.prototype, S = String.prototype, E = Element.prototype
  def(Object, 'assign', function (t) { for (var i = 1; i < arguments.length; i++) { var s = arguments[i]; if (s) for (var k in s) if (Object.prototype.hasOwnProperty.call(s, k)) t[k] = s[k] } return t })
  def(Array, 'from', function (x, f) { var r = []; if (x && typeof x.forEach == 'function' && x.length === undefined) x.forEach(function (v) { r.push(v) }); else for (var i = 0; i < (x.length || 0); i++) r.push(x[i]); return f ? r.map(function (v, i) { return f(v, i) }) : r })
  def(A, 'find', function (f) { for (var i = 0; i < this.length; i++) if (f(this[i], i, this)) return this[i] })
  def(A, 'findIndex', function (f) { for (var i = 0; i < this.length; i++) if (f(this[i], i, this)) return i; return -1 })
  def(A, 'fill', function (v) { for (var i = 0; i < this.length; i++) this[i] = v; return this })
  def(A, 'includes', function (v) { return this.indexOf(v) >= 0 })
  def(S, 'includes', function (v) { return this.indexOf(v) >= 0 })
  def(S, 'startsWith', function (v) { return this.slice(0, v.length) == v })
  def(S, 'endsWith', function (v) { return v == '' || this.slice(-v.length) == v })
  def(S, 'repeat', function (n) { var r = ''; while (n-- > 0) r += this; return r })
  def(S, 'padStart', function (n, c) { var s = String(this); while (s.length < n) s = (c || ' ') + s; return s })
  def(Math, 'sign', function (x) { return x > 0 ? 1 : x < 0 ? -1 : 0 })
  def(E, 'matches', E.webkitMatchesSelector || E.msMatchesSelector)
  def(E, 'closest', function (q) { var e = this; while (e && e.nodeType == 1) { if (e.matches(q)) return e; e = e.parentNode } return null })
  def(E, 'append', function () { for (var i = 0; i < arguments.length; i++) this.appendChild(typeof arguments[i] == 'string' ? document.createTextNode(arguments[i]) : arguments[i]) })
  def(NodeList.prototype, 'forEach', A.forEach)
  if (!window.URLSearchParams) window.URLSearchParams = function (q) { var m = {}; String(q || '').replace(/^\?/, '').split('&').forEach(function (p) { var i = p.indexOf('='); if (p) m[decodeURIComponent(i < 0 ? p : p.slice(0, i))] = i < 0 ? '' : decodeURIComponent(p.slice(i + 1).replace(/\+/g, ' ')) }); this.get = function (k) { return k in m ? m[k] : null } }
  if (!window.Set) window.Set = function (l) { var a = []; (l || []).forEach(function (x) { if (a.indexOf(x) < 0) a.push(x) }); this.has = function (x) { return a.indexOf(x) >= 0 }; this.add = function (x) { if (!this.has(x)) a.push(x); this.size = a.length; return this }; this.forEach = function (f) { a.forEach(f) }; this.size = a.length }
  if (!window.TextEncoder) window.TextEncoder = function () { this.encode = function (s) { return unescape(encodeURIComponent(s)).split('').map(function (c) { return c.charCodeAt(0) }) } }
  if (!window.AbortController) window.AbortController = function () { this.signal = undefined; this.abort = function () { } }
  if (!window.fetch) window.fetch = function (u) { return new Promise(function (ok, no) { var x = new XMLHttpRequest(); x.open('GET', u); x.timeout = 4000; x.onload = function () { ok({ ok: x.status < 400, status: x.status, json: function () { return Promise.resolve(JSON.parse(x.responseText)) }, text: function () { return Promise.resolve(x.responseText) } }) }; x.onerror = x.ontimeout = no; x.send() }) }
  if (window.KeyboardEvent && !('key' in KeyboardEvent.prototype)) Object.defineProperty(KeyboardEvent.prototype, 'key', { get: function () { var c = this.keyCode; return { 13: 'Enter', 37: 'ArrowLeft', 38: 'ArrowUp', 39: 'ArrowRight', 40: 'ArrowDown', 27: 'Escape', 8: 'Backspace', 32: ' ', 9: 'Tab' }[c] || (c >= 48 && c <= 57 ? String(c - 48) : c >= 96 && c <= 105 ? String(c - 96) : String.fromCharCode(c).toLowerCase()) } })

  // CSS değişkeni bilmeyen tarayıcı (Chrome 49 öncesi): biçim dosyası değerleri yerine konmuş olarak yazılır, kareye özel renkler tek tek verilir
  var force = false; try { force = localStorage.getItem('mp.eski') == '1' } catch (x) { }
  if (!force && window.CSS && CSS.supports && CSS.supports('(--a:0)')) return
  var T = {}, dyn = {}, text = '', el = document.createElement('style'), wait = 0, root = document.documentElement
  document.head.appendChild(el)
  function pairs(b) { var r = {}; b.replace(/--([a-z0-9]+):\s*([^;}]+)/g, function (_, k, v) { r[k] = v.trim() }); return r }
  function render() { wait = 0; if (!text) return; var t = Object.assign({}, T.gece, T[root.getAttribute('data-theme')] || {}, dyn)
    el.textContent = text.replace(/var\(--([a-z0-9]+)(?:,\s*([^()]+))?\)/g, function (a, k, d) { return t[k] != null ? t[k] : d || a }); paint(root) }
  // Çizimlerin içindeki tema renkleri
  function paint(n) { var t = Object.assign({}, T.gece, T[root.getAttribute('data-theme')] || {}); ['fill', 'stroke', 'stop-color'].forEach(function (k) { var l = n.querySelectorAll('[' + k + '^="var(--"],[data-v-' + k + ']'), i, m; for (i = 0; i < l.length; i++) { m = l[i].getAttribute('data-v-' + k) || l[i].getAttribute(k).slice(6, -1); if (t[m] != null) { l[i].setAttribute('data-v-' + k, m); l[i].setAttribute(k, t[m]) } } }) }
  function later() { if (!wait) wait = setTimeout(render, 0) }
  var x = new XMLHttpRequest(); x.open('GET', 'eski.css', false); x.send()
  text = x.responseText.replace(/\/\*[\s\S]*?\*\//g, ''); T.gece = pairs(/:root\s*\{([^}]*)\}/.exec(text)[1]); ['gunduz', 'erguvan'].forEach(function (n) { T[n] = pairs(new RegExp('\\[data-theme=' + n + '\\]\\s*\\{([^}]*)\\}').exec(text)[1]) })
  // Kart renkleri iki desteye göre değişir
  var K = { ki: pairs(/\.kart3\s*\{([^}]*)\}/.exec(text)[1]), mu: pairs(/\.kart3\.mu\s*\{([^}]*)\}/.exec(text)[1]) }
  text += '\n' + (text.match(/[^{}]+\{[^{}]*var\(--k[12]\)[^{}]*\}/g) || []).map(function (r) { return ['ki', 'mu'].map(function (d) { return '.kart3.' + d + ' ' + r.trim().replace(/var\(--(k[12])\)/g, function (_, k) { return K[d][k] }) }).join('\n') }).join('\n'); render()
  var L = document.querySelector('link[href="eski.css"]'); if (L) L.parentNode.removeChild(L)
  var set = CSSStyleDeclaration.prototype.setProperty
  CSSStyleDeclaration.prototype.setProperty = function (n, v, p) { if (n.slice(0, 2) != '--') return set.call(this, n, v, p || ''); n = n.slice(2); v = String(v); if (n == 'mv') { this.transitionDuration = v; return } if (dyn[n] !== v) { dyn[n] = v; later() } }
  function one(e) { var a = e.getAttribute('style'); if (!a || a.indexOf('--') < 0) return; var m = pairs(a), i, l
    if (m.hs) { l = e.children; for (i = 0; i < l.length; i++) { l[i].style.width = l[i].style.height = m.hs } }
    if (m.o) { l = e.querySelector('.ring'); if (l) l.style.boxShadow = 'inset 0 0 0 ' + (1 + parseFloat(dyn.u || 40) * .035) + 'px ' + m.o }
    if (m.c) { l = e.querySelectorAll('[fill="var(--c)"],[stroke="var(--c)"]'); for (i = 0; i < l.length; i++) ['fill', 'stroke'].forEach(function (k) { if (l[i].getAttribute(k) == 'var(--c)') l[i].setAttribute(k, m.c) }) }
    if (m.g) { if (/\bdeed\b/.test(e.className)) { l = e.querySelector('.dp'); if (l) l.style.borderTop = '.55em solid ' + m.g } else { l = /\btapu\b/.test(e.className) ? e.querySelector('.tb') : e; if (l) l.style.background = 'linear-gradient(rgba(255,255,255,.25), rgba(0,0,0,.15)), ' + m.g } } }
  function fix(n) { if (n.nodeType != 1) return; one(n); var l = n.querySelectorAll('[style*="--"]'); for (var i = 0; i < l.length; i++) one(l[i]); paint(n) }
  new MutationObserver(function (L) { L.forEach(function (m) { if (m.type == 'attributes') { if (m.target == root) later(); else one(m.target) } else for (var i = 0; i < m.addedNodes.length; i++) fix(m.addedNodes[i]) }) }).observe(root, { childList: true, subtree: true, attributes: true, attributeFilter: ['data-theme', 'style'] })
})();

var __assign = (this && this.__assign) || function () {
    __assign = Object.assign || function(t) {
        for (var s, i = 1, n = arguments.length; i < n; i++) {
            s = arguments[i];
            for (var p in s) if (Object.prototype.hasOwnProperty.call(s, p))
                t[p] = s[p];
        }
        return t;
    };
    return __assign.apply(this, arguments);
};
var __awaiter = (this && this.__awaiter) || function (thisArg, _arguments, P, generator) {
    function adopt(value) { return value instanceof P ? value : new P(function (resolve) { resolve(value); }); }
    return new (P || (P = Promise))(function (resolve, reject) {
        function fulfilled(value) { try { step(generator.next(value)); } catch (e) { reject(e); } }
        function rejected(value) { try { step(generator["throw"](value)); } catch (e) { reject(e); } }
        function step(result) { result.done ? resolve(result.value) : adopt(result.value).then(fulfilled, rejected); }
        step((generator = generator.apply(thisArg, _arguments || [])).next());
    });
};
var __generator = (this && this.__generator) || function (thisArg, body) {
    var _ = { label: 0, sent: function() { if (t[0] & 1) throw t[1]; return t[1]; }, trys: [], ops: [] }, f, y, t, g = Object.create((typeof Iterator === "function" ? Iterator : Object).prototype);
    return g.next = verb(0), g["throw"] = verb(1), g["return"] = verb(2), typeof Symbol === "function" && (g[Symbol.iterator] = function() { return this; }), g;
    function verb(n) { return function (v) { return step([n, v]); }; }
    function step(op) {
        if (f) throw new TypeError("Generator is already executing.");
        while (g && (g = 0, op[0] && (_ = 0)), _) try {
            if (f = 1, y && (t = op[0] & 2 ? y["return"] : op[0] ? y["throw"] || ((t = y["return"]) && t.call(y), 0) : y.next) && !(t = t.call(y, op[1])).done) return t;
            if (y = 0, t) op = [op[0] & 2, t.value];
            switch (op[0]) {
                case 0: case 1: t = op; break;
                case 4: _.label++; return { value: op[1], done: false };
                case 5: _.label++; y = op[1]; op = [0]; continue;
                case 7: op = _.ops.pop(); _.trys.pop(); continue;
                default:
                    if (!(t = _.trys, t = t.length > 0 && t[t.length - 1]) && (op[0] === 6 || op[0] === 2)) { _ = 0; continue; }
                    if (op[0] === 3 && (!t || (op[1] > t[0] && op[1] < t[3]))) { _.label = op[1]; break; }
                    if (op[0] === 6 && _.label < t[1]) { _.label = t[1]; t = op; break; }
                    if (t && _.label < t[2]) { _.label = t[2]; _.ops.push(op); break; }
                    if (t[2]) _.ops.pop();
                    _.trys.pop(); continue;
            }
            op = body.call(thisArg, _);
        } catch (e) { op = [6, e]; y = 0; } finally { f = t = 0; }
        if (op[0] & 5) throw op[1]; return { value: op[0] ? op[1] : void 0, done: true };
    }
};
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
var __spreadArray = (this && this.__spreadArray) || function (to, from, pack) {
    if (pack || arguments.length === 2) for (var i = 0, l = from.length, ar; i < l; i++) {
        if (ar || !(i in from)) {
            if (!ar) ar = Array.prototype.slice.call(from, 0, i);
            ar[i] = from[i];
        }
    }
    return to.concat(ar || Array.prototype.slice.call(from));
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
                var d = Math.max(Math.abs(x), Math.abs(y)), X = cx + x, Y_1 = cy + y;
                if (X >= 0 && X < n && Y_1 >= 0 && Y_1 < n)
                    set(X, Y_1, d != 2 && d != 4);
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
                var x = n - 11 + i_8 % 3, y = Math.floor(i_8 / 3), on_1 = ((b >>> i_8) & 1) != 0;
                set(x, y, on_1);
                set(y, x, on_1);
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
window.ART = (function () {
    var P = [
        ['Martı', '<path d="M4 21c6-1 10 1 13 5 2-7 9-13 19-13 3 0 5 1 8 3l-6 1c-1 11-8 19-19 19-7 0-12-3-14-8l9-1c-3-3-6-5-10-6z"/><circle cx="35" cy="17.500" r="1.700" fill="var(--c)"/><path d="M19 27c5 1 10-1 13-6-1 8-7 12-13 11z" fill="var(--c)" opacity=".45"/>'],
        ['Simit', '<path fill-rule="evenodd" d="M24 5a19 19 0 1 0 0 38 19 19 0 0 0 0-38zm0 12a7 7 0 1 1 0 14 7 7 0 0 1 0-14z"/><g fill="var(--c)"><circle cx="13" cy="19" r="1.600"/><circle cx="20" cy="11" r="1.600"/><circle cx="30" cy="12" r="1.600"/><circle cx="36" cy="20" r="1.600"/><circle cx="35" cy="30" r="1.600"/><circle cx="27" cy="37" r="1.600"/><circle cx="17" cy="35" r="1.600"/><circle cx="11" cy="28" r="1.600"/></g>'],
        ['Vapur', '<path d="M3 29h42l-6 11H10zM10 20h26v7H10zM15 13h15v5H15zM25 5h5v7h-5z"/><g fill="var(--c)"><circle cx="15" cy="23.500" r="1.700"/><circle cx="21" cy="23.500" r="1.700"/><circle cx="27" cy="23.500" r="1.700"/><circle cx="33" cy="23.500" r="1.700"/><path d="M25 7h5v2h-5z"/></g>'],
        ['Tramvay', '<path d="M22 4h4v5h-4zM10 9h28a3 3 0 0 1 3 3v22a4 4 0 0 1-4 4H11a4 4 0 0 1-4-4V12a3 3 0 0 1 3-3z"/><path d="M12 14h10v9H12zM26 14h10v9H26z" fill="var(--c)"/><circle cx="14" cy="31" r="2.300" fill="var(--c)"/><circle cx="34" cy="31" r="2.300" fill="var(--c)"/><path d="M10 40h8v4h-8zM30 40h8v4h-8z"/>'],
        ['Kedi', '<path d="M8 6l9 7a22 22 0 0 1 14 0l9-7 1 17c0 11-7 19-17 19S7 34 7 23z"/><g fill="var(--c)"><ellipse cx="17" cy="23" rx="2.400" ry="3.200"/><ellipse cx="31" cy="23" rx="2.400" ry="3.200"/><path d="M21.500 29h5L24 32zM10 30l7 1v1.500l-7 0zM38 30l-7 1v1.500l7 0z"/></g>'],
        ['Çay', '<path d="M15 5h18c0 6-3 9-3 14s4 7 4 13c0 4-3 7-10 7s-10-3-10-7c0-6 4-8 4-13S15 11 15 5zM8 40h32c-1 3-5 4-16 4S9 43 8 40z"/><path d="M18.500 13h11c-.700 2-1.500 4-1.500 6 0 5 4 8 4 13 0 2.500-2 4-8 4s-8-1.500-8-4c0-5 4-8 4-13 0-2-.800-4-1.500-6z" fill="var(--c)" opacity=".75"/>'],
        ['Lale', '<path d="M24 4c4 4 6 7 6 11 2-3 4-4 7-5 1 12-3 19-11 20v5c3-5 8-8 14-8-1 8-7 13-14 14v3h-4v-3C15 40 9 35 8 27c6 0 11 3 14 8v-5C14 29 10 22 11 10c3 1 5 2 7 5 0-4 2-7 6-11z"/><path d="M24 11c2 4 3 9 0 16-3-7-2-12 0-16z" fill="var(--c)" opacity=".5"/>'],
        ['Kule', '<path d="M24 2l9 13H15zM14 17h20v4H14zM16 23h16v16H16zM12 40h24v4H12z"/><g fill="var(--c)"><path d="M18.500 27a1.500 1.500 0 0 1 3 0v4h-3zM26.500 27a1.500 1.500 0 0 1 3 0v4h-3zM22 39v-3a2 2 0 0 1 4 0v3z"/></g>'],
    ];
    var COLORS = ['#D93A46', '#2473D8', '#E9A20C', '#239A5B', '#8646C9', '#E2682A', '#0F9BA8', '#D94C93'];
    var GROUPS = ['#9A5B3B', '#45B3D9', '#CF4C93', '#EE8527', '#D9363E', '#EBBE14', '#2C9E5A', '#2D49B8'];
    var piece = function (p, c, cls) {
        if (cls === void 0) { cls = ''; }
        return "<svg class=\"pc ".concat(cls, "\" viewBox=\"0 0 48 48\" style=\"--c:").concat(COLORS[c], "\"><circle cx=\"24\" cy=\"25\" r=\"23\" fill=\"#000\" opacity=\".35\"/><circle cx=\"24\" cy=\"23.500\" r=\"23\" fill=\"").concat(COLORS[c], "\"/><path d=\"M24 .500a23 23 0 0 1 23 23c-8-9-38-9-46 0A23 23 0 0 1 24 .500z\" fill=\"#fff\" opacity=\".2\"/><circle cx=\"24\" cy=\"23.500\" r=\"21\" fill=\"none\" stroke=\"#fff\" stroke-opacity=\".75\" stroke-width=\"1.800\"/><g transform=\"translate(9 8.500) scale(.63)\" fill=\"#fff\">").concat(P[p][1], "</g></svg>");
    };
    var I = {
        house: '<path d="M12 3l10 9h-3v9H5v-9H2z"/>', hotel: '<path d="M4 3h16v18h-6v-5h-4v5H4zM7 6v3h3V6zm7 0v3h3V6zM7 11v3h3v-3zm7 0v3h3v-3z" fill-rule="evenodd"/>',
        train: '<path d="M7 2h10a3 3 0 0 1 3 3v10a4 4 0 0 1-3 4l2 3h-3l-2-3h-4l-2 3H5l2-3a4 4 0 0 1-3-4V5a3 3 0 0 1 3-3zm0 4v5h10V6zm1.500 7.500a1.500 1.500 0 1 0 .010 0zm7 0a1.500 1.500 0 1 0 .010 0z" fill-rule="evenodd"/>',
        ferry: '<path d="M2 14h20l-3 7H6zM5 9h13v4H5zM8 5h7v3H8zM12 1h3v3h-3z"/>', bolt: '<path d="M13 1L4 14h6l-1 9 10-14h-7z"/>', drop: '<path d="M12 1c5 7 8 10 8 14a8 8 0 0 1-16 0c0-4 3-7 8-14z"/>',
        tax: '<path d="M5 2h14v20l-3-2-2 2-2-2-2 2-2-2-3 2zm3 5v2h8V7zm0 4v2h8v-2zm0 4v2h5v-2z" fill-rule="evenodd"/>', luck: '<path d="M12 1l3 7.500 8 .500-6 5 2 8-7-4.500L5 22l2-8-6-5 8-.500z"/>',
        local: '<path d="M12 1l10 5v3H2V6zM4 10h3v8H4zm6.500 0h3v8h-3zM17 10h3v8h-3zM2 19h20v3H2z"/>', jail: '<path d="M3 2h18v20H3zm3 3v14h1.500V5zm3.500 0v14H11V5zm3.500 0v14h1.500V5zm3.500 0v14H18V5z" fill-rule="evenodd"/>',
        start: '<path d="M4 2h2v1c5-2 8 2 14 0v10c-6 2-9-2-14 0v9H4z"/>', tea: '<path d="M8 2h8c0 4-1.500 5-1.500 7.500S17 13 17 17c0 2-2 3-5 3s-5-1-5-3c0-4 2.500-5 2.500-7.500S8 6 8 2zM4 21h16v1.500H4z"/>', go: '<path d="M2 9h11V3l9 9-9 9v-6H2z"/>',
        chat: '<path d="M5 2h14a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3h-7l-5 5v-5H5a3 3 0 0 1-3-3V5a3 3 0 0 1 3-3z"/>', board: '<path d="M2 2h20v20H2zm4 4v12h12V6z" fill-rule="evenodd"/>', me: '<path d="M12 2a5 5 0 1 1 0 10 5 5 0 0 1 0-10zM2 22c0-6 4-8.500 10-8.500S22 16 22 22z"/>', menu: '<path d="M3 5h18v2.500H3zm0 6h18v2.500H3zm0 6h18v2.500H3z"/>', qr: '<path d="M2 2h9v9H2zm3 3v3h3V5zm8-3h9v9h-9zm3 3v3h3V5zM2 13h9v9H2zm3 3v3h3v-3zm8-3h4v4h-4zm5 4h4v5h-4zm-5 3h3v2h-3z" fill-rule="evenodd"/>',
        swap: '<path d="M7 3v4h14v3H7v4L1 8.500zM17 10v4H3v3h14v4l6-5.500z"/>', back: '<path d="M15 3l3 3-6 6 6 6-3 3-9-9z"/>', x: '<path d="M5 2.500L12 9.500l7-7 2.500 2.500-7 7 7 7-2.500 2.500-7-7-7 7L2.500 19l7-7-7-7z"/>', gavel: '<path d="M13 2l8 8-3 3-1.500-1.500L8 20l-4 2 2-4 8.500-8.500L13 8l-3-3zM2 20h9v2.500H2z"/>',
    };
    var icon = function (n, cls) {
        if (cls === void 0) { cls = ''; }
        return "<svg class=\"ic ".concat(cls, "\" viewBox=\"0 0 24 24\" fill=\"currentColor\">").concat(I[n], "</svg>");
    };
    var dot = function (d) { var p = { 1: [[1, 1]], 2: [[0, 0], [2, 2]], 3: [[0, 0], [1, 1], [2, 2]], 4: [[0, 0], [2, 0], [0, 2], [2, 2]], 5: [[0, 0], [2, 0], [1, 1], [0, 2], [2, 2]], 6: [[0, 0], [2, 0], [0, 1], [2, 1], [0, 2], [2, 2]] }[d] || []; return p.map(function (_a) {
        var _b = __read(_a, 2), x = _b[0], y = _b[1];
        return "<circle cx=\"".concat(14 + x * 11, "\" cy=\"").concat(14 + y * 11, "\" r=\"4.600\" fill=\"#17263A\"/>");
    }).join(''); };
    var die = function (d) { return "<svg class=\"die\" viewBox=\"0 0 50 50\"><rect x=\"2\" y=\"3\" width=\"46\" height=\"46\" rx=\"11\" fill=\"#C9BDA4\"/><rect x=\"2\" y=\"1\" width=\"46\" height=\"46\" rx=\"11\" fill=\"#FFFDF6\"/>".concat(dot(d), "</svg>"); };
    var pips = function (d) { return "<svg viewBox=\"0 0 50 50\">".concat(dot(d), "</svg>"); }, SIDE = { 1: [2, 3], 2: [6, 3], 3: [2, 6], 4: [5, 1], 5: [4, 6], 6: [5, 4] };
    var cube = function (d, k) {
        if (k === void 0) { k = 0; }
        var _a = __read(SIDE[d], 2), t = _a[0], r = _a[1], ay = (k ? 22 : -26) * Math.PI / 180, ax = -23 * Math.PI / 180, S = Math.sin, C = Math.cos, v = function (x, y, z) { var X = x * C(ay) + z * S(ay), Z = z * C(ay) - x * S(ay); return [X, y * C(ax) - Z * S(ax)]; };
        var face = function (o, u, w, n, f) { var O = v.apply(void 0, __spreadArray([], __read(o), false)), a = v.apply(void 0, __spreadArray([], __read(u), false)), b = v.apply(void 0, __spreadArray([], __read(w), false)), m = [a[0], a[1], b[0], b[1], 40 + O[0] * 25, 42 + O[1] * 25].map(function (x) { return +x.toFixed(4); }); return "<g transform=\"matrix(".concat(m.join(), ")\"><rect x=\".4\" y=\".4\" width=\"49.2\" height=\"49.2\" rx=\"7\" fill=\"").concat(f, "\"/>").concat(dot(n), "</g>"); };
        var U = [1, 0, 0], W = [0, 1, 0];
        return "<div class=\"cube\"><svg viewBox=\"0 0 80 80\">".concat(face([-1, -1, -1], U, [0, 0, 1], t, '#FFFFFF')).concat(k ? face([-1, -1, -1], [0, 0, 1], W, 7 - r, '#D9CDB4') : face([1, -1, 1], [0, 0, -1], W, r, '#D9CDB4')).concat(face([-1, -1, 1], U, W, d, '#F6EFDF'), "</svg></div>");
    };
    var build = function (h) { return h ? "<svg class=\"bl\" viewBox=\"-1.500 -.500 27 25\"><path d=\"M4 6l8-4 8 4v16H4z\" fill=\"none\" stroke=\"#fff\" stroke-width=\"3\" stroke-linejoin=\"round\"/><path d=\"M4 6l8-4 8 4v16H4z\" fill=\"#E5484D\"/><path d=\"M12 2l8 4v16h-8z\" fill=\"#B42C36\"/><path d=\"M6.500 8.500h3v3h-3zM6.500 14h3v3h-3zM14.500 8.500h3v3h-3zM14.500 14h3v3h-3z\" fill=\"#FFE6A3\"/><path d=\"M4 6l8-4 8 4\" fill=\"none\" stroke=\"#fff\" stroke-width=\"1.200\"/></svg>" : "<svg class=\"bl\" viewBox=\"-1.500 -.500 27 25\"><path d=\"M12 2.500L2.500 11.500 4 13.500V22h16v-8.500l1.500-2z\" fill=\"none\" stroke=\"#fff\" stroke-width=\"3\" stroke-linejoin=\"round\"/><path d=\"M4 12v10h8V7z\" fill=\"#4CC777\"/><path d=\"M12 7v15h8V12z\" fill=\"#2B9553\"/><path d=\"M12 2L1.500 11.500l2 2L12 6z\" fill=\"#D8F7E1\"/><path d=\"M12 2l10.500 9.500-2 2L12 6z\" fill=\"#A5E4B8\"/><path d=\"M7 15h3v3H7z\" fill=\"#FFE6A3\"/></svg>"; };
    var seal = function (s) { var t = ''; for (var i = 0; i < 16; i++)
        t += "<circle cx=\"".concat(32 + 25 * Math.cos(i * Math.PI / 8), "\" cy=\"").concat(32 + 25 * Math.sin(i * Math.PI / 8), "\" r=\"5.500\"/>"); var c = s ? COLORS[s.color] : '#C49A3A'; return "<svg viewBox=\"0 0 64 64\" style=\"--c:".concat(c, "\"><g fill=\"").concat(c, "\">").concat(t, "<circle cx=\"32\" cy=\"32\" r=\"25\"/></g><circle cx=\"32\" cy=\"32\" r=\"20\" fill=\"none\" stroke=\"#fff\" stroke-opacity=\".7\" stroke-width=\"1.500\" stroke-dasharray=\"2 2.500\"/><g transform=\"translate(17 17) scale(.63)\" fill=\"#fff\">").concat(P[s ? s.piece : 6][1], "</g></svg>"); };
    var note = function () { var t = ''; for (var i = 0; i < 9; i++)
        t += "<ellipse cx=\"250\" cy=\"50\" rx=\"".concat(30 + i * 9, "\" ry=\"").concat(44 - i * 3, "\" transform=\"rotate(").concat(i * 20, " 250 50)\"/>"); var w = ''; for (var i = 0; i < 6; i++)
        w += "<path d=\"M0 ".concat(12 + i * 15, "q20-10 40 0t40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0\"/>"); return "<svg class=\"ntb\" viewBox=\"0 0 320 100\" preserveAspectRatio=\"xMaxYMid slice\"><g fill=\"none\" stroke=\"#fff\" stroke-opacity=\".16\" stroke-width=\"1\">".concat(w).concat(t, "</g></svg>"); };
    var mosque = function (x, s) { var t = function (a, b) { return "translate(".concat(x + a * s, " ").concat(b, ") scale(").concat(s, ")"); }; return "<g transform=\"".concat(t(0, 0), "\"><path d=\"M-46 0v-22h14a32 32 0 0 1 64 0h14V0zM-20-50a20 20 0 0 1 40 0zM-1-82h2v14h-2z\"/><path d=\"M-62 0v-84l3-14 3 14V0zM56 0v-84l3-14 3 14V0z\"/><path d=\"M-64-58h10v3h-10zM54-58h10v3H54z\"/></g>"); };
    var lights = function () { var t = ''; var X = [[108, -10], [128, -14], [172, -12], [188, -8], [300, -8], [338, -12], [352, -7], [410, -20], [424, -14], [446, -24], [474, -30], [474, -52], [486, -44], [500, -16], [520, -8], [540, -6], [640, -4], [700, -4], [760, -4], [820, -4], [880, -4], [940, -4]]; X.forEach(function (_a, i) {
        var _b = __read(_a, 2), x = _b[0], y = _b[1];
        return t += "<rect class=\"lt l".concat(i % 4, "\" x=\"").concat(x, "\" y=\"").concat(y, "\" width=\"3.400\" height=\"3.400\" rx=\"1\" fill=\"#FFD76A\"/>");
    }); return t; };
    var skyline = function (bare) { return "<svg class=\"sky\" viewBox=\"0 0 1000 260\" preserveAspectRatio=\"xMidYMax slice\">".concat(bare ? '' : "<circle cx=\"590\" cy=\"52\" r=\"46\" fill=\"var(--moon)\" opacity=\".14\"/><circle cx=\"590\" cy=\"52\" r=\"26\" fill=\"var(--moon)\"/>", "<g transform=\"translate(0 40)\"><path fill=\"var(--sky3)\" d=\"M0 220V128c120-52 210-14 320-30s200-44 330-10 210 6 350 22v110z\"/><path fill=\"var(--sky2)\" d=\"M0 220V150c80-40 170-34 240-10s150 6 230-16 200-30 290 0 160 20 240-6V220z\"/><g fill=\"var(--sky1)\" transform=\"translate(0 186)\">").concat(mosque(150, 1.15)).concat(mosque(330, .7), "<path d=\"M470 0v-70h-5v-8h30v8h-5V0zM462-78l18-34 18 34z\"/><path d=\"M560-6h440v-4H560zM620 0v-92h8V0zM900 0v-92h8V0z\"/><path d=\"M560-14L624-90Q764 6 904-90L1000-24\" fill=\"none\" stroke=\"var(--sky1)\" stroke-width=\"5\"/><path d=\"M660-60v56M700-38v34M764-28v24M828-38v34M868-60v56\" stroke=\"var(--sky1)\" stroke-width=\"2.500\"/><path d=\"M0 0h560v-14h-70v-10h-40v8h-36v-12h-30v10H0z\"/>").concat(lights(), "</g><rect y=\"184\" width=\"1000\" height=\"36\" fill=\"var(--sea)\"/><path d=\"M770 188h90M785 194h60M800 200h32M808 206h16\" stroke=\"var(--moon)\" stroke-width=\"2.500\" stroke-linecap=\"round\" opacity=\".6\"/><g stroke=\"#fff\" stroke-width=\"2\" opacity=\".22\" stroke-linecap=\"round\"><path d=\"M40 196h70M180 205h110M360 197h60M520 208h120M700 210h50M880 206h90\"/></g><g class=\"ferry\"><g transform=\"translate(0 178)\"><path d=\"M0 9h54l-7 11H7z\" fill=\"#F7F3E8\"/><path d=\"M1 9h52v2.500H2z\" fill=\"#E94B86\"/><rect x=\"8\" y=\"1\" width=\"37\" height=\"8\" rx=\"1.500\" fill=\"#FFFDF4\"/><rect x=\"14\" y=\"-5\" width=\"23\" height=\"6\" rx=\"1.500\" fill=\"#F2E6CB\"/><path d=\"M11 3.500h4v3h-4zM18 3.500h4v3h-4zM25 3.500h4v3h-4zM32 3.500h4v3h-4zM39 3.500h4v3h-4z\" fill=\"#FFD76A\"/><path d=\"M29-14h6v9h-6z\" fill=\"#E8B62E\"/><path d=\"M29-14h6v3h-6z\" fill=\"#22303A\"/><circle cx=\"37\" cy=\"-18\" r=\"3\" fill=\"#fff\" opacity=\".6\"/><circle cx=\"42\" cy=\"-22\" r=\"4\" fill=\"#fff\" opacity=\".4\"/></g></g></g><g class=\"gulls\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.400\" stroke-linecap=\"round\" opacity=\".75\"><path d=\"M300 60q6-7 11 2 5-9 11-2M340 78q5-6 9 2 4-8 9-2M372 52q5-6 9 2 4-8 9-2\"/></g></svg>"); };
    return { P: P, COLORS: COLORS, GROUPS: GROUPS, piece: piece, icon: icon, die: die, cube: cube, build: build, seal: seal, note: note, skyline: skyline };
})();
window.YER = (function () {
    var r = function (x, y, w, h, f, e) {
        if (e === void 0) { e = ''; }
        return "<rect x=\"".concat(x, "\" y=\"").concat(y, "\" width=\"").concat(w, "\" height=\"").concat(h, "\" fill=\"").concat(f, "\" ").concat(e, "/>");
    }, p = function (d, f, e) {
        if (e === void 0) { e = ''; }
        return "<path d=\"".concat(d, "\" fill=\"").concat(f, "\" ").concat(e, "/>");
    }, c = function (x, y, q, f, e) {
        if (e === void 0) { e = ''; }
        return "<circle cx=\"".concat(x, "\" cy=\"").concat(y, "\" r=\"").concat(q, "\" fill=\"").concat(f, "\" ").concat(e, "/>");
    }, l = function (d, s, w, e) {
        if (w === void 0) { w = 1; }
        if (e === void 0) { e = ''; }
        return "<path d=\"".concat(d, "\" fill=\"none\" stroke=\"").concat(s, "\" stroke-width=\"").concat(w, "\" stroke-linecap=\"round\" stroke-linejoin=\"round\" ").concat(e, "/>");
    };
    var win = function (x, y, cols, rows, dx, dy, f, w, h) {
        if (w === void 0) { w = 1.6; }
        if (h === void 0) { h = 2; }
        var s = '';
        for (var i = 0; i < cols; i++)
            for (var j = 0; j < rows; j++)
                s += r(x + i * dx, y + j * dy, w, h, f);
        return s;
    };
    var sky = function (a, b) { return r(0, 0, 64, 44, a) + r(0, 22, 64, 22, b, 'opacity=".55"'); }, sun = function (x, y, q, f) {
        if (q === void 0) { q = 5; }
        if (f === void 0) { f = '#FFD766'; }
        return c(x, y, q + 2.5, f, 'opacity=".3"') + c(x, y, q, f);
    }, sea = function (y, f) {
        if (y === void 0) { y = 35; }
        if (f === void 0) { f = '#2C9DB4'; }
        return r(0, y, 64, 44 - y, f) + l("M4 ".concat(y + 3, "h8M22 ").concat(y + 5, "h10M44 ").concat(y + 3, "h12"), '#BDEBF0', .8, 'opacity=".8"');
    }, land = function (y, f) { return r(0, y, 64, 44 - y, f); };
    var cloud = function (x, y, s) {
        if (s === void 0) { s = 1; }
        return "<g transform=\"translate(".concat(x, " ").concat(y, ") scale(").concat(s, ")\" fill=\"#fff\" opacity=\".85\"><circle cx=\"0\" cy=\"0\" r=\"2.6\"/><circle cx=\"3.500\" cy=\"-1.300\" r=\"3.300\"/><circle cx=\"7\" cy=\"0\" r=\"2.500\"/><rect x=\"0\" y=\"0\" width=\"7\" height=\"2.600\"/></g>");
    };
    var gull = function (x, y) { return l("M".concat(x - 2.6, " ").concat(y - .8, "q1.500-1.600 2.600 .6q1.100-2.200 2.600-.6"), '#31566B', .9); }, tree = function (x, y, s, f) {
        if (s === void 0) { s = 1; }
        if (f === void 0) { f = '#3C8F4E'; }
        return r(x - .7 * s, y - 4 * s, 1.4 * s, 4 * s, '#7A5230') + c(x, y - 7 * s, 4 * s, f) + c(x - 2.6 * s, y - 5 * s, 2.8 * s, f) + c(x + 2.6 * s, y - 5 * s, 2.8 * s, f);
    };
    var minaret = function (x, y, h) { return r(x - .9, y - h, 1.8, h, '#F3E7CF') + r(x - 1.6, y - h * .66, 3.2, 1, '#D9C59C') + p("M".concat(x - 1.2, " ").concat(y - h, "L").concat(x, " ").concat(y - h - 4.5, "L").concat(x + 1.2, " ").concat(y - h, "z"), '#5F7F92'); };
    var tram = function (x, y, f, d) { return r(x, y, 26, 13, f, 'rx="2"') + r(x, y + 7.5, 26, 1.4, '#FFE9B8') + r(x - 1, y - 1.6, 28, 2.2, d, 'rx="1"') + win(x + 2, y + 2, 4, 1, 6, 0, '#CFEFF7', 4, 4.4) + r(x + 1, y + 13, 24, 1.6, '#26323C') + c(x + 6, y + 15, 2, '#26323C') + c(x + 20, y + 15, 2, '#26323C') + l("M".concat(x + 13, " ").concat(y - 1.6, "l3-5h4"), '#26323C', .9) + c(x + 24.500, y + 10.500, .9, '#FFD766'); };
    var ferry = function (x, y, k) {
        if (k === void 0) { k = 1; }
        return "<g transform=\"translate(".concat(x, " ").concat(y, ") scale(").concat(k, ")\">").concat(p('M0 9h36l-5 8H5z', '#F7F3E8') + r(1, 9, 34.4, 1.6, '#D9463F') + r(5, 3.5, 25, 5.5, '#FFFDF4', 'rx="1"') + r(9, -1, 16, 4.5, '#F2E6CB', 'rx="1"') + win(7, 5, 6, 1, 4, 0, '#3E7F98', 2.2, 2) + r(20, -8, 4.4, 7, '#E8B62E') + r(20, -8, 4.4, 2, '#26323C') + c(25.5, -10.5, 1.8, '#DDE7EA') + c(28.6, -12.4, 2.4, '#DDE7EA'), "</g>");
    };
    var house = function (x, w, h, f, d, y) {
        if (d === void 0) { d = '#fff'; }
        if (y === void 0) { y = 40; }
        return r(x, y - h, w, h, f) + p("M".concat(x - .8, " ").concat(y - h, "h").concat(w + 1.6, "l-1.500-3h-").concat(w - 1.4, "z"), '#8C4A38') + win(x + w * .16, y - h + 3, 2, Math.floor((h - 6) / 6), w * .44, 6, d, w * .26, 3.4) + r(x + w * .36, y - 5, w * .28, 5, '#5B3A2B');
    };
    var S = {
        1: function () { return sky('#CDE9F2', '#F9E6C4') + r(6, 15, 52, 19, '#E7DCC6') + r(4, 12, 56, 4, '#C24D43') + r(24, 7, 16, 5, '#2F6F8F', 'rx="1"') + l('M27 9.500h10', '#fff', 1.2) + win(10, 19, 7, 1, 7, 0, '#8FC1D2', 4, 5) + land(33, '#8D98A0') + r(11, 23, 34, 13, '#F4F4F0', 'rx="2.500"') + r(11, 30, 34, 2, '#E8862E') + win(14, 25, 5, 1, 5.6, 0, '#355B70', 4.4, 4.2) + r(41, 25, 3.4, 6, '#355B70') + c(18, 36.5, 2.6, '#22303A') + c(38, 36.5, 2.6, '#22303A') + c(18, 36.5, 1, '#C9D3D8') + c(38, 36.5, 1, '#C9D3D8'); },
        3: function () { return sky('#D4EDF4', '#EAF3D2') + house(5, 11, 22, '#E6B46E') + house(48, 11, 25, '#D98A6A') + land(38, '#7FAF5A') + l('M32 4c-3 3-2 5 0 7', '#7A5230', 1.6) + p('M33 6c4-4 9-3 11 0-3 4-8 4-11 0z', '#4E9A4A') + [[26, 14], [32, 13], [38, 14], [29, 19.5], [35, 19.5], [32, 25], [26, 25 - 5], [38, 20], [29.5, 30], [34.5, 30], [32, 34.5]].map(function (_a) {
            var _b = __read(_a, 2), x = _b[0], y = _b[1];
            return c(x, y, 3.4, '#6E3C96') + c(x - 1, y - 1, 1, '#B78AD6');
        }).join(''); },
        6: function () { return sky('#BFE3F0', '#DDEFF4') + cloud(6, 9) + r(8, 14, 12, 26, '#5C8FA8') + r(22, 7, 11, 33, '#3C6E8C') + r(35, 18, 13, 22, '#7DB0C4') + r(50, 11, 9, 29, '#4D7F9A') + win(10, 17, 3, 6, 3.4, 3.6, '#E9F6FA') + win(24, 10, 3, 8, 3, 3.6, '#FFE59A') + win(37, 21, 3, 4, 3.8, 4, '#E9F6FA') + win(51.5, 14, 2, 6, 3.6, 4, '#FFE59A') + l('M27.500 7V3', '#3C6E8C', 1) + land(39, '#6DA765') + tree(5, 41, .7) + tree(60, 41, .6); },
        8: function () { return sky('#A9D9EC', '#F8D9B0') + sun(52, 10, 4) + cloud(8, 8) + r(6, 24, 9, 12, '#E9E3D4') + p('M4 18h13l-2 6H6z', '#355B70') + r(4, 17, 13, 1.6, '#D9463F') + land(35, '#6F7C85') + l('M8 40h8M22 40h8M36 40h8M50 40h8', '#fff', 1.2) + "<g transform=\"translate(37 20) rotate(-16)\">".concat(p('M-17 0c2-3.500 6-3.500 10-3.500h20c4 0 6 2 6 3.500s-3 3-6 3h-22c-4 0-7-1-8-3z', '#FDFDFB') + p('M-3 1l-6 11h4.500l10-11z', '#D3DCE1') + p('M-13-2l-5-8h4.500l6 7z', '#D9463F') + win(-6, -1.6, 7, 1, 3, 0, '#5E9DB8', 1.5, 1.5), "</g>"); },
        9: function () { return sky('#F6C98C', '#F3E3C0') + sun(48, 12, 6, '#FF9A4D') + p('M0 34l14-13 10 9 14-15 12 12 14-9v26H0z', '#7E9C6A') + p('M0 40l18-9 16 7 14-8 16 7v7H0z', '#5B7F55') + p('M6 13c8-3 15 0 20 6 3-1 5-1 7 0 5-7 14-10 24-8-7 2-9 5-13 8 2 0 3 1 4 2-5 0-7 3-11 5l-5 7-5-6c-5-1-8-6-12-8 1-1 2-1 4-1-4-3-7-5-13-5z', '#4A3426') + p('M27 17c2-3 6-3 8 0l1.500 2-3 .5-2.500 3-1.500-2.500z', '#FFF6E3') + p('M34.500 19l3.500 1-3 1.500z', '#F2B233') + c(32.6, 18.6, .7, '#22160E'); },
        11: function () { return sky('#BFE6EC', '#F4E8C6') + p('M0 44V26c14-9 26-9 40-1l24 13v6z', '#6FA763') + sea(38) + minaret(11, 28, 12) + p('M15 28v-5a6 6 0 0 1 12 0v5z', '#F3E7CF') + p('M15.500 22a5.500 5.500 0 0 1 11 0z', '#5F7F92') + l('M0 5L64 17', '#40525E', 1) + ['M20 9v4', 'M48 14v4'].map(function (d) { return l(d, '#40525E', 1); }).join('') + r(15, 13, 10, 8, '#D9463F', 'rx="2"') + r(16.6, 14.6, 6.8, 3.4, '#D8F1F6') + r(43, 18, 10, 8, '#E9A92B', 'rx="2"') + r(44.6, 19.6, 6.8, 3.4, '#D8F1F6') + tree(52, 38, .6) + tree(34, 30, .55); },
        13: function () { var a = ''; for (var i = 0; i < 5; i++)
            a += p("M".concat(1 + i * 13, " 40V26a4.500 4.500 0 0 1 9 0v14z"), '#9ED0DE') + p("M".concat(1.7 + i * 13, " 20v-4a3.800 3.800 0 0 1 7.600 0v4z"), '#9ED0DE'); return sky('#9ED0DE', '#9ED0DE') + sun(55, 6, 3.5) + r(0, 9, 64, 31, '#CDA878') + r(0, 7.5, 64, 2.4, '#B08A5A') + r(0, 20.6, 64, 1.4, '#B08A5A') + a + l('M11 24h2M24 28h2M37 24h2M50 29h2M12 34h1.500M38 35h1.500', '#A47F50', 1) + land(39, '#7C868D') + r(27, 34, 13, 5, '#F4C430', 'rx="1.500"') + r(29.5, 31.5, 8, 3.4, '#355B70', 'rx="1"') + c(30, 39.4, 1.6, '#22303A') + c(37.4, 39.4, 1.6, '#22303A'); },
        14: function () { return sky('#BFE6F0', '#FBE7C8') + [[2, 11, 24, '#E8734A'], [14, 10, 29, '#F2B93B'], [25, 11, 25, '#5AA6A0'], [37, 10, 31, '#D9608A'], [48, 13, 26, '#6C7FC4']].map(function (a) { return house(a[0], a[1], a[2], a[3], '#FFF7E2'); }).join('') + land(39.5, '#B9A587') + l('M3 13q29 9 58 0', '#6B4E3A', .7) + ['#D9463F', '#fff', '#2D7FB8', '#F2B93B', '#fff', '#4E9A4A'].map(function (f, i) { return r(9 + i * 8, 15.4 + (i > 1 && i < 4 ? 1.4 : .4), 3.4, 4, f); }).join(''); },
        16: function () { return sky('#F9B98E', '#FCE0B4') + sun(14, 14, 6, '#FF8F5A') + p('M0 34l10-5 16 3 20-4 18 5v4H0z', '#C98B79', 'opacity=".6"') + sea(34, '#3A8FAE') + p('M20 38l3-5h20l4 5z', '#8D7B68') + r(24, 24, 17, 9.5, '#FBF3DF') + p('M23 24h19l-2-3H25z', '#C24D43') + win(26, 27, 4, 1, 3.8, 0, '#5B7F92', 2, 3) + r(29, 11, 8, 12, '#FFF9EA') + r(28, 14.5, 10, 1.6, '#D9C59C') + p('M28.500 11h9l-1.500-4h-6z', '#5F7F92') + l('M33 7V2', '#5F7F92', 1) + p('M33 2.200h5v2.800h-5z', '#D9463F') + win(31, 17.500, 2, 1, 2.600, 0, '#5B7F92', 1.500, 2.600) + gull(50, 12) + gull(56, 17); },
        18: function () { return sky('#C9E8EE', '#F3E9CC') + house(3, 14, 26, '#E9C46A') + r(6, 20, 8, 7, '#F6DEA0') + win(7.2, 21.5, 2, 1, 3.6, 0, '#6E97A8', 2, 3.6) + house(18, 13, 23, '#7FB7A3') + house(48, 14, 27, '#D77A61') + r(51, 19, 8, 7, '#EBA18C') + win(52.2, 20.5, 2, 1, 3.6, 0, '#6E97A8', 2, 3.6) + land(39.5, '#C2B08F') + tree(38, 41, 2, '#5DA253') + p('M24 10c2-3 5-3 7-1l4-1-3 3c-1 4-6 5-9 3l-4 2z', '#22303A') + c(30, 9.6, .5, '#fff'); },
        19: function () { return sky('#BFE6EC', '#E8F1D0') + sea(33) + land(39, '#A98F6A') + r(20, 15, 5, 25, '#7A5230') + l('M22 22l-9-7M23 19l10-7', '#7A5230', 2.4) + [[11, 12, 7], [20, 8, 8], [31, 10, 7.5], [6, 18, 5], [36, 16, 5]].map(function (a) { return c(a[0], a[1], a[2], '#4E9A4A'); }).join('') + [[14, 9, 3], [26, 7, 3], [33, 14, 2.4]].map(function (a) { return c(a[0], a[1], a[2], '#79BD63'); }).join('') + r(42, 30, 16, 1.8, '#8C4A38') + l('M45 32l-1 8M55 32l1 8', '#8C4A38', 1.4) + p('M48 24h4c0 2-1 2.500-1 3.500s1 1 1 2.500h-4c0-1.500 1-1.500 1-2.500s-1-1.500-1-3.500z', '#C8452E') + r(46.5, 29.4, 7, .9, '#fff') + r(37, 34, 4, 6, '#D9463F') + gull(52, 10); },
        21: function () { return sky('#BFE0F0', '#F7E3BD') + r(2, 12, 12, 26, '#C9B79A') + r(50, 9, 12, 29, '#B9A58A') + win(4, 15, 2, 4, 5, 5, '#F9F2DD', 2.6, 3) + win(52, 12, 2, 5, 5, 5, '#F9F2DD', 2.6, 3) + land(37, '#A7A093') + r(15, 33, 34, 6, '#D9D2C2', 'rx="1"') + p('M17 20c4-4 12-5 19-3 3-4 7-5 10-3l4 5-2 3-4-.500c-2 3-3 5-5 6l1 6h-3.500l-2-6c-4 1-7 1-10 0l-2 6H19l1-7c-3-2-4-4-3-6.500z', '#4A3A30') + l('M44 14c-1-4 1-6 4-6M48 15c2-3 5-3 6-1', '#F3E7CF', 1.6) + l('M17 21c-3 1-4 5-3 9', '#4A3A30', 1.3) + c(46.6, 17.5, .7, '#fff'); },
        23: function () { return sky('#A8DDEB', '#FBE3C0') + sea(26, '#36A3BC') + p('M40 26h20l-2-5h-16z', '#C24D43') + r(42, 26, 16, 6, '#FBF3DF') + win(44, 27.5, 4, 1, 3.4, 0, '#5B7F92', 1.8, 3) + p('M48 21l2-4 2 4z', '#C24D43') + land(35, '#8F9AA1') + l('M0 40h64', '#5B666D', 1) + tram(8, 23, '#E9B42E', '#2F7F6F') + gull(30, 9) + gull(38, 13); },
        24: function () { return sky('#9BDCEE', '#D9F1F0') + sun(54, 8, 4.5) + sea(24, '#33A7C2') + p('M0 34c16-5 40-4 64-1v11H0z', '#F3D9A4') + l('M20 40V17', '#8C6A46', 1.4) + p('M6 20a14 10 0 0 1 28 0z', '#fff') + p('M6 20a14 10 0 0 1 7-8.600q-2 4-2 8.600zM17 20q0-6 3-10 3 4 3 10zM29 20q0-5-2-8.600A14 10 0 0 1 34 20z', '#D9463F') + c(42, 37, 4.4, 'none', 'stroke="#22303A" stroke-width="1.200"') + c(56, 37, 4.4, 'none', 'stroke="#22303A" stroke-width="1.200"') + l('M42 37l4-7h7l3 7M46 30l4 7h-8M50 37l3-7M53 30l-.500-3h2.500M44.500 28.500h3', '#2473D8', 1.3); },
        26: function () { return sky('#F7D9AE', '#FBE9CD') + [[0, 15, '#D9B98C'], [15, 17, '#E7CFA6'], [32, 16, '#CFA97A'], [48, 16, '#E2C393']].map(function (a) { return r(a[0], 5, a[1], 34, a[2]) + p("M".concat(a[0], " 5h").concat(a[1], "v-1.500h-").concat(a[1], "z"), '#A9845A') + win(a[0] + 2, 9, 3, 2, a[1] / 3.2, 8, '#5B7F92', 2.6, 4.6); }).join('') + land(37, '#9AA0A2') + l('M0 41h64M0 43h64', '#6B7378', .8) + tram(19, 23, '#C8322E', '#8E1F22') + r(26, 25, 0, 0, '#fff'); },
        27: function () { return sky('#F9CDA0', '#FBE6C9') + house(2, 14, 28, '#C97B63') + house(50, 13, 24, '#8FB08C') + [0, 1, 2, 3, 4].map(function (i) { return r(16 + i * 3.4, 38 - i * 4, 34 - i * 6.8 + i * 3.4, 6, i % 2 ? '#D8CBB4' : '#C7B79B'); }).join('') + land(41, '#B3A184') + p('M27 21c-1-4 0-7 1-9l3 2.500h4L38 12c1 2 2 5 1 9 4 4 5 10 3 15H25c-2-5-2-11 2-15z', '#E08A2E') + l('M42 35c5 0 7-4 5-9', '#E08A2E', 2.6) + c(30.5, 18, 1, '#22303A') + c(35.5, 18, 1, '#22303A') + p('M32 20h2l-1 1.300z', '#8C3A3A') + p('M29 36c0-6 2-9 4-9s4 3 4 9z', '#FBE6C9') + l('M29 13.800l1 2M37 13.800l-1 2', '#B96A1C', 1); },
        29: function () { return sky('#8FC7DE', '#F9D9A8') + sun(12, 12, 4.5) + cloud(46, 9, .9) + p('M0 40V30l8-4 6 3 6-3v14zM44 40V28l6-3 7 4 7-3v14z', '#B98463') + win(3, 32, 3, 1, 5, 0, '#FFE9B8', 2, 3) + win(47, 31, 3, 1, 5, 0, '#FFE9B8', 2, 3) + p('M24 40V17h16v23z', '#D8C3A0') + p('M24 40V17h5v23z', '#EBDABB') + r(22.5, 15, 19, 2.6, '#B79C74') + r(22.5, 21, 19, 1.5, '#B79C74') + win(26, 23.5, 3, 2, 4.6, 6, '#6B553C', 1.8, 3.6) + win(25.5, 17.8, 4, 1, 3.6, 0, '#6B553C', 1.6, 2.6) + p('M21.500 15h21L32 2z', '#4F6F86') + p('M21.500 15H32V2z', '#6C8EA5') + l('M32 2V0', '#E8B62E', 1.2) + land(39.5, '#8A7A66'); },
        31: function () { return sky('#8FB8DA', '#D9E7F2') + cloud(4, 10) + p('M10 40V12l7-4v32z', '#38597A') + r(17, 16, 7, 24, '#5C82A6') + p('M27 40V9l6-7 6 7v31z', '#2F4D6E') + p('M33 2l6 7v31h-6z', '#456B92') + r(42, 14, 9, 26, '#6E95B8') + p('M52 40V18l8 4v18z', '#4B7296') + win(29, 11, 1, 9, 0, 3, '#FFE59A', 2.4, 1.4) + win(35, 11, 1, 9, 0, 3, '#CFE5F5', 2.4, 1.4) + win(43.5, 17, 2, 7, 3.6, 3, '#E9F3FA', 2.4, 1.4) + win(12, 15, 1, 8, 0, 3, '#E9F3FA', 3, 1.4) + win(18.5, 19, 2, 6, 2.6, 3.200, '#FFE59A', 1.4, 1.4) + land(39, '#7C8A94') + r(6, 36, 20, 5, '#D8D8D2', 'rx="1.500"') + win(8, 37, 5, 1, 3.6, 0, '#355B70', 2.6, 2); },
        32: function () { return sky('#A9D8E8', '#FBE2BC') + sea(34) + land(39.5, '#D6C8AC') + p('M22 40V22h20v18z', '#F4E8D0') + r(21, 21, 22, 2, '#CDB68C') + p('M25 21V11h14v10z', '#FBF3E1') + r(24, 10, 16, 1.8, '#CDB68C') + p('M28 10V5h8v5z', '#F4E8D0') + p('M27 5h10l-5-4z', '#5F7F92') + c(32, 16, 3.6, '#fff', 'stroke="#8C6A46" stroke-width="1"') + l('M32 16v-2.300M32 16l1.600 1', '#22303A', .8) + p('M28 40V31a4 4 0 0 1 8 0v9z', '#5B7F92') + win(24, 26, 1, 2, 0, 6, '#5B7F92', 2, 3.4) + win(38, 26, 1, 2, 0, 6, '#5B7F92', 2, 3.4) + tree(10, 41, 1) + tree(54, 41, 1) + gull(12, 10) + gull(50, 13); },
        34: function () { return sky('#F4B183', '#FCE3BD') + sun(54, 12, 5, '#FF9A5A') + l('M36 25Q50 34 64 11', '#5C6F7E', 1) + r(36, 28, 28, 1.6, '#5C6F7E') + r(56, 6, 2, 32, '#5C6F7E') + l('M42 28v-.500M47 28v-1.500M52 28v-4M61 28V15', '#5C6F7E', .6) + sea(34, '#3E93AD') + r(6, 21, 24, 17, '#FBF3E1') + r(5, 20, 26, 1.6, '#D9C59C') + p('M9 20a9 9.500 0 0 1 18 0z', '#8FA9B5') + p('M9 20a9 9.500 0 0 1 9-9.500V20z', '#A9C0CA') + l('M18 10.500V7', '#E8B62E', 1.1) + win(9, 24, 4, 1, 5, 0, '#5B7F92', 2.6, 6) + win(9, 32, 4, 1, 5, 0, '#5B7F92', 2.6, 3) + minaret(4, 38, 28) + minaret(32, 38, 28) + r(2, 37, 34, 2, '#C9B48E'); },
        37: function () { return sky('#F3D7E4', '#FAEDF2') + r(4, 7, 56, 32, '#3B2A4A') + r(4, 5, 56, 5, '#C99A3B') + r(8, 14, 21, 21, '#FBE9F0') + r(35, 14, 21, 21, '#FBE9F0') + [8, 15, 22].map(function (x, i) { return p("M".concat(x, " 11h7v3q-3.500 3-7 0z"), i % 2 ? '#fff' : '#D9608A') + p("M".concat(x + 27, " 11h7v3q-3.500 3-7 0z"), i % 2 ? '#fff' : '#D9608A'); }).join('') + c(18.5, 18.8, 1.7, '#8C6A46') + p('M16 21h5l1 5 3 8H12l3-8z', '#D9363E') + r(39, 24, 7, 9, '#2D9C8F', 'rx="1"') + l('M41 24a1.500 2.500 0 0 1 3 0', '#22303A', .9) + r(47, 27, 6, 6, '#E9A92B', 'rx="1"') + l('M48.500 27a1.500 2 0 0 1 3 0', '#22303A', .9) + land(38.5, '#B7AEB9'); },
        39: function () { return sky('#9AD6EA', '#FCE6C6') + p('M0 30c10-9 20-10 30-6s22-3 34 1v10H0z', '#5FA35B') + sun(56, 8, 4) + r(5, 17, 27, 17, '#FFFDF4') + p('M3.500 17h30l-4-5h-22z', '#A8443C') + r(14, 12.500, 9, 5, '#FFFDF4') + p('M13 12.500h11l-5.500-4z', '#A8443C') + win(8, 20, 5, 2, 4.8, 7, '#5B8FA6', 2.6, 4) + r(4, 33, 29, 2, '#D9C59C') + sea(35, '#2F9DBB') + p('M40 37h18l-3 4H43z', '#C8322E') + l('M48 37V14', '#7A5230', 1.2) + p('M49 15c7 6 8 14 7 20h-7z', '#fff') + p('M47 18c-5 5-7 11-7 17h7z', '#F6E3B8') + gull(38, 9); },
        5: function () { return sky('#F6C99A', '#FBE6C6') + sun(56, 9, 4, '#FF9A5A') + sea(36, '#3E93AD') + r(6, 16, 52, 20, '#D9B98C') + p('M9 16h46l-5-6H14z', '#4F6F86') + r(4, 13, 9, 23, '#E6CCA2') + r(51, 13, 9, 23, '#E6CCA2') + p('M3.500 13h10L8.500 3zM50.500 13h10l-5-10z', '#3F5F76') + win(15.5, 19, 7, 2, 5, 7.500, '#5B4632', 2.4, 4.4) + win(7, 17, 1, 3, 0, 6, '#5B4632', 2.6, 3.4) + win(54.5, 17, 1, 3, 0, 6, '#5B4632', 2.6, 3.4) + c(32, 13, 2.8, '#FFFDF4', 'stroke="#A9845A" stroke-width=".8"') + l('M32 13v-1.700M32 13h1.200', '#22303A', .7) + r(2, 35, 60, 2, '#B79C74'); },
        15: function () { return sky('#BFE0EC', '#FBE3C4') + r(5, 17, 54, 22, '#C9694F') + r(5, 21, 54, 1.6, '#F0D9B0') + r(5, 28, 54, 1.2, '#F0D9B0') + r(24, 9, 16, 30, '#D87F62') + p('M22.500 9h19L32 2z', '#4F6F86') + r(5, 15, 19, 2.4, '#4F6F86') + r(40, 15, 19, 2.4, '#4F6F86') + c(32, 16, 4.6, '#F0D9B0') + c(32, 16, 3.4, '#8FC1D2') + l('M32 12.600v6.800M28.600 16h6.800M29.600 13.600l4.800 4.800M34.400 13.600l-4.800 4.800', '#F0D9B0', .7) + p('M28 39V29a4 4 0 0 1 8 0v10z', '#5B3A2B') + [9, 16, 44, 51].map(function (x) { return p("M".concat(x, " 38V28.500a2.200 2.500 0 0 1 4.400 0V38z"), '#F6E7C8'); }).join('') + land(38.5, '#8D8F92') + l('M0 41h64', '#5B5F63', 1); },
        25: function () { return sky('#A6DAEA', '#FBE4C2') + cloud(6, 9) + p('M0 33l8-6h9l4-4 6 5h12l7-4 18 6v5H0z', '#B98463', 'opacity=".7"') + r(50, 17, 4, 11, '#D8C3A0') + p('M49 17h6l-3-6z', '#4F6F86') + sea(33, '#2F94B0') + ferry(12, 22, 1.05) + gull(9, 18) + gull(56, 8); },
        35: function () { return sky('#F8C79A', '#FCE8C8') + minaret(10, 32, 20) + minaret(38, 32, 20) + r(13, 23, 22, 10, '#E6D6B4') + p('M15 23a9 9 0 0 1 18 0z', '#7D97A5') + p('M20 16.500a4 4 0 0 1 8 0z', '#8FA9B5') + sea(33, '#2F94B0') + p('M34 32h26l-4 7H39z', '#C8322E') + r(34, 31, 26, 2, '#F2C230') + r(41, 23, 14, 8, '#FFF3D6') + p('M39.500 23h17l-2-4H41.500z', '#2D7FB8') + p('M43 28c3-3 6-3 8 0l2-1.500v3L51 28c-2 3-5 3-8 0z', '#5B7F92') + gull(30, 8) + gull(50, 10) + gull(57, 15); },
        12: function () { return sky('#20365A', '#3E5B8A') + [[6, 8], [16, 5], [54, 7], [58, 18], [9, 20]].map(function (a) { return c(a[0], a[1], .8, '#FFE9A8'); }).join('') + l('M0 14q14 6 22 0M42 14q12 6 22 0M0 20q14 6 20 0M44 20q10 6 20 0', '#9FB6D6', .8) + l('M32 5L24 40M32 5l8 35M27.600 22h8.800M26 30h12M24.800 36.500l12.400-14.500M39.200 36.500L26.800 22M20 14h24M18 20h28', '#DCE7F5', 1.5) + p('M34 10l-7 11h4.500l-1.500 9 8-12h-5z', '#FFD23F', 'stroke="#20365A" stroke-width=".8"') + land(40, '#1A2B46'); },
        28: function () { return r(0, 0, 64, 44, '#23424A') + r(0, 0, 64, 9, '#2F565C') + [4, 20, 36, 52].map(function (x) { return p("M".concat(x - 5, " 13q9-9 18 0v-13H").concat(x - 5, "z"), '#1C363D') + r(x, 12, 8, 22, '#C9A878') + r(x, 12, 3, 22, '#E0C295') + r(x - 1.5, 10, 11, 3, '#B08F5E') + r(x - 1.5, 33, 11, 3, '#B08F5E'); }).join('') + r(0, 35, 64, 9, '#2C8E9A') + l('M4 38h10M24 40h12M46 38h12', '#A6E3E2', .9) + p('M32 13c5 7 8 10 8 14.500a8 8 0 0 1-16 0C24 23 27 20 32 13z', '#5FD0E6', 'stroke="#E9FBFF" stroke-width="1"') + l('M28 28a4 4 0 0 0 3 4', '#E9FBFF', 1.4); },
        4: function () { return r(0, 0, 64, 44, '#E9E1CF') + r(0, 34, 64, 10, '#A87B4F') + r(12, 6, 26, 32, '#FFFEF8', 'transform="rotate(-6 25 22)"') + "<g transform=\"rotate(-6 25 22)\">".concat(l('M16 12h18M16 16h18M16 20h12M16 24h18M16 28h10', '#9AA7B0', 1.3) + r(16, 31, 9, 3, '#D9463F'), "</g>") + r(38, 14, 17, 23, '#355B70', 'rx="2"') + r(40.5, 16.5, 12, 5, '#BFE6D0') + win(40.5, 24, 3, 4, 4.4, 3.1, '#F4F0E4', 3, 2) + c(14, 37, 3.6, '#E8B62E') + c(20, 38.5, 3.6, '#F2CB55'); },
        38: function () { return r(0, 0, 64, 44, '#4B2A5E') + [[8, 8], [54, 9], [12, 30], [56, 32], [30, 5]].map(function (a) { return p("M".concat(a[0], " ").concat(a[1] - 3, "l.900 2.100 2.100.900-2.100.900-.900 2.100-.900-2.100-2.100-.900 2.100-.900z"), '#FFE7A6'); }).join('') + c(32, 30, 11, 'none', 'stroke="#E8B62E" stroke-width="3.400"') + c(32, 30, 11, 'none', 'stroke="#FBE39A" stroke-width="1"') + p('M22 12l4-5h12l4 5-10 11z', '#8FE3F2') + p('M22 12h20l-10 11z', '#5CC6E0') + p('M28.500 12h7L32 23z', '#C6F4FB') + p('M26 7l2.500 5L32 7l3.500 5L38 7z', '#E4FBFF'); },
        2: function () { return r(0, 0, 64, 44, '#D9E7DD') + r(8, 14, 48, 24, '#F6EBD3') + p('M5 14L32 3l27 11z', '#A8443C') + c(32, 10, 2.4, '#F6EBD3') + [12, 21, 39, 48].map(function (x) { return r(x, 17, 4, 17, '#E0CDA6'); }).join('') + r(28, 21, 8, 17, '#5B7F92') + r(6, 37, 52, 3, '#CDB68C') + l('M54 14V2', '#7A5230', 1) + p('M54 2.500h8v5h-8z', '#D9463F') + land(39.5, '#8FB08C'); },
        7: function () { return r(0, 0, 64, 44, '#5A2742') + [[8, 9], [55, 8], [10, 33], [57, 30], [48, 38]].map(function (a) { return p("M".concat(a[0], " ").concat(a[1] - 3.4, "l1 2.400 2.400 1-2.400 1-1 2.400-1-2.400-2.400-1 2.400-1z"), '#F7C948'); }).join('') + "<ellipse cx=\"31\" cy=\"36\" rx=\"19\" ry=\"4\" fill=\"#F4E8D0\"/><ellipse cx=\"31\" cy=\"35.300\" rx=\"14\" ry=\"2.400\" fill=\"#D8C39A\"/>" + p('M18 18h26c0 9-4 16-9 16.500h-8C22 34 18 27 18 18z', '#FFFDF4') + p('M18.500 22h25l-.800 4H19.300z', '#2F8FA0') + l('M22 24h18', '#F7C948', 1.2, 'stroke-dasharray="1.500 2.500"') + "<ellipse cx=\"31\" cy=\"18\" rx=\"13\" ry=\"3\" fill=\"#4A2A1A\"/><ellipse cx=\"29\" cy=\"17.600\" rx=\"6\" ry=\"1.200\" fill=\"#8C5A38\"/>" + l('M44 21c6-1 6 8-2 7.500', '#FFFDF4', 2.4) + l('M26 12c-3-3 2-4 0-8M34 12c-3-3 2-4 0-8', '#F6DCE6', 1.4, 'opacity=".8"'); },
        0: function () { return sky('#F9C78E', '#FDE8C4') + sun(32, 26, 9, '#FF9A4D') + sea(33, '#2F94B0') + l('M0 27Q16 32 24 12Q40 34 52 12Q58 26 64 27', '#8C3A4A', 1) + r(0, 29, 64, 1.6, '#8C3A4A') + r(23, 9, 2, 27, '#8C3A4A') + r(51, 9, 2, 27, '#8C3A4A') + p('M14 17h22v-6l14 11-14 11v-6H14z', '#E94B86', 'stroke="#fff" stroke-width="1.600" stroke-linejoin="round"'); },
        10: function () { return sky('#8FA9BE', '#D7CDB8') + p('M0 40V22h5v-3h4v3h6v-3h4v3h26v-3h4v3h6v-3h4v3h5v18z', '#A8957A') + [[6, 12], [46, 12]].map(function (a) { return r(a[0], 10, a[1], 30, '#BBA88A') + p("M".concat(a[0] - 1, " 10h").concat(a[1] + 2, "V6h-3v2h-3V6h-3v2h-3V6h-2z"), '#9C8868') + win(a[0] + 3, 15, 2, 1, 4, 0, '#4A3E30', 1.6, 4); }).join('') + p('M22 40V27a10 9 0 0 1 20 0v13z', '#3B3026') + l('M25 40V22M29 40V18.500M33 40V18.500M37 40V20M41 40V25M22 28h20M22 34h20', '#8D98A0', 1.5) + land(39.5, '#7D8A5E') + gull(32, 7); },
        20: function () { return sky('#BFE8E6', '#F6EFCF') + sea(26, '#3BA3B8') + land(33, '#8DBB6C') + tree(11, 38, 2, '#4E9A4A') + r(24, 33, 34, 2.4, '#A8443C') + l('M29 35l-1.500 8M53 35l1.500 8', '#A8443C', 1.6) + "<ellipse cx=\"34\" cy=\"32.600\" rx=\"6.500\" ry=\"1.400\" fill=\"#fff\"/>" + p('M30 18h8c0 4-2 4.500-2 7s2 2.500 2 7h-8c0-4.500 2-4.500 2-7s-2-3-2-7z', '#C8452E') + p('M30 18h8l-.200 2h-7.600z', '#F9E9D8') + l('M32 15c-1.500-1.500 1-2.500 0-4.500M36 15c-1.500-1.500 1-2.500 0-4.500', '#fff', 1) + p('M45 31c-1-4-1-9 1-11h6c2 2 2 7 1 11z', '#D9A441') + r(46.5, 17, 5, 3, '#B97F24') + r(47, 12.500, 4, 4.500, '#F4E8D0') + r(44, 30.500, 10, 2.200, '#B97F24') + l('M53 25h3.500', '#B97F24', 1.6); },
        30: function () { return r(0, 0, 64, 44, '#1D2F4F') + c(53, 9, 5, '#FFE9A8') + c(51, 8, 4.4, '#1D2F4F') + [[8, 7], [20, 4], [36, 6], [60, 22]].map(function (a) { return c(a[0], a[1], .7, '#FFE9A8'); }).join('') + p('M18 44c0-9 6-13 14-13s14 4 14 13z', '#31507A') + r(29, 35, 6, 9, '#22395A') + c(32, 23, 8.5, '#EDBE93') + p('M22 19c0-7 5-9 10-9s10 2 10 9z', '#22395A') + p('M21 19h22l-2 3H23z', '#101C30') + p('M32 11.500l1 2.200 2.300.200-1.800 1.500.600 2.300-2.100-1.300-2.100 1.300.600-2.300-1.800-1.500 2.300-.200z', '#F7C948') + c(29, 24, 1, '#22303A') + c(35, 24, 1, '#22303A') + p('M27 27q2.500-1.800 5 0 2.500-1.800 5 0-2.500 2-5 .6-2.500 1.400-5-.6z', '#4A2A1A') + l('M36 29.500l9 1', '#D8DEE4', 2.4) + c(46.5, 30.5, 2.6, '#D8DEE4') + l('M51 27l3-2M52 31h3.500M51 34.500l3 1.500', '#F7C948', 1.2); },
    };
    var K = {
        para: function () { return r(0, 0, 64, 44, '#2E7D5B') + [[8, 24, -9], [12, 17, 5], [10, 20, -2]].map(function (a) { return "<g transform=\"rotate(".concat(a[2], " 32 24)\">").concat(r(a[0], a[1], 42, 18, '#CDE8C9', 'rx="1.500"') + r(a[0] + 2, a[1] + 2, 38, 14, '#A6D3A2') + c(a[0] + 21, a[1] + 9, 5, '#CDE8C9'), "</g>"); }).join('') + c(50, 33, 6, '#E8B62E') + c(50, 33, 4.2, '#FBE08A') + c(42, 37, 5, '#E8B62E') + c(42, 37, 3.4, '#FBE08A'); },
        marti: function () { return sky('#A8DDEB', '#FBE3C0') + sea(34) + c(44, 30, 7, '#C98A3C') + c(44, 30, 2.6, '#CDE3D8') + [[40, 26], [46, 25], [49, 30], [46, 35], [40, 34]].map(function (a) { return c(a[0], a[1], .7, '#FBF0D0'); }).join('') + p('M6 24c8-2 12 0 16 5 2-10 10-16 22-16 4 0 6 1 9 4l-6 1.500c-2 12-10 19-22 19-8 0-14-3-17-8l9-1.500c-3-3-7-4.500-11-4z', '#FDFDFB') + p('M24 28c6 1 12-1 16-7-1 9-9 14-16 13z', '#B9C7CE') + p('M52 16.500l6 1.500-6 1.200z', '#F2A93B') + c(47.500, 16.500, 1, '#22303A'); },
        pasta: function () { return r(0, 0, 64, 44, '#F6C6D8') + [[8, 8, '#E94B86'], [54, 10, '#2D9C8F'], [12, 30, '#E9A92B'], [56, 32, '#7A5BC4'], [30, 5, '#2473D8'], [44, 6, '#E9A92B']].map(function (a) { return r(a[0], a[1], 3, 3, a[2], "transform=\"rotate(30 ".concat(a[0], " ").concat(a[1], ")\"")); }).join('') + r(14, 26, 36, 13, '#FFF4E4', 'rx="2"') + p('M14 28c3 5 6 5 9 0 3 5 6 5 9 0 3 5 6 5 9 0 3 5 6 5 9 0v-2H14z', '#E94B86') + r(20, 17, 24, 10, '#FFFDF6', 'rx="2"') + p('M20 19c2 4 4 4 6 0 2 4 4 4 6 0 2 4 4 4 6 0 2 4 4 4 6 0v-2H20z', '#5FBFB2') + [25, 32, 39].map(function (x) { return r(x - .8, 10.500, 1.600, 7, '#2473D8') + p("M".concat(x, " 6q2.200 2.500 0 4.500-2.200-2 0-4.500z"), '#FF9A2E'); }).join('') + r(10, 38.500, 44, 2, '#C98AA2', 'rx="1"'); },
        domates: function () { return sky('#CFEAF2', '#EAF3D2') + r(6, 30, 52, 4, '#8C6A46') + r(8, 34, 48, 6, '#A87B4F') + [[14, 26], [26, 25], [38, 26], [50, 25], [20, 18], [32, 17], [44, 18]].map(function (a) { return c(a[0], a[1], 6, '#DE3B32') + c(a[0] - 2, a[1] - 2, 1.500, '#F58A7E') + p("M".concat(a[0] - 3, " ").concat(a[1] - 5, "l3 1 3-1-1 2.500h-4z"), '#3C8F4E'); }).join(''); },
        tavla: function () { return r(0, 0, 64, 44, '#5B3A2B') + r(5, 4, 54, 36, '#8C5A38') + r(8, 7, 22, 30, '#E7CFA6') + r(34, 7, 22, 30, '#E7CFA6') + [0, 1, 2, 3].map(function (i) { return p("M".concat(8 + i * 5.500, " 7h5.500l-2.750 13zM").concat(34 + i * 5.500, " 37h5.500l-2.750-13z"), i % 2 ? '#C8452E' : '#4A2A1A') + p("M".concat(34 + i * 5.500, " 7h5.500l-2.750 13zM").concat(8 + i * 5.500, " 37h5.500l-2.750-13z"), i % 2 ? '#4A2A1A' : '#C8452E'); }).join('') + c(16, 11, 2.600, '#FFFDF4') + c(16, 16, 2.600, '#FFFDF4') + c(47, 33, 2.600, '#22303A') + r(26, 18, 7, 7, '#FFFDF6', 'rx="1.500" transform="rotate(12 29 21)"') + c(29.500, 21.500, 1, '#22303A') + r(36, 20, 7, 7, '#FFFDF6', 'rx="1.500" transform="rotate(-15 39 23)"') + c(38, 22, .9, '#22303A') + c(41, 25, .9, '#22303A'); },
        sandik: function () { return r(0, 0, 64, 44, '#4A3A5E') + r(0, 36, 64, 8, '#6B5380') + p('M12 20c0-8 5-12 10-12h20c5 0 10 4 10 12z', '#A8683A') + r(12, 20, 40, 18, '#8C5230') + p('M16 20c4-5 8-3 12-5s8 2 12 0 6 2 8 5z', '#F2C230') + [[20, 17], [27, 15], [35, 16], [42, 17]].map(function (a) { return c(a[0], a[1], 2.600, '#FBE08A'); }).join('') + r(17, 8.500, 3, 29.500, '#E8B62E') + r(44, 8.500, 3, 29.500, '#E8B62E') + r(28, 22, 8, 8, '#E8B62E', 'rx="1"') + c(32, 25, 1.300, '#4A2A1A') + r(31.400, 25, 1.200, 3, '#4A2A1A'); },
        kombi: function () { return r(0, 0, 64, 44, '#DCE7EC') + r(14, 4, 22, 28, '#FDFDFB', 'rx="2" stroke="#9FB3BE" stroke-width="1"') + r(18, 8, 14, 5, '#355B70', 'rx="1"') + c(21, 20, 2, '#D9463F') + c(29, 20, 2, '#9FB3BE') + l('M19 32v8M25 32v8M31 32v8', '#C98A3C', 1.800) + r(42, 18, 16, 20, '#EDF2F4', 'rx="1.500"') + l('M46 20v16M50 20v16M54 20v16', '#9FB3BE', 1.400) + p('M8 14l2.500 4-2.500 4-2.500-4zM8 27l2 3.200-2 3.200-2-3.200z', '#5FB8E0') + l('M44 12c0-3 3-3 3-6M51 12c0-3 3-3 3-6', '#9FB3BE', 1.200); },
        foto: function () { return S[16]() + r(1.500, 1.500, 61, 41, 'none', 'stroke="#fff" stroke-width="3"') + c(54, 35, 5, '#22303A') + c(54, 35, 3, '#5FB8E0') + r(47, 27, 14, 3.500, '#22303A', 'rx="1"'); },
    };
    var CARD = [0, 24, 11, 12, 25, 15, 'para', 30, 11, 'marti', 14, 13, 5, 39, 7, 'foto', 0, 'para', 27, 'domates', 30, 10, 38, 'para', 'pasta', 'para', 'kombi', 1, 29, 14, 'tavla', 'sandik'];
    var FOCUS = { 0: 50, 1: 42, 3: 50, 5: 8, 6: 40, 8: 60, 9: 50, 11: 24, 12: 50, 13: 50, 14: 50, 15: 50, 16: 52, 18: 30, 19: 30, 21: 58, 23: 26, 24: 24, 25: 52, 26: 50, 27: 52, 28: 50, 29: 50, 31: 52, 32: 50, 34: 20, 35: 78, 37: 20, 38: 50, 39: 86, 4: 72, 2: 50, 7: 48, 10: 50, 20: 62, 30: 50 };
    var same = { 17: 2, 33: 2, 22: 7, 36: 7 }, draw = function (i) { var _a; return S[(_a = same[i]) !== null && _a !== void 0 ? _a : i](); };
    var scene = function (i, cls, fit) {
        if (cls === void 0) { cls = ''; }
        if (fit === void 0) { fit = 'xMidYMid slice'; }
        return "<svg class=\"yer ".concat(cls, "\" viewBox=\"0 0 64 44\" preserveAspectRatio=\"").concat(fit, "\">").concat(draw(i), "</svg>");
    };
    var uri = function (i) { return "data:image/svg+xml,".concat(encodeURIComponent("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 44\" width=\"256\" height=\"176\">".concat(typeof i == 'string' ? K[i]() : draw(i), "</svg>"))); };
    var css = '';
    for (var i = 0; i < 40; i++)
        if (!(i in same))
            css += ".y".concat(i, "{background-image:url(\"").concat(uri(i), "\")}");
    for (var k in K)
        css += ".y".concat(k, "{background-image:url(\"").concat(uri(k), "\")}");
    if (typeof document != 'undefined') {
        var e = document.createElement('style');
        e.textContent = css;
        document.head.append(e);
    }
    var cls = function (i) { var _a; return 'yer y' + ((_a = same[i]) !== null && _a !== void 0 ? _a : i); }, focus = function (i) { var _a, _b; return (_b = FOCUS[(_a = same[i]) !== null && _a !== void 0 ? _a : i]) !== null && _b !== void 0 ? _b : 50; };
    return { scene: scene, draw: draw, cls: cls, focus: focus, K: K, card: function (id) { return 'yer y' + CARD[id]; }, CARD: CARD };
})();
window.SND = (function () {
    var c = null, on = true;
    var ctx = function () { if (!c) {
        var A_1 = window.AudioContext || window.webkitAudioContext;
        if (A_1)
            c = new A_1();
    } if (c && c.resume && c.state != 'running') {
        var p = c.resume();
        if (p)
            p.catch(function () { });
    } return c; };
    addEventListener('pointerdown', function () { if (on)
        ctx(); }, { passive: true });
    addEventListener('keydown', function () { if (on)
        ctx(); });
    var tone = function (f, t, d, v, type, to) {
        if (v === void 0) { v = .16; }
        if (type === void 0) { type = 'triangle'; }
        var a = c.currentTime + t, o = c.createOscillator(), g = c.createGain();
        o.type = type;
        o.frequency.setValueAtTime(f, a);
        if (to)
            o.frequency.exponentialRampToValueAtTime(to, a + d);
        g.gain.setValueAtTime(.0001, a);
        g.gain.exponentialRampToValueAtTime(v, a + .012);
        g.gain.exponentialRampToValueAtTime(.0001, a + d);
        o.connect(g);
        g.connect(c.destination);
        o.start(a);
        o.stop(a + d + .03);
    };
    var noise = function (t, d, v, f) { var a = c.currentTime + t, n = Math.floor(c.sampleRate * d), b = c.createBuffer(1, n, c.sampleRate), x = b.getChannelData(0); for (var i = 0; i < n; i++)
        x[i] = (Math.random() * 2 - 1) * (1 - i / n); var s = c.createBufferSource(), g = c.createGain(), q = c.createBiquadFilter(); q.type = 'bandpass'; q.frequency.value = f; q.Q.value = 1.4; s.buffer = b; g.gain.value = v; s.connect(q); q.connect(g); g.connect(c.destination); s.start(a); };
    var S = {
        dice: function () { for (var i = 0; i < 7; i++)
            noise(i * .085 + Math.random() * .03, .05, .5, 1500 + Math.random() * 1500); noise(.68, .09, .7, 900); }, step: function () { return tone(520, 0, .06, .07, 'sine', 700); }, cash: function () { tone(1180, 0, .09, .1, 'square'); tone(1570, .08, .22, .1, 'square'); }, pay: function () { tone(420, 0, .12, .13); tone(300, .1, .2, .13); }, buy: function () { return [523, 659, 784].forEach(function (f, i) { return tone(f, i * .08, .2); }); }, card: function () { noise(0, .12, .35, 3000); tone(740, .1, .18, .1, 'sine'); }, turn: function () { tone(660, 0, .14, .2); tone(990, .14, .28, .2); }, offer: function () { return [784, 988, 784, 1175].forEach(function (f, i) { return tone(f, i * .11, .16, .18); }); }, jail: function () { return [392, 330, 262, 196].forEach(function (f, i) { return tone(f, i * .15, .2, .15, 'sawtooth'); }); }, build: function () { noise(0, .06, .6, 700); noise(.14, .06, .6, 800); tone(880, .26, .16, .12); }, gavel: function () { noise(0, .05, .9, 500); noise(.16, .07, 1, 450); }, bid: function () { return tone(880, 0, .1, .12, 'square'); }, bad: function () { return tone(220, 0, .4, .15, 'sawtooth', 110); }, win: function () { return [523, 659, 784, 1047, 784, 1047, 1319].forEach(function (f, i) { return tone(f, i * .14, .3, .18); }); },
    };
    return { play: function (n) { try {
            if (on && S[n] && ctx() && c.state == 'running')
                S[n]();
        }
        catch (e) { } }, set: function (v) { on = v; } };
})();
var $ = function (id) { return document.getElementById(id); }, N = window.Native || null, A = ART, Y = YER;
var esc = function (s) { return String(s !== null && s !== void 0 ? s : '').replace(/[&<>"']/g, function (c) { return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]; }); };
var MK = { unit: 0, amt: {}, steps: [], station: [25, 50, 100, 200], util: [4, 10] };
var useMarket = function (m) { MK = m; SQ = m.squares; COST = m.cost; sqMemo = []; }, amt = function (n) { var _a; return (_a = MK.amt[n]) !== null && _a !== void 0 ? _a : n; };
var binlik = function (n) { return String(n).replace(/\B(?=(\d{3})+$)/g, '.'); }, real = function () { return MK.unit > 0; };
var fmt = function (n, mn, bin, one, u) {
    if (u === void 0) { u = MK.unit; }
    var s = n < 0 ? '-' : '', a = Math.abs(n), k = a * u;
    if (!u || !a)
        return s + binlik(a) + one;
    if (k < 1000)
        return s + k + bin;
    var f = String(Math.round(k % 1000 / 10)).padStart(2, '0').replace(/0+$/, '');
    return s + binlik(Math.floor(k / 1000)) + (f ? ',' + f : '') + mn;
};
var tl = function (n, u) { return fmt(n, ' milyon TL', ' bin TL', ' TL', u); }, tls = function (n) { return fmt(n, ' mn', ' bin', ''); };
var half = function (p) { return Math.floor(p / 2); }, faiz = function (p) { return Math.floor((half(p) + 9) / 10); };
var sleep = function (ms) { return new Promise(function (r) { return setTimeout(r, ms); }); }, clamp = function (x, a, b) { return Math.max(a, Math.min(b, x)); };
var store = { get: function (k) { try {
        return localStorage.getItem('mp.' + k);
    }
    catch (e) {
        return null;
    } }, set: function (k, v) { try {
        localStorage.setItem('mp.' + k, v);
    }
    catch (e) { } } };
var q0 = new URLSearchParams(location.search), GUEST = Sohbet.guest, TV = N ? N.kind() == 'tv' : q0.get('tv') == '1' || (!GUEST && store.get('tv') == '1');
var cookie = (document.cookie.match(/mpdev=([0-9a-zA-Z]+)/) || [])[1];
var dev = N ? N.dev() : q0.get('d') || cookie || store.get('dev') || Array.from({ length: 32 }, function () { return 'abcdef0123456789'[Math.floor(Math.random() * 16)]; }).join('');
var was = N && q0.get('d') && q0.get('d') != dev ? q0.get('d') : undefined;
store.set('dev', dev);
if (q0.get('tv') == '1')
    store.set('tv', '1');
document.documentElement.classList.toggle('tv', TV);
var prefs = Object.assign({ sound: true, speed: 1, theme: 'gece', jokes: false, fancy: true }, JSON.parse(store.get('prefs') || '{}'));
function usePrefs() { store.set('prefs', JSON.stringify(prefs)); document.documentElement.dataset.theme = prefs.theme; document.documentElement.classList.toggle('lite', !prefs.fancy); SND.set(prefs.sound); }
usePrefs();
var SQ = [], COST = [], ws = null, tries = 0, lastMsg = 0, wsOk = false;
var ses = q0.get('s'), pin = q0.get('p') || '', role = q0.get('r') == 'board' ? 'board' : 'play';
var scr = ses ? 'wait' : 'home', home = null, info = null, V = null, hosts = [], page = 'pl', sheet = null, sent = -1, deadline = 0, turnEnd = 0, gatherEnd = 0;
var onlineAsked = false, setup = null, form = { name: store.get('name') || '', piece: +(store.get('piece') || 0), color: +(store.get('color') || 0) }, pinText = '', whoTab = null, pickHome = null;
var url = function (base, s, p) { return "".concat(base, "/?s=").concat(s, "&d=").concat(dev).concat(p ? '&p=' + p : '').concat(role == 'board' ? '&r=board' : '').concat(TV && !N ? '&tv=1' : ''); };
var setUrl = function () { if (GUEST)
    return; try {
    history.replaceState(null, '', ses ? "/?s=".concat(ses).concat(role == 'board' ? '&r=board' : '') : '/');
}
catch (e) { } };
function connect() {
    if (ws) {
        ws.onclose = ws.onmessage = null;
        ws.close();
    }
    var w = ws = new WebSocket(Sohbet.ws);
    wsOk = false;
    lastMsg = Date.now();
    w.onopen = function () { tries = 0; send(ses ? { t: 'hello', s: ses, dev: dev, pin: pin, role: role, was: was } : { t: 'home', dev: dev }); };
    w.onmessage = function (e) { lastMsg = Date.now(); if (!wsOk) {
        wsOk = true;
        net();
    } var m = JSON.parse(e.data); if (m.t != 'p')
        on(m); };
    w.onclose = function () { if (w === ws)
        lost(); };
}
function send(m) { if (ws && ws.readyState == 1) {
    ws.send(JSON.stringify(m));
    return true;
} return false; }
var retry = 0;
function lost() { if (Sohbet.over)
    return; wsOk = false; tries++; clearTimeout(retry); if (tries > 1)
    net(); retry = setTimeout(connect, Math.min(400 * tries, 2000)); if (tries > 2 && ses && !GUEST)
    seek(); }
var seeking = false;
function seek() {
    return __awaiter(this, void 0, void 0, function () {
        var _loop_4, hosts_1, hosts_1_1, h, state_1, e_3_1;
        var e_3, _a;
        return __generator(this, function (_b) {
            switch (_b.label) {
                case 0:
                    if (seeking)
                        return [2];
                    seeking = true;
                    _loop_4 = function (h) {
                        var c_1, t, i, e_4;
                        return __generator(this, function (_c) {
                            switch (_c.label) {
                                case 0:
                                    if (h == location.origin)
                                        return [2, "continue"];
                                    _c.label = 1;
                                case 1:
                                    _c.trys.push([1, 4, , 5]);
                                    c_1 = new AbortController(), t = setTimeout(function () { return c_1.abort(); }, 1500);
                                    return [4, fetch(h + '/info', { signal: c_1.signal })];
                                case 2: return [4, (_c.sent()).json()];
                                case 3:
                                    i = _c.sent();
                                    clearTimeout(t);
                                    if (i.rooms.some(function (r) { return r.id == ses; })) {
                                        location.replace(url(h, ses, pin));
                                        return [2, { value: void 0 }];
                                    }
                                    return [3, 5];
                                case 4:
                                    e_4 = _c.sent();
                                    return [3, 5];
                                case 5: return [2];
                            }
                        });
                    };
                    _b.label = 1;
                case 1:
                    _b.trys.push([1, 6, 7, 8]);
                    hosts_1 = __values(hosts), hosts_1_1 = hosts_1.next();
                    _b.label = 2;
                case 2:
                    if (!!hosts_1_1.done) return [3, 5];
                    h = hosts_1_1.value;
                    return [5, _loop_4(h)];
                case 3:
                    state_1 = _b.sent();
                    if (typeof state_1 === "object")
                        return [2, state_1.value];
                    _b.label = 4;
                case 4:
                    hosts_1_1 = hosts_1.next();
                    return [3, 2];
                case 5: return [3, 8];
                case 6:
                    e_3_1 = _b.sent();
                    e_3 = { error: e_3_1 };
                    return [3, 8];
                case 7:
                    try {
                        if (hosts_1_1 && !hosts_1_1.done && (_a = hosts_1.return)) _a.call(hosts_1);
                    }
                    finally { if (e_3) throw e_3.error; }
                    return [7];
                case 8:
                    seeking = false;
                    return [2];
            }
        });
    });
}
setInterval(function () { if (wsOk && Date.now() - lastMsg > (GUEST ? 16000 : 9500) && ws) {
    ws.onclose = null;
    ws.close();
    lost();
} }, 1000);
var wake = function () { if (document.hidden || Sohbet.over || !(SQ.length || GUEST))
    return; if (!ws || ws.readyState > 1 || Date.now() - lastMsg > 5000) {
    clearTimeout(retry);
    tries = 0;
    connect();
} };
addEventListener('visibilitychange', wake);
addEventListener('pageshow', wake);
addEventListener('online', wake);
function net() { var on = !wsOk && tries > 1; $('net').className = on ? 'on' : ''; if (on)
    $('net').innerHTML = "<div><div class=\"spin\"></div><h2>Ba\u011Flant\u0131 aran\u0131yor</h2><p class=\"dim\" style=\"margin-top:.5em\">Yerin duruyor, ba\u011Flant\u0131 gelince kald\u0131\u011F\u0131n yerden s\u00FCrer.".concat(GUEST ? '<br>Oyunu kuran evin bağlantısı bekleniyor.' + (tries > 3 ? B('exit', 'Çık', 'p w') : '') : tries > 6 ? '<br>Televizyonla aynı ağda olduğundan emin ol ya da QR kodu yeniden okut.' : '', "</p></div>"); }
function on(m) {
    switch (m.t) {
        case 'chat':
        case 'online': return Sohbet.msg(m);
        case 'tahta':
            useMarket(m.market);
            SPEC = m.spec;
            break;
        case 'price':
            if (scr == 'setup') {
                useMarket(m.market);
                draw();
            }
            break;
        case 'home':
            home = m;
            if (m.online && !onlineAsked && scr == 'home') {
                onlineAsked = true;
                ACT.new({});
                setup.name = m.online;
            }
            if (scr == 'home' || scr == 'setup')
                draw();
            break;
        case 'opened':
            if (m.role)
                role = m.role;
            enter(m.s);
            break;
        case 'deleted':
            toast('Oyun silindi');
            break;
        case 'go':
            location.href = url(m.url, m.s, pin);
            break;
        case 'needpin':
            pickHome = m.id;
            scr = 'pin';
            info = { bad: m.bad };
            pinText = '';
            draw();
            break;
        case 'pin':
            scr = 'pin';
            info = m;
            pinText = '';
            draw();
            break;
        case 'who':
            scr = 'who';
            info = m;
            if (m.err)
                toast(m.err, 'err');
            draw();
            break;
        case 'wait':
            setTimeout(connect, 700);
            break;
        case 'none':
            leave('Oturum bulunamadı');
            break;
        case 'closed':
            if (GUEST) {
                ws.onclose = null;
                ws = null;
                wsOk = false;
                return Sohbet.ended();
            }
            if (N)
                N.left(ses);
            leave('Oturum kapatıldı');
            break;
        case 'moved':
            location.replace(url(m.url, ses, pin));
            break;
        case 'other':
            ws.onclose = null;
            ws.close();
            ws = null;
            $('net').className = 'on';
            $('net').innerHTML = "<div><h2>Oyun ba\u015Fka bir pencerede a\u00E7\u0131ld\u0131</h2><button class=\"btn p f\" data-a=\"here\" style=\"margin-top:1em\">Burada oyna</button></div>";
            break;
        case 'err':
            sent = -1;
            toast(m.x, 'err');
            SND.play('bad');
            if (V)
                draw();
            break;
        case 'view': onView(m);
    }
}
function enter(s) { ses = s; V = null; seen = 0; scr = 'wait'; setUrl(); connect(); draw(); }
function leave(msg) { if (GUEST)
    return Sohbet.exit(); ses = null; V = null; sheet = null; pin = ''; if (msg)
    store.set('msg', msg); location.href = N ? N.home() : '/'; }
function act(a, o) {
    send(__assign({ t: 'act', a: a, step: V.g.step }, o));
    if (['roll', 'buy', 'decline', 'ok', 'end', 'payjail', 'cardjail'].includes(a)) {
        var s_1 = sent = V.g.step;
        drawBar();
        setTimeout(function () { if (sent == s_1) {
            sent = -1;
            drawBar();
        } }, 2500);
    }
}
var latest = null, pumping = false, seen = 0, seenNote = 0, pos = {}, rolling = false, faces = [0, 0], money = [], hot = -1, joke = null, jokeT = 0;
var me = function () { return V && V.seats.find(function (s) { return s.id == V.me; }); }, seat = function (id) { return V.seats.find(function (s) { return s.id == id; }); }, wait = function (ms) { return sleep(prefs.speed ? ms / prefs.speed : 0); };
function onView(v) {
    var e_5, _a;
    if (v.market)
        useMarket(v.market);
    hosts = v.hosts.length ? v.hosts : hosts;
    pin = v.pin;
    if (v.g && v.g.au)
        deadline = Date.now() + v.g.au.left;
    turnEnd = v.g && v.g.turnLeft != null ? Date.now() + v.g.turnLeft : 0;
    gatherEnd = v.gatherLeft != null ? Date.now() + v.gatherLeft : 0;
    if (N && !GUEST)
        N.joined(v.id, location.origin, v.pin, v.me || 0);
    if (scr != 'game') {
        scr = 'game';
        seen = v.g ? Math.max.apply(Math, __spreadArray([0], __read(v.g.log.map(function (e) { return e.n; })), false)) : 0;
        seenNote = Math.max.apply(Math, __spreadArray([0], __read(v.notes.map(function (n) { return n.n; })), false));
        V = null;
        if (v.g)
            resetPos(v);
        page = role == 'board' || !v.g ? 'bd' : 'pl';
    }
    try {
        for (var _b = __values(v.notes), _c = _b.next(); !_c.done; _c = _b.next()) {
            var n = _c.value;
            if (n.n > seenNote) {
                seenNote = n.n;
                toast(n.x);
            }
        }
    }
    catch (e_5_1) { e_5 = { error: e_5_1 }; }
    finally {
        try {
            if (_c && !_c.done && (_a = _b.return)) _a.call(_b);
        }
        finally { if (e_5) throw e_5.error; }
    }
    latest = v;
    if (!pumping)
        pump();
}
function resetPos(v) { pos = {}; v.seats.forEach(function (s) { if (s.pos != null)
    pos[s.id] = s.pos; }); faces = v.g.dice; }
function pump() {
    return __awaiter(this, void 0, void 0, function () {
        var v, evs, evs_1, evs_1_1, e, x_1, e_6_1, old;
        var e_6, _a;
        return __generator(this, function (_b) {
            switch (_b.label) {
                case 0:
                    pumping = true;
                    _b.label = 1;
                case 1:
                    if (!latest) return [3, 14];
                    v = latest;
                    latest = null;
                    if (v.g && V && !V.g) {
                        seen = 0;
                        resetPos(__assign(__assign({}, v), { seats: v.seats.map(function (s) { return (__assign(__assign({}, s), { pos: 0 })); }) }));
                        sheet = null;
                        V = v;
                        draw();
                        gotoPage('bd', true);
                    }
                    evs = v.g ? v.g.log.filter(function (e) { return e.n > seen; }) : [];
                    if (!(evs.length && V && V.g && prefs.speed && !document.hidden && evs.length <= 16)) return [3, 12];
                    _b.label = 2;
                case 2:
                    _b.trys.push([2, 9, 10, 11]);
                    evs_1 = (e_6 = void 0, __values(evs)), evs_1_1 = evs_1.next();
                    _b.label = 3;
                case 3:
                    if (!!evs_1_1.done) return [3, 8];
                    e = evs_1_1.value;
                    seen = e.n;
                    _b.label = 4;
                case 4:
                    _b.trys.push([4, 6, , 7]);
                    return [4, play(e, v)];
                case 5:
                    _b.sent();
                    return [3, 7];
                case 6:
                    x_1 = _b.sent();
                    rolling = false;
                    return [3, 7];
                case 7:
                    evs_1_1 = evs_1.next();
                    return [3, 3];
                case 8: return [3, 11];
                case 9:
                    e_6_1 = _b.sent();
                    e_6 = { error: e_6_1 };
                    return [3, 11];
                case 10:
                    try {
                        if (evs_1_1 && !evs_1_1.done && (_a = evs_1.return)) _a.call(evs_1);
                    }
                    finally { if (e_6) throw e_6.error; }
                    return [7];
                case 11: return [3, 13];
                case 12:
                    if (evs.length && V && V.g && evs.length <= 16)
                        evs.forEach(uyar);
                    _b.label = 13;
                case 13:
                    if (v.g) {
                        seen = Math.max.apply(Math, __spreadArray([seen], __read(v.g.log.map(function (e) { return e.n; })), false));
                        resetPos(v);
                    }
                    else
                        seen = 0;
                    old = V;
                    V = v;
                    sent = -1;
                    rolling = false;
                    try {
                        draw();
                        if (old && old.g && v.g) {
                            groups(old, v);
                            alerts(old, v);
                        }
                    }
                    catch (x) {
                        console.error('Çizim hatası: ' + (x && x.stack || x));
                    }
                    return [3, 1];
                case 14:
                    pumping = false;
                    return [2];
            }
        });
    });
}
var tlf = function (n) { return real() ? tls(n) : tl(n); };
function float(id, txt, neg) { var m = { p: pos[id], txt: txt, neg: neg, k: Math.random() }; money.push(m); drawMoney(); setTimeout(function () { money = money.filter(function (x) { return x !== m; }); drawMoney(); }, 1500); }
function uyar(e) {
    var s = seat(e.p), m = e.p == V.me, x = e.t == 'salary' ? "".concat(m ? "Başlangıç'tan geçtin" : "".concat(esc(s.name), " Ba\u015Flang\u0131\u00E7'tan ge\u00E7ti"), ", <i>+").concat(tl(e.amt), "</i>") : e.t == 'own' ? (m ? 'Burası senin, kira yok' : "".concat(esc(s.name), " kendi yerinde, kira yok")) : '';
    if (!s || !x)
        return;
    var b = $('uy');
    if (!b) {
        b = document.createElement('div');
        b.id = 'uy';
        document.body.append(b);
    }
    var d = document.createElement('div');
    d.innerHTML = "".concat(A.piece(s.piece, s.color), "<b>").concat(x, "</b>");
    b.append(d);
    setTimeout(function () { return d.remove(); }, 3400);
}
function fly(a, b) { var f = $('fl'); if (!f || !G || !prefs.fancy || pos[a] == null || pos[b] == null)
    return; var P = function (i) { var _a = __read(G.at(pos[i]), 4), x = _a[0], y = _a[1], w = _a[2], h = _a[3]; return [x + w / 2, y + h / 2]; }, _a = __read(P(a), 2), ax = _a[0], ay = _a[1], _b = __read(P(b), 2), bx = _b[0], by = _b[1]; var _loop_5 = function (i) {
    var d = document.createElement('div');
    d.className = 'bnk';
    d.style.transform = "translate(".concat(ax, "px,").concat(ay, "px) rotate(").concat(i * 25, "deg)");
    f.append(d);
    setTimeout(function () { d.style.transform = "translate(".concat(bx + i * 4 - 6, "px,").concat(by + i * 3 - 5, "px) rotate(").concat(360 + i * 20, "deg)"); d.style.opacity = .2; }, 30 + i * 70);
    setTimeout(function () { return d.remove(); }, 900 + i * 70);
}; for (var i = 0; i < 4; i++) {
    _loop_5(i);
} }
function stamp(i, id) { var f = $('fl'), s = seat(id); if (!f || !G || !s || !prefs.fancy)
    return; var _a = __read(G.at(i), 4), x = _a[0], y = _a[1], w = _a[2], h = _a[3], d = document.createElement('div'); d.className = 'stm'; d.style.left = x + w / 2 + 'px'; d.style.top = y + h / 2 + 'px'; d.innerHTML = A.piece(s.piece, s.color); f.append(d); setTimeout(function () { return d.remove(); }, 1300); }
var GN = ['Kahverengi', 'Mavi', 'Pembe', 'Turuncu', 'Kırmızı', 'Sarı', 'Yeşil', 'Lacivert'];
function groups(o, v) { var _loop_6 = function (g) {
    var l = SQ.map(function (_, i) { return i; }).filter(function (i) { return SQ[i].group == g; }), w = v.g.owner[l[0]];
    if (w >= 0 && l.every(function (i) { return v.g.owner[i] == w; }) && !l.every(function (i) { return o.g.owner[i] == w; })) {
        toast("".concat(seat(w).name, ", ").concat(GN[g].toLocaleLowerCase('tr'), " grubu tamamlad\u0131. Kira iki kat!"), 'win', '', 4500);
        SND.play('win');
        burst(l);
    }
}; for (var g = 0; g < 8; g++) {
    _loop_6(g);
} }
function burst(l) {
    var e_7, _a;
    var f = $('fl');
    if (!f || !G || !prefs.fancy)
        return;
    try {
        for (var l_1 = __values(l), l_1_1 = l_1.next(); !l_1_1.done; l_1_1 = l_1.next()) {
            var i = l_1_1.value;
            var _loop_7 = function (k) {
                var _b = __read(G.at(i), 4), x = _b[0], y = _b[1], w = _b[2], h = _b[3], d = document.createElement('i');
                d.className = 'spk';
                d.style.cssText = "left:".concat(x + w / 2, "px;top:").concat(y + h / 2, "px;background:").concat(A.COLORS[k % 8], ";--dx:").concat(Math.cos(k * .7) * G.u * .9, "px;--dy:").concat(Math.sin(k * .7) * G.u * .9, "px");
                f.append(d);
                setTimeout(function () { return d.remove(); }, 1200);
            };
            for (var k = 0; k < 9; k++) {
                _loop_7(k);
            }
        }
    }
    catch (e_7_1) { e_7 = { error: e_7_1 }; }
    finally {
        try {
            if (l_1_1 && !l_1_1.done && (_a = l_1.return)) _a.call(l_1);
        }
        finally { if (e_7) throw e_7.error; }
    }
}
function play(e, v) {
    return __awaiter(this, void 0, void 0, function () {
        var _a, n, d, fast, i;
        return __generator(this, function (_b) {
            switch (_b.label) {
                case 0:
                    if (prefs.jokes)
                        say(e, v);
                    _a = e.t;
                    switch (_a) {
                        case 'dice': return [3, 1];
                        case 'move': return [3, 4];
                        case 'jail': return [3, 10];
                        case 'pay': return [3, 12];
                        case 'salary': return [3, 16];
                        case 'own': return [3, 16];
                        case 'gain': return [3, 18];
                        case 'pot': return [3, 18];
                        case 'card': return [3, 20];
                        case 'buy': return [3, 22];
                        case 'sold': return [3, 22];
                        case 'build': return [3, 24];
                        case 'auction': return [3, 26];
                        case 'bid': return [3, 28];
                        case 'trade': return [3, 29];
                        case 'turn': return [3, 31];
                        case 'start': return [3, 31];
                        case 'broke': return [3, 34];
                        case 'reject': return [3, 36];
                        case 'over': return [3, 37];
                    }
                    return [3, 38];
                case 1:
                    rolling = true;
                    drawCtr();
                    SND.play('dice');
                    return [4, wait(850)];
                case 2:
                    _b.sent();
                    rolling = false;
                    faces = e.d;
                    drawCtr();
                    return [4, wait(450)];
                case 3:
                    _b.sent();
                    return [3, 38];
                case 4:
                    n = Math.abs(e.k), d = Math.sign(e.k);
                    fast = n > 12;
                    i = 0;
                    _b.label = 5;
                case 5:
                    if (!(i < n)) return [3, 8];
                    pos[e.p] = (pos[e.p] + d + 40) % 40;
                    drawTok(fast ? .09 : .19);
                    if (!fast || i % 3 == 0)
                        SND.play('step');
                    return [4, wait(fast ? 85 : 200)];
                case 6:
                    _b.sent();
                    _b.label = 7;
                case 7:
                    i++;
                    return [3, 5];
                case 8:
                    hot = pos[e.p];
                    markHot();
                    return [4, wait(260)];
                case 9:
                    _b.sent();
                    return [3, 38];
                case 10:
                    SND.play('jail');
                    pos[e.p] = 10;
                    drawTok(.8);
                    return [4, wait(950)];
                case 11:
                    _b.sent();
                    return [3, 38];
                case 12:
                    float(e.p, '-' + tlf(e.amt), true);
                    if (!(e.to >= 0)) return [3, 14];
                    fly(e.p, e.to);
                    return [4, wait(350)];
                case 13:
                    _b.sent();
                    float(e.to, '+' + tlf(e.amt));
                    _b.label = 14;
                case 14:
                    SND.play(e.p == V.me ? 'pay' : 'cash');
                    return [4, wait(650)];
                case 15:
                    _b.sent();
                    return [3, 38];
                case 16:
                    uyar(e);
                    if (e.t == 'salary') {
                        float(e.p, '+' + tlf(e.amt));
                        SND.play('cash');
                    }
                    return [4, wait(1000)];
                case 17:
                    _b.sent();
                    return [3, 38];
                case 18:
                    float(e.p, '+' + tlf(e.amt));
                    SND.play('cash');
                    return [4, wait(600)];
                case 19:
                    _b.sent();
                    return [3, 38];
                case 20:
                    SND.play('card');
                    V = __assign(__assign({}, V), { g: __assign(__assign({}, V.g), { card: { deck: e.deck, id: e.card, x: e.x.slice(e.x.indexOf(': ') + 2) } }) });
                    drawCtr();
                    return [4, wait(700)];
                case 21:
                    _b.sent();
                    return [3, 38];
                case 22:
                    hot = e.sq;
                    markHot();
                    stamp(e.sq, e.p);
                    SND.play(e.t == 'buy' ? 'buy' : 'gavel');
                    return [4, wait(500)];
                case 23:
                    _b.sent();
                    return [3, 38];
                case 24:
                    hot = e.sq;
                    markHot();
                    SND.play('build');
                    return [4, wait(350)];
                case 25:
                    _b.sent();
                    return [3, 38];
                case 26:
                    hot = e.sq;
                    markHot();
                    SND.play('gavel');
                    return [4, wait(300)];
                case 27:
                    _b.sent();
                    return [3, 38];
                case 28:
                    SND.play('bid');
                    return [3, 38];
                case 29:
                    SND.play('buy');
                    toast(e.x);
                    return [4, wait(300)];
                case 30:
                    _b.sent();
                    return [3, 38];
                case 31:
                    if (!e.p) return [3, 33];
                    banner(e.p);
                    return [4, wait(500)];
                case 32:
                    _b.sent();
                    _b.label = 33;
                case 33: return [3, 38];
                case 34:
                    SND.play('bad');
                    toast(e.x);
                    return [4, wait(900)];
                case 35:
                    _b.sent();
                    return [3, 38];
                case 36:
                    if (e.to == V.me)
                        toast(e.x, 'err');
                    return [3, 38];
                case 37:
                    SND.play('win');
                    return [3, 38];
                case 38: return [2];
            }
        });
    });
}
function banner(id) { var s = seat(id); if (!s)
    return; var d = $('ban'); if (d)
    d.remove(); d = document.createElement('div'); d.id = 'ban'; d.innerHTML = "".concat(A.piece(s.piece, s.color), "<b>").concat(id == V.me ? 'Sıra sende!' : "S\u0131ra: ".concat(esc(s.name)), "</b>"); document.body.append(d); setTimeout(function () { return d.remove(); }, 1700); }
function alerts(o, v) {
    var e_8, _a;
    var g = v.g, my = v.me;
    if (!my)
        return;
    var old = new Set(o.g.offers.map(function (x) { return x.id; }));
    try {
        for (var _b = __values(g.offers), _c = _b.next(); !_c.done; _c = _b.next()) {
            var f = _c.value;
            if (f.to == my && !old.has(f.id)) {
                SND.play('offer');
                buzz([80, 60, 80]);
                toast("".concat(esc(seat(f.from).name), " teklif verdi"), 'ask', "<button class=\"btn g s\" data-a=\"see\" data-id=\"".concat(f.id, "\">G\u00F6r</button>"), 9000);
            }
        }
    }
    catch (e_8_1) { e_8 = { error: e_8_1 }; }
    finally {
        try {
            if (_c && !_c.done && (_a = _b.return)) _a.call(_b);
        }
        finally { if (e_8) throw e_8.error; }
    }
    var mine = function (x) { return x.g.wait == my && !x.gather; };
    if (mine(v) && (!mine(o) || o.g.debt != null != (g.debt != null))) {
        SND.play('turn');
        buzz(120);
    }
}
var buzz = function (p) { try {
    if (N)
        N.buzz();
    else if (navigator.vibrate)
        navigator.vibrate(p);
}
catch (e) { } };
var toastId = 0;
function toast(t, cls, extra, ms) {
    if (cls === void 0) { cls = ''; }
    if (extra === void 0) { extra = ''; }
    if (ms === void 0) { ms = 3200; }
    var d = document.createElement('div');
    d.className = 'toast ' + cls;
    d.id = 't' + ++toastId;
    d.innerHTML = "<span>".concat(extra ? t : esc(t), "</span>").concat(extra);
    $('toasts').append(d);
    while ($('toasts').children.length > 3)
        $('toasts').firstChild.remove();
    setTimeout(function () { return d.remove(); }, ms);
}
var J = {
    dice: ['Zar da İstanbul trafiği gibi, nereye gideceği belli olmuyor.', 'Zarı böyle atan kesin tavlacıdır.', 'Bu zar bugün izinli gibi.'],
    buy: ['Hayırlı olsun, emlakçı komisyonunu sonra ister.', 'Tapu alındı, kaynana odası da hazır mı?', 'Deniz görüyor mu? Tuvalet penceresinden, uzanırsan.', 'Metroya beş dakika. Koşarsan.'],
    pay: ['Kiracılık zor, ev sahibi daha zor.', 'Aidat hariç, haberin olsun.', 'Cüzdandan bir rüzgâr esti.', 'Bu parayla iki simit bir çay gelirdi. Eskiden.'],
    jail: ['Zindanda çay var ama ince belli yok.', 'Merak etme, börek getiririz.', 'Yedikule manzaralı, kirası yok.'],
    build: ['Usta "yarın bitiyor" dedi. Hangi yarın, söylemedi.', 'Çatıya anten, balkona salça kovası.', 'Komşular tozdan şikâyetçi.'],
    salary: ['Maaş yattı, üç saniye sevindik.', 'Ay sonunu gören var mı?'], broke: ['Üzülme, para gider dostluk kalır. Bir de borç.', 'Bakkal defteri kapanmıştır.'],
    decline: ['Beğenmedi, asansörü yokmuş.', 'Dışarıdan bakıp geçti, camdan el salladılar.'], auction: ['Açık artırma başladı, kaşını oynatan alır!'], trade: ['El sıkışıldı, çaylar kimden?', 'İki taraf da kendini kazançlı sanıyor.'], three: ['Üç çift üst üste! Bu kadar şans polisin dikkatini çeker.'],
};
function say(e) { var l = J[e.t]; if (!l || (e.t == 'dice' && e.n % 7) || (e.t == 'pay' && e.n % 2) || (e.t == 'salary' && e.n % 2))
    return; joke = l[(e.n * 7 + e.t.length) % l.length]; clearTimeout(jokeT); jokeT = setTimeout(function () { joke = null; drawCtr(); }, 5000); }
var memo = {};
function put(id, html) {
    var el = $(id);
    if (!el)
        return;
    if (memo[id] && memo[id].el === el && memo[id].html === html)
        return;
    var f = document.activeElement, k = f && el.contains(f) ? f.dataset.k || f.dataset.a : null, sc = el.scrollTop, ic = el.querySelector('.scroll'), ist = ic ? ic.scrollTop : 0, iid = ic ? ic.id : '', inp = f && f.tagName == 'INPUT' && el.contains(f) ? [f.value, f.selectionStart] : null;
    el.innerHTML = html;
    memo[id] = { el: el, html: html };
    el.scrollTop = sc;
    if (ist && iid) {
        var n = el.querySelector('.scroll');
        if (n && n.id == iid)
            n.scrollTop = ist;
    }
    if (k) {
        var n = el.querySelector("[data-k=\"".concat(k, "\"],[data-a=\"").concat(k, "\"]"));
        if (n) {
            n.focus({ preventScroll: true });
            if (inp) {
                n.value = inp[0];
                try {
                    n.setSelectionRange(inp[1], inp[1]);
                }
                catch (e) { }
            }
        }
    }
}
var B = function (a, t, cls, d) {
    if (cls === void 0) { cls = ''; }
    if (d === void 0) { d = ''; }
    return "<button class=\"btn f ".concat(cls, "\" data-a=\"").concat(a, "\" ").concat(d, ">").concat(t, "</button>");
};
var wide = function () { return innerWidth > innerHeight * 1.12 && innerWidth >= 560; };
function draw() {
    var _a, _b;
    document.documentElement.classList.toggle('wide', wide());
    var r = Math.min(innerWidth, innerHeight);
    document.documentElement.style.fontSize = document.body.style.fontSize = (TV ? innerHeight / 40 : wide() ? clamp(innerHeight / 27, 13, 24) : clamp(r / 24.5, 14, 22)) + 'px';
    var f = { home: Home, setup: Setup, pin: Pin, who: Who, wait: function () { return '<div class="scroll"><div class="page" style="justify-content:center"><div class="spin"></div></div></div>'; } }[scr];
    if (f)
        put('app', f());
    else
        Game();
    Sheet();
    if (TV && (!((_b = (_a = document.activeElement) === null || _a === void 0 ? void 0 : _a.closest) === null || _b === void 0 ? void 0 : _b.call(_a, 'button,input')) || (!moved && scr == 'home' && !sheet)))
        focusFirst(!moved);
}
var LOGO = '<div class="logo">Multi<i>Poly</i></div>';
var RBT = '<svg class="rbt" viewBox="0 0 24 24"><g fill="#9FC3D6"><rect x="3" y="7" width="18" height="13" rx="4"/><rect x="11" y="2" width="2" height="5"/><circle cx="12" cy="2.500" r="2"/></g><circle cx="8.500" cy="13" r="2" fill="#16303F"/><circle cx="15.500" cy="13" r="2" fill="#16303F"/></svg>';
var back = function (a, t) { return "<div class=\"row\"><button class=\"iconb f\" data-a=\"".concat(a, "\" aria-label=\"Geri\">").concat(A.icon('back'), "</button><h2 class=\"grow\" style=\"font-size:1.35em\">").concat(t, "</h2></div>"); };
function Home() {
    var rs = home ? home.rooms : null, msg = store.get('msg');
    if (msg) {
        store.set('msg', '');
        setTimeout(function () { return toast(msg); }, 50);
    }
    var item = function (r) { return "<div class=\"srow\"><button class=\"sess f\" data-a=\"open\" data-id=\"".concat(r.id, "\" data-k=\"r").concat(r.id, "\"><div class=\"grow\"><div class=\"b big cut\">").concat(esc(r.name), "</div><div class=\"dim sm cut\">").concat(r.names.length ? esc(r.names.join(', ')) : 'Henüz oyuncu yok', "</div></div><span class=\"st\">").concat(r.where == 'copy' ? 'Kayıtlı' : r.over ? 'Bitti' : r.started ? (r.on ? "".concat(r.on, " ki\u015Fi oynuyor") : 'Yarım kaldı') : 'Oyuncu bekliyor', "</span></button>").concat(r.mine ? B('del', 'Sil', 's bad', "data-id=\"".concat(r.id, "\" data-k=\"x").concat(r.id, "\"")) : '', "</div>"); };
    var list = !rs ? '<div class="spin"></div>' : rs.length ? "<h3 class=\"dim\">A\u00E7\u0131k oyunlar</h3>".concat(rs.map(item).join('')) : '<div class="card mid dim">Açık oyun yok. Yeni bir oyun kurabilirsin.</div>';
    var btns = B('new', 'Yeni oyun kur', 'p w', 'data-k="new"') + (N && N.canScan() ? B('scan', A.icon('qr') + 'QR kod okut', 'w') : '');
    var qr = home && home.url && (TV || (N && wide())) ? "<div class=\"col\" style=\"width:15em;flex:none\"><div class=\"qrbox\">".concat(QR.svg(home.url + '/'), "</div><div class=\"mid dim sm\">Telefonunla okut, oyunu telefondan da kurabilirsin</div></div>") : '';
    var body = "<div>".concat(LOGO, "<div class=\"dim\">\u0130stanbul'da al, sat, kirala</div></div>");
    return "<div class=\"scroll\"><div class=\"page\" style=\"".concat(TV ? 'max-width:62em;justify-content:center' : '', "\">").concat(body).concat(qr ? "<div class=\"row\" style=\"gap:3em;align-items:flex-start;margin-top:1.5em\">".concat("<div class=\"col grow\">".concat(btns).concat(list, "</div>")).concat(qr, "</div>") : "<div class=\"col\" style=\"margin-top:.8em\">".concat(btns, "</div><div class=\"col\">").concat(list, "</div>"), "<div class=\"row\" style=\"justify-content:center;margin-top:auto\">").concat(B('prefs', 'Ayarlar', 's')).concat(B('help', 'Nasıl oynanır', 's')).concat(N ? B('exit', 'Oyun seçimi', 's') : '', "</div></div></div>");
}
var power = function (v, a, dis) { var r = home0().find(function (x) { return x.key == 'botLevel'; }); return r ? seg(a, r.key, r.choices.map(function (c) { return [c.v, c.t]; }), v.botLevel, dis) : ''; };
var MODES = [['classic', 'Klasik'], ['timed', 'Süreli'], ['custom', 'Özel']];
function newSetup() { var d = {}; home.spec.forEach(function (r) { return d[r.key] = r.def; }); return { role: TV ? 'board' : 'play', mode: 'classic', bots: 0, v: d, pin: String(1000 + Math.floor(Math.random() * 9000)), name: "".concat(new Date().toLocaleDateString('tr-TR', { day: 'numeric', month: 'long' }), " oyunu") }; }
var changed = function (v) { return home0().some(function (r) { return r.key != 'botLevel' && v[r.key] != r.def; }); }, home0 = function () { return (home && home.spec) || SPEC; };
var seg = function (a, k, choices, v, dis) { return "<div class=\"seg\">".concat(choices.map(function (c) { return "<button class=\"f ".concat(c[0] == v ? 'on' : '', "\" ").concat(dis ? 'disabled' : '', " data-a=\"").concat(a, "\" data-k=\"").concat(a).concat(k).concat(c[0], "\" data-key=\"").concat(k, "\" data-v=\"").concat(c[0], "\">").concat(c[1], "</button>"); }).join(''), "</div>"); };
var MKEYS = [['mMin', 'En ucuz yer'], ['mMax', 'En pahalı yer'], ['mStart', 'Başlangıç parası']], spec = function (k) { return home0().find(function (r) { return r.key == k; }); };
var mNext = function (v, k, d) { if (k == 'mStart') {
    var now_1 = v[k] || MK.start / 10, l_2 = spec(k).choices.map(function (c) { return c.v; }).filter(function (c) { return c && (d > 0 ? c > now_1 : c < now_1); });
    return l_2.length ? (d > 0 ? Math.min.apply(Math, __spreadArray([], __read(l_2), false)) : Math.max.apply(Math, __spreadArray([], __read(l_2), false))) : null;
} var l = spec(k).choices.map(function (c) { return c.v; }), x = l[l.indexOf(v[k]) + d]; return x == null || (k == 'mMin' && x >= v.mMax) || (k == 'mMax' && x <= v.mMin) ? null : x; };
function market(v, dis) {
    if (!v.money || !spec('mMin') || !real())
        return '';
    var st = v.mStart * 10, lands = SQ.filter(function (s) { return s.kind == 'LAND'; });
    var row = function (_a) {
        var _b = __read(_a, 2), k = _b[0], t = _b[1];
        var b = function (d) { return dis ? '' : "<button class=\"iconb f\" data-a=\"mstep\" data-key=\"".concat(k, "\" data-v=\"").concat(d, "\" data-k=\"").concat(k).concat(d, "\" ").concat(mNext(v, k, d) == null ? 'disabled' : '', " aria-label=\"").concat(d < 0 ? 'Azalt' : 'Artır', "\">").concat(d < 0 ? '−' : '+', "</button>"); };
        return "<div class=\"mrow\"><span class=\"grow\">".concat(t, "</span>").concat(b(-1), "<b class=\"gold mid\">").concat(k == 'mStart' ? tl(MK.start) + (st ? '' : '<small>otomatik</small>') : tl(v[k], 100), "</b>").concat(b(1), "</div>");
    };
    var bad = st && st < MK.auto * .45 ? 'Bu para az: çoğu yer alınamaz.' : st > MK.auto * 3 ? 'Bu para çok fazla: kimse kolay batmaz, oyun bitmek bilmez.' : '';
    return "<div class=\"card col mk\"><h3>\u0130stanbul piyasas\u0131</h3><p class=\"dim sm\">Fiyat ve kiralar 2026 semt ortalamalar\u0131ndan gelir. U\u00E7lar\u0131 de\u011Fi\u015Ftirirsen aradaki yerleri, kiralar\u0131 ve b\u00FCt\u00FCn tutarlar\u0131 oyun ayarlar.</p>".concat(MKEYS.map(row).join('')).concat(bad ? "<p class=\"badc sm\">".concat(bad, " \u00D6nerilen: ").concat(tl(MK.auto), ".</p>") : '').concat(st && !dis ? B('mauto', 'Önerileni seç', 's') : '', "<div class=\"mpre\">").concat([0, 7, 14, 21].map(function (i) { return lands[i]; }).map(function (s) { return "<div><div class=\"".concat(Y.cls(s.pic), "\"></div><b>").concat(s.name, "</b><span>").concat(tls(s.price), "</span><span class=\"dim\">kira ").concat(tls(s.rent[0]), "</span></div>"); }).join(''), "</div>").concat(!dis && MKEYS.some(function (_a) {
        var _b = __read(_a, 1), k = _b[0];
        return v[k] != spec(k).def;
    }) ? B('mreset', 'Piyasaya dön', 's') : '', "</div>");
}
var ruleList = function (v, a, dis, skip) { return home0().filter(function (r) { return r.info && !(v.money && r.key == 'startCash'); }).map(function (r) { return "<div class=\"rule ".concat(v[r.key] != r.def ? 'chg' : '', "\"><h3>").concat(r.title, "</h3><p class=\"dim sm\">").concat(r.info, "</p>").concat(seg(a, r.key, r.choices.map(function (c) { return [c.v, r.key == 'startCash' ? tl(c.v, 0) : r.money ? tl(amt(c.v)) : c.t]; }), v[r.key], dis), "</div>"); }).join(''); };
function Setup() {
    var s = setup;
    return "<div class=\"scroll\" id=\"su\"><div class=\"page\">".concat(back('home', 'Yeni oyun kur'), "\n  <div class=\"pick2\"><button class=\"opt f ").concat(s.role == 'board' ? 'on' : '', "\" data-a=\"srole\" data-v=\"board\">").concat(A.icon('board'), "<b>Sadece tahta</b><span class=\"dim sm\">Bu ekran yaln\u0131z tahtay\u0131 g\u00F6sterir. Herkes kendi telefonundan oynar.</span></button><button class=\"opt f ").concat(s.role == 'play' ? 'on' : '', "\" data-a=\"srole\" data-v=\"play\">").concat(A.icon('me'), "<b>Oyuncu + tahta</b><span class=\"dim sm\">Sen de bu cihazdan oynars\u0131n, tahta \u00F6teki sayfada durur.</span></button></div>\n  <div class=\"card col\"><div class=\"row\">").concat(RBT, "<h3 class=\"grow\">Bilgisayar rakip</h3></div><p class=\"dim sm\">Tek ba\u015F\u0131na oynamak ya da masay\u0131 kalabal\u0131kla\u015Ft\u0131rmak i\u00E7in. Zar atar, yer al\u0131r, art\u0131rmaya girer, teklif verir.</p>").concat(seg('sbots', 'b', [[0, 'Yok'], [1, '1'], [2, '2'], [3, '3'], [5, '5']], s.bots)).concat(s.bots ? power(s.v, 'srule') : '', "</div>\n  ").concat(home && home.online ? "<div class=\"card\"><h3>Online oyun: ".concat(esc(home.online), "</h3><p class=\"dim sm\">Kurunca online listede g\u00F6r\u00FCn\u00FCr. Ba\u015Fka evden, belirledi\u011Fin parolayla girilir.</p></div>") : '', "<div class=\"card col\" ").concat(home && home.online ? 'style="display:none"' : '', "><label class=\"col\" style=\"gap:.3em\"><span class=\"dim sm\">Oyunun ad\u0131</span><input class=\"inp f\" id=\"sname\" data-k=\"sname\" maxlength=\"24\" value=\"").concat(esc(s.name), "\"></label>\n  <div class=\"row\"><div class=\"grow\"><div class=\"dim sm\">\u015Eifre (4 rakam)</div><div class=\"pinline\">").concat(s.pin, "</div></div>").concat(B('spin', 'Değiştir', 's')).concat(B('spinr', 'Rastgele', 's'), "</div></div>\n  <div><h3 class=\"dim\" style=\"margin-bottom:.4em\">Kurallar</h3>").concat(seg('smode', 'm', MODES, s.mode), "<p class=\"dim sm\" style=\"margin:.5em .2em 0\">").concat({ classic: 'Orijinal kurallar. Son kalan oyuncu kazanır.', timed: 'Orijinal kurallar, süre dolunca en zengin oyuncu kazanır.', custom: 'Her ayarı kendin seçersin. Klasikten farklı olanlar sarı görünür.' }[s.mode], "</p></div>\n  ").concat(s.mode == 'timed' ? "<div class=\"card\">".concat(seg('srule', 'minutes', [[60, '60 dakika'], [90, '90 dakika'], [120, '120 dakika']], s.v.minutes), "</div>") : '', "\n  ").concat(s.mode == 'custom' ? "<div class=\"card\">".concat(ruleList(s.v, 'srule')).concat(changed(s.v) ? B('sclassic', 'Klasiğe dön', 's w') : '', "</div>") : '', "\n  ").concat(market(s.v), "\n  ").concat(B('create', 'Oyunu kur', 'p w'), "</div></div>");
}
function keypad() { return "<div class=\"keys\">".concat([1, 2, 3, 4, 5, 6, 7, 8, 9, 'Sil', 0, 'Tamam'].map(function (k) { return "<button class=\"btn f ".concat(k == 'Tamam' ? 'p' : '', "\" data-a=\"key\" data-k=\"key").concat(k, "\" data-v=\"").concat(k, "\" ").concat(k == 'Tamam' && pinText.length != 4 ? 'disabled' : '', ">").concat(k, "</button>"); }).join(''), "</div>"); }
var dots = function () { return "<div class=\"mid pinline\" style=\"font-size:2.4em\">".concat((pinText + '••••').slice(0, 4), "</div>"); };
var Pin = function () { return "<div class=\"scroll\"><div class=\"page\" style=\"justify-content:center\">".concat(LOGO, "<div class=\"card col mid\"><h2>").concat(esc(info.name || 'Oyunun şifresi'), "</h2><p class=\"").concat(info.bad ? 'badc' : 'dim', "\">").concat(info.bad ? 'Şifre yanlış, yeniden dene.' : 'Televizyonda ya da kuran kişinin telefonunda yazan 4 haneli şifreyi gir.', "</p>").concat(dots()).concat(keypad(), "</div>").concat(B('list', 'Oyun listesi', 's'), "</div></div>"); };
var pieces = function (sel, used) { return "<div class=\"pcs\">".concat(A.P.map(function (p, i) { return "<button class=\"f ".concat(sel == i ? 'on' : '', "\" ").concat(used.includes(i) ? 'disabled' : '', " data-a=\"piece\" data-k=\"pc").concat(i, "\" data-v=\"").concat(i, "\">").concat(A.piece(i, form.color)).concat(p[0], "</button>"); }).join(''), "</div>"); };
var colors = function (sel, used) { return "<div class=\"pcs cols\">".concat(A.COLORS.map(function (c, i) { return "<button class=\"f ".concat(sel == i ? 'on' : '', "\" ").concat(used.includes(i) ? 'disabled' : '', " data-a=\"color\" data-k=\"cl").concat(i, "\" data-v=\"").concat(i, "\" aria-label=\"Renk\"><i style=\"background:").concat(c, "\"></i></button>"); }).join(''), "</div>"); };
function free(list) { var up = list.map(function (s) { return s.piece; }), uc = list.map(function (s) { return s.color; }); if (up.includes(form.piece))
    form.piece = A.P.findIndex(function (_, i) { return !up.includes(i); }); if (uc.includes(form.color))
    form.color = A.COLORS.findIndex(function (_, i) { return !uc.includes(i); }); return [up, uc]; }
function Who() {
    var gone = info.seats.filter(function (s) { return !s.on; }), can = !info.started && !info.full, tab = whoTab || (info.seats.length && !can ? 'old' : gone.length ? null : 'new');
    var old = "<div class=\"col\">".concat(info.seats.map(function (s) { return "<button class=\"sess f\" data-a=\"claim\" data-id=\"".concat(s.id, "\" ").concat(s.on ? 'disabled style="opacity:.4"' : '', ">").concat(A.piece(s.piece, s.color), "<b class=\"grow big cut\">").concat(esc(s.name), "</b><span class=\"st\">").concat(s.on ? 'Bağlı' : 'Bu benim', "</span></button>"); }).join(''), "</div>");
    var b;
    if (tab == null)
        b = "<h2 class=\"mid\">Yeni oyuncu musun, geri mi d\u00F6n\u00FCyorsun?</h2>".concat(B('wtab', 'Yeni oyuncuyum', 'p w', 'data-v="new"')).concat(B('wtab', 'Geri dönüyorum', 'g w', 'data-v="old"'));
    else if (tab == 'old')
        b = "<h2>Hangisi sensin?</h2>".concat(info.seats.length ? old : '').concat(info.started && !gone.length ? '<p class="dim">Oyun başladı ve bütün oyuncular bağlı. Yalnız tahtayı izleyebilirsin.</p>' : '').concat(can ? B('wtab', 'Yeni oyuncuyum', 's', 'data-v="new"') : '');
    else {
        var _a = __read(free(info.seats), 2), up = _a[0], uc = _a[1];
        b = "<input class=\"inp f\" id=\"pname\" data-k=\"pname\" maxlength=\"14\" placeholder=\"Ad\u0131n\u0131 yaz\" value=\"".concat(esc(form.name), "\" autocomplete=\"off\"><h3 class=\"dim\">Piyonun</h3>").concat(pieces(form.piece, up), "<h3 class=\"dim\">Rengin</h3>").concat(colors(form.color, uc)).concat(B('join', 'Oyuna katıl', 'p w')).concat(gone.length ? B('wtab', 'Geri dönüyorum', 's', 'data-v="old"') : '');
    }
    return "<div class=\"scroll\"><div class=\"page\"><div class=\"mid\">".concat(LOGO, "<div class=\"dim\">").concat(esc(info.name), "</div></div><div class=\"card col\">").concat(b, "</div>").concat(B('watch', A.icon('board') + 'Yalnız tahtayı göster', 's'), "</div></div>");
}
var played = {};
function Game() {
    var v = V;
    if (!v)
        return put('app', '<div class="spin" style="margin-top:40vh"></div>');
    var bd = role == 'board', sp = !bd && wide(), key = bd ? 'b' : sp ? 's' : 'p';
    if (!$('g') || $('g').dataset.k != key) {
        var top = '<div class="top" id="top"></div>', bar = '<div class="bar" id="bar"></div>';
        var pgs = "<div class=\"pg bd\"><div class=\"boardw\" id=\"bw\"><div class=\"board\" id=\"board\"><div id=\"sqs\"></div><div class=\"ctr\" id=\"ctr\"></div><div id=\"owns\"></div><div id=\"toks\"></div><div id=\"fl\"></div></div></div></div>";
        put('app', bd ? "<div class=\"game\" id=\"g\" data-k=\"b\"><div class=\"pages\" id=\"pages\">".concat(pgs, "</div></div>") : sp ? "<div class=\"game split\" id=\"g\" data-k=\"s\"><div class=\"pages grow\" id=\"pages\">".concat(pgs, "</div><div class=\"right\">").concat(top, "<div class=\"pg pl\" id=\"pl\"></div>").concat(bar, "</div></div>")
            : "<div class=\"game\" id=\"g\" data-k=\"p\">".concat(top, "<div class=\"pages\" id=\"pages\">").concat(pgs, "<div class=\"pg pl\" id=\"pl\"></div></div>").concat(bar, "<div class=\"tabs\" id=\"tabs\"></div></div>"));
        var ps_1 = $('pages');
        if (key == 'p') {
            ps_1.addEventListener('scroll', function () { if (Date.now() < going)
                return; var p = ps_1.scrollLeft > ps_1.clientWidth / 2 ? 'pl' : 'bd'; if (p != page) {
                page = p;
                drawTabs();
            } }, { passive: true });
            requestAnimationFrame(function () { return gotoPage(page, true); });
        }
        geoKey = '';
    }
    if (!bd) {
        Top();
        drawBar();
        if (!sp)
            drawTabs();
        put('pl', v.g ? Player() : Lobby());
    }
    drawBoard();
    confetti(v.g && v.g.over);
}
var going = 0;
function gotoPage(p) {
    page = p;
    var ps = $('pages');
    if (!ps || $('g').dataset.k != 'p')
        return;
    var go = function () { ps.scrollLeft = p == 'pl' ? ps.clientWidth : 0; };
    going = Date.now() + 250;
    go();
    drawTabs();
    setTimeout(function () { if (page == p)
        go(); }, 200);
}
function Top() {
    var v = V, m = me();
    put('top', "".concat(m ? A.piece(m.piece, m.color) : '', "<div class=\"grow\"><div class=\"b cut\">").concat(esc(m ? m.name : v.name), "</div>").concat(m && v.g ? "<div class=\"cash\">".concat(m.cash != null ? tl(m.cash) : '', "</div>") : "<div class=\"dim sm cut\">".concat(esc(v.name), "</div>"), "</div>").concat(v.rules.minutes && v.g ? "<span class=\"dim sm b\" data-clock></span>" : '', "<button class=\"iconb f\" data-a=\"invite\" aria-label=\"QR kod\">").concat(A.icon('qr'), "</button><button class=\"iconb f\" data-a=\"menu\" aria-label=\"Men\u00FC\">").concat(A.icon('menu'), "</button>"));
}
function drawTabs() {
    if (!$('tabs') || !V)
        return;
    var n = V.g ? V.g.offers.filter(function (o) { return o.to == V.me; }).length : 0, my = V.g && V.g.wait == V.me && !V.g.over && page == 'bd';
    put('tabs', "<button class=\"".concat(page == 'bd' ? 'on' : '', "\" data-a=\"page\" data-v=\"bd\">").concat(A.icon('board'), "Tahta</button><button class=\"").concat(page == 'pl' ? 'on' : '', "\" data-a=\"page\" data-v=\"pl\">").concat(A.icon('me'), "Oyuncu").concat(n ? "<span class=\"bdg\">".concat(n, "</span>") : '', "</button>").concat(chatOn ? "<button data-a=\"chat\">".concat(A.icon('chat'), "Sohbet").concat(chatN ? "<span class=\"bdg\">".concat(chatN, "</span>") : '', "</button>") : ''));
}
var nm = function (id) { var s = seat(id); return s ? esc(s.name) : ''; };
function todo() {
    var v = V, g = v.g, m = me(), r = v.rules;
    if (!g) {
        var k = v.seats.filter(function (s) { return !s.bot; }).length, c_2 = v.seats.length - k;
        if (v.boss && k == 1)
            return { say: c_2 ? 'Arkadaşını bekle ya da hemen başla' : 'Arkadaşını bekle ya da tek başına oyna', b: c_2 ? B('start', c_2 > 1 ? "".concat(c_2, " bilgisayara kar\u015F\u0131 ba\u015Fla") : 'Bilgisayara karşı başla', 'p') : B('solo', '3 bilgisayara karşı başla', 'p') };
    }
    if (!g)
        return v.boss ? { say: v.seats.some(function (s) { return !s.bot; }) ? "".concat(v.seats.length, " oyuncu haz\u0131r") : 'Başlamak için bir oyuncu telefonuyla katılmalı', b: B('start', 'Oyunu başlat', 'p', v.seats.some(function (s) { return !s.bot; }) ? '' : 'disabled') } : { say: 'Oyunu kuran başlatınca oyun açılacak' };
    if (g.over)
        return { say: "Kazanan: ".concat(nm(g.rank[0])), b: v.boss ? B('again', 'Aynı kadroyla yeni oyun', 'p') : '' };
    if (v.gather) {
        var w = v.seats.filter(function (s) { return !s.on && !s.out; }).map(function (s) { return esc(s.name); });
        return { say: "Beklenen: ".concat(w.join(', ')).concat(gatherEnd ? '<div class="dim sm" data-ge></div>' : ''), b: B('go', 'Beklemeden devam et', 'p') };
    }
    if (m && m.out)
        return { say: 'Oyundan çıktın, tahtayı izleyebilirsin' };
    if (g.debt) {
        var d = g.debt;
        if (d.who == v.me)
            return { mine: 1, say: "<span class=\"badc b\">".concat(tl(d.amt), " \u00F6demen gerekiyor</span> (").concat(esc(d.why), "). Eksik: ").concat(tl(d.amt - m.cash)), b: B('raise', 'Para bul', 'p') + B('broke', 'İflas et', 'bad') };
        return { say: "".concat(nm(d.who), " borcu i\u00E7in para ar\u0131yor: ").concat(tl(d.amt)) };
    }
    if (g.au) {
        var a_1 = g.au, s = SQ[a_1.sq], cd = '<b data-cd></b>', say_1 = "".concat(a_1.house ? "Bankadaki son ".concat(g.level[a_1.sq] == r.hotelAt ? 'otel' : 'ev') : "A\u00E7\u0131k art\u0131rma: <b>".concat(s.name, "</b>"), " ").concat(a_1.by >= 0 ? ", ".concat(nm(a_1.by), " ").concat(tl(a_1.high)) : '', " ").concat(cd);
        if (!m)
            return { say: say_1 };
        if (a_1.by == v.me)
            return { say: "En y\u00FCksek teklif senin: ".concat(tl(a_1.high), " ").concat(cd) };
        if (a_1.passed.includes(v.me))
            return { say: "".concat(say_1, ". \u00C7ekildin") };
        var inc = real() ? MK.steps : a_1.high < 100 ? [10, 25, 50] : [10, 50, 100], b = inc.filter(function (i) { return a_1.high + i <= m.cash; }).map(function (i) { return B('bid', "".concat(real() ? tls(a_1.high + i) : tl(a_1.high + i)).concat(a_1.high ? "<small>+".concat(tls(i), "</small>") : ''), 'p', "data-v=\"".concat(a_1.high + i, "\" data-k=\"bid").concat(i, "\"")); });
        if (!b.length && a_1.high < m.cash)
            b.push(B('bid', tl(m.cash), 'p', "data-v=\"".concat(m.cash, "\"")));
        return { mine: 1, say: say_1, b: b.join('') + B('act', 'Çekil', '', 'data-v="pass"') };
    }
    var c = seat(g.turn);
    if (g.turn != v.me)
        return { say: "<span class=\"who\">".concat(A.piece(c.piece, c.color), "<b>").concat(nm(g.turn), "</b></span> ").concat(c.on ? { ROLL: c.jail ? 'zindandan çıkmayı deniyor' : 'zar atacak', BUY: "".concat(SQ[c.pos].name, " i\u00E7in karar veriyor"), CARD: 'kartını okuyor' }[g.phase] || 'sırasını bitiriyor' : c.away ? 'sırada, uygulaması arka planda' : 'sırada, bağlantısı yok'), b: g.idle && m && c.on ? B('nudge', "".concat(nm(g.turn), " yerine zorunlu hamleyi yap")) : '' };
    if (sent == g.step || (pumping && latest == null && rolling))
        return { mine: 0, say: '…' };
    var X = function (a, t, cls, dis) { return B('act', t, cls, "data-v=\"".concat(a, "\" data-k=\"x").concat(a, "\" ").concat(dis ? 'disabled' : '')); };
    if (g.phase == 'ROLL')
        return m.jail ? { mine: 1, say: "Zindandas\u0131n, ".concat(m.jail, ". deneme. \u00C7ift atarsan \u00E7\u0131kars\u0131n"), b: X('roll', 'Zar at', 'p') + X('payjail', tl(amt(r.jailFine)) + ' öde', '', m.cash < amt(r.jailFine)) + (m.free ? X('cardjail', 'Kartı kullan') : '') } : { mine: 1, say: g.dice[0] == g.dice[1] && g.dice[0] && g.log.some(function (e) { return e.t == 'dice' && e.p == v.me && e.n > lastTurn(g); }) ? 'Çift attın, bir daha!' : '<b class="gold">Sıra sende</b>', b: X('roll', 'Zar at', 'p') };
    if (g.phase == 'BUY') {
        var s = SQ[m.pos];
        return { mine: 1, say: "<b>".concat(s.name, "</b> sahipsiz").concat(m.cash < s.price ? '. <span class="badc">Paran yetmiyor</span>' : ''), b: X('buy', "Sat\u0131n al, ".concat(tl(s.price)), 'p', m.cash < s.price) + X('decline', r.auction ? 'Açık artırmaya bırak' : 'Alma') };
    }
    if (g.phase == 'CARD')
        return { mine: 1, say: page == 'pl' || wide() ? esc(g.card.x) : 'Kartını oku', b: X('ok', 'Tamam', 'p') };
    return { mine: 1, say: '<b class="gold">Sıra hâlâ sende.</b> Ev dikebilir, teklif verebilirsin', b: X('end', 'Sırayı bitir', 'p') };
}
var lastTurn = function (g) { var t = g.log.filter(function (e) { return e.t == 'turn' || e.t == 'start'; }); return t.length ? t[t.length - 1].n : 0; };
function drawBar() { if (!$('bar') || !V)
    return; var t = todo(); $('bar').classList.toggle('mine', !!t.mine); put('bar', "<div class=\"say\">".concat(t.say).concat(turnEnd && t.mine ? ' <b class="gold" data-te></b>' : '', "</div>").concat(t.b ? "<div class=\"btns\">".concat(t.b, "</div>") : '')); tickers(); }
function plRow(s) {
    var g = V.g, n = g ? g.owner.filter(function (o) { return o == s.id; }).length : 0;
    return "<div class=\"plr ".concat(g && g.wait == s.id ? 'on' : '', " ").concat(s.out ? 'out' : '', "\">").concat(A.piece(s.piece, s.color), "<b class=\"grow cut\">").concat(esc(s.name), "</b>").concat(s.bot ? RBT : '').concat(s.out ? '<span class="tag">Çıktı</span>' : s.jail ? '<span class="tag">Zindanda</span>' : !s.on ? "<span class=\"tag\">".concat(s.away ? 'Arka planda' : 'Bağlı değil', "</span>") : '').concat(g ? "<span class=\"cnt\">".concat(n, " tapu</span>") : '', "</div>");
}
var link = function () { return GUEST ? Sohbet.link("&s=".concat(V.id, "&p=").concat(V.pin)) : "".concat(location.hostname == '127.0.0.1' || location.hostname == 'localhost' ? (N && N.lan()) || location.origin : location.origin, "/?s=").concat(V.id, "&p=").concat(V.pin); };
var qrCard = function () { return "<div class=\"qrbox\">".concat(QR.svg(link()), "</div>"); };
var geoKey = '', G = null;
function geo() {
    var w = $('bw'), W0 = w.clientWidth, H0 = w.clientHeight, bd = role == 'board';
    if (!W0 || !H0)
        return null;
    var p = TV ? 14 : 6;
    var W = W0 - 2 * p, H = H0 - 2 * p, cw, ch;
    var ratio = W / H;
    if (ratio > 1.3) {
        if (!bd)
            W = Math.min(W, H * 1.45);
        cw = W * .105;
        ch = H * .142;
    }
    else if (ratio < .85) {
        H = Math.min(H, W * 1.72);
        cw = W * .168;
        ch = W * .205;
    }
    else {
        cw = W * .135;
        ch = H * .135;
    }
    var tw = (W - 2 * cw) / 9, th = (H - 2 * ch) / 9, u = Math.min(tw, th * 1.25, cw), fs = clamp(Math.min(cw / 6.3, th / 2.5), 6.5, 30), gap = clamp(u * .035, 1, 4);
    var at = function (i) { var k = i % 10, s = Math.floor(i / 10); if (s == 0)
        return k == 0 ? [W - cw, H - ch, cw, ch] : [W - cw - k * tw, H - ch, tw, ch]; if (s == 1)
        return k == 0 ? [0, H - ch, cw, ch] : [0, H - ch - k * th, cw, th]; if (s == 2)
        return k == 0 ? [0, 0, cw, ch] : [cw + (k - 1) * tw, 0, tw, ch]; return k == 0 ? [W - cw, 0, cw, ch] : [W - cw, ch + (k - 1) * th, cw, th]; };
    return { W: W, H: H, cw: cw, ch: ch, tw: tw, th: th, u: u, fs: fs, gap: gap, at: at, vert: tw < fs * 4.3 };
}
var KIC = { START: 'start', STATION: 'train', UTILITY: 'bolt', TAX: 'tax', LUCK: 'luck', LOCAL: 'local', JAIL: 'jail', PARK: 'tea', GOJAIL: 'jail' };
var sicon = function (i) { return i == 28 ? 'drop' : i == 25 || i == 35 ? 'ferry' : i == 30 ? 'go' : KIC[SQ[i].kind]; };
var sqMemo = [];
function tile(g, st, o, s, i) {
    var _a = __read(g.at(i), 4), x = _a[0], y = _a[1], w0 = _a[2], h0 = _a[3], gp = g.gap / 2, w = w0 - 2 * gp, h = h0 - 2 * gp, sd = Math.floor(i / 10), cor = i % 10 == 0, side = sd % 2 == 1 && !cor, narrow = !cor && !side && w < 46, land = s.kind == 'LAND', own = o && o[i] >= 0 ? seat(o[i]) : null, lv = st ? st.level[i] : 0, mo = st && st.mort[i];
    var inner = ['top', 'right', 'bottom', 'left'][sd], bw = land ? Math.max(side ? w * .13 : h * (narrow ? .17 : .2), 7) : 0, pad = { top: 0, right: 0, bottom: 0, left: 0 };
    if (land)
        pad[inner] = bw;
    var W = w - pad.left - pad.right, words = s.name.split(' '), two = words.length > 1 && !side && !narrow || (cor && words.length > 1), len = two ? Math.max.apply(Math, __spreadArray([], __read(words.map(function (z) { return z.length; })), false)) : s.name.length;
    var fs = narrow ? 0 : Math.min(g.fs * (cor ? 1 : 1.02), W * .94 / (len * .585), (h - pad.top - pad.bottom) * (two ? .2 : side ? (lv ? .27 : .34) : .24)), rw = own ? 1 + g.u * .05 : 1, low = sd == 0 || side || i == 10 ? rw : 0, sh = narrow ? 0 : fs * (two ? 2.25 : 1.32) + low;
    var band = land ? "<div class=\"band\" style=\"".concat(inner == 'top' || inner == 'bottom' ? 'left:0;right:0;height' : 'top:0;bottom:0;width', ":").concat(bw, "px;").concat(inner, ":0;--g:").concat(A.GROUPS[s.group], ";\"></div>") : '';
    var nb = lv == 5 ? 1 : lv, cols = narrow ? Math.min(nb, 2) : nb, aw = w - pad.left - pad.right, ah = h - pad.top - pad.bottom - sh, hs = nb ? Math.min((aw - 6) / cols, (ah - 3) / Math.ceil(nb / cols), g.u * (lv == 5 ? .85 : .66)) : 0;
    var homes = nb ? "<div class=\"hsb\" style=\"top:".concat(pad.top, "px;right:").concat(pad.right, "px;left:").concat(pad.left, "px;bottom:").concat(pad.bottom + sh, "px;align-items:").concat(['flex-start', 'center', 'flex-end', 'center'][sd], ";--hs:").concat(hs.toFixed(1), "px\"><div style=\"width:").concat((hs * cols + 4).toFixed(1), "px\">").concat(lv == 5 ? A.build(1) : A.build(0).repeat(lv), "</div></div>") : '';
    var price = nb ? '' : s.price && !cor ? (mo ? 'İpotekli' : tls(s.price)) : i == 20 && st && st.pot ? tls(st.pot) : '', pf = narrow ? Math.min(g.fs * .8, w / (price.length * .66)) : Math.max(fs * .74, 7), out = sd == 3 ? 'right' : 'left';
    return ["left:".concat(x + gp, "px;top:").concat(y + gp, "px;width:").concat(w, "px;height:").concat(h, "px;").concat(own ? "--o:".concat(A.COLORS[own.color]) : ''), "".concat(cor ? 'corner' : '', " ").concat(mo ? 'mort' : '', " ").concat(own ? 'owned' : '', " ").concat(sd == 0 || cor ? '' : ''), "<div class=\"".concat(Y.cls(SQ[i].pic), "\" style=\"top:").concat(pad.top, "px;right:").concat(pad.right, "px;left:").concat(pad.left, "px;bottom:").concat(pad.bottom + sh, "px;background-position:").concat(Y.focus(SQ[i].pic), "% 50%\"></div>").concat(band).concat(sh ? "<div class=\"nm\" style=\"height:".concat(sh, "px;padding-bottom:").concat(low, "px;bottom:").concat(pad.bottom, "px;left:").concat(pad.left, "px;right:").concat(pad.right, "px;font-size:").concat(fs.toFixed(1), "px\">").concat(two ? words.join('<br>') : s.name, "</div>") : '').concat(price ? "<div class=\"pr ".concat(mo ? 'ip' : '', "\" style=\"font-size:").concat(pf.toFixed(1), "px;").concat(narrow ? "left:0;right:0;bottom:".concat(pad.bottom + low, "px") : "".concat(out, ":").concat(pad[out] + 3, "px;top:").concat(pad.top + 3, "px"), "\" ").concat(narrow ? 'data-n' : '', ">").concat(price, "</div>") : '').concat(homes, "<div class=\"ring\"></div>")];
}
var measured = false;
var lite = function (on) { return document.documentElement.classList.toggle('lite', on || !prefs.fancy); };
var weak = !!(N && N.weak && N.weak());
if (weak)
    lite(true);
var frames = function (ms) { return new Promise(function (r) { var n = 0; var t = performance.now(), f = function () { n++; if (performance.now() - t < ms)
    requestAnimationFrame(f);
else
    r(n * 1000 / (performance.now() - t)); }; requestAnimationFrame(f); }); };
function measure() {
    return __awaiter(this, void 0, void 0, function () {
        var _a;
        return __generator(this, function (_b) {
            switch (_b.label) {
                case 0:
                    if (measured || prefs.full || !prefs.fancy)
                        return [2];
                    measured = true;
                    if (weak)
                        return [2, lite(true)];
                    return [4, sleep(6000)];
                case 1:
                    _b.sent();
                    _a = !document.hidden;
                    if (!_a) return [3, 3];
                    return [4, frames(3000)];
                case 2:
                    _a = (_b.sent()) < 4;
                    _b.label = 3;
                case 3:
                    if (_a)
                        lite(true);
                    return [2];
            }
        });
    });
}
function drawBoard() {
    var g = geo();
    if (!g)
        return;
    G = g;
    measure();
    var el = $('board');
    var k = [g.W, g.H].join();
    if (k != geoKey) {
        geoKey = k;
        el.style.width = g.W + 'px';
        el.style.height = g.H + 'px';
        el.style.setProperty('--u', g.u + 'px');
        el.style.setProperty('--fs', g.fs + 'px');
        el.style.setProperty('--ts', wide() ? .74 : .86);
        var c = $('ctr'), m = g.gap * 1.5;
        Object.assign(c.style, { left: g.cw + m + 'px', top: g.ch + m + 'px', width: g.W - 2 * g.cw - 2 * m + 'px', height: g.H - 2 * g.ch - 2 * m + 'px' });
        c.style.setProperty('--cf', (role == 'board' ? clamp((g.H - 2 * g.ch) / 31, 9, 30) : clamp(Math.min((g.W - 2 * g.cw) / 19, (g.H - 2 * g.ch) / 17), 9, 24)) + 'px');
    }
    var st = V.g, o = st ? st.owner : null;
    var box = $('sqs');
    if (box.children.length != 40) {
        box.innerHTML = SQ.map(function (_, i) { return "<div data-a=\"sq\" data-id=\"".concat(i, "\" id=\"q").concat(i, "\"></div>"); }).join('');
        sqMemo = [];
    }
    SQ.forEach(function (s, i) { var _a = __read(tile(g, st, o, s, i), 3), style = _a[0], cls = _a[1], html = _a[2], k = style + cls + html; if (sqMemo[i] === k)
        return; sqMemo[i] = k; var e = $('q' + i); e.setAttribute('style', style); e.className = 'sq ' + cls; e.innerHTML = html; });
    $('ctr').style.setProperty('--in', st ? ownD() * 1.25 + 'px' : '0px');
    drawOwn();
    markHot();
    drawTok();
    drawCtr();
    drawMoney();
}
var ownD = function () { return G.u * (wide() ? .54 : .76); };
var ownMemo = '';
function drawOwn() {
    var el = $('owns'), g = V && V.g;
    if (!el || !G)
        return;
    var d = ownD(), dik = G.at(11)[3] > G.at(1)[2];
    var h = !g ? '' : g.owner.map(function (o, i) {
        var s = o >= 0 ? seat(o) : null;
        if (!s)
            return '';
        var _a = __read(G.at(i), 4), x = _a[0], y = _a[1], w = _a[2], ht = _a[3];
        var sd = Math.floor(i / 10), v = sd % 2 == 1;
        if ((i % 10 == 1 || i % 10 == 9) && v == dik) {
            var ileri = (i % 10 == 1) == (sd > 1);
            if (v) {
                ht -= d;
                if (ileri)
                    y += d;
            }
            else {
                w -= d;
                if (ileri)
                    x += d;
            }
        }
        var l = Math.min((v ? ht : w) * .94, d * 1.9), _b = __read([[x + w / 2 - l / 2, y - d], [x + w, y + ht / 2 - l / 2], [x + w / 2 - l / 2, y + ht], [x - d, y + ht / 2 - l / 2]][sd], 2), px = _b[0], py = _b[1];
        return "<div class=\"own o".concat(sd, " ").concat(g.mort[i] ? 'm' : '', "\" style=\"left:").concat(px.toFixed(1), "px;top:").concat(py.toFixed(1), "px;width:").concat((v ? d : l).toFixed(1), "px;height:").concat((v ? l : d).toFixed(1), "px;--o:").concat(A.COLORS[s.color], ";--p:").concat((d * .94).toFixed(1), "px\">").concat(A.piece(s.piece, s.color), "</div>");
    }).join('');
    if (ownMemo !== h || !el.firstChild) {
        ownMemo = h;
        el.innerHTML = h;
    }
}
function center(i, k, n) {
    if (k === void 0) { k = 0; }
    if (n === void 0) { n = 1; }
    var _a = __read(G.at(i), 4), x = _a[0], y = _a[1], w = _a[2], h = _a[3], sz = G.u * (wide() ? .74 : .86), sd = Math.floor(i / 10), cor = i % 10 == 0, per = Math.min(n, 3), row = Math.floor(k / 3), inRow = Math.min(per, n - row * 3), al = (k % 3 - (inRow - 1) / 2) * sz * .66, dep = row * sz * .74 + (V && V.g && V.g.owner[i] >= 0 ? ownD() + sz * .3 : 0);
    if (cor) {
        var sx = i == 10 || i == 20 ? 1 : -1, sy = i == 20 || i == 30 ? 1 : -1;
        return [x + w / 2 + sx * (w * .3 + dep) - sz / 2 + al * .8, y + h / 2 + sy * h * .32 - sz / 2 - al * .8 * sx * sy];
    }
    var _b = __read([[x + w / 2 + al, y - dep], [x + w + dep, y + h / 2 + al], [x + w / 2 + al, y + h + dep], [x - dep, y + h / 2 + al]][sd], 2), px = _b[0], py = _b[1];
    return [px - sz / 2, py - sz / 2];
}
function drawTok(sec) {
    var e_9, _a, e_10, _b;
    var t = $('toks');
    if (!t || !G)
        return;
    var L = V && V.g ? V.seats.filter(function (s) { return pos[s.id] != null && !s.out; }) : [];
    var _loop_8 = function (c) {
        if (!L.some(function (s) { return 'k' + s.id == c.id; }))
            c.remove();
    };
    try {
        for (var _c = __values(Array.from(t.children)), _d = _c.next(); !_d.done; _d = _c.next()) {
            var c = _d.value;
            _loop_8(c);
        }
    }
    catch (e_9_1) { e_9 = { error: e_9_1 }; }
    finally {
        try {
            if (_d && !_d.done && (_a = _c.return)) _a.call(_c);
        }
        finally { if (e_9) throw e_9.error; }
    }
    var _loop_9 = function (s) {
        var e = $('k' + s.id);
        if (!e) {
            e = document.createElement('div');
            e.id = 'k' + s.id;
            e.innerHTML = A.piece(s.piece, s.color);
            t.append(e);
        }
        var same = L.filter(function (z) { return pos[z.id] == pos[s.id]; }), _e = __read(center(pos[s.id], same.indexOf(s), same.length), 2), x = _e[0], y = _e[1];
        e.className = "tok ".concat(V.g.turn == s.id && !V.g.over ? 'turn' : '', " ").concat(s.on ? '' : 'off');
        e.style.setProperty('--mv', (sec || .3) / (prefs.speed || 9) + 's');
        e.style.transform = "translate(".concat(x, "px,").concat(y, "px)");
    };
    try {
        for (var L_1 = __values(L), L_1_1 = L_1.next(); !L_1_1.done; L_1_1 = L_1.next()) {
            var s = L_1_1.value;
            _loop_9(s);
        }
    }
    catch (e_10_1) { e_10 = { error: e_10_1 }; }
    finally {
        try {
            if (L_1_1 && !L_1_1.done && (_b = L_1.return)) _b.call(L_1);
        }
        finally { if (e_10) throw e_10.error; }
    }
}
function markHot() { document.querySelectorAll('.sq.hot').forEach(function (e) { return e.classList.remove('hot'); }); var h = V && V.g ? V.g.au ? V.g.au.sq : V.g.phase == 'BUY' ? (seat(V.g.turn) || {}).pos : hot : -1; if (h >= 0 && $('q' + h))
    $('q' + h).classList.add('hot'); hot = -1; }
function drawMoney() {
    var e_11, _a, e_12, _b;
    var f = $('fl');
    if (!f || !G)
        return;
    var _loop_10 = function (c) {
        if (c.id && !money.some(function (m) { return 'm' + m.k == c.id; }))
            c.remove();
    };
    try {
        for (var _c = __values(Array.from(f.children)), _d = _c.next(); !_d.done; _d = _c.next()) {
            var c = _d.value;
            _loop_10(c);
        }
    }
    catch (e_11_1) { e_11 = { error: e_11_1 }; }
    finally {
        try {
            if (_d && !_d.done && (_a = _c.return)) _a.call(_c);
        }
        finally { if (e_11) throw e_11.error; }
    }
    try {
        for (var money_1 = __values(money), money_1_1 = money_1.next(); !money_1_1.done; money_1_1 = money_1.next()) {
            var m = money_1_1.value;
            if (!$('m' + m.k) && m.p != null) {
                var _e = __read(G.at(m.p), 4), x = _e[0], y = _e[1], w = _e[2], h = _e[3], d = document.createElement('div');
                d.className = 'money ' + (m.neg ? 'neg' : '');
                d.id = 'm' + m.k;
                d.textContent = m.txt;
                d.style.left = clamp(x + w / 2, G.fs * 4, G.W - G.fs * 4) + 'px';
                d.style.top = y + h / 2 + 'px';
                f.append(d);
            }
        }
    }
    catch (e_12_1) { e_12 = { error: e_12_1 }; }
    finally {
        try {
            if (money_1_1 && !money_1_1.done && (_b = money_1.return)) _b.call(money_1);
        }
        finally { if (e_12) throw e_12.error; }
    }
}
var dice = function () { return "<div class=\"dice ".concat(rolling ? 'rolling' : '', "\">").concat((rolling ? [0, 1].map(function (k) { return "<div class=\"tum\">".concat([3, 6, 2, 5].map(function (_, j, l) { return A.cube(l[(j + k) % 4], k); }).join(''), "</div>"); }) : (faces[0] ? faces : [6, 5]).map(A.cube)).join(''), "</div>"); };
var flipped = '';
var kart = function (c) { var k = c.id + ':' + V.g.step, first = flipped != k; flipped = k; return "<div class=\"kart3 ".concat(c.deck ? 'mu' : 'ki', " ").concat(first ? 'new' : '', "\"><div class=\"kin\"><div class=\"kf\"><div class=\"kt\">").concat(c.deck ? 'Muhtarlık' : 'Kısmet', "</div><div class=\"kp ").concat(Y.card(c.id), "\"></div><div class=\"kx\">").concat(esc(c.x), "</div><div class=\"kn\">MultiPoly</div></div><div class=\"kb\"><span>").concat(A.icon(c.deck ? 'local' : 'luck'), "</span></div></div></div>"); };
var podium = function () { var r = V.g.rank, o = [r[1], r[0], r[2]].filter(function (x) { return x != null; }); return "<div class=\"pod\">".concat(o.map(function (id) { var s = seat(id), k = r.indexOf(id); return "<div>".concat(A.piece(s.piece, s.color), "<b>").concat(esc(s.name), "</b>").concat(s.worth ? "<span class=\"sm gold b\">".concat(tl(s.worth), "</span>") : '', "<div class=\"st\" style=\"height:").concat([4.6, 3.3, 2.4][k], "em;background:linear-gradient(").concat(['#FFE08A,#E0A020', '#F2F7FA,#9DB2C0', '#F0BE95,#B06A38'][k], ")\">").concat(k + 1, "</div></div>"); }).join(''), "</div>"); };
function drawCtr() {
    if (!$('ctr') || !V)
        return;
    var v = V, g = v.g, bd = role == 'board', bub = joke ? "<div class=\"bub\">".concat(esc(joke), "</div>") : '';
    var lgo = '<div class="lgo">Multi<i>Poly</i></div>', mid = !g ? '' : g.over ? podium() : g.card && !rolling ? kart(g.card) : dice();
    if (!bd)
        return put('ctr', "".concat(A.skyline(1), "<div class=\"in\">").concat(g ? "".concat(mid).concat(bub).concat(g.over || wide() ? '' : "<div class=\"lg\" style=\"width:100%\">".concat(g.log.slice(-3).reverse().map(function (e) { return "<div>".concat(esc(e.x), "</div>"); }).join(''), "</div>")).concat(wide() || g.over ? '' : lgo) : "".concat(lgo, "<div class=\"dim\">").concat(v.seats.length, " oyuncu haz\u0131r</div>"), "</div>")), tickers();
    var t = todo(), menu = "<div class=\"row wrap\" style=\"justify-content:center\">".concat(t.b || '').concat(B('menu', A.icon('menu') + 'Menü', 's'), "</div>");
    var inv = "<div class=\"col\" style=\"gap:.35em\"><div class=\"qrbox\" style=\"width:min(100%,11.5em);margin:0 auto\">".concat(QR.svg(link()), "</div><div class=\"mid sm\">Okut ve kat\u0131l").concat(Sohbet.info ? '' : ". \u015Eifre <b class=\"gold\" style=\"letter-spacing:.12em\">".concat(v.pin, "</b>"), "</div></div>");
    if (!g)
        return put('ctr', "".concat(A.skyline(1), "<div class=\"lobby\"><div style=\"width:15em\" class=\"col\"><div class=\"qrbox\">").concat(QR.svg(link()), "</div>").concat(Sohbet.info ? Sohbet.card() : "<div class=\"mid\">\u015Eifre <span class=\"pinline\">".concat(v.pin, "</span></div>"), "</div><div class=\"col\"><div class=\"lgo\" style=\"font-size:2.4em\">Multi<i>Poly</i></div><div class=\"big\">").concat(v.seats.length ? 'Katılanlar' : 'Telefonunla kodu okut, oyuna katıl', "</div><div style=\"display:grid;grid-template-columns:1fr 1fr;gap:.5em\">").concat(v.seats.map(plRow).join(''), "</div><div class=\"dim\">").concat(t.say, "</div>").concat(menu.replace('justify-content:center', ''), "</div></div>"));
    put('ctr', "".concat(A.skyline(1), "<div class=\"tv3\"><div><div class=\"pls\">").concat(v.seats.map(plRow).join(''), "</div></div><div style=\"align-items:center;justify-content:center;text-align:center\">").concat(v.rules.minutes && !g.over ? '<div class="dim b" data-clock></div>' : '').concat(mid).concat(g.au ? auBox(g.au) : '').concat(bub, "<div class=\"big b\">").concat(t.say, "</div>").concat(menu, "</div><div>").concat(inv, "<div class=\"lg grow\">").concat(g.log.slice(-8).reverse().map(function (e) { return "<div>".concat(esc(e.x), "</div>"); }).join(''), "</div></div></div>"));
    tickers();
}
var auBox = function (a) { return "<div class=\"kart au\"><div class=\"kp ".concat(Y.cls(SQ[a.sq].pic), "\"></div><h3>").concat(A.icon('gavel')).concat(a.house ? 'Son ev kimin?' : 'Açık artırma', "</h3><div class=\"big\">").concat(SQ[a.sq].name, "</div><div style=\"font-size:2em\" class=\"aup\">").concat(a.by >= 0 ? tl(a.high) : 'Teklif bekleniyor', "</div>").concat(a.by >= 0 ? nm(a.by) : '', "</div>"); };
function tickers() {
    document.querySelectorAll('[data-cd]').forEach(function (e) { e.textContent = V && V.g && V.g.au ? Math.max(0, Math.ceil((deadline - Date.now()) / 1000)) + ' sn' : ''; });
    document.querySelectorAll('[data-ge]').forEach(function (e) { e.textContent = "Oyun ".concat(Math.max(0, Math.ceil((gatherEnd - Date.now()) / 1000)), " sn sonra kendili\u011Finden s\u00FCrer"); });
    document.querySelectorAll('[data-te]').forEach(function (e) { e.textContent = Math.max(0, Math.ceil((turnEnd - Date.now()) / 1000)) + ' sn'; });
    document.querySelectorAll('[data-clock]').forEach(function (e) { var m = Math.max(0, Math.ceil(V.rules.minutes - V.ms / 60000)); e.textContent = m ? "".concat(m, " dk kald\u0131") : 'Son tur'; });
}
setInterval(function () { if (scr == 'game' && V && V.g)
    tickers(); }, 250);
function confetti(on) { var c = $('cf'); if (!on) {
    if (c)
        c.remove();
    return;
} if (c || !prefs.speed)
    return; c = document.createElement('div'); c.id = 'cf'; c.innerHTML = Array.from({ length: 40 }, function (_, i) { return "<i class=\"conf\" style=\"left:".concat((i * 37) % 100, "%;background:").concat(A.COLORS[i % 8], ";animation-duration:").concat(3 + (i % 7) * .5, "s;animation-delay:").concat(-(i % 11) * .4, "s\"></i>"); }).join(''); document.body.append(c); setTimeout(function () { return c.remove(); }, 15000); }
var gcol = function (i) { return SQ[i].group >= 0 ? A.GROUPS[SQ[i].group] : '#3E6478'; };
var deed = function (i, x) {
    if (x === void 0) { x = ''; }
    var g = V.g, s = SQ[i], l = g.level[i], full = s.set.length > 1 && s.set.every(function (j) { return g.owner[j] == g.owner[i]; });
    return "<button class=\"deed f ".concat(g.mort[i] ? 'm' : '', " ").concat(full && s.kind == 'LAND' ? 'full' : '', " ").concat(x.includes('sel') ? 'sel' : '', " ").concat(x.includes('no') ? 'no' : '', "\" data-a=\"").concat(x.includes('t:') ? 'tpick' : 'sq', "\" data-id=\"").concat(i, "\" data-k=\"d").concat(i, "\" style=\"--g:").concat(gcol(i), "\"><span class=\"dp ").concat(Y.cls(SQ[i].pic), "\" style=\"background-position:").concat(Y.focus(SQ[i].pic), "% 60%\"><span class=\"hs\">").concat(l == 5 ? A.build(1) : A.build(0).repeat(l), "</span></span><span class=\"n\">").concat(s.name, "</span><span class=\"r\">").concat(g.mort[i] ? 'ipotekli' : 'kira ' + rentText(i), "</span></button>");
};
function rentNow(i) { var g = V.g, s = SQ[i], o = g.owner[i], same = s.set.filter(function (j) { return g.owner[j] == o; }).length; return s.kind == 'STATION' ? MK.station[same - 1] : s.kind == 'UTILITY' ? null : g.level[i] ? s.rent[g.level[i]] : s.rent[0] * (same == s.set.length ? 2 : 1); }
var rentText = function (i) { var r = rentNow(i); if (r != null)
    return tls(r); var k = MK.util[SQ[i].set.every(function (j) { return V.g.owner[j] == V.g.owner[i]; }) ? 1 : 0]; return real() ? "zar x ".concat(tls(k)) : "zar x".concat(k); };
var mineOf = function (id) { return SQ.map(function (_, i) { return i; }).filter(function (i) { return V.g.owner[i] == id; }).sort(function (a, b) { return (SQ[a].group < 0 ? 9 : SQ[a].group) - (SQ[b].group < 0 ? 9 : SQ[b].group) || SQ[a].kind.localeCompare(SQ[b].kind) || a - b; }); };
function offerBox(o) {
    var g = V.g, inc = o.to == V.me, a = inc ? o.from : o.to, side = function (c, p, j) { var l = p.map(function (i) { return "<div class=\"row\" style=\"gap:.4em\"><i style=\"width:.8em;height:.8em;border-radius:.25em;flex:none;background:".concat(SQ[i].group >= 0 ? A.GROUPS[SQ[i].group] : '#7F98A8', "\"></i>").concat(SQ[i].name).concat(g.mort[i] ? ' (ipotekli)' : '', "</div>"); }); if (c)
        l.push("<b class=\"gold\">".concat(tl(c), "</b>")); if (j)
        l.push("".concat(j > 1 ? j + ' ' : '', "Zindandan \u00E7\u0131k\u0131\u015F kart\u0131")); return l.join('') || '<span class="dim">Hiçbir şey</span>'; };
    var G1 = side(o.gc, o.gp, o.gj), W1 = side(o.wc, o.wp, o.wj);
    return "<div class=\"offer\"><b>".concat(inc ? "".concat(nm(a), " teklif ediyor") : "".concat(nm(a), " i\u00E7in teklifin"), "</b><div class=\"give\"><div><h4>Sen verirsin</h4>").concat(inc ? W1 : G1, "</div><div><h4>Sen al\u0131rs\u0131n</h4>").concat(inc ? G1 : W1, "</div></div><div class=\"row\">").concat(inc ? B('oacc', 'Kabul et', 'g s grow', "data-id=\"".concat(o.id, "\"")) + B('ocnt', 'Karşı teklif', 's grow', "data-id=\"".concat(o.id, "\"")) + B('orej', 'Reddet', 's', "data-id=\"".concat(o.id, "\"")) : B('orej', 'Geri çek', 's', "data-id=\"".concat(o.id, "\"")), "</div></div>");
}
function Player() {
    var v = V, g = v.g, m = me();
    if (!m)
        return '';
    var mine = mineOf(m.id), chips = v.seats.filter(function (s) { return s.id != m.id; }).map(function (s) { return "<button class=\"chip f ".concat(g.wait == s.id ? 'on' : '', " ").concat(s.on && !s.out ? '' : 'off', "\" data-a=\"pl\" data-id=\"").concat(s.id, "\" data-k=\"p").concat(s.id, "\">").concat(A.piece(s.piece, s.color)).concat(esc(s.name)).concat(s.bot ? RBT : '', "</button>"); }).join('');
    var over = g.over ? "<div class=\"sec card\"><h2>Sonu\u00E7</h2>".concat(g.rank.map(function (id, i) { return "<div class=\"row\" style=\"padding:.3em 0\"><b class=\"gold\">".concat(i + 1, ".</b><b class=\"grow\">").concat(nm(id), "</b><span>").concat(seat(id).worth ? tl(seat(id).worth) : 'İflas', "</span></div>"); }).join(''), "</div>") : '';
    return "<div class=\"wallet note\">".concat(A.note()).concat(A.piece(m.piece, m.color), "<div class=\"grow\"><div class=\"m\">").concat(tl(m.cash), "</div><div class=\"dim sm\">Toplam servet ").concat(tl(m.worth)).concat(m.free ? ", ".concat(m.free, " \u00E7\u0131k\u0131\u015F kart\u0131") : '', "</div></div>").concat(m.jail ? '<span class="tagj">Zindanda</span>' : '', "</div>").concat(over, "\n  ").concat(g.card && g.turn == m.id ? "<div class=\"sec\" style=\"display:flex;justify-content:center\">".concat(kart(g.card), "</div>") : '').concat(g.phase == 'BUY' && g.turn == m.id && !g.debt && !g.au ? "<div class=\"sec\">".concat(tapu(m.pos), "</div>") : '', "\n  ").concat(g.offers.length ? "<div class=\"sec\"><h2>Teklifler</h2>".concat(g.offers.map(offerBox).join(''), "</div>") : '', "\n  <div class=\"sec\"><h2>Di\u011Fer oyuncular").concat(g.over || m.out ? '' : B('trade', A.icon('swap') + 'Teklif ver', 'g s'), "</h2><div class=\"chips\">").concat(chips, "</div></div>\n  <div class=\"sec\"><h2><span>Tapular\u0131m (").concat(mine.length, ")</span></h2>").concat(mine.length ? "<div class=\"deeds\">".concat(mine.map(function (i) { return deed(i); }).join(''), "</div>") : '<div class="card dim">Henüz tapun yok. Sahipsiz bir yere gelince satın alabilirsin.</div>', "</div>\n  <div class=\"sec\"><h2>Son olanlar</h2><div class=\"lg\">").concat(g.log.slice(-10).reverse().map(function (e) { return "<div>".concat(esc(e.x), "</div>"); }).join(''), "</div></div>");
}
function Lobby() {
    var v = V, m = me(), oth = v.seats.filter(function (s) { return s != m; }), n = home0().filter(function (r) { return r.key != 'botLevel' && v.rules[r.key] != r.def; }), nb = v.seats.filter(function (s) { return s.bot; }).length;
    if (m && !pumping) {
        form.piece = m.piece;
        form.color = m.color;
    }
    return "<div class=\"row card\">".concat("<div style=\"width:7.5em;flex:none\">".concat(qrCard(), "</div>"), "<div class=\"grow\"><div class=\"b big\">Arkada\u015Flar\u0131n\u0131 \u00E7a\u011F\u0131r</div><div class=\"dim sm\">Ayn\u0131 a\u011Fdaki telefonla okutsunlar.</div><div style=\"margin-top:.3em\">\u015Eifre <span class=\"pinline\">").concat(v.pin, "</span></div></div></div>\n  <div class=\"sec\"><h2>Oyuncular (").concat(v.seats.length, ")</h2><div class=\"pls\">").concat(v.seats.map(function (s) { return "<div class=\"plr\">".concat(A.piece(s.piece, s.color), "<b class=\"grow cut\">").concat(esc(s.name)).concat(s == m ? ' (sen)' : '', "</b>").concat(s.bot ? RBT : '').concat(s.on ? '' : '<span class="tag">Bağlı değil</span>').concat(v.boss && s != m ? "<button class=\"btn s f\" data-a=\"kick\" data-id=\"".concat(s.id, "\">\u00C7\u0131kar</button>") : '', "</div>"); }).join(''), "</div>").concat(v.boss ? "<div class=\"card col\" style=\"margin-top:.6em\"><div class=\"mrow\">".concat(RBT, "<b class=\"grow\">Bilgisayar rakip</b><button class=\"iconb f\" data-a=\"bots\" data-v=\"").concat(nb - 1, "\" data-k=\"bt-\" ").concat(nb ? '' : 'disabled', " aria-label=\"Azalt\">\u2212</button><b class=\"gold mid\" style=\"min-width:1.5em\">").concat(nb, "</b><button class=\"iconb f\" data-a=\"bots\" data-v=\"").concat(nb + 1, "\" data-k=\"bt+\" ").concat(v.seats.length < 8 ? '' : 'disabled', " aria-label=\"Art\u0131r\">+</button></div>").concat(nb ? power(v.rules, 'rset') : '', "</div>") : '', "</div>\n  ").concat(m ? "<div class=\"sec card col\"><div class=\"row\"><b class=\"grow\">Piyonun ve rengin</b>".concat(B('ren', 'Adını değiştir', 's'), "</div>").concat(pieces(m.piece, oth.map(function (s) { return s.piece; }))).concat(colors(m.color, oth.map(function (s) { return s.color; })), "</div>") : '', "\n  <div class=\"sec card\"><div class=\"row\"><div class=\"grow\"><b>Kurallar: ").concat(n.length ? n.length == 1 && v.rules.minutes ? 'Süreli' : 'Özel' : 'Klasik', "</b><div class=\"dim sm\">").concat(n.length ? n.map(function (r) { return "".concat(r.title, ": ").concat(r.choices.find(function (c) { return c.v == v.rules[r.key]; }).t); }).join(', ') : 'Orijinal kurallar, son kalan kazanır.', "</div></div>").concat(B('rules', v.boss ? 'Değiştir' : 'Bak', 's'), "</div></div>");
}
function tapu(i) {
    var s = SQ[i], g = V.g, row = function (a, b) { return "<tr><td>".concat(a, "</td><td>").concat(b, "</td></tr>"); }, o = g && g.owner[i] >= 0 ? nm(g.owner[i]) : null, h = V.rules.hotelAt;
    var t = '';
    if (s.kind == 'LAND')
        t = row('Arsa kirası', tl(s.rent[0])) + row('Bütün renk grubu tek kişide', tl(s.rent[0] * 2)) + s.rent.slice(1, h + 1).map(function (r, k) { return row("<span class=\"hs\">".concat(A.build(0).repeat(k + 1), "</span>"), tl(r)); }).join('') + row("<span class=\"hs\">".concat(A.build(1), "</span> Otel"), tl(s.rent[5])) + row('Ev ya da otel dikmek', tl(COST[s.group]));
    else if (s.kind == 'STATION')
        t = [1, 2, 3, 4].map(function (n) { return row("Sahibinde ".concat(n, " tane varsa"), tl(MK.station[n - 1])); }).join('');
    else if (s.kind == 'UTILITY')
        t = row('Tek idare', real() ? "Zar x ".concat(tl(MK.util[0])) : 'Zarın 4 katı') + row('İki idare', real() ? "Zar x ".concat(tl(MK.util[1])) : 'Zarın 10 katı');
    return "<div class=\"tapu\" style=\"--g:".concat(gcol(i), "\"><div class=\"tin\"><div class=\"").concat(Y.cls(SQ[i].pic), " tp\"></div><div class=\"tb\"><small>Tapu senedi</small><b>").concat(s.name, "</b></div><table class=\"rent\">").concat(t).concat(row('Fiyatı', tl(s.price))).concat(row('İpotek değeri', tl(half(s.price)))).concat(o ? row('Sahibi', o) : '', "</table><div class=\"seal\">").concat(A.seal(o && g ? seat(g.owner[i]) : null), "</div></div></div>");
}
var ABOUT = { START: 'Buradan her geçişte para alırsın.', TAX: 'Buraya gelen vergisini öder.', LUCK: 'Buraya gelen bir Kısmet kartı çeker.', LOCAL: 'Buraya gelen bir Muhtarlık kartı çeker.', JAIL: 'Zara denk gelip buraya konan yalnız ziyaretçidir. Zindana gönderilen çift atarak, para ödeyerek ya da kartla çıkar.', PARK: 'Çayını iç, dinlen. Burada bir şey ödenmez.', GOJAIL: 'Buraya gelen doğruca zindana gider.' };
var open = function (k, o) { sheet = __assign({ k: k }, o); Sheet(); if (TV)
    focusFirst(true); };
var closeSheet = function () { sheet = null; Sheet(); if (TV)
    focusFirst(); };
function Sheet() {
    var e = $('sheet');
    if (!sheet) {
        e.className = '';
        put('sheet', '');
        return;
    }
    var c = SH[sheet.k](sheet);
    if (!c) {
        sheet = null;
        e.className = '';
        put('sheet', '');
        return;
    }
    if (!$('shi')) {
        e.innerHTML = '<div class="bk" data-a="shut"></div><div class="sh"><div class="hd"><h2 id="sht"></h2><button class="iconb f" data-a="shut" aria-label="Kapat"></button></div><div id="shi" class="col"></div></div>';
        delete memo.sheet;
        e.querySelector('.iconb').innerHTML = A.icon('x');
    }
    e.className = 'on';
    put('sht', c[0]);
    put('shi', c[1]);
}
var SH = {
    sq: function (_a) {
        var id = _a.id;
        var s = SQ[id], g = V && V.g;
        if (!s)
            return;
        if (!s.price || !s.set.length)
            return [s.name, "<div class=\"".concat(Y.cls(SQ[id].pic), " tp big1\"></div><p>").concat(ABOUT[s.kind]).concat(s.kind == 'TAX' ? " Tutar: <b>".concat(tl(s.price), "</b>.") : '').concat(id == 20 && V && V.rules.pool ? " Bu oyunda ortada biriken paray\u0131 al\u0131rs\u0131n".concat(g ? ": <b>".concat(tl(g.pot), "</b>") : '', ".") : '', "</p>")];
        var b = '';
        var m = me();
        if (g && m && g.owner[id] == m.id && !g.over) {
            var l = g.level[id], X = function (a, t, dis) { return B('do', t, 's grow', "data-v=\"".concat(a, "\" data-id=\"").concat(id, "\" data-k=\"do").concat(a, "\" ").concat(dis ? 'disabled' : '')); }, set = s.set.every(function (j) { return g.owner[j] == m.id; }), any = s.set.some(function (j) { return g.level[j]; });
            b = "<div class=\"row wrap\">".concat(s.kind == 'LAND' ? X('build', "".concat(l == V.rules.hotelAt ? 'Otel' : 'Ev', " dik, ").concat(tl(COST[s.group])), !set || l == 5 || g.debt || g.au) + (l ? X('sell', "Yap\u0131 sat, +".concat(tl(half(COST[s.group])))) : '') : '').concat(g.mort[id] ? X('unmort', "\u0130pote\u011Fi kald\u0131r, ".concat(tl(half(s.price) + faiz(s.price))), g.debt || g.au) : X('mort', "\u0130potek et, +".concat(tl(half(s.price))), any && s.kind == 'LAND'), "</div>").concat(s.kind == 'LAND' && !set ? '<p class="dim sm">Ev dikmek için aynı renkteki bütün yerler senin olmalı.</p>' : '');
        }
        else if (g && m && !m.out && g.owner[id] >= 0 && !g.over)
            b = B('want', A.icon('swap') + 'Bu yer için teklif ver', 'g', "data-id=\"".concat(id, "\""));
        return [g && g.mort[id] ? 'Tapu (ipotekli)' : 'Tapu', tapu(id) + b];
    },
    pl: function (_a) {
        var id = _a.id;
        var s = seat(id), g = V.g;
        if (!s || !g)
            return;
        var l = mineOf(id);
        return [esc(s.name), "<p class=\"dim\">".concat(SQ[s.pos].name).concat(s.jail ? ', zindanda' : '').concat(s.free ? ", ".concat(s.free, " \u00E7\u0131k\u0131\u015F kart\u0131 var") : '', "</p>").concat(l.length ? "<div class=\"deeds\">".concat(l.map(function (i) { return deed(i); }).join(''), "</div>") : '<p class="dim">Tapusu yok.</p>').concat(s.out || g.over || !me() || me().out ? '' : B('tradeto', A.icon('swap') + 'Teklif ver', 'g', "data-id=\"".concat(id, "\"")))];
    },
    trade: function (s) {
        var g = V.g, m = me();
        if (!g || !m || g.over)
            return;
        var oth = V.seats.filter(function (x) { return x.id != m.id && !x.out; });
        if (!s.to)
            return ['Kime teklif vereceksin?', oth.map(function (x) { return "<button class=\"sess f\" data-a=\"tto\" data-id=\"".concat(x.id, "\">").concat(A.piece(x.piece, x.color), "<b class=\"grow\">").concat(esc(x.name), "</b><span class=\"dim sm\">").concat(mineOf(x.id).length, " tapu</span></button>"); }).join('')];
        var t = seat(s.to);
        if (!t || t.out)
            return;
        var can = function (i) { return SQ[i].kind != 'LAND' || !SQ[i].set.some(function (j) { return g.level[j]; }); }, L = function (id, k) { var l = mineOf(id); return l.length ? "<div class=\"deeds\">".concat(l.map(function (i) { return can(i) ? deed(i, 't:' + (s[k].includes(i) ? 'sel' : '')).replace('data-a="tpick"', "data-a=\"tpick\" data-v=\"".concat(k, "\"")) : deed(i, 't:no').replace('data-a="tpick"', 'disabled'); }).join(''), "</div>") : '<p class="dim sm">Tapu yok</p>'; };
        var st = real() ? MK.steps : [10, 50, 100], step = function (k, n, max) { return "<button class=\"btn s f grow\" data-a=\"tcash\" data-key=\"".concat(k, "\" data-v=\"").concat(n, "\" ").concat(n > 0 ? "data-max=\"".concat(max, "\"") : '', " data-k=\"").concat(k).concat(n, "\" ").concat(n < 0 ? (s[k] ? '' : 'disabled') : s[k] >= max ? 'disabled' : '', ">").concat(n > 0 ? '+' : '').concat(tls(n), "</button>"); };
        var M = function (k, max) { return "<b class=\"big gold mid\">".concat(tl(s[k]), "</b><div class=\"row\">").concat(st.map(function (n) { return step(k, n, max); }).join(''), "</div><div class=\"row\">").concat(st.map(function (n) { return step(k, -n, max); }).join(''), "</div>"); };
        var F = function (k, n) { return n ? "<button class=\"btn s f ".concat(s[k] ? 'g' : '', "\" data-a=\"tcard\" data-key=\"").concat(k, "\" data-k=\"").concat(k, "\">Zindandan \u00E7\u0131k\u0131\u015F kart\u0131").concat(s[k] ? ' eklendi' : '', "</button>") : ''; }, empty = !(s.gc || s.wc || s.gp.length || s.wp.length || s.gj || s.wj);
        return ["".concat(s.re ? 'Karşı teklif' : 'Teklif', ": ").concat(esc(t.name)), "<div class=\"card col\"><h3>Sen verirsin</h3>".concat(L(m.id, 'gp')).concat(M('gc', m.cash)).concat(F('gj', m.free), "</div><div class=\"card col\"><h3>").concat(esc(t.name), " verir</h3>").concat(L(t.id, 'wp')).concat(M('wc', 99999)).concat(F('wj', t.free), "</div>").concat(__spreadArray(__spreadArray([], __read(s.gp), false), __read(s.wp), false).some(function (i) { return g.mort[i]; }) ? '<p class="dim sm">İpotekli yeri alan, ipotek değerinin yüzde 10\'unu hemen bankaya öder.</p>' : '').concat(B('tsend', 'Teklifi gönder', 'p', empty ? 'disabled' : ''))];
    },
    offer: function (_a) {
        var id = _a.id;
        var o = V.g && V.g.offers.find(function (x) { return x.id == id; });
        return o ? ['Teklif', offerBox(o)] : null;
    },
    invite: function () { return ['Oyuna davet et', "<div style=\"width:min(100%,19em);margin:0 auto\">".concat(qrCard(), "</div><p class=\"mid big\">\u015Eifre <span class=\"pinline\">").concat(V.pin, "</span></p><p class=\"mid dim\">Ayn\u0131 a\u011Fdaki telefonun kameras\u0131yla okutun. Ba\u011Flant\u0131s\u0131 kopan da ayn\u0131 kodla yerine d\u00F6ner.</p>").concat(androidLink())]; },
    menu: function () { var g = V.g; return ['Menü', "".concat(B('invite', A.icon('qr') + 'QR kod ve şifre')).concat(g && me() && !me().out && !g.over ? B('trade', A.icon('swap') + 'Teklif ver') : '').concat(B('rules', 'Oyunun kuralları ve ayarları')).concat(B('prefs', 'Ses, hız ve görünüm')).concat(B('help', 'Nasıl oynanır')).concat(role == 'board' ? B('play', A.icon('me') + 'Oyuncu olarak katıl') : '').concat(B('list', 'Oyun listesine dön')).concat(me() && !g ? B('left', 'Bu oyundan ayrıl', 'bad') : '').concat(me() && g && !me().out && !g.over ? B('quit', 'Oyundan çekil', 'bad') : '').concat(V.own ? B('close', 'Oturumu kapat', 'bad') : '<p class="dim sm mid">Oturumu yalnız kuran kişi kapatabilir.</p>')]; },
    rules: function () { var g = V.g, e = V.boss && !g; return ['Kurallar', "".concat(g ? '<p class="dim">Oyun başladığı için kurallar kilitli.</p>' : e ? '' : '<p class="dim">Kuralları oyunu kuran değiştirebilir.</p>').concat(market(V.rules, !e), "<div class=\"card\">").concat(ruleList(V.rules, 'rset', !e), "</div>").concat(e && home0().some(function (r) { return r.key != 'botLevel' && V.rules[r.key] != r.def; }) ? B('rclassic', 'Klasiğe dön') : '')]; },
    prefs: function () { return ['Ayarlar', "<div class=\"card\"><div class=\"rule\"><h3>Ses</h3>".concat(seg('pref', 'sound', [[1, 'Açık'], [0, 'Kapalı']], prefs.sound ? 1 : 0), "</div><div class=\"rule\"><h3>Animasyon h\u0131z\u0131</h3>").concat(seg('pref', 'speed', [[.7, 'Yavaş'], [1, 'Normal'], [1.8, 'Hızlı'], [0, 'Kapalı']], prefs.speed), "</div><div class=\"rule\"><h3>G\u00F6r\u00FCn\u00FCm</h3>").concat(seg('pref', 'theme', [['gece', 'Boğaz gecesi'], ['gunduz', 'Gündüz'], ['erguvan', 'Erguvan']], prefs.theme), "</div><div class=\"rule\"><h3>S\u00FCslemeler</h3><p class=\"dim sm\">Televizyon yava\u015Flarsa Az se\u00E7: hareketli manzara ve efektler kapan\u0131r.</p>").concat(seg('pref', 'fancy', [[1, 'Tam'], [0, 'Az']], prefs.fancy ? 1 : 0), "</div><div class=\"rule\"><h3>\u015Eakac\u0131 mod</h3><p class=\"dim sm\">Oyunun olaylar\u0131na k\u0131sa espriler ekler.</p>").concat(seg('pref', 'jokes', [[1, 'Açık'], [0, 'Kapalı']], prefs.jokes ? 1 : 0), "</div></div><p class=\"dim sm mid\">Bu ayarlar yaln\u0131z bu cihaz i\u00E7in ge\u00E7erlidir.</p>")]; },
    help: function () { return ['Nasıl oynanır', HELP.map(function (_a) {
            var _b = __read(_a, 2), h = _b[0], t = _b[1];
            return "<div><b class=\"gold\">".concat(h, "</b><p>").concat(t, "</p></div>");
        }).join('')]; },
    ask: function (s) { return [s.t, "<p>".concat(s.x, "</p><div class=\"row\">").concat(B('yes', s.y, (s.bad ? 'bad' : 'p') + ' grow')).concat(B('shut', 'Vazgeç', (s.bad ? 'p ' : '') + 'grow'), "</div>")]; },
    pin: function () { return ['Yeni şifre', dots() + keypad()]; },
    name: function () { return ['Adın', "<input class=\"inp f\" id=\"nname\" data-k=\"nname\" maxlength=\"14\" value=\"".concat(esc(form.name), "\">").concat(B('nsave', 'Kaydet', 'p'))]; },
};
var HELP = [['Tek başına', 'Oyunu telefonunda kur, "Oyuncu + tahta"yı ve kaç bilgisayar rakip istediğini seç. Rakipler alır, satar, artırmaya girer, teklif verir ve teklifine cevap yazar. Sen iflas edersen oyun biter.'], ['Amaç', 'Yer al, kira topla, ev ve otel dik. Diğerleri iflas edince ya da süre dolunca en zengin oyuncu kazanır.'], ['Sıra sende', 'Telefonundan zar at. Çift gelirse bir daha atarsın, üst üste üçüncü çift zindana gönderir.'], ['Satın alma', 'Sahipsiz yere gelince satın alabilirsin. Almazsan açık artırma başlar ve herkes fiyat verebilir.'], ['Kira', 'Başkasının yerine gelince kira kendiliğinden ödenir. Aynı renkteki bütün yerler bir kişideyse arsa kirası iki katıdır.'], ['Ev ve otel', 'Renk grubunu tamamlayınca tapuna dokunup ev dikersin. Dört evden sonra otel gelir.'], ['Teklif', 'İstediğin an bir oyuncuya tapu, para ya da çıkış kartı önerebilirsin. Karşı taraf kabul eder, reddeder ya da karşı teklif verir.'], ['Para bitince', 'Yapılarını yarı fiyatına sat, tapularını ipotek et ya da teklif ver. Yine yetmezse iflas edersin.'], ['Bağlantı koparsa', 'Yerin durur. Sıran gelince kısa süre beklenir, sonra oyun yalnız zorunlu hamleyi yapar. Dönünce kaldığın yerden oynarsın.']];
var androidLink = function () { return !N && /Android/.test(navigator.userAgent) ? "<a class=\"btn s\" href=\"intent://".concat(location.host, "/?s=").concat(ses, "&p=").concat(V.pin, "&d=").concat(dev, "#Intent;scheme=multipoly;package=com.virtus.tombala;S.browser_fallback_url=").concat(encodeURIComponent(location.href), ";end\">Uygulamada a\u00E7</a>") : ''; };
var ask = function (t, x, y, f, bad) { open('ask', { t: t, x: x, y: y, f: f, bad: bad }); };
function setRules(v) { if (scr == 'setup') {
    Object.assign(setup.v, v);
    send({ t: 'price', rules: setup.v });
    draw();
}
else
    send({ t: 'rules', v: v }); }
var ACT = {
    shut: closeSheet, yes: function () { var f = sheet.f; closeSheet(); f(); }, here: function () { $('net').className = ''; connect(); },
    new: function () { setup = newSetup(); scr = 'setup'; setRules({}); if (TV)
        focusFirst(true); }, home: function () { scr = 'home'; draw(); }, list: function () { return leave(); }, scan: function () { return N.scan(); }, exit: function () { return GUEST ? Sohbet.exit() : N.exit(); },
    del: function (d) { var r = home.rooms.find(function (x) { return x.id == d.id; }); if (!r)
        return; var st = r.over ? 'Bu oyun bitti.' : r.started ? "Bu oyun yar\u0131m, daha bitmedi.".concat(r.on ? " \u015Eu an ".concat(r.on, " ki\u015Fi oynuyor, oyun onlar i\u00E7in de kapan\u0131r.") : '') : 'Bu oyun henüz başlamadı.'; ask('Emin misin?', "<b>".concat(esc(r.name), "</b> silinsin mi? ").concat(st, " Silinen oyun geri getirilemez.").concat(r.where == 'copy' ? ' Oyunu yürüten cihaz şu an ağda değil; ikiniz aynı ağdayken oradan da silinir.' : ''), 'Sil', function () { return send({ t: 'del', id: r.id }); }, 1); },
    open: function (d) { var r = home.rooms.find(function (x) { return x.id == d.id; }); if (!r)
        return; role = TV ? 'board' : 'play'; if (r.where == 'copy')
        return ask('Oyunu buradan sürdür?', 'Bu oyunu yürüten cihaz şu an ağda görünmüyor. Kayıtlı kopyasıyla bu telefondan devam edebilirsin.', 'Buradan sürdür', function () { return send({ t: 'open', id: r.id }); }); send({ t: 'open', id: r.id, role: role }); },
    sbots: function (d) { setup.bots = +d.v; draw(); }, bots: function (d) { return send({ t: 'bots', n: +d.v }); }, solo: function () { return send({ t: 'start', bots: 3 }); },
    srole: function (d) { setup.role = d.v; draw(); }, smode: function (d) { setup.mode = d.v; var _a = setup.v, money = _a.money, mMin = _a.mMin, mMax = _a.mMax, mStart = _a.mStart, botLevel = _a.botLevel, def = __assign(__assign({}, newSetup().v), { money: money, mMin: mMin, mMax: mMax, mStart: mStart, botLevel: botLevel }); if (d.v == 'classic')
        setup.v = def; if (d.v == 'timed')
        setup.v = __assign(__assign({}, def), { minutes: 60 }); setRules({}); }, mstep: function (d) {
        var _a;
        var v = scr == 'setup' ? setup.v : V.rules, x = mNext(v, d.key, +d.v);
        if (x != null)
            setRules((_a = {}, _a[d.key] = x, _a));
    }, mauto: function () { return setRules({ mStart: 0 }); }, mreset: function () { return setRules({ mMin: spec('mMin').def, mMax: spec('mMax').def, mStart: 0 }); }, srule: function (d) {
        var _a;
        return setRules((_a = {}, _a[d.key] = +d.v, _a));
    }, sclassic: function () { return setRules(newSetup().v); },
    spin: function () { pinText = ''; open('pin', { f: function (p) { setup.pin = p; draw(); } }); }, spinr: function () { setup.pin = newSetup().pin; draw(); },
    create: function () { role = setup.role; var n = $('sname') ? $('sname').value : setup.name; send({ t: 'create', name: n, pin: setup.pin, rules: setup.v, bots: setup.bots, role: role, dev: dev }); },
    key: function (d) { if (d.v == 'Sil')
        pinText = pinText.slice(0, -1);
    else if (d.v == 'Tamam') {
        if (pinText.length != 4)
            return;
        var p = pinText;
        pinText = '';
        if (sheet && sheet.k == 'pin') {
            var f = sheet.f;
            closeSheet();
            return f(p);
        }
        pin = p;
        if (pickHome) {
            send({ t: 'open', id: pickHome, pin: p, role: role });
            scr = 'home';
        }
        else
            send({ t: 'hello', s: ses, dev: dev, pin: pin, role: role });
        return;
    }
    else if (pinText.length < 4) {
        pinText += d.v;
        if (pinText.length == 4 && scr == 'pin' && !sheet)
            return ACT.key({ v: 'Tamam' });
    } draw(); },
    wtab: function (d) { whoTab = d.v; draw(); if (TV)
        focusFirst(true); }, claim: function (d) { return send({ t: 'claim', seat: +d.id }); }, watch: function () { role = 'board'; setUrl(); scr = 'wait'; connect(); },
    join: function () { form.name = $('pname').value.trim(); store.set('name', form.name); store.set('piece', form.piece); store.set('color', form.color); if (!form.name) {
        $('pname').focus();
        return toast('Adını yaz');
    } send(__assign({ t: 'join' }, form)); },
    piece: function (d) { form.piece = +d.v; if (scr == 'game')
        send({ t: 'edit', piece: form.piece });
    else {
        keep();
        draw();
    } }, color: function (d) { form.color = +d.v; if (scr == 'game')
        send({ t: 'edit', color: form.color });
    else {
        keep();
        draw();
    } },
    chat: function () { return Sohbet.show(); },
    play: function () { closeSheet(); role = 'play'; setUrl(); scr = 'wait'; V = null; whoTab = null; connect(); }, page: function (d) { return gotoPage(d.v); }, invite: function () { return open('invite'); }, menu: function () { return open('menu'); }, rules: function () { return open('rules'); }, prefs: function () { return open('prefs'); }, help: function () { return open('help'); }, sq: function (d) { return open('sq', { id: +d.id }); }, pl: function (d) { return open('pl', { id: +d.id }); }, see: function (d) { document.querySelectorAll('.toast.ask').forEach(function (e) { return e.remove(); }); open('offer', { id: +d.id }); },
    start: function () { return send({ t: 'start' }); }, go: function () { return send({ t: 'go' }); }, again: function () { return send({ t: 'again' }); }, nudge: function () { return send({ t: 'nudge' }); }, kick: function (d) { return send({ t: 'kick', seat: +d.id }); }, rset: function (d) {
        var _a;
        return send({ t: 'rules', v: (_a = {}, _a[d.key] = +d.v, _a) });
    }, rclassic: function () { return send({ t: 'rules', classic: true }); },
    act: function (d) { return act(d.v); }, bid: function (d) { return act('bid', { v: +d.v }); }, do: function (d) { return act(d.v, { p: +d.id }); }, oacc: function (d) { act('accept', { id: +d.id }); if (sheet && sheet.k == 'offer')
        closeSheet(); }, orej: function (d) { act('reject', { id: +d.id }); if (sheet && sheet.k == 'offer')
        closeSheet(); },
    ocnt: function (d) { var o = V.g.offers.find(function (x) { return x.id == d.id; }); open('trade', { to: o.from, re: o.id, gc: o.wc, gp: __spreadArray([], __read(o.wp), false), gj: o.wj, wc: o.gc, wp: __spreadArray([], __read(o.gp), false), wj: o.gj }); },
    trade: function () { var l = V.seats.filter(function (s) { return s.id != V.me && !s.out; }); open('trade', { to: l.length == 1 ? l[0].id : 0, gc: 0, gp: [], gj: 0, wc: 0, wp: [], wj: 0 }); }, tradeto: function (d) { return open('trade', { to: +d.id, gc: 0, gp: [], gj: 0, wc: 0, wp: [], wj: 0 }); }, tto: function (d) { sheet.to = +d.id; Sheet(); }, want: function (d) { return open('trade', { to: V.g.owner[d.id], gc: 0, gp: [], gj: 0, wc: 0, wp: [+d.id], wj: 0 }); },
    tpick: function (d) { var l = sheet[d.v], i = +d.id; sheet[d.v] = l.includes(i) ? l.filter(function (x) { return x != i; }) : __spreadArray(__spreadArray([], __read(l), false), [i], false); Sheet(); }, tcash: function (d) { sheet[d.key] = clamp(sheet[d.key] + +d.v, 0, d.max != null ? +d.max : 99999); Sheet(); }, tcard: function (d) { sheet[d.key] = sheet[d.key] ? 0 : 1; Sheet(); },
    tsend: function () { var s = sheet; act('offer', { to: s.to, re: s.re || -1, gc: s.gc, gp: s.gp, gj: s.gj, wc: s.wc, wp: s.wp, wj: s.wj }); closeSheet(); toast('Teklif gönderildi'); },
    raise: function () { gotoPage('pl'); toast('Bir tapuna dokun: yapı sat ya da ipotek et. Teklif de verebilirsin.', '', '', 5000); }, broke: function () { return ask('İflas ediyor musun?', 'Tapuların ve paran alacaklıya geçer, oyundan çıkarsın.', 'İflas et', function () { return act('broke'); }); }, quit: function () { return ask('Oyundan çekiliyor musun?', 'Tapuların satışa çıkar ve bu oyuna dönemezsin. Yalnız ara vermek istiyorsan sayfayı kapatman yeter, yerin durur.', 'Çekil', function () { return act('quit'); }); },
    left: function () { closeSheet(); send({ t: 'leave' }); }, close: function () { return ask('Oturum kapansın mı?', 'Oyun herkes için biter ve kaydı silinir. Sonra devam etmek istiyorsanız kapatma, yalnız listeden çık.', 'Oturumu kapat', function () { return send({ t: 'close' }); }); },
    ren: function () { form.name = me().name; open('name'); }, nsave: function () { form.name = $('nname').value.trim(); store.set('name', form.name); send({ t: 'edit', name: form.name }); closeSheet(); },
    pref: function (d) { var k = d.key; prefs[k] = k == 'theme' ? d.v : k == 'speed' ? +d.v : d.v == '1'; if (k == 'fancy')
        prefs.full = prefs.fancy; usePrefs(); Sheet(); SND.play('step'); },
};
var keep = function () { if ($('pname'))
    form.name = $('pname').value; };
document.addEventListener('click', function (e) { var b = e.target.closest('[data-a]'); if (!b || b.disabled)
    return; if (setup && $('sname'))
    setup.name = $('sname').value; keep(); var f = ACT[b.dataset.a]; if (f)
    f(b.dataset); });
document.addEventListener('input', function (e) { if (e.target.id == 'pname')
    form.name = e.target.value; if (e.target.id == 'sname')
    setup.name = e.target.value; });
addEventListener('resize', function () { geoKey = ''; draw(); if (scr == 'game' && $('g') && $('g').dataset.k == 'p')
    gotoPage(page, true); });
var layer = function () { return $('net').className ? $('net') : sheet ? $('sheet') : $('app'); };
var focusables = function () { return Array.from(layer().querySelectorAll('button.f:not([disabled]),input.f,.keys button:not([disabled])')).filter(function (e) { return e.offsetParent; }); };
var moved = false;
function focusFirst(force) { setTimeout(function () { var l = focusables(); if (l.length && (force || !l.includes(document.activeElement)))
    ((scr == 'home' && !sheet && l.find(function (e) { return e.dataset.a == 'open'; })) || l.find(function (e) { return e.classList.contains('p'); }) || l.find(function (e) { return e.dataset.a != 'shut'; }) || l[0]).focus(); }, 30); }
document.addEventListener('keydown', function (e) {
    var e_13, _a;
    var D = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key];
    if (!D) {
        if (e.key == 'Enter' && TV && document.activeElement === document.body) {
            focusFirst(true);
            return setTimeout(function () { return document.activeElement !== document.body && document.activeElement.click(); }, 80);
        }
        if (e.key == 'Enter' && e.target.tagName == 'INPUT') {
            var i = e.target;
            if (N && N.type && i.dataset.k && N.type(i.dataset.k, i.placeholder || { sname: 'Oyunun adı', nname: 'Adın' }[i.dataset.k] || '', i.value, i.maxLength))
                return e.preventDefault();
            e.target.blur();
            focusFirst(true);
        }
        if (/^\d$/.test(e.key) && e.target.tagName != 'INPUT' && (scr == 'pin' || (sheet && sheet.k == 'pin')))
            ACT.key({ v: e.key });
        return;
    }
    if (e.target.tagName == 'INPUT' && D[0])
        return;
    moved = true;
    var l = focusables(), f = document.activeElement;
    if (!l.length)
        return;
    e.preventDefault();
    if (!l.includes(f))
        return focusFirst(true);
    var r = f.getBoundingClientRect();
    var best = null, bs = 1e9;
    try {
        for (var l_3 = __values(l), l_3_1 = l_3.next(); !l_3_1.done; l_3_1 = l_3.next()) {
            var x = l_3_1.value;
            if (x === f)
                continue;
            var q = x.getBoundingClientRect();
            var dx = Math.max(q.left - r.right, r.left - q.right, 0), dy = Math.max(q.top - r.bottom, r.top - q.bottom, 0), cx = (q.left + q.right - r.left - r.right) / 2, cy = (q.top + q.bottom - r.top - r.bottom) / 2;
            var fw = D[0] ? cx * D[0] : cy * D[1], sd = D[0] ? dy : dx, gap = D[0] ? dx : dy;
            if (fw <= 2 || (D[0] ? dy > 0 && dx == 0 : dx > 0 && dy == 0))
                continue;
            var s = gap + sd * 2.5 + Math.abs(D[0] ? cy : cx) * .15;
            if (s < bs) {
                bs = s;
                best = x;
            }
        }
    }
    catch (e_13_1) { e_13 = { error: e_13_1 }; }
    finally {
        try {
            if (l_3_1 && !l_3_1.done && (_a = l_3.return)) _a.call(l_3);
        }
        finally { if (e_13) throw e_13.error; }
    }
    if (best) {
        best.focus({ preventScroll: true });
        best.scrollIntoView({ block: 'nearest' });
    }
});
window.appBack = function () { if (sheet) {
    closeSheet();
    return true;
} if (scr == 'setup' || (scr == 'pin' && pickHome)) {
    pickHome = null;
    scr = 'home';
    draw();
    return true;
} if (scr == 'home')
    return false; ask('Oyun listesine dönülsün mü?', 'Oturum açık kalır, istediğin zaman geri gelebilirsin.', 'Listeye dön', function () { return leave(); }); return true; };
window.typed = function (k, t) { var i = document.querySelector("input[data-k=\"".concat(k, "\"]")); if (i) {
    i.value = t;
    i.dispatchEvent(new Event('input', { bubbles: true }));
    i.focus();
} };
window.scanned = function (t) { if (/^https:\/\/[^/]+\/oyun\/poly\/\?o=[a-z0-9]+&k=[a-z0-9]+&s=\w+&p=\d+$/.test(t)) {
    location.href = t;
    return;
} var m = /^http:\/\/((?:\d+\.){3}\d+:\d+)\/(?:\?(.*))?$/.exec(t); if (!m)
    return toast('Bu bir MultiPoly kodu değil', 'err'); var q = new URLSearchParams(m[2] || ''); role = 'play'; location.href = q.get('s') ? url('http://' + m[1], q.get('s'), q.get('p')) : "http://".concat(m[1], "/?d=").concat(dev); };
var SPEC = [], chatOn = false, chatN = 0;
window.onChat = function (on, n) { if (on == chatOn && n == chatN)
    return; chatOn = on; chatN = n; drawTabs(); };
Sohbet.tint = function (c) { return A.COLORS[c]; };
Sohbet.turn = function () { return V && V.g && !V.g.over && !V.gather && V.g.wait == V.me; };
Sohbet.tab = function () { return !!$('tabs'); };
Sohbet.at = function () { var c = $('ctr'); if (!c || !V || !V.g || V.g.over)
    return null; var r = c.getBoundingClientRect(); if (role != 'board') {
    var l = c.querySelector('.lgo');
    if (!l || page != 'bd' || wide() || sheet)
        return null;
    var y = l.getBoundingClientRect().bottom + 8;
    return { x: r.left + r.width * .05, y: y, w: r.width * .9, h: r.bottom - y - 10, max: 3 };
} return { x: r.left + r.width * .31, y: r.top + r.height * .8, w: r.width * .38, h: r.height * .14, fs: r.height / 27, max: 3 }; };
Sohbet.start();
if (GUEST) {
    connect();
    draw();
}
else
    fetch('tahta.json').then(function (r) { return r.json(); }).then(function (d) { useMarket(d.market); SPEC = d.spec; setUrl(); connect(); draw(); addEventListener('load', function () { return draw(); }); if (document.fonts)
        document.fonts.ready.then(function () { geoKey = ''; draw(); }); });
