import os
import sys
import shutil
import sqlite3

sys.stdout.reconfigure(encoding='utf-8')

clean_db_dir = r"d:\Dự án Việt Hóa WuWa\clean_en_backup\Client\Content\Aki\ConfigDB\en"
hv_old_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\ConfigDB\en"
latest_en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
target_hv_dir = r"d:\Dự án Việt Hóa WuWa\latest_hanviet\Client\Content\Aki\ConfigDB\en"

print("1. Đang chuẩn bị thư mục latest_hanviet từ clean_en_backup...")
if os.path.exists(r"d:\Dự án Việt Hóa WuWa\latest_hanviet"):
    shutil.rmtree(r"d:\Dự án Việt Hóa WuWa\latest_hanviet")

os.makedirs(target_hv_dir, exist_ok=True)

# Copy all clean dbs
for f in os.listdir(clean_db_dir):
    if f.endswith(".db"):
        shutil.copy2(os.path.join(clean_db_dir, f), os.path.join(target_hv_dir, f))

# Also copy JavaScript Gacha fixes
js_src = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\JavaScript"
js_dst = r"d:\Dự án Việt Hóa WuWa\latest_hanviet\Client\Content\Aki\JavaScript"
if os.path.exists(js_src):
    shutil.copytree(js_src, js_dst, dirs_exist_ok=True)
    print("  Đã sao chép các file JavaScript UI Gacha.")

# 2. Sync from old_mod_extracted_hanviet
print("2. Đang nạp toàn bộ bản dịch Hán Việt vào 3.7.0...")
db_files = [f for f in os.listdir(target_hv_dir) if f.endswith(".db")]

total_reused_hv = 0
total_reused_new_trans = 0

for fname in db_files:
    target_path = os.path.join(target_hv_dir, fname)
    hv_old_path = os.path.join(hv_old_dir, fname)
    latest_en_path = os.path.join(latest_en_dir, fname)

    # Read old HanViet
    hv_dict = {}
    if os.path.exists(hv_old_path):
        try:
            hconn = sqlite3.connect(hv_old_path)
            hcur = hconn.cursor()
            hcur.execute("SELECT name FROM sqlite_master WHERE type='table';")
            for t in [r[0] for r in hcur.fetchall()]:
                hcur.execute(f"PRAGMA table_info(`{t}`);")
                cols = [c[1] for c in hcur.fetchall()]
                if "Id" in cols and "Content" in cols:
                    hcur.execute(f"SELECT `Id`, `Content` FROM `{t}`;")
                    hv_dict[t] = {r[0]: r[1] for r in hcur.fetchall()}
            hconn.close()
        except Exception:
            pass

    # Read latest_en (contains new translations added for 3.7.0)
    en_dict = {}
    if os.path.exists(latest_en_path):
        try:
            econn = sqlite3.connect(latest_en_path)
            ecur = econn.cursor()
            ecur.execute("SELECT name FROM sqlite_master WHERE type='table';")
            for t in [r[0] for r in econn.fetchall()]:
                ecur.execute(f"PRAGMA table_info(`{t}`);")
                cols = [c[1] for c in ecur.fetchall()]
                if "Id" in cols and "Content" in cols:
                    ecur.execute(f"SELECT `Id`, `Content` FROM `{t}`;")
                    en_dict[t] = {r[0]: r[1] for r in ecur.fetchall()}
            econn.close()
        except Exception:
            pass

    tconn = sqlite3.connect(target_path)
    tcur = tconn.cursor()
    tcur.execute("SELECT name FROM sqlite_master WHERE type='table';")
    tables = [r[0] for r in tcur.fetchall()]

    for tbl in tables:
        tcur.execute(f"PRAGMA table_info(`{tbl}`);")
        cols = [c[1] for c in tcur.fetchall()]
        if "Id" not in cols or "Content" not in cols:
            continue

        tcur.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;")
        rows = tcur.fetchall()

        updates = []
        tbl_hv = hv_dict.get(tbl, {})
        tbl_en = en_dict.get(tbl, {})

        for rid, rcontent in rows:
            # Ưu tiên 1: Lấy từ bản dịch Hán Việt cũ
            if rid in tbl_hv and tbl_hv[rid]:
                updates.append((tbl_hv[rid], rid))
                total_reused_hv += 1
            # Ưu tiên 2: Nếu câu mới xuất hiện ở 3.7.0 chưa có trong bản Hán Việt cũ, kế thừa từ latest_en
            elif rid in tbl_en and tbl_en[rid] and tbl_en[rid] != rcontent:
                updates.append((tbl_en[rid], rid))
                total_reused_new_trans += 1

        if updates:
            tcur.executemany(f"UPDATE `{tbl}` SET `Content` = ? WHERE `Id` = ?;", updates)

    tconn.commit()
    tconn.close()

print(f"✅ Hoàn tất đồng bộ Hán Việt:")
print(f"  - Tái sử dụng câu Hán Việt cũ: {total_reused_hv:,} dòng")
print(f"  - Kế thừa các câu mới dịch của 3.7.0: {total_reused_new_trans:,} dòng")
