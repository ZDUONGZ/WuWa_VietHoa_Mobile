import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

conn = sqlite3.connect(r'd:\Dự án Việt Hóa WuWa\tools\wahu\App-Dich-WuWa-v3.0.16\project.db')
cur = conn.cursor()
cur.execute("SELECT name, sql FROM sqlite_master WHERE type='table';")
tables = cur.fetchall()
for t in tables:
    print('Table:', t[0])
    cur.execute(f"SELECT count(*) FROM `{t[0]}`;")
    print('  Count:', cur.fetchone()[0])
    cur.execute(f"SELECT * FROM `{t[0]}` LIMIT 2;")
    for row in cur.fetchall():
        print('  Row:', row)
conn.close()
