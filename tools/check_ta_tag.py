import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
sub_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"

conn = sqlite3.connect(sub_path)
cur = conn.cursor()

rows = cur.execute("SELECT Id, Content FROM SubtitleText WHERE Content LIKE '%{TA}%' LIMIT 10;").fetchall()
print(f"SubtitleText with {{TA}}: {len(rows)} samples")
for r in rows:
    print(f"  [{r[0]}]: {r[1]}")

conn.close()

conn2 = sqlite3.connect(multi_path)
cur2 = conn2.cursor()
cnt = cur2.execute("SELECT count(*) FROM MultiText WHERE Content LIKE '%{TA}%';").fetchone()[0]
print(f"\nMultiText with {{TA}}: {cnt} rows")
rows2 = cur2.execute("SELECT Id, Content FROM MultiText WHERE Content LIKE '%{TA}%' LIMIT 5;").fetchall()
for r in rows2:
    print(f"  [{r[0]}]: {r[1]}")
conn2.close()
