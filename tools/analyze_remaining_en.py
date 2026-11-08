import os
import sqlite3
import re
import sys
import json

sys.stdout.reconfigure(encoding='utf-8')

vn_diacritics = re.compile(r'[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴĐ]')

target_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

untranslated = []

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
            if vn_diacritics.search(content): continue
            if len(content) <= 3 or content.replace(" ", "").isdigit(): continue
            untranslated.append({
                "db": f,
                "table": tbl,
                "id": rid,
                "en": content
            })
    conn.close()

print(f"Total untranslated candidate lines: {len(untranslated)}")
with open(r"d:\Dự án Việt Hóa WuWa\remaining_en.json", "w", encoding="utf-8") as out:
    json.dump(untranslated, out, ensure_ascii=False, indent=2)

# Group by type: single-word proper names vs sentences
sentences = [x for x in untranslated if " " in x["en"].strip() and len(x["en"].strip().split()) > 3]
names = [x for x in untranslated if x not in sentences]
print(f"  - Sentences/Tutorials needing translation: {len(sentences)}")
print(f"  - Proper names / terms: {len(names)}")

print("\nSentences list:")
for s in sentences[:10]:
    print(f"  [{s['db']} -> {s['table']} #{s['id']}]: {s['en']}")
