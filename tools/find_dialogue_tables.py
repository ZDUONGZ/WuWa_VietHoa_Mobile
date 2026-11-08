import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

target_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

found = []

for f in sorted(os.listdir(target_dir)):
    if not f.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(target_dir, f))
    cur = conn.cursor()
    tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for tbl in tables:
        cur.execute(f"PRAGMA table_info(`{tbl}`);")
        cols = [c[1] for c in cur.fetchall()]
        if "Content" not in cols: continue
        # Count rows where Content has more than 50 chars or contains question marks
        cnt = cur.execute(f"SELECT count(*) FROM `{tbl}` WHERE length(Content) > 30;").fetchone()[0]
        if cnt > 0:
            found.append((f, tbl, cnt))
    conn.close()

print("Databases with conversational / descriptive text (>30 chars):")
for f, tbl, cnt in sorted(found, key=lambda x: x[2], reverse=True)[:30]:
    print(f"  {f} -> {tbl}: {cnt:,} rows")
