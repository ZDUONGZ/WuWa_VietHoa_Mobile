import sqlite3
import re
import sys

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
conn = sqlite3.connect(multi_path)
cur = conn.cursor()

# 1. Check instances of {Male=...;Female=...} vs {TA}
male_female_tags = cur.execute("SELECT count(*) FROM MultiText WHERE Content LIKE '%{Male=%';").fetchone()[0]
ta_tags = cur.execute("SELECT count(*) FROM MultiText WHERE Content LIKE '%{TA}%';").fetchone()[0]

# 2. Check dialogue lines where Rover is addressed directly as "Bạn" vs "cậu"
# Dialogues usually have quotes or interactive choices
interact_ban = cur.execute("SELECT count(*) FROM MultiText WHERE Id LIKE '%Interact%' AND Content LIKE '%bạn%';").fetchone()[0]
interact_cau = cur.execute("SELECT count(*) FROM MultiText WHERE Id LIKE '%Interact%' AND Content LIKE '%cậu%';").fetchone()[0]
interact_nguoi = cur.execute("SELECT count(*) FROM MultiText WHERE Id LIKE '%Interact%' AND Content LIKE '%ngươi%';").fetchone()[0]

print(f"Gender branch tags ({{Male=...}}): {male_female_tags:,}")
print(f"Raw unparsed {{TA}} tags: {ta_tags:,}")
print(f"\nInteract dialogue options by pronoun:")
print(f"  - Using 'cậu': {interact_cau:,}")
print(f"  - Using 'bạn': {interact_ban:,}")
print(f"  - Using 'ngươi': {interact_nguoi:,}")

# Sample interact options
print("\nSample Interact lines with 'cậu':")
for r in cur.execute("SELECT Id, Content FROM MultiText WHERE Id LIKE '%Interact%' AND Content LIKE '%cậu%' LIMIT 5;").fetchall():
    print(f"  [{r[0]}]: {r[1]}")

print("\nSample Interact lines with 'bạn':")
for r in cur.execute("SELECT Id, Content FROM MultiText WHERE Id LIKE '%Interact%' AND Content LIKE '%bạn%' LIMIT 5;").fetchall():
    print(f"  [{r[0]}]: {r[1]}")

conn.close()
