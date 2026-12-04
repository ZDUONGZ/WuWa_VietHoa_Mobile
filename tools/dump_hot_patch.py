import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

p = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_hot_patch.db"
conn = sqlite3.connect(p)
cur = conn.cursor()
cur.execute("SELECT name FROM sqlite_master WHERE type='table'")
tables = [r[0] for r in cur.fetchall()]
for t in tables:
    print(f"=== Table {t} ===")
    cur.execute(f"PRAGMA table_info(`{t}`)")
    print("Cols:", [c[1] for c in cur.fetchall()])
    cur.execute(f"SELECT * FROM `{t}`")
    rows = cur.fetchall()
    print(f"Total rows: {len(rows)}")
    for r in rows:
        print(" ", r)
conn.close()
