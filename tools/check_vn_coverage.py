import os
import sqlite3
import re
import sys

sys.stdout.reconfigure(encoding='utf-8')

# Regex for Vietnamese diacritics
vn_diacritics = re.compile(r'[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴĐ]')

source_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"

total = 0
has_vn = 0
pure_en = 0
short_or_symbol = 0

sample_pure_en = []

for f in os.listdir(source_dir):
    if not f.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(source_dir, f))
    cur = conn.cursor()
    tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for tbl in tables:
        cur.execute(f"PRAGMA table_info(`{tbl}`);")
        cols = [c[1] for c in cur.fetchall()]
        if "Id" not in cols or "Content" not in cols: continue
        rows = cur.execute(f"SELECT `Id`, `Content` FROM `{tbl}`;").fetchall()
        for rid, content in rows:
            if not content or not content.strip(): continue
            total += 1
            if vn_diacritics.search(content):
                has_vn += 1
            elif len(content) <= 3 or content.replace(" ", "").isdigit():
                short_or_symbol += 1
            else:
                pure_en += 1
                if len(sample_pure_en) < 15:
                    sample_pure_en.append((f, tbl, rid, content))
    conn.close()

print(f"Total non-empty rows in old_mod: {total}")
print(f"  - Translated to Vietnamese (with diacritics): {has_vn} ({has_vn/total*100:.1f}%)")
print(f"  - Pure English / Untranslated: {pure_en} ({pure_en/total*100:.1f}%)")
print(f"  - Short codes/numbers: {short_or_symbol}")

print("\nSamples of untranslated English lines in old_mod:")
for f, tbl, rid, text in sample_pure_en:
    print(f"[{f} -> {tbl} #{rid}]: {text[:80]}")
