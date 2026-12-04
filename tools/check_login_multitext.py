import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

latest_db = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
conn = sqlite3.connect(latest_db)
cur = conn.cursor()
cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
tables = [r[0] for r in cur.fetchall()]
print("Tables in lang_multi_text:", tables)

for t in tables:
    cur.execute(f"SELECT Id, Content FROM {t} WHERE Id LIKE '%Login%' OR Id LIKE '%Start%' OR Id LIKE '%Notice%' OR Id LIKE '%Repair%' LIMIT 10;")
    rows = cur.fetchall()
    print(f"Table {t} ({len(rows)} matches):")
    for r in rows:
        print(f"  {r[0]}: {r[1]}")

conn.close()
