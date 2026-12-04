import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

for folder in [r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en", r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"]:
    print(f"\nSearching in {os.path.basename(os.path.dirname(os.path.dirname(os.path.dirname(folder))))}...")
    for fname in os.listdir(folder):
        if not fname.endswith(".db"): continue
        conn = sqlite3.connect(os.path.join(folder, fname))
        cur = conn.cursor()
        cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
        tables = [r[0] for r in cur.fetchall()]
        for t in tables:
            cur.execute(f"PRAGMA table_info(`{t}`);")
            cols = [c[1] for c in cur.fetchall()]
            if "Id" not in cols or "Content" not in cols: continue
            try:
                cur.execute(f"SELECT Id, Content FROM `{t}` WHERE Content LIKE '%非正式文本%' OR Content LIKE '%dnt/%' LIMIT 5;")
                for r in cur.fetchall():
                    print(f"  [{fname} -> {t} #{r[0]}]: {r[1]}")
            except:
                pass
        conn.close()
