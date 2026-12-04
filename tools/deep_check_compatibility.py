import os
import sys
import sqlite3

sys.stdout.reconfigure(encoding='utf-8')

clean_dir = r"clean_3718_en\Client\Content\Aki\ConfigDB\en"
latest_en_dir = r"latest_en\Client\Content\Aki\ConfigDB\en"
latest_hv_dir = r"latest_hanviet\Client\Content\Aki\ConfigDB\en"

def deep_check(target_dir, label):
    print(f"\n==================================================")
    print(f"🔍 Đang kiểm tra chuyên sâu: {label} ({target_dir})")
    print(f"==================================================")

    clean_files = sorted([f for f in os.listdir(clean_dir) if f.endswith('.db')])
    target_files = sorted([f for f in os.listdir(target_dir) if f.endswith('.db')])

    print(f"Số file DB trong game gốc 3.7.18 (clean): {len(clean_files)}")
    print(f"Số file DB trong gói dịch ({label}): {len(target_files)}")

    missing_files = set(clean_files) - set(target_files)
    extra_files = set(target_files) - set(clean_files)

    if missing_files:
        print(f"❌ THIẾU CÁC FILE DB GỐC: {missing_files}")
    else:
        print(f"✅ Đầy đủ 100% tất cả các file DB gốc của game v3.7.18!")

    print(f"ℹ️ Các file DB bổ sung (UI / Hotpatch / Text mở rộng): {len(extra_files)} files: {sorted(list(extra_files))}")

    schema_errors = 0
    missing_id_errors = 0
    total_checked_rows = 0

    for fname in clean_files:
        cp = os.path.join(clean_dir, fname)
        tp = os.path.join(target_dir, fname)

        cconn = sqlite3.connect(cp)
        tconn = sqlite3.connect(tp)
        ccur = cconn.cursor()
        tcur = tconn.cursor()

        # 1. Compare tables
        ccur.execute("SELECT name FROM sqlite_master WHERE type='table';")
        ctables = sorted([r[0] for r in ccur.fetchall()])
        tcur.execute("SELECT name FROM sqlite_master WHERE type='table';")
        ttables = sorted([r[0] for r in tcur.fetchall()])

        if ctables != ttables:
            print(f"  ❌ Lệch bảng trong {fname}: clean={ctables} vs target={ttables}")
            schema_errors += 1

        for tbl in ctables:
            # 2. Compare columns
            ccur.execute(f"PRAGMA table_info(`{tbl}`);")
            ccols = [(c[1], c[2]) for c in ccur.fetchall()]
            tcur.execute(f"PRAGMA table_info(`{tbl}`);")
            tcols = [(c[1], c[2]) for c in tcur.fetchall()]

            if ccols != tcols:
                print(f"  ❌ Lệch cấu trúc cột trong {fname} -> {tbl}: clean={ccols} vs target={tcols}")
                schema_errors += 1

            # 3. Compare Row IDs
            col_names = [c[0] for c in ccols]
            if "Id" in col_names:
                ccur.execute(f"SELECT `Id` FROM `{tbl}`;")
                c_ids = set(r[0] for r in ccur.fetchall())
                tcur.execute(f"SELECT `Id` FROM `{tbl}`;")
                t_ids = set(r[0] for r in tcur.fetchall())

                diff = c_ids - t_ids
                total_checked_rows += len(c_ids)
                if diff:
                    print(f"  ❌ {fname} -> {tbl}: Thiếu {len(diff)} ID bản ghi gốc!")
                    missing_id_errors += len(diff)

        cconn.close()
        tconn.close()

    print(f"\n📊 Kết quả kiểm tra đối chiếu {label}:")
    print(f"  - Tổng số ID bản ghi gốc đã đối soát: {total_checked_rows:,}")
    print(f"  - Số lỗi schema cấu trúc: {schema_errors}")
    print(f"  - Số dòng bị thiếu so với bản sạch: {missing_id_errors}")

    if schema_errors == 0 and missing_id_errors == 0:
        print(f"  🏆 TƯƠNG THÍCH 100% VỚI GAME V3.7.18!")
    else:
        print(f"  ⚠️ CẦN SỬA CHỮA ĐỂ TƯƠNG THÍCH HOÀN TOÀN!")

def main():
    deep_check(latest_en_dir, "Bản Quốc Tế (latest_en)")
    deep_check(latest_hv_dir, "Bản Hán Việt (latest_hanviet)")

if __name__ == "__main__":
    main()
