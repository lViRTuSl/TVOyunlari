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
