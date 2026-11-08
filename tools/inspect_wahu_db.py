import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

conn = sqlite3.connect(r'D:\Dự án Việt Hóa WuWa\tools\wahu\App-Dich-WuWa-v3.0.16\project.db')
c = conn.cursor()
c.execute("SELECT name FROM sqlite_master WHERE type='table'")
tables = c.fetchall()
print('Tables:', tables)
for t in tables:
    name = t[0]
    print(f"\n--- Table: {name} ---")
    for r in c.execute(f"SELECT * FROM {name} LIMIT 5"):
        print(r)
