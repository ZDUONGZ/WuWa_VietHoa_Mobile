import os
import sqlite3
import re
import sys
import json

sys.stdout.reconfigure(encoding='utf-8')

vn_diacritics = re.compile(r'[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]', re.I)

latest_en_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

sentences = []

for fname in os.listdir(latest_en_dir):
    if not fname.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(latest_en_dir, fname))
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
            # If length > 20 and has spaces and words:
            words = content.strip().split()
            if len(words) >= 4 and any(w.lower() in ['the', 'is', 'a', 'to', 'and', 'in', 'of', 'for', 'you', 'with', 'when', 'will', 'this'] for w in words):
                sentences.append({
                    "db": fname,
                    "table": tbl,
                    "id": rid,
                    "en": content
                })
    conn.close()

print(f"Tổng số câu tiếng Anh thực sự chưa dịch: {len(sentences)}")
with open(r"d:\Dự án Việt Hóa WuWa\english_sentences_to_translate.json", "w", encoding="utf-8") as out:
    json.dump(sentences, out, ensure_ascii=False, indent=2)

print("\n10 câu mẫu:")
for s in sentences[:10]:
    print(f"[{s['db']} -> {s['table']} #{s['id']}]: {s['en'][:80]}...")
