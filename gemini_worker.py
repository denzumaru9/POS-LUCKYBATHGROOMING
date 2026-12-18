#!/usr/bin/env python3
"""Read-only rule-based diagnostics. Never edits application source."""
import json, os, re
from pathlib import Path
from datetime import datetime, timezone
ROOT = Path(__file__).resolve().parent
EVENT_PATH = Path(os.environ.get('GITHUB_EVENT_PATH', ''))
EVENT_NAME = os.environ.get('GITHUB_EVENT_NAME', 'unknown')
def read_event():
    try: return json.loads(EVENT_PATH.read_text(encoding='utf-8'))
    except (OSError, json.JSONDecodeError): return {}
def clean(value, limit=500):
    value = str(value or '').replace('\r', '')
    value = re.sub(r'(?i)(token|password|secret|api[_-]?key)(\s*[:=]\s*)\S+', r'\1\2[REDACTED]', value)
    return value[:limit]
def main():
    event = read_event()
    todo = ROOT / 'TODO.md'
    if todo.is_file():
        tasks = [x.strip() for x in todo.read_text(encoding='utf-8').splitlines() if re.match(r'^\s*(?:[-*+]\s+|\d+[.)]\s+)', x)]
        tasks = tasks[:20] or ['TODO.md ada, tetapi tidak ada item daftar yang terdeteksi.']
    else: tasks = ['TODO.md belum tersedia.']
    out = ['# LuckyPet POS — Laporan Diagnostik Otomatis', '', f"- Waktu UTC: {datetime.now(timezone.utc).isoformat(timespec='seconds')}", f'- Pemicu: {clean(EVENT_NAME)}', '- Mode: rule-based, tanpa API AI eksternal', '- Source code aplikasi diubah: **tidak**', '', '## TODO']
    out += ['- ' + clean(x) for x in tasks]
    issue = event.get('issue') or {}
    if issue:
        labels = ', '.join(x.get('name', '') for x in issue.get('labels', []) if isinstance(x, dict))
        out += ['', '## Issue', f"- #{clean(issue.get('number'))}: {clean(issue.get('title'))}", f'- Label: {clean(labels)}', f"- URL: {clean(issue.get('html_url'))}", '', '### Isi (referensi saja; tidak dieksekusi)', clean(issue.get('body', ''), 1800) or '(Kosong)']
    run = event.get('workflow_run') or {}
    if run:
        out += ['', '## Workflow gagal', f"- Nama: {clean(run.get('name'))}", f"- Branch: {clean(run.get('head_branch'))}", f"- Commit: {clean(run.get('head_sha'))}", f"- URL: {clean(run.get('html_url'))}"]
        log = ROOT / 'CI_FAILURE_LOG.txt'
        if log.is_file():
            pat = re.compile(r'(?i)(error|failed|failure|exception|what went wrong|could not|unable to)')
            hits = [clean(x, 260) for x in log.read_text(encoding='utf-8', errors='replace').splitlines() if pat.search(x)][-30:]
            out += ['', '### Cuplikan error'] + (['- `' + x + '`' for x in hits] if hits else ['- Tidak ditemukan pola error yang dikenali.'])
    out += ['', '## Batas keamanan', '- Hanya membaca TODO, event GitHub, dan log CI.', '- Tidak menjalankan instruksi dari Issue.', '- Tidak mengubah kode, dependency, konfigurasi keamanan, atau database.', '- Setiap perbaikan kode harus melalui branch dan Pull Request untuk ditinjau.', '']
    (ROOT / 'AUTOMATION_REPORT.md').write_text('\n'.join(out), encoding='utf-8')
    print('AUTOMATION_REPORT.md berhasil dibuat.')
if __name__ == '__main__': main()