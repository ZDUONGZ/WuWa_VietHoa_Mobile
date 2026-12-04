import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

p = 'latest_en/Client/Content/Aki/ConfigDB/en/lang_hot_patch.db'
conn = sqlite3.connect(p)
c = conn.cursor()
c.execute("SELECT name FROM sqlite_master WHERE type='table'")
tables = c.fetchall()
print('tables in lang_hot_patch:', tables)
for t in tables:
    tname = t[0]
    print(f"\n--- {tname} ---")
    for r in c.execute(f"SELECT * FROM `{tname}` LIMIT 10"):
        print(r)
