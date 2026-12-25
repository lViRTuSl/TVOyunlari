// Eski tarayıcılar için sayfanın ikinci hâlini üretir: node tools/poly/eski.mjs [typescript klasörü]
// eski.js: aynı kod ES5'e çevrilmiş + eksik işlevler. eski.css: esnek kutu boşluğu, ızgara, min() ve env() yerine eski karşılıkları.
import fs from 'node:fs'; import { createRequire } from 'node:module'
const ts = createRequire(import.meta.url)(process.argv[2] || 'typescript'), D = new URL('../../app/src/main/assets/poly/', import.meta.url), rd = f => fs.readFileSync(new URL(f, D), 'utf8')
const src = ['qr', 'art', 'yer', 'sound', 'app'].map(f => rd(f + '.js')).join('\n;\n').replace(/^'use strict'$/gm, '')
const out = ts.transpileModule(src, { reportDiagnostics: true, compilerOptions: { target: ts.ScriptTarget.ES5, module: ts.ModuleKind.None, downlevelIteration: true, ignoreDeprecations: '6.0', removeComments: true, alwaysStrict: false } })
if (/=>|`|\bconst \b|\?\./.test(out.outputText.replace(/'[^'\n]*'|"[^"\n]*"/g, ''))) throw new Error('ES5 olmayan söz dizimi kaldı')
fs.writeFileSync(new URL('eski.js', D), '// Üretilmiş dosya, elle değiştirme: tools/poly/eski.mjs\n' + fs.readFileSync(new URL('eski-ek.js', import.meta.url), 'utf8') + '\n' + out.outputText)

// Biçim
let css = rd('app.css'); const mar = []
const px = v => v.replace(/env\([^)]*\)/g, '0px')
css = css.replace(/([^{};]+)\{([^{}]*)\}/g, (all, sel, body) => {
  if (/^\s*(from|to|[\d.%, ]+)\s*$/.test(sel)) return all
  // Bilinmeyen değer bütün satırı düşürür: önce eskisi, sonra yenisi yazılır
  body = body.split(';').map(d => /env\(/.test(d) ? px(d) + ';' + d : /:\s*[^;]*\b(min|clamp)\(/.test(d) ? d.replace(/min\(([\d.]+em), ([\d.]+%)\)/, '$1').replace(/clamp\(([^,]+), [^,]+, ([^)]+)\)/, '1.9em') + ';' + d : d).join(';')
  const g = body.match(/(?:^|[;\s])gap:\s*([^;]+)/)
  if (g && !/display:\s*grid/.test(body)) {
    const v = g[1].trim(); body = body.replace(/(^|[;\s])gap:\s*[^;]+;?/, '$1')
    const S = sel.replace(/\/\*[\s\S]*?\*\//g, '').split(',').map(x => x.trim()), col = /flex-direction:\s*column/.test(body) || /\.pcs button|\.bar .btns .btn$/.test(sel), m = col ? 'margin-top' : 'margin-left', e = col ? 'margin-bottom' : 'margin-right'
    if (/flex-wrap/.test(body)) mar.push(S.map(s => s + ' > *').join(', ') + ` { margin: ${parseFloat(v) / 2}em }`)
    else mar.push(S.map(s => s + ' > * + *').join(', ') + ` { ${m}: ${v} }`, S.map(s => s + ' > svg:first-child').join(', ') + ` { ${e}: ${v} }`, S.map(s => s + ' > svg:first-child + *').join(', ') + ` { ${m}: 0 }`)
  }
  return sel + '{' + body.replace(/(^|[;\s])gap:\s*[^;]+;?/, '$1') + '}'
})
// Chrome 43 öncesi canlandırmayı yalnız -webkit- önekiyle tanır
css = css.replace(/([^-\w])((?:animation(?:-[a-z]+)?):[^;}]+)/g, '$1-webkit-$2; $2').replace(/@keyframes ([a-z]+) \{((?:[^{}]*\{[^{}]*\})+)\s*\}/g, '@-webkit-keyframes $1 {$2 } @keyframes $1 {$2 }')
fs.writeFileSync(new URL('eski.css', D), '/* Üretilmiş dosya, elle değiştirme: tools/poly/eski.mjs */\n' + css + '\n/* Kutu boşlukları */\n' + mar.join('\n') + '\n' + fs.readFileSync(new URL('eski-ek.css', import.meta.url), 'utf8'))
