import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

dir_p = r"d:\Dự án Việt Hóa WuWa\clean_en_backup\Client\Content\Aki\ConfigDB\en"
for f in os.listdir(dir_p):
    conn = sqlite3.connect(os.path.join(dir_p, f))
    cur = conn.cursor()
    tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for t in tables:
        if any(k in t.lower() for k in ['language', 'menu', 'option', 'setting', 'config']):
            print(f, t)
            rows = cur.execute(f"SELECT * FROM `{t}` LIMIT 5;").fetchall()
            for r in rows:
                print("  ", r)
    conn.close()
