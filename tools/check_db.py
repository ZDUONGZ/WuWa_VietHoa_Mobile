import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')
con = sqlite3.connect(r'd:\Dự án Việt Hóa WuWa\tools\wahu\App-Dich-WuWa-v3.0.16\project.db')
cur = con.cursor()
for r in cur.execute('SELECT name FROM sqlite_master WHERE type="table"'):
    tbl = r[0]
    cnt = cur.execute(f'SELECT count(*) FROM "{tbl}"').fetchone()[0]
    if cnt > 0:
        print(f"{tbl}: {cnt} rows")
