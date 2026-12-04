import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

for folder in [r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en", r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"]:
    name = os.path.basename(os.path.dirname(os.path.dirname(os.path.dirname(folder))))
    print(f"\n--- Checking in {name} ---")
    for f in os.listdir(folder):
        if not f.endswith(".db"): continue
        conn = sqlite3.connect(os.path.join(folder, f))
        cur = conn.cursor()
        for tbl in [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()]:
            try:
                cur.execute(f"SELECT Id, Content FROM `{tbl}` WHERE Content LIKE '%Xuanling Sings%' OR Content LIKE '%Elseway Shroud%' OR Content LIKE '%Rebirth From the Depths%' LIMIT 3;")
                rows = cur.fetchall()
                if rows:
                    for r in rows:
                        print(f"[{f} -> {tbl}]: {r[0]} = {r[1]}")
            except: pass
        conn.close()
