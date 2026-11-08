import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

p_norm = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"
p_han = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"

conn_n = sqlite3.connect(p_norm)
conn_h = sqlite3.connect(p_han)

diffs = 0
samples = []

rows_n = dict(conn_n.execute("SELECT Id, Content FROM SubtitleText;").fetchall())
rows_h = dict(conn_h.execute("SELECT Id, Content FROM SubtitleText;").fetchall())

for rid, tn in rows_n.items():
    th = rows_h.get(rid, "")
    if tn != th:
        diffs += 1
        if len(samples) < 5:
            samples.append((rid, tn, th))

print(f"Total subtitle differences between Normal and HanViet: {diffs}")
for rid, tn, th in samples:
    print(f"[{rid}]:")
    print(f"  Norm:   {tn}")
    print(f"  HanVet: {th}")

conn_n.close()
conn_h.close()
