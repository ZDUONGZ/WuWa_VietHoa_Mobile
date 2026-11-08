import os
import sqlite3
import re
import sys

sys.stdout.reconfigure(encoding='utf-8')

vn_diacritics = re.compile(r'[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴĐ]')

target_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

total_non_empty = 0
vn_lines = 0
en_lines = 0
short_lines = 0

sample_en = []

for f in os.listdir(target_dir):
    if not f.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(target_dir, f))
    cur = conn.cursor()
    tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for tbl in tables:
        cur.execute(f"PRAGMA table_info(`{tbl}`);")
        cols = [c[1] for c in cur.fetchall()]
        if "Id" not in cols or "Content" not in cols: continue
        rows = cur.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;").fetchall()
        for rid, content in rows:
            if not content or not content.strip(): continue
            total_non_empty += 1
            if vn_diacritics.search(content):
                vn_lines += 1
            elif len(content) <= 3 or content.replace(" ", "").isdigit():
                short_lines += 1
            else:
                en_lines += 1
                if len(sample_en) < 20:
                    sample_en.append((f, tbl, rid, content))
    conn.close()

print(f"Total non-empty text rows in latest_en: {total_non_empty}")
print(f"  - Vietnamese (with diacritics): {vn_lines} ({vn_lines/total_non_empty*100:.1f}%)")
print(f"  - Remaining English: {en_lines} ({en_lines/total_non_empty*100:.1f}%)")
print(f"  - Short/numbers: {short_lines}")

print("\nSample remaining English lines in latest_en:")
for f, tbl, rid, content in sample_en:
    print(f"  [{f} -> {tbl} #{rid}]: {content[:70]}")
