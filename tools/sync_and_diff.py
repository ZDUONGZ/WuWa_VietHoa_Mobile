import os
import sys
import sqlite3
import json

sys.stdout.reconfigure(encoding='utf-8')

def sync_and_diff(target_en_dir: str, source_vn_dir: str, queue_file: str = "untranslated_queue.json"):
    if not os.path.exists(target_en_dir):
        print(f"❌ Target EN dir not found: {target_en_dir}")
        return
    if not os.path.exists(source_vn_dir):
        print(f"❌ Source VN dir not found: {source_vn_dir}")
        return

    en_files = [f for f in os.listdir(target_en_dir) if f.endswith(".db")]
    print(f"🔍 Đang đồng bộ {len(en_files)} files database từ bản dịch cũ vào dữ liệu mới...")

    stats = {
        "total_files": len(en_files),
        "total_tables": 0,
        "total_rows": 0,
        "reused_count": 0,
        "new_count": 0
    }

    queue = []

    for fname in en_files:
        target_path = os.path.join(target_en_dir, fname)
        source_path = os.path.join(source_vn_dir, fname)

        target_conn = sqlite3.connect(target_path)
        target_cur = target_conn.cursor()

        source_dict = {}
        if os.path.exists(source_path):
            try:
                src_conn = sqlite3.connect(source_path)
                src_cur = src_conn.cursor()
                src_cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
                src_tables = [r[0] for r in src_cur.fetchall()]
                for st in src_tables:
                    src_cur.execute(f"PRAGMA table_info(`{st}`);")
                    scols = [c[1] for c in src_cur.fetchall()]
                    if "Id" in scols and "Content" in scols:
                        src_cur.execute(f"SELECT `Id`, `Content` FROM `{st}`;")
                        source_dict[st] = {row[0]: row[1] for row in src_cur.fetchall()}
                src_conn.close()
            except Exception as e:
                print(f"⚠️ Warning reading source {fname}: {e}")

        target_cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
        tables = [r[0] for r in target_cur.fetchall()]

        db_reused = 0
        db_new = 0

        for tbl in tables:
            stats["total_tables"] += 1
            target_cur.execute(f"PRAGMA table_info(`{tbl}`);")
            tcols = [c[1] for c in target_cur.fetchall()]
            if "Id" not in tcols or "Content" not in tcols:
                continue

            target_cur.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;")
            rows = target_cur.fetchall()
            stats["total_rows"] += len(rows)

            tbl_src = source_dict.get(tbl, {})
            updates = []

            for rid, rcontent in rows:
                if not rcontent:
                    continue
                if rid in tbl_src and tbl_src[rid]:
                    vn_text = tbl_src[rid]
                    updates.append((vn_text, rid))
                    db_reused += 1
                else:
                    db_new += 1
                    queue.append({
                        "file": fname,
                        "table": tbl,
                        "id": rid,
                        "en": rcontent
                    })

            if updates:
                target_cur.executemany(f"UPDATE `{tbl}` SET `Content` = ? WHERE `Id` = ?;", updates)

            stats["reused_count"] += db_reused
            stats["new_count"] += db_new

        target_conn.commit()
        target_conn.close()

    print("\n" + "="*50)
    print("📊 TỔNG KẾT ĐỒNG BỘ BẢN DỊCH (SYNC SUMMARY):")
    print(f" - Tổng số file DB: {stats['total_files']}")
    print(f" - Tổng số bảng kiểm tra: {stats['total_tables']}")
    print(f" - Tổng số dòng văn bản mới: {stats['total_rows']:,}")
    print(f" - ✅ Đã tái sử dụng bản dịch cũ: {stats['reused_count']:,} dòng")
    print(f" - ⏳ Cần dịch mới (câu mới/chưa dịch): {stats['new_count']:,} dòng")
    print("="*50)

    with open(queue_file, "w", encoding="utf-8") as f:
        json.dump(queue, f, ensure_ascii=False, indent=2)
    print(f"💾 Đã lưu danh sách câu mới vào: {queue_file}")

if __name__ == "__main__":
    target = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
    source = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"
    sync_and_diff(target, source)
