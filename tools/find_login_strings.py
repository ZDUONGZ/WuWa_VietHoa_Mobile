import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

clean_dir = r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"
latest_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

print("🔍 Tìm kiếm các chuỗi UI Login trong database...")

# Look in clean_3718_en
matches = []
for fname in os.listdir(clean_dir):
    if not fname.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(clean_dir, fname))
    cur = conn.cursor()
    cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
    tables = [r[0] for r in cur.fetchall()]
    for t in tables:
        cur.execute(f"PRAGMA table_info(`{t}`);")
        cols = [c[1] for c in cur.fetchall()]
        if "Id" not in cols or "Content" not in cols: continue
        cur.execute(f"SELECT `Id`, `Content` FROM `{t}` WHERE `Content` LIKE '%Tap%' OR `Content` LIKE '%Login%' OR `Content` LIKE '%Start%' OR `Content` LIKE '%Notice%' OR `Content` LIKE '%Repair%' OR `Content` LIKE '%Setting%' LIMIT 5;")
        rows = cur.fetchall()
        for r in rows:
            matches.append((fname, t, r[0], r[1]))
    conn.close()

for m in matches[:20]:
    print(f"{m[0]} -> {m[1]} [{m[2]}]: {m[3][:60]}")
