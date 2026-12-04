import os
import sys
import sqlite3

sys.stdout.reconfigure(encoding='utf-8')

clean_dir = r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"
latest_en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
latest_hv_dir = r"d:\Dự án Việt Hóa WuWa\latest_hanviet\Client\Content\Aki\ConfigDB\en"

print("🔍 Đang kiểm tra đối chiếu dữ liệu giữa clean_3718_en và latest_en / latest_hanviet...")

missing_dbs_en = []
missing_rows_en = 0
missing_dbs_hv = []
missing_rows_hv = 0

for fname in os.listdir(clean_dir):
    if not fname.endswith(".db"):
        continue

    clean_p = os.path.join(clean_dir, fname)
    en_p = os.path.join(latest_en_dir, fname)
    hv_p = os.path.join(latest_hv_dir, fname)

    if not os.path.exists(en_p):
        missing_dbs_en.append(fname)
    if not os.path.exists(hv_p):
        missing_dbs_hv.append(fname)

    cconn = sqlite3.connect(clean_p)
    ccur = cconn.cursor()
    ccur.execute("SELECT name FROM sqlite_master WHERE type='table';")
    ctables = [r[0] for r in ccur.fetchall()]

    # Check EN
    if os.path.exists(en_p):
        econn = sqlite3.connect(en_p)
        ecur = econn.cursor()
        for t in ctables:
            ccur.execute(f"PRAGMA table_info(`{t}`);")
            cols = [c[1] for c in ccur.fetchall()]
            if "Id" not in cols or "Content" not in cols:
                continue
            ccur.execute(f"SELECT `Id` FROM `{t}`;")
            clean_ids = set(r[0] for r in ccur.fetchall())

            try:
                ecur.execute(f"SELECT `Id` FROM `{t}`;")
                en_ids = set(r[0] for r in ecur.fetchall())
                diff = clean_ids - en_ids
                if diff:
                    missing_rows_en += len(diff)
                    print(f"  [EN] Thiếu {len(diff)} dòng trong {fname} -> {t}")
            except Exception as e:
                print(f"  [EN] Lỗi đọc bảng {t} trong {fname}: {e}")
        econn.close()

    # Check HV
    if os.path.exists(hv_p):
        hconn = sqlite3.connect(hv_p)
        hcur = hconn.cursor()
        for t in ctables:
            ccur.execute(f"PRAGMA table_info(`{t}`);")
            cols = [c[1] for c in ccur.fetchall()]
            if "Id" not in cols or "Content" not in cols:
                continue
            ccur.execute(f"SELECT `Id` FROM `{t}`;")
            clean_ids = set(r[0] for r in ccur.fetchall())

            try:
                hcur.execute(f"SELECT `Id` FROM `{t}`;")
                hv_ids = set(r[0] for r in hcur.fetchall())
                diff = clean_ids - hv_ids
                if diff:
                    missing_rows_hv += len(diff)
                    print(f"  [HV] Thiếu {len(diff)} dòng trong {fname} -> {t}")
            except Exception as e:
                print(f"  [HV] Lỗi đọc bảng {t} trong {fname}: {e}")
        hconn.close()

    cconn.close()

print("\n--- KẾT QUẢ ĐỐI CHIẾU ---")
print(f"Clean DBs: {len([f for f in os.listdir(clean_dir) if f.endswith('.db')])}")
print(f"Bản Quốc Tế (latest_en): Thiếu {len(missing_dbs_en)} file DB, thiếu {missing_rows_en} dòng.")
print(f"Bản Hán Việt (latest_hanviet): Thiếu {len(missing_dbs_hv)} file DB, thiếu {missing_rows_hv} dòng.")
