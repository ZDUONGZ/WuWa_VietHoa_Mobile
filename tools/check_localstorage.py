import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')
conn = sqlite3.connect("tools/current_LocalStorage.db")
c = conn.cursor()
c.execute("SELECT key, value FROM LocalStorage WHERE key LIKE '%Language%' OR key LIKE '%Lang%'")
rows = c.fetchall()
for r in rows:
    print(r)
conn.close()
