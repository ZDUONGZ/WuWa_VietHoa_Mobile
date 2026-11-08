import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

for fname in ['lang_flow_text.db', 'lang_multi_text.db', 'lang_text.db', 'lang_role.db']:
    c_en = sqlite3.connect(f'latest_en/Client/Content/Aki/ConfigDB/en/{fname}').cursor()
    c_hv = sqlite3.connect(f'latest_hanviet/Client/Content/Aki/ConfigDB/en/{fname}').cursor()
    c_en.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables = [r[0] for r in c_en.fetchall()]
    print(f"\n=== {fname} ===")
    for t in tables:
        c_en.execute(f"SELECT COUNT(*) FROM `{t}`")
        cnt_en = c_en.fetchone()[0]
        c_hv.execute(f"SELECT COUNT(*) FROM `{t}`")
        cnt_hv = c_hv.fetchone()[0]
        print(f"  Table {t}: EN rows={cnt_en}, HV rows={cnt_hv}")
        # sample row 1
        c_en.execute(f"SELECT * FROM `{t}` LIMIT 1")
        r_en = c_en.fetchone()
        c_hv.execute(f"SELECT * FROM `{t}` LIMIT 1")
        r_hv = c_hv.fetchone()
        print(f"    Sample EN: {r_en}")
        print(f"    Sample HV: {r_hv}")
