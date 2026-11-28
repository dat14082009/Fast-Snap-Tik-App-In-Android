#!/usr/bin/env python3
"""Adds or replaces strings in BOTH language files, so they can never drift apart.
Usage in Python:  from strings_tool import add;  add({'name': ('vietnamese', 'english')})
Files: app/src/main/res/values/strings.xml (Vietnamese, default) and values-en/strings.xml (English)."""
import os, re
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'res')
FILES = {'vi': os.path.join(ROOT, 'values', 'strings.xml'), 'en': os.path.join(ROOT, 'values-en', 'strings.xml')}

def escape(text):
    text = text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    text = text.replace("'", "\\'").replace('"', '\\"')
    if text.startswith('@') or text.startswith('?'):
        text = '\\' + text
    return text

def _load(path):
    if not os.path.exists(path):
        return '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'
    return open(path, encoding='utf-8').read()

def add(entries):
    for lang, path in FILES.items():
        idx = 0 if lang == 'vi' else 1
        s = _load(path)
        for name, pair in entries.items():
            line = f'    <string name="{name}">{escape(pair[idx])}</string>'
            pat = re.compile(r'^\s*<string name="' + re.escape(name) + r'">.*</string>\s*$', re.M)
            if pat.search(s):
                s = pat.sub(line, s)
            else:
                s = s.replace('</resources>', line + '\n</resources>')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        open(path, 'w', encoding='utf-8').write(s)
