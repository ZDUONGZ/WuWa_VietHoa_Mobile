import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

target_dir = r"d:\Dự án Việt Hóa WuWa\clean_en_backup\Client\Content\Aki\ConfigDB\en"
source_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"

found_in_src = 0
not_in_src = 0
empty_content = 0
already_vn = 0

for f in os.listdir(target_dir):
    if not f.endswith(".db"): continue
    t_conn = sqlite3.connect(os.path.join(target_dir, f))
    s_path = os.path.join(source_dir, f)
    s_conn = sqlite3.connect(s_path) if os.path.exists(s_path) else None
    
    t_tables = [r[0] for r in t_conn.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for tbl in t_tables:
        t_rows = t_conn.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;").fetchall()
        s_dict = {}
        if s_conn:
            try:
                s_dict = {r[0]: r[1] for r in s_conn.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;").fetchall()}
            except Exception:
                pass
        for rid, content in t_rows:
            if not content:
                empty_content += 1
            elif rid in s_dict:
                found_in_src += 1
            else:
                not_in_src += 1
    t_conn.close()
    if s_conn: s_conn.close()

print(f"Total: found_in_src={found_in_src}, not_in_src={not_in_src}, empty_content={empty_content}")
print(f"Sum = {found_in_src + not_in_src + empty_content}")
