import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

latest_en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
old_mod_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"

recovered = 0

for fname in os.listdir(latest_en_dir):
    if not fname.endswith(".db"): continue
    p_latest = os.path.join(latest_en_dir, fname)
    p_old = os.path.join(old_mod_dir, fname)
    if not os.path.exists(p_old): continue

    conn_l = sqlite3.connect(p_latest)
    cur_l = conn_l.cursor()
    conn_o = sqlite3.connect(p_old)
    cur_o = conn_o.cursor()

    cur_l.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables = [r[0] for r in cur_l.fetchall()]

    for t in tables:
        cur_l.execute(f"PRAGMA table_info(`{t}`)")
        cols_l = [c[1] for c in cur_l.fetchall()]
        if "Id" not in cols_l or "Content" not in cols_l: continue

        try:
            cur_o.execute(f"SELECT `Id`, `Content` FROM `{t}`")
            dict_old = {r[0]: r[1] for r in cur_o.fetchall()}
        except Exception:
            dict_old = {}

        cur_l.execute(f"SELECT `Id`, `Content` FROM `{t}`")
        rows_l = cur_l.fetchall()

        updates = []
        for rid, content in rows_l:
            if (content is None or content == '') and rid in dict_old and dict_old[rid]:
                updates.append((dict_old[rid], rid))
                recovered += 1

        if updates:
            cur_l.executemany(f"UPDATE `{t}` SET `Content` = ? WHERE `Id` = ?;", updates)

    conn_l.commit()
    conn_l.close()
    conn_o.close()

print(f"✅ Đã khôi phục {recovered:,} dòng bị trống trong latest_en từ bản dịch chuẩn!")
