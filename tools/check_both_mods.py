import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

for name, path in [
    ('latest_en', 'latest_en/Client/Content/Aki/ConfigDB/en/lang_role.db'),
    ('old_mod_extracted', 'old_mod_extracted/Client/Content/Aki/ConfigDB/en/lang_role.db'),
    ('old_mod_extracted_hanviet', 'old_mod_extracted_hanviet/Client/Content/Aki/ConfigDB/en/lang_role.db')
]:
    try:
        conn = sqlite3.connect(path)
        c = conn.cursor()
        c.execute("SELECT name FROM sqlite_master WHERE type='table'")
        t = c.fetchone()[0]
        c.execute(f"SELECT * FROM {t} LIMIT 5")
        rows = c.fetchall()
        print(f"=== {name} (table: {t}) ===")
        for r in rows:
            print(" ", r)
    except Exception as e:
        print(f"=== {name} Error: {e} ===")
