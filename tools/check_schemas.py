import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

dir_p = r"d:\Dự án Việt Hóa WuWa\clean_en_backup\Client\Content\Aki\ConfigDB\en"
col_sets = {}
total_rows = 0
for f in os.listdir(dir_p):
    if not f.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(dir_p, f))
    cur = conn.cursor()
    cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
    tables = [r[0] for r in cur.fetchall()]
    for t in tables:
        cur.execute(f"PRAGMA table_info(`{t}`);")
        cols = tuple(c[1] for c in cur.fetchall())
        count = cur.execute(f"SELECT count(*) FROM `{t}`;").fetchone()[0]
        total_rows += count
        col_sets[cols] = col_sets.get(cols, 0) + 1
    conn.close()

print(f"Total rows across all tables: {total_rows}")
print("Column patterns:")
for c, cnt in col_sets.items():
    print(f"  {c}: {cnt} tables")
