"""
Công cụ so sánh (Diff) và đồng bộ bản dịch Wuthering Waves
- So sánh các bảng SQLite trong ConfigDB/en/*.db mới với bản dịch cũ.
- Tái sử dụng 100% các câu đã dịch trước đó theo Id.
- Lọc ra các câu mới / thay đổi đưa vào hàng đợi dịch (untranslated_queue.json).
"""
import os
import sys
import sqlite3
import json

sys.stdout.reconfigure(encoding='utf-8')

def diff_databases(new_db_dir: str, old_db_dir: str, queue_file: str = "untranslated_queue.json"):
    if not os.path.exists(new_db_dir):
        print(f"❌ Thư mục mới không tồn tại: {new_db_dir}")
        return
    if not os.path.exists(old_db_dir):
        print(f"❌ Thư mục cũ không tồn tại: {old_db_dir}")
        return

    new_files = [f for f in os.listdir(new_db_dir) if f.endswith(".db")]
    print(f"🔍 Tìm thấy {len(new_files)} file DB trong thư mục nguồn.")

    stats = {
        "total_tables": 0,
        "total_rows_new": 0,
        "reused_translations": 0,
        "new_untranslated": 0
    }

    queue = []

    for db_name in new_files:
        new_path = os.path.join(new_db_dir, db_name)
        old_path = os.path.join(old_db_dir, db_name)

        new_conn = sqlite3.connect(new_path)
        new_cur = new_conn.cursor()

        old_conn = None
        old_cur = None
        if os.path.exists(old_path):
            old_conn = sqlite3.connect(old_path)
            old_cur = old_conn.cursor()

        # Lấy danh sách bảng
        new_cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
        tables = [r[0] for r in new_cur.fetchall()]

        for table in tables:
            stats["total_tables"] += 1
            # Đọc cấu trúc cột
            new_cur.execute(f"PRAGMA table_info(`{table}`);")
            cols = [c[1] for c in new_cur.fetchall()]
            if "Id" not in cols or "Content" not in cols:
                continue

            # Đọc dữ liệu mới
            new_cur.execute(f"SELECT `Id`, `Content` FROM `{table}`;")
            new_rows = new_cur.fetchall()
            stats["total_rows_new"] += len(new_rows)

            # Đọc bản dịch cũ (nếu có)
            old_dict = {}
            if old_cur:
                try:
                    old_cur.execute(f"SELECT `Id`, `Content` FROM `{table}`;")
                    for oid, ocontent in old_cur.fetchall():
                        old_dict[oid] = ocontent
                except Exception:
                    pass

            # Đối chiếu
            for row_id, content in new_rows:
                if content is None or content == "":
                    continue
                if row_id in old_dict and old_dict[row_id]:
                    # Đã có bản dịch cũ
                    stats["reused_translations"] += 1
                else:
                    # Dòng mới cần dịch
                    stats["new_untranslated"] += 1
                    queue.append({
                        "db": db_name,
                        "table": table,
                        "id": row_id,
                        "en_text": content
                    })

        new_conn.close()
        if old_conn:
            old_conn.close()

    print("\n📊 KẾT QUẢ ĐỐI CHIẾU (DIFF SUMMARY):")
    print(f" - Tổng số bảng kiểm tra: {stats['total_tables']}")
    print(f" - Tổng số dòng văn bản: {stats['total_rows_new']:,}")
    print(f" - Tái sử dụng bản dịch cũ: {stats['reused_translations']:,}")
    print(f" - Dòng mới cần dịch: {stats['new_untranslated']:,}")

    with open(queue_file, "w", encoding="utf-8") as f:
        json.dump(queue, f, ensure_ascii=False, indent=2)
    print(f"💾 Đã lưu danh sách câu mới cần dịch vào: {queue_file}")

if __name__ == "__main__":
    new_dir = sys.argv[1] if len(sys.argv) > 1 else r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"
    old_dir = sys.argv[2] if len(sys.argv) > 2 else r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\ConfigDB\en"
    diff_databases(new_dir, old_dir)
