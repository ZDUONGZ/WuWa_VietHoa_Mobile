import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

p = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
conn = sqlite3.connect(p)
cur = conn.cursor()
tables = cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()
print("Tables in lang_multi_text.db:", tables)
for t in tables:
    count = cur.execute(f"SELECT count(*) FROM `{t[0]}`;").fetchone()[0]
    print(f"  {t[0]}: {count} rows")
    sample = cur.execute(f"SELECT `Id`, `Content` FROM `{t[0]}` LIMIT 2;").fetchall()
    for s in sample:
        print(f"    Id={s[0]}: {s[1][:80]}")
conn.close()
