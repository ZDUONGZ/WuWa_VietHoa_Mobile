import os
import sqlite3
import re
import sys
from collections import Counter

sys.stdout.reconfigure(encoding='utf-8')

mod_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en"

tokens = Counter()
token_pattern = re.compile(r"\{[^{}]+\}")

for f in os.listdir(mod_dir):
    if not f.endswith(".db"): continue
    conn = sqlite3.connect(os.path.join(mod_dir, f))
    cur = conn.cursor()
    tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
    for tbl in tables:
        cur.execute(f"PRAGMA table_info(`{tbl}`);")
        cols = [c[1] for c in cur.fetchall()]
        if "Content" not in cols: continue
        rows = cur.execute(f"SELECT `Content` FROM `{tbl}`;").fetchall()
        for (content,) in rows:
            if not content: continue
            matches = token_pattern.findall(content)
            for m in matches:
                tokens[m] += 1
    conn.close()

print(f"Top formatting tokens in old_mod DBs:")
for t, cnt in tokens.most_common(30):
    print(f"  {t:30s}: {cnt}")
