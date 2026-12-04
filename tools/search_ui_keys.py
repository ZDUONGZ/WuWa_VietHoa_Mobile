import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

latest_en = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

# Search in old_mod_extracted as well
old_mod = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"

for target_dir, name in [(latest_en, "latest_en"), (old_mod, "old_mod")]:
    print(f"\n--- Checking {name} ---")
    for f in ["lang_multi_text.db", "lang_hot_patch.db", "lang_common_param.db", "lang_login.db"]:
        p = os.path.join(target_dir, f)
        if not os.path.exists(p): continue
        conn = sqlite3.connect(p)
        cur = conn.cursor()
        for tbl in [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()]:
            for kw in ["Tap", "Bulletin", "Login Status", "Exit", "Account", "Notice"]:
                cur.execute(f"SELECT Id, Content FROM `{tbl}` WHERE Id LIKE '%{kw}%' OR Content LIKE '%{kw}%' LIMIT 3;")
                rows = cur.fetchall()
                if rows:
                    for r in rows:
                        print(f"[{f} -> {tbl}]: {r[0]} = {r[1]}")
        conn.close()
