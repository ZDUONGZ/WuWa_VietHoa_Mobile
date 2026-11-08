import os
import sys
import sqlite3

sys.stdout.reconfigure(encoding='utf-8')

en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
hv_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\ConfigDB\en"

missing_rows = 0
differing_rows = 0

for fname in os.listdir(en_dir):
    if not fname.endswith(".db"): continue
    p_en = os.path.join(en_dir, fname)
    p_hv = os.path.join(hv_dir, fname)
    if not os.path.exists(p_hv):
        print("Missing in HV:", fname)
        continue

    conn_en = sqlite3.connect(p_en)
    cur_en = conn_en.cursor()
    cur_en.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables = [r[0] for r in cur_en.fetchall()]

    conn_hv = sqlite3.connect(p_hv)
    cur_hv = conn_hv.cursor()

    for t in tables:
        cur_en.execute(f"PRAGMA table_info(`{t}`)")
        cols = [c[1] for c in cur_en.fetchall()]
        if "Id" not in cols or "Content" not in cols: continue

        cur_en.execute(f"SELECT `Id`, `Content` FROM `{t}`")
        dict_en = {r[0]: r[1] for r in cur_en.fetchall()}

        try:
            cur_hv.execute(f"SELECT `Id`, `Content` FROM `{t}`")
            dict_hv = {r[0]: r[1] for r in cur_hv.fetchall()}
        except Exception:
            dict_hv = {}

        for rid, content in dict_en.items():
            if rid not in dict_hv:
                missing_rows += 1
            elif dict_hv[rid] != content:
                differing_rows += 1

print(f"Tổng số dòng có trong EN nhưng chưa có trong HV (dòng mới 3.7.0): {missing_rows}")
print(f"Tổng số dòng khác biệt nội dung (tên Quốc tế vs Hán Việt): {differing_rows}")
