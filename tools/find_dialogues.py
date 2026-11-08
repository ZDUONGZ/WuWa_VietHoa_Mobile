import sqlite3
import sys
from collections import Counter

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
conn = sqlite3.connect(multi_path)
cur = conn.cursor()

# Get prefixes of Id
cur.execute("SELECT Id FROM MultiText LIMIT 50000;")
ids = cur.fetchall()

prefixes = Counter()
for (id_val,) in ids:
    prefix = id_val.split("_")[0] if "_" in id_val else "other"
    prefixes[prefix] += 1

print("Top ID Prefixes in MultiText (sample 50,000):")
for p, c in prefixes.most_common(20):
    print(f"  {p}: {c}")

# Let's search for lines containing quotes, or conversational phrases
# like "cậu", "tôi", "bạn", "ngươi", "ta", etc.
sample_dialogues = cur.execute("""
    SELECT Id, Content FROM MultiText 
    WHERE (Content LIKE '%?%' OR Content LIKE '%!%')
      AND (Content LIKE '%tôi%' OR Content LIKE '%cậu%' OR Content LIKE '%ngươi%' OR Content LIKE '%bạn%')
    LIMIT 20;
""").fetchall()

print("\nSample Spoken Dialogue Lines:")
for sid, text in sample_dialogues:
    print(f"\n[{sid}]:")
    print(f"  {text}")

conn.close()
