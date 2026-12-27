"""Sözlük hammaddesini süzer (GitHub Actions'ta çalışır): Vikisözlük (kaikki.org, CC BY-SA) ve Tatoeba (CC BY 2.0 FR).
topla.py tr <tr-extract.jsonl.gz >, topla.py en <raw.jsonl satırları >, topla.py tatoeba <klasör>; çıktı stdout, TSV."""
import sys, json, re, os
ne = sys.argv[1]
temiz = lambda s: re.sub(r'\s+', ' ', s or '').strip()
if ne == 'tr':
    # tür: T Türkçe madde, E İngilizce madde; sözcük, sözcük türü, okunuş, çekim mi, anlamlar |, etiketler
    for l in sys.stdin:
        try: d = json.loads(l)
        except ValueError: continue
        k = d.get('lang_code'); w = d.get('word') or ''
        if k not in ('tr', 'en') or not w or ' ' in w: continue
        g, form, tag = [], 1, set()
        for s in d.get('senses', []):
            x = temiz('; '.join(s.get('glosses', [])[-1:])); f = bool(s.get('form_of')) or 'form-of' in s.get('tags', [])
            if x: g.append(x[:200]); form &= f
            tag |= set(map(str, s.get('tags', []) + s.get('raw_tags', []) + s.get('topics', [])))
        ipa = next((s['ipa'] for s in d.get('sounds', []) if s.get('ipa')), '')
        print('T' if k == 'tr' else 'E', w, d.get('pos', ''), temiz(ipa), form if g else 0, ' | '.join(g[:4]), ','.join(sorted(tag))[:120], sep='\t')
elif ne == 'en':
    # İngilizce maddenin Türkçe karşılıkları: sözcük, tür, okunuş, anlam=karşılık;...
    for l in sys.stdin:
        try: d = json.loads(l)
        except ValueError: continue
        w = d.get('word') or ''
        if d.get('lang_code') == 'tr':
            if ' ' not in w and w:
                f = all(s.get('form_of') or 'form-of' in s.get('tags', []) for s in d.get('senses', []) or [{}])
                print('t', w, d.get('pos', ''), int(f), temiz('; '.join(g for s in d.get('senses', [])[:3] for g in s.get('glosses', [])[-1:]))[:160], sep='\t')
            continue
        if d.get('lang_code') != 'en' or not re.fullmatch('[a-z]{2,15}', w): continue
        t = list(d.get('translations', [])) + [x | {'sense': x.get('sense') or (s.get('glosses') or [''])[-1]} for s in d.get('senses', []) for x in s.get('translations', [])]
        o = [temiz(x.get('sense'))[:80].replace('=', ' ').replace('¦', ' ') + '=' + temiz(x['word']) for x in t if (x.get('code') or x.get('lang_code')) == 'tr' and x.get('word')]
        if not o: continue
        s = [x for x in d.get('sounds', []) if x.get('ipa')]; us = [x for x in s if 'US' in x.get('tags', []) or 'General-American' in x.get('tags', [])]
        print('e', w, d.get('pos', ''), temiz((us or s or [{'ipa': ''}])[0]['ipa']), '¦'.join(o[:16]), sep='\t')
else:
    p = sys.argv[2]; en, tr = {}, {}
    for f, h in (('eng_sentences.tsv', en), ('tur_sentences.tsv', tr)):
        for l in open(os.path.join(p, f), encoding='utf8'):
            a = l.rstrip('\n').split('\t')
            if len(a) > 2 and len(a[2]) <= 62: h[a[0]] = a[2]
    gor = set()
    for l in open(os.path.join(p, 'eng-tur_links.tsv')):
        a, b = l.split()[:2]
        if a in en and b in tr and a not in gor: gor.add(a); print(en[a], tr[b], sep='\t')
