import os
import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

latest_en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

total_rows = 0
empty_rows = 0
vn_rows = 0
en_rows = 0

for fname in os.listdir(latest_en_dir):
    if not fname.endswith(".db"): continue
    p = os.path.join(latest_en_dir, fname)
    conn = sqlite3.connect(p)
    cur = conn.cursor()
    cur.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables = [r[0] for r in cur.fetchall()]
    for t in tables:
        cur.execute(f"PRAGMA table_info(`{t}`)")
        cols = [c[1] for c in cur.fetchall()]
        if "Id" not in cols or "Content" not in cols: continue
        cur.execute(f"SELECT `Id`, `Content` FROM `{t}`")
        for rid, content in cur.fetchall():
            total_rows += 1
            if content is None or content == '':
                empty_rows += 1
            else:
                # check if has vietnamese or english
                import re
                if re.search(r'[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]', content, re.I):
                    vn_rows += 1
                else:
                    en_rows += 1
    conn.close()

print(f"Tổng số dòng trong latest_en: {total_rows:,}")
print(f"  - Số dòng RỖNG: {empty_rows:,}")
print(f"  - Số dòng có Tiếng Việt: {vn_rows:,}")
print(f"  - Số dòng Tiếng Anh/Tên riêng: {en_rows:,}")
